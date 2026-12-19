package com.example

import com.example.core.common.MoneyUtils
import com.example.core.domain.AuditLogRecord
import com.example.core.domain.BillingEngine
import com.example.core.domain.ExpenseRecord
import com.example.core.domain.GroupMember
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.PricingMethod
import com.example.core.domain.RefundRecord
import com.example.core.domain.RentalSession
import com.example.core.domain.ReportAggregator
import com.example.core.domain.RoundingModeType
import com.example.core.domain.SessionStatus
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.core.domain.UserRole
import com.example.core.export.ExportManager
import com.example.core.export.ExportPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.LocalDate
import java.util.zip.ZipInputStream

class MiniZoneBusinessLogicTest {

    @Test
    fun `per 10 minute rounded up billing matches prompt example`() {
        val result = BillingEngine.calculate(
            elapsedSeconds = 25L * 60L,
            pricingMethod = PricingMethod.PER_10_MIN,
            rentalRate = MoneyUtils.bd(50.0),
            roundingMode = RoundingModeType.ROUND_UP,
            paidAmount = MoneyUtils.bd(50.0)
        )
        assertEquals(30, result.billableMinutes)
        assertEquals(MoneyUtils.bd(150.0), result.total)
        assertEquals(MoneyUtils.bd(50.0), result.paid)
        assertEquals(MoneyUtils.bd(100.0), result.balance)
    }

    @Test
    fun `exact time billing and minimum charge work accurately`() {
        val exact = BillingEngine.calculate(
            elapsedSeconds = 15L * 60L,
            pricingMethod = PricingMethod.PER_10_MIN,
            rentalRate = MoneyUtils.bd(50.0),
            roundingMode = RoundingModeType.EXACT
        )
        assertEquals(MoneyUtils.bd(75.0), exact.subtotal)

        val minApplied = BillingEngine.calculate(
            elapsedSeconds = 60L,
            pricingMethod = PricingMethod.PER_MIN,
            rentalRate = MoneyUtils.bd(5.0),
            minimumCharge = MoneyUtils.bd(40.0),
            roundingMode = RoundingModeType.EXACT
        )
        assertEquals(MoneyUtils.bd(40.0), minApplied.total)
    }

    @Test
    fun `grace period waives charges within threshold`() {
        val free = BillingEngine.calculate(
            elapsedSeconds = 120L,
            pricingMethod = PricingMethod.PER_10_MIN,
            rentalRate = MoneyUtils.bd(50.0),
            gracePeriodMinutes = 3
        )
        assertEquals(0, free.billableMinutes)
        assertEquals(MoneyUtils.bd(0.0), free.total)
    }

    @Test
    fun `fixed package ignores extra minutes in subtotal`() {
        val pkg = BillingEngine.calculate(
            elapsedSeconds = 28L * 60L,
            pricingMethod = PricingMethod.FIXED_PACKAGE,
            rentalRate = MoneyUtils.bd(200.0),
            fixedPackageMinutes = 30
        )
        assertEquals(30, pkg.billableMinutes)
        assertEquals(MoneyUtils.bd(200.0), pkg.total)
    }

    @Test
    fun `pause duration is subtracted from live server timestamp elapsed time`() {
        val start = Instant.parse("2026-12-19T10:00:00Z")
        val now = Instant.parse("2026-12-19T10:30:00Z")
        val session = RentalSession(
            id = "s1", groupId = "g1", toyId = "t1",
            customerName = "Aarav", customerPhone = null,
            operatorId = "u1", operatorName = "Ravi",
            status = SessionStatus.ACTIVE,
            startedAt = start.toString(), pausedAt = null, endedAt = null,
            totalPausedSeconds = 600, // 10 min paused
            plannedMinutes = 30,
            snapToyName = "Excavator 01",
            snapPricingMethod = PricingMethod.PER_10_MIN,
            snapRentalRate = 50.0, snapMinimumCharge = 0.0,
            snapIncrementMinutes = 10, snapGraceMinutes = 0,
            snapRoundingMode = RoundingModeType.ROUND_UP,
            snapFixedPackageMinutes = null,
            billableMinutes = 0, subtotalAmount = 0.0, discountAmount = 0.0,
            adjustmentAmount = 0.0, adjustmentReason = "",
            totalAmount = 0.0, paidAmount = 50.0, refundedAmount = 0.0,
            balanceAmount = 0.0, idempotencyKey = "k1"
        )
        val result = BillingEngine.calculateForSession(session, now)
        assertEquals(1200L, result.elapsedSeconds) // 20 active minutes
        assertEquals(MoneyUtils.bd(100.0), result.total)
        assertEquals(MoneyUtils.bd(50.0), result.balance)
    }

    @Test
    fun `discount adjustment and refund calculate net balance accurately`() {
        val r = BillingEngine.calculate(
            elapsedSeconds = 20L * 60L,
            pricingMethod = PricingMethod.PER_10_MIN,
            rentalRate = MoneyUtils.bd(50.0),
            discountAmount = MoneyUtils.bd(20.0),
            adjustmentAmount = MoneyUtils.bd(10.0),
            paidAmount = MoneyUtils.bd(100.0),
            refundedAmount = MoneyUtils.bd(10.0)
        )
        // Subtotal 100 - discount 20 + adj 10 = 90 total; net paid 100 - 10 = 90 => 0 due
        assertEquals(MoneyUtils.bd(90.0), r.total)
        assertEquals(MoneyUtils.bd(0.0), r.balance)
    }

    @Test
    fun `report aggregator does not double count advance payments`() {
        val today = LocalDate.of(2026, 12, 19)
        val s = RentalSession(
            id = "s1", groupId = "g1", toyId = "t1",
            customerName = "Maya", customerPhone = null,
            operatorId = "u1", operatorName = "Ravi",
            status = SessionStatus.COMPLETED,
            startedAt = "2026-12-19T05:00:00Z", // 10:30 AM IST
            pausedAt = null, endedAt = "2026-12-19T05:25:00Z",
            totalPausedSeconds = 0, plannedMinutes = null,
            snapToyName = "Dumper 01", snapPricingMethod = PricingMethod.PER_10_MIN,
            snapRentalRate = 50.0, snapMinimumCharge = 0.0, snapIncrementMinutes = 10,
            snapGraceMinutes = 0, snapRoundingMode = RoundingModeType.ROUND_UP,
            snapFixedPackageMinutes = null, billableMinutes = 30,
            subtotalAmount = 150.0, discountAmount = 0.0, adjustmentAmount = 0.0,
            adjustmentReason = "", totalAmount = 150.0, paidAmount = 150.0,
            refundedAmount = 0.0, balanceAmount = 0.0, idempotencyKey = "ik1"
        )
        val adv = PaymentRecord("p1", "g1", "s1", 50.0, PaymentMethod.CASH, PaymentType.ADVANCE, "", "u1", "Ravi", "2026-12-19T05:00:00Z", "pk1")
        val finalPay = PaymentRecord("p2", "g1", "s1", 100.0, PaymentMethod.UPI, PaymentType.FULL, "", "u1", "Ravi", "2026-12-19T05:25:00Z", "pk2")
        val refund = RefundRecord("r1", "g1", "s1", 20.0, PaymentMethod.CASH, "Partial goodwill", "u1", "Ravi", "2026-12-19T05:30:00Z", "rk1")
        val expense = ExpenseRecord("e1", "g1", "Battery Replacement", "AA pack", 30.0, "2026-12-19", PaymentMethod.CASH, "u1", "Ravi", null, "2026-12-19T06:00:00Z")

        val report = ReportAggregator.buildReport(today, today, listOf(s), listOf(adv, finalPay), listOf(refund), listOf(expense))
        assertEquals(MoneyUtils.bd(150.0), report.totalBilled)
        assertEquals(MoneyUtils.bd(150.0), report.totalCollected) // 50 + 100, NOT double-counted
        assertEquals(MoneyUtils.bd(100.0), report.netCollection) // 150 - 20 - 30
        assertEquals(2, report.paymentMethodBreakdown.size)
    }

    @Test
    fun `role permissions enforce least privilege`() {
        assertTrue(UserRole.OWNER.canEditSettings)
        assertTrue(UserRole.ADMIN.canManageToys)
        assertFalse(UserRole.OPERATOR.canManageToys)
        assertTrue(UserRole.OPERATOR.canRecordPayments)
        assertFalse(UserRole.OPERATOR.canIssueRefunds)
        assertFalse(UserRole.VIEWER.canOperateSessions)
    }

    @Test
    fun `csv and 7-sheet excel xlsx exports contain all required sheets`() {
        val toy = Toy("t1", "g1", "EXC-01", "Excavator 01", "Excavator", "Test", null, PricingMethod.PER_10_MIN, 50.0, 0.0, 10, 0, RoundingModeType.ROUND_UP, null, ToyStatus.AVAILABLE, "")
        val payload = ExportPayload(
            businessName = "Mini Construction Zone",
            reportLabel = "Daily Report",
            summary = ReportAggregator.buildDashboard(listOf(toy), emptyList(), emptyList(), emptyList(), emptyList()),
            toys = listOf(toy),
            sessions = emptyList(),
            payments = emptyList(),
            expenses = emptyList(),
            members = listOf(GroupMember("m1", "g1", "u1", UserRole.OWNER, "Owner", "owner@example.com", true, "2026-12-19T05:00:00Z")),
            auditLogs = listOf(AuditLogRecord("a1", "g1", "Owner", "GROUP_CREATED", "groups", "g1", "{}", "2026-12-19T05:00:00Z"))
        )

        val csv = ExportManager.buildCsvString(payload)
        assertTrue(csv.contains("Mini Construction Zone"))
        assertTrue(csv.contains("DASHBOARD SUMMARY"))

        val xlsx = ExportManager.buildXlsxBytes(payload)
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(xlsx)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries.add(e.name)
                e = zis.nextEntry
            }
        }
        assertTrue(entries.contains("xl/workbook.xml"))
        for (i in 1..7) {
            assertTrue("Missing sheet$i.xml", entries.contains("xl/worksheets/sheet$i.xml"))
        }
    }
}
