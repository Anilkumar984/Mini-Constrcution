package com.example.core.domain

import java.math.BigDecimal
import java.time.LocalDate

enum class UserRole(val displayLabel: String, val description: String) {
    OWNER("Owner", "Full access: business settings, roles, refunds & exports"),
    ADMIN("Admin", "Manage toys, team invites, refunds, sessions & reports"),
    OPERATOR("Operator", "Start, update, pause, extend & complete any session"),
    VIEWER("Viewer", "View live timers, reports & team status (read-only)");

    val canManageToys: Boolean get() = this == OWNER || this == ADMIN
    val canOperateSessions: Boolean get() = this == OWNER || this == ADMIN || this == OPERATOR
    val canRecordPayments: Boolean get() = this == OWNER || this == ADMIN || this == OPERATOR
    val canIssueRefunds: Boolean get() = this == OWNER || this == ADMIN
    val canManageTeam: Boolean get() = this == OWNER || this == ADMIN
    val canEditSettings: Boolean get() = this == OWNER
    val canDeleteData: Boolean get() = this == OWNER

    companion object {
        fun from(raw: String?): UserRole = entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VIEWER
    }
}

enum class PricingMethod(val label: String, val defaultIncrementMinutes: Int) {
    PER_MIN("Per Minute", 1),
    PER_5_MIN("Per 5 Min", 5),
    PER_10_MIN("Per 10 Min", 10),
    PER_15_MIN("Per 15 Min", 15),
    PER_HOUR("Per Hour", 60),
    FIXED_PACKAGE("Fixed Package", 30);

    companion object {
        fun from(raw: String?): PricingMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PER_10_MIN
    }
}

enum class RoundingModeType(val label: String) {
    ROUND_UP("Round Up"),
    EXACT("Exact Time");

    companion object {
        fun from(raw: String?): RoundingModeType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ROUND_UP
    }
}

enum class ToyStatus(val label: String) {
    AVAILABLE("Available"),
    IN_USE("In Use"),
    MAINTENANCE("Maintenance");

    companion object {
        fun from(raw: String?): ToyStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class SessionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    val isLive: Boolean get() = this == ACTIVE || this == PAUSED

    companion object {
        fun from(raw: String?): SessionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    OTHER("Other");

    companion object {
        fun from(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class PaymentType(val label: String) {
    ADVANCE("Advance"),
    PARTIAL("Partial"),
    FULL("Full");

    companion object {
        fun from(raw: String?): PaymentType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PARTIAL
    }
}

enum class BackupSchedule(val label: String) {
    MANUAL("Manual Only"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    companion object {
        fun from(raw: String?): BackupSchedule =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAILY
    }
}

enum class ConnectionStatus {
    ONLINE, SYNCING, OFFLINE
}

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val expiresAtEpochSec: Long
)

data class BusinessGroup(
    val id: String,
    val name: String,
    val createdBy: String,
    val createdAt: String,
    val myRole: UserRole = UserRole.OWNER
)

data class GroupMember(
    val id: String,
    val groupId: String,
    val userId: String,
    val role: UserRole,
    val displayName: String,
    val email: String,
    val isActive: Boolean,
    val joinedAt: String
) {
    val resolvedName: String
        get() {
            val clean = displayName.trim()
            if (clean.isNotEmpty() && !clean.equals("Operator", ignoreCase = true)) return clean
            val prefix = email.substringBefore('@').trim()
            return if (prefix.isNotEmpty()) prefix.replaceFirstChar { it.uppercase() } else "Team Member"
        }
}

data class Invitation(
    val id: String,
    val groupId: String,
    val email: String?,
    val role: UserRole,
    val inviteCode: String,
    val expiresAt: String,
    val acceptedAt: String?
)

data class BusinessSettings(
    val id: String,
    val groupId: String,
    val businessName: String,
    val timezone: String = "Asia/Kolkata",
    val currencySymbol: String = "₹",
    val defaultPricingMethod: PricingMethod = PricingMethod.PER_10_MIN,
    val defaultRoundingMode: RoundingModeType = RoundingModeType.ROUND_UP,
    val defaultIncrementMinutes: Int = 10,
    val defaultGraceMinutes: Int = 0,
    val defaultMinimumCharge: Double = 0.0,
    val autoBackupSchedule: BackupSchedule = BackupSchedule.DAILY,
    val paymentQrUrl: String? = null,
    val paymentUpiId: String = "",
    val paymentQrLabel: String = ""
)

data class Toy(
    val id: String,
    val groupId: String,
    val toyCode: String,
    val name: String,
    val category: String,
    val description: String,
    val imageUrl: String?,
    val pricingMethod: PricingMethod,
    val rentalRate: Double,
    val minimumCharge: Double,
    val billingIncrementMinutes: Int,
    val gracePeriodMinutes: Int,
    val roundingMode: RoundingModeType,
    val fixedPackageMinutes: Int?,
    val status: ToyStatus,
    val maintenanceNotes: String,
    val isArchived: Boolean = false
)

data class RentalSession(
    val id: String,
    val groupId: String,
    val toyId: String,
    val customerName: String,
    val customerPhone: String?,
    val operatorId: String,
    val operatorName: String,
    val status: SessionStatus,
    val startedAt: String,
    val pausedAt: String?,
    val endedAt: String?,
    val totalPausedSeconds: Int,
    val plannedMinutes: Int?,
    // Immutable pricing snapshot from session start
    val snapToyName: String,
    val snapPricingMethod: PricingMethod,
    val snapRentalRate: Double,
    val snapMinimumCharge: Double,
    val snapIncrementMinutes: Int,
    val snapGraceMinutes: Int,
    val snapRoundingMode: RoundingModeType,
    val snapFixedPackageMinutes: Int?,
    // Financial totals
    val billableMinutes: Int,
    val subtotalAmount: Double,
    val discountAmount: Double,
    val adjustmentAmount: Double,
    val adjustmentReason: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val refundedAmount: Double,
    val balanceAmount: Double,
    val idempotencyKey: String
) {
    fun resolvedOperatorName(members: List<GroupMember>): String {
        val raw = operatorName.trim()
        if (raw.isNotEmpty() && !raw.equals("Operator", ignoreCase = true)) return raw
        return members.firstOrNull { it.userId == operatorId }?.resolvedName ?: "Team Member"
    }
}

data class SessionEvent(
    val id: String,
    val sessionId: String,
    val eventType: String,
    val note: String,
    val eventAt: String
)

data class PaymentRecord(
    val id: String,
    val groupId: String,
    val sessionId: String,
    val amount: Double,
    val paymentMethod: PaymentMethod,
    val paymentType: PaymentType,
    val referenceNote: String,
    val operatorId: String,
    val operatorName: String,
    val paidAt: String,
    val idempotencyKey: String
)

data class RefundRecord(
    val id: String,
    val groupId: String,
    val sessionId: String,
    val amount: Double,
    val paymentMethod: PaymentMethod,
    val reason: String,
    val operatorId: String,
    val operatorName: String,
    val refundedAt: String,
    val idempotencyKey: String
)

data class ExpenseRecord(
    val id: String,
    val groupId: String,
    val category: String,
    val description: String,
    val amount: Double,
    val expenseDate: String,
    val paymentMethod: PaymentMethod,
    val recordedBy: String,
    val recordedByName: String,
    val receiptImageUrl: String?,
    val createdAt: String
)

data class AuditLogRecord(
    val id: String,
    val groupId: String,
    val actorName: String,
    val action: String,
    val entityType: String,
    val entityId: String?,
    val detailsJson: String,
    val createdAt: String
)

data class BackupLogRecord(
    val id: String,
    val groupId: String,
    val backupType: String,
    val status: String,
    val fileName: String,
    val destination: String,
    val errorMessage: String?,
    val createdAt: String
)

data class DashboardSummary(
    val todayCollected: BigDecimal = BigDecimal.ZERO,
    val completedSessionsToday: Int = 0,
    val activeSessions: Int = 0,
    val availableToys: Int = 0,
    val occupiedToys: Int = 0,
    val maintenanceToys: Int = 0,
    val pendingPayments: BigDecimal = BigDecimal.ZERO,
    val todayExpenses: BigDecimal = BigDecimal.ZERO,
    val todayRefunds: BigDecimal = BigDecimal.ZERO,
    val netCollection: BigDecimal = BigDecimal.ZERO
)

data class NamedTotal(
    val label: String,
    val count: Int,
    val amount: BigDecimal
)

data class ReportSummary(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalBilled: BigDecimal,
    val totalCollected: BigDecimal,
    val pendingPayments: BigDecimal,
    val totalRefunds: BigDecimal,
    val totalDiscounts: BigDecimal,
    val totalExpenses: BigDecimal,
    val netCollection: BigDecimal,
    val sessionCount: Int,
    val toyBreakdown: List<NamedTotal>,
    val operatorBreakdown: List<NamedTotal>,
    val paymentMethodBreakdown: List<NamedTotal>
)
