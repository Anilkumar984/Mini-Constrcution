package com.example.core.domain

import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * Aggregates live dashboards and date-filtered reports in Asia/Kolkata timezone.
 * Never double-counts advance payments because collected revenue comes strictly
 * from the immutable `payments` ledger table.
 */
object ReportAggregator {

    fun buildDashboard(
        toys: List<Toy>,
        sessions: List<RentalSession>,
        payments: List<PaymentRecord>,
        refunds: List<RefundRecord>,
        expenses: List<ExpenseRecord>,
        today: LocalDate = TimezoneUtils.todayKolkata()
    ): DashboardSummary {
        val todayStr = TimezoneUtils.formatDate(today)
        val activeToys = toys.filter { !it.isArchived }

        val todayCollected = payments
            .filter { TimezoneUtils.toKolkataDate(it.paidAt) == today }
            .fold(BigDecimal.ZERO) { acc, p -> acc + MoneyUtils.bd(p.amount) }

        val todayRefunds = refunds
            .filter { TimezoneUtils.toKolkataDate(it.refundedAt) == today }
            .fold(BigDecimal.ZERO) { acc, r -> acc + MoneyUtils.bd(r.amount) }

        val todayExpenses = expenses
            .filter { it.expenseDate == todayStr }
            .fold(BigDecimal.ZERO) { acc, e -> acc + MoneyUtils.bd(e.amount) }

        val completedToday = sessions.count {
            it.status == SessionStatus.COMPLETED &&
                !it.endedAt.isNullOrBlank() &&
                TimezoneUtils.toKolkataDate(it.endedAt) == today
        }

        val activeCount = sessions.count { it.status.isLive }

        val pendingPayments = sessions
            .filter { it.status == SessionStatus.COMPLETED && it.balanceAmount > 0.009 }
            .fold(BigDecimal.ZERO) { acc, s -> acc + MoneyUtils.bd(s.balanceAmount) }

        val netCollection = todayCollected - todayRefunds - todayExpenses

        return DashboardSummary(
            todayCollected = todayCollected,
            completedSessionsToday = completedToday,
            activeSessions = activeCount,
            availableToys = activeToys.count { it.status == ToyStatus.AVAILABLE },
            occupiedToys = activeToys.count { it.status == ToyStatus.IN_USE },
            maintenanceToys = activeToys.count { it.status == ToyStatus.MAINTENANCE },
            pendingPayments = pendingPayments,
            todayExpenses = todayExpenses,
            todayRefunds = todayRefunds,
            netCollection = netCollection
        )
    }

    fun buildReport(
        startDate: LocalDate,
        endDate: LocalDate,
        sessions: List<RentalSession>,
        payments: List<PaymentRecord>,
        refunds: List<RefundRecord>,
        expenses: List<ExpenseRecord>,
        now: Instant = Instant.now()
    ): ReportSummary {
        val sessionsInRange = sessions.filter { s ->
            val d = TimezoneUtils.toKolkataDate(s.startedAt)
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }
        val paymentsInRange = payments.filter { p ->
            val d = TimezoneUtils.toKolkataDate(p.paidAt)
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }
        val refundsInRange = refunds.filter { r ->
            val d = TimezoneUtils.toKolkataDate(r.refundedAt)
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }
        val expensesInRange = expenses.filter { e ->
            val d = runCatching { LocalDate.parse(e.expenseDate) }.getOrNull() ?: return@filter false
            !d.isBefore(startDate) && !d.isAfter(endDate)
        }

        val completed = sessionsInRange.filter { it.status == SessionStatus.COMPLETED }
        val totalBilled = completed.fold(BigDecimal.ZERO) { acc, s -> acc + MoneyUtils.bd(s.totalAmount) }
        val totalDiscounts = completed.fold(BigDecimal.ZERO) { acc, s -> acc + MoneyUtils.bd(s.discountAmount) }
        val pending = completed
            .filter { it.balanceAmount > 0.009 }
            .fold(BigDecimal.ZERO) { acc, s -> acc + MoneyUtils.bd(s.balanceAmount) }

        val totalCollected = paymentsInRange.fold(BigDecimal.ZERO) { acc, p -> acc + MoneyUtils.bd(p.amount) }
        val totalRefunds = refundsInRange.fold(BigDecimal.ZERO) { acc, r -> acc + MoneyUtils.bd(r.amount) }
        val totalExpenses = expensesInRange.fold(BigDecimal.ZERO) { acc, e -> acc + MoneyUtils.bd(e.amount) }

        val sessionById = sessions.associateBy { it.id }

        val toyBreakdown = paymentsInRange
            .groupBy { p -> sessionById[p.sessionId]?.snapToyName ?: "Unknown Toy" }
            .map { (name, list) ->
                NamedTotal(
                    label = name,
                    count = list.map { it.sessionId }.distinct().size,
                    amount = list.fold(BigDecimal.ZERO) { acc, p -> acc + MoneyUtils.bd(p.amount) }
                )
            }
            .sortedByDescending { it.amount }

        val operatorBreakdown = paymentsInRange
            .groupBy { it.operatorName.ifBlank { "Operator" } }
            .map { (name, list) ->
                NamedTotal(
                    label = name,
                    count = list.size,
                    amount = list.fold(BigDecimal.ZERO) { acc, p -> acc + MoneyUtils.bd(p.amount) }
                )
            }
            .sortedByDescending { it.amount }

        val paymentMethodBreakdown = paymentsInRange
            .groupBy { it.paymentMethod.label }
            .map { (method, list) ->
                NamedTotal(
                    label = method,
                    count = list.size,
                    amount = list.fold(BigDecimal.ZERO) { acc, p -> acc + MoneyUtils.bd(p.amount) }
                )
            }
            .sortedByDescending { it.amount }

        // Keep parameter used if live estimates added later
        val _unused = now

        return ReportSummary(
            startDate = startDate,
            endDate = endDate,
            totalBilled = totalBilled,
            totalCollected = totalCollected,
            pendingPayments = pending,
            totalRefunds = totalRefunds,
            totalDiscounts = totalDiscounts,
            totalExpenses = totalExpenses,
            netCollection = totalCollected - totalRefunds - totalExpenses,
            sessionCount = sessionsInRange.size,
            toyBreakdown = toyBreakdown,
            operatorBreakdown = operatorBreakdown,
            paymentMethodBreakdown = paymentMethodBreakdown
        )
    }
}
