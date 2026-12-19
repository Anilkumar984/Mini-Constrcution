package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.domain.AuditLogRecord
import com.example.core.domain.BackupLogRecord
import com.example.core.domain.ExpenseRecord
import com.example.core.domain.GroupMember
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.PricingMethod
import com.example.core.domain.RefundRecord
import com.example.core.domain.RentalSession
import com.example.core.domain.RoundingModeType
import com.example.core.domain.SessionStatus
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.core.domain.UserRole

@Entity(tableName = "cached_toys")
data class CachedToy(
    @PrimaryKey val id: String,
    val groupId: String,
    val toyCode: String,
    val name: String,
    val category: String,
    val description: String,
    val imageUrl: String?,
    val pricingMethod: String,
    val rentalRate: Double,
    val minimumCharge: Double,
    val billingIncrementMinutes: Int,
    val gracePeriodMinutes: Int,
    val roundingMode: String,
    val fixedPackageMinutes: Int?,
    val status: String,
    val maintenanceNotes: String,
    val isArchived: Boolean
) {
    fun toDomain() = Toy(
        id = id, groupId = groupId, toyCode = toyCode, name = name,
        category = category, description = description, imageUrl = imageUrl,
        pricingMethod = PricingMethod.from(pricingMethod), rentalRate = rentalRate,
        minimumCharge = minimumCharge, billingIncrementMinutes = billingIncrementMinutes,
        gracePeriodMinutes = gracePeriodMinutes, roundingMode = RoundingModeType.from(roundingMode),
        fixedPackageMinutes = fixedPackageMinutes, status = ToyStatus.from(status),
        maintenanceNotes = maintenanceNotes, isArchived = isArchived
    )

    companion object {
        fun fromDomain(t: Toy) = CachedToy(
            id = t.id, groupId = t.groupId, toyCode = t.toyCode, name = t.name,
            category = t.category, description = t.description, imageUrl = t.imageUrl,
            pricingMethod = t.pricingMethod.name, rentalRate = t.rentalRate,
            minimumCharge = t.minimumCharge, billingIncrementMinutes = t.billingIncrementMinutes,
            gracePeriodMinutes = t.gracePeriodMinutes, roundingMode = t.roundingMode.name,
            fixedPackageMinutes = t.fixedPackageMinutes, status = t.status.name,
            maintenanceNotes = t.maintenanceNotes, isArchived = t.isArchived
        )
    }
}

@Entity(tableName = "cached_sessions")
data class CachedSession(
    @PrimaryKey val id: String,
    val groupId: String,
    val toyId: String,
    val customerName: String,
    val customerPhone: String?,
    val operatorId: String,
    val operatorName: String,
    val status: String,
    val startedAt: String,
    val pausedAt: String?,
    val endedAt: String?,
    val totalPausedSeconds: Int,
    val plannedMinutes: Int?,
    val snapToyName: String,
    val snapPricingMethod: String,
    val snapRentalRate: Double,
    val snapMinimumCharge: Double,
    val snapIncrementMinutes: Int,
    val snapGraceMinutes: Int,
    val snapRoundingMode: String,
    val snapFixedPackageMinutes: Int?,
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
    fun toDomain() = RentalSession(
        id = id, groupId = groupId, toyId = toyId, customerName = customerName,
        customerPhone = customerPhone, operatorId = operatorId, operatorName = operatorName,
        status = SessionStatus.from(status), startedAt = startedAt, pausedAt = pausedAt,
        endedAt = endedAt, totalPausedSeconds = totalPausedSeconds, plannedMinutes = plannedMinutes,
        snapToyName = snapToyName, snapPricingMethod = PricingMethod.from(snapPricingMethod),
        snapRentalRate = snapRentalRate, snapMinimumCharge = snapMinimumCharge,
        snapIncrementMinutes = snapIncrementMinutes, snapGraceMinutes = snapGraceMinutes,
        snapRoundingMode = RoundingModeType.from(snapRoundingMode),
        snapFixedPackageMinutes = snapFixedPackageMinutes, billableMinutes = billableMinutes,
        subtotalAmount = subtotalAmount, discountAmount = discountAmount,
        adjustmentAmount = adjustmentAmount, adjustmentReason = adjustmentReason,
        totalAmount = totalAmount, paidAmount = paidAmount, refundedAmount = refundedAmount,
        balanceAmount = balanceAmount, idempotencyKey = idempotencyKey
    )

    companion object {
        fun fromDomain(s: RentalSession) = CachedSession(
            id = s.id, groupId = s.groupId, toyId = s.toyId, customerName = s.customerName,
            customerPhone = s.customerPhone, operatorId = s.operatorId, operatorName = s.operatorName,
            status = s.status.name, startedAt = s.startedAt, pausedAt = s.pausedAt,
            endedAt = s.endedAt, totalPausedSeconds = s.totalPausedSeconds, plannedMinutes = s.plannedMinutes,
            snapToyName = s.snapToyName, snapPricingMethod = s.snapPricingMethod.name,
            snapRentalRate = s.snapRentalRate, snapMinimumCharge = s.snapMinimumCharge,
            snapIncrementMinutes = s.snapIncrementMinutes, snapGraceMinutes = s.snapGraceMinutes,
            snapRoundingMode = s.snapRoundingMode.name, snapFixedPackageMinutes = s.snapFixedPackageMinutes,
            billableMinutes = s.billableMinutes, subtotalAmount = s.subtotalAmount,
            discountAmount = s.discountAmount, adjustmentAmount = s.adjustmentAmount,
            adjustmentReason = s.adjustmentReason, totalAmount = s.totalAmount,
            paidAmount = s.paidAmount, refundedAmount = s.refundedAmount,
            balanceAmount = s.balanceAmount, idempotencyKey = s.idempotencyKey
        )
    }
}

@Entity(tableName = "cached_payments")
data class CachedPayment(
    @PrimaryKey val id: String,
    val groupId: String,
    val sessionId: String,
    val amount: Double,
    val paymentMethod: String,
    val paymentType: String,
    val referenceNote: String,
    val operatorId: String,
    val operatorName: String,
    val paidAt: String,
    val idempotencyKey: String
) {
    fun toDomain() = PaymentRecord(
        id = id, groupId = groupId, sessionId = sessionId, amount = amount,
        paymentMethod = PaymentMethod.from(paymentMethod), paymentType = PaymentType.from(paymentType),
        referenceNote = referenceNote, operatorId = operatorId, operatorName = operatorName,
        paidAt = paidAt, idempotencyKey = idempotencyKey
    )

    companion object {
        fun fromDomain(p: PaymentRecord) = CachedPayment(
            id = p.id, groupId = p.groupId, sessionId = p.sessionId, amount = p.amount,
            paymentMethod = p.paymentMethod.name, paymentType = p.paymentType.name,
            referenceNote = p.referenceNote, operatorId = p.operatorId,
            operatorName = p.operatorName, paidAt = p.paidAt, idempotencyKey = p.idempotencyKey
        )
    }
}

@Entity(tableName = "cached_refunds")
data class CachedRefund(
    @PrimaryKey val id: String,
    val groupId: String,
    val sessionId: String,
    val amount: Double,
    val paymentMethod: String,
    val reason: String,
    val operatorId: String,
    val operatorName: String,
    val refundedAt: String,
    val idempotencyKey: String
) {
    fun toDomain() = RefundRecord(
        id = id, groupId = groupId, sessionId = sessionId, amount = amount,
        paymentMethod = PaymentMethod.from(paymentMethod), reason = reason,
        operatorId = operatorId, operatorName = operatorName, refundedAt = refundedAt,
        idempotencyKey = idempotencyKey
    )

    companion object {
        fun fromDomain(r: RefundRecord) = CachedRefund(
            id = r.id, groupId = r.groupId, sessionId = r.sessionId, amount = r.amount,
            paymentMethod = r.paymentMethod.name, reason = r.reason,
            operatorId = r.operatorId, operatorName = r.operatorName,
            refundedAt = r.refundedAt, idempotencyKey = r.idempotencyKey
        )
    }
}

@Entity(tableName = "cached_expenses")
data class CachedExpense(
    @PrimaryKey val id: String,
    val groupId: String,
    val category: String,
    val description: String,
    val amount: Double,
    val expenseDate: String,
    val paymentMethod: String,
    val recordedBy: String,
    val recordedByName: String,
    val receiptImageUrl: String?,
    val createdAt: String
) {
    fun toDomain() = ExpenseRecord(
        id = id, groupId = groupId, category = category, description = description,
        amount = amount, expenseDate = expenseDate, paymentMethod = PaymentMethod.from(paymentMethod),
        recordedBy = recordedBy, recordedByName = recordedByName,
        receiptImageUrl = receiptImageUrl, createdAt = createdAt
    )

    companion object {
        fun fromDomain(e: ExpenseRecord) = CachedExpense(
            id = e.id, groupId = e.groupId, category = e.category, description = e.description,
            amount = e.amount, expenseDate = e.expenseDate, paymentMethod = e.paymentMethod.name,
            recordedBy = e.recordedBy, recordedByName = e.recordedByName,
            receiptImageUrl = e.receiptImageUrl, createdAt = e.createdAt
        )
    }
}

@Entity(tableName = "cached_members")
data class CachedGroupMember(
    @PrimaryKey val id: String,
    val groupId: String,
    val userId: String,
    val role: String,
    val displayName: String,
    val email: String,
    val isActive: Boolean,
    val joinedAt: String
) {
    fun toDomain() = GroupMember(
        id = id, groupId = groupId, userId = userId, role = UserRole.from(role),
        displayName = displayName, email = email, isActive = isActive, joinedAt = joinedAt
    )

    companion object {
        fun fromDomain(m: GroupMember) = CachedGroupMember(
            id = m.id, groupId = m.groupId, userId = m.userId, role = m.role.name,
            displayName = m.displayName, email = m.email, isActive = m.isActive, joinedAt = m.joinedAt
        )
    }
}

@Entity(tableName = "cached_audit_logs")
data class CachedAuditLog(
    @PrimaryKey val id: String,
    val groupId: String,
    val actorName: String,
    val action: String,
    val entityType: String,
    val entityId: String?,
    val detailsJson: String,
    val createdAt: String
) {
    fun toDomain() = AuditLogRecord(
        id = id, groupId = groupId, actorName = actorName, action = action,
        entityType = entityType, entityId = entityId, detailsJson = detailsJson, createdAt = createdAt
    )

    companion object {
        fun fromDomain(a: AuditLogRecord) = CachedAuditLog(
            id = a.id, groupId = a.groupId, actorName = a.actorName, action = a.action,
            entityType = a.entityType, entityId = a.entityId, detailsJson = a.detailsJson,
            createdAt = a.createdAt
        )
    }
}

@Entity(tableName = "cached_backup_logs")
data class CachedBackupLog(
    @PrimaryKey val id: String,
    val groupId: String,
    val backupType: String,
    val status: String,
    val fileName: String,
    val destination: String,
    val errorMessage: String?,
    val createdAt: String
) {
    fun toDomain() = BackupLogRecord(
        id = id, groupId = groupId, backupType = backupType, status = status,
        fileName = fileName, destination = destination, errorMessage = errorMessage,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(b: BackupLogRecord) = CachedBackupLog(
            id = b.id, groupId = b.groupId, backupType = b.backupType, status = b.status,
            fileName = b.fileName, destination = b.destination, errorMessage = b.errorMessage,
            createdAt = b.createdAt
        )
    }
}

/**
 * Stores unsent operator drafts (e.g. expense entry or session form) while offline.
 * Never treated as synced or financially confirmed until the backend responds.
 */
@Entity(tableName = "pending_drafts")
data class PendingDraft(
    @PrimaryKey val id: String,
    val groupId: String,
    val draftType: String,
    val title: String,
    val payloadJson: String,
    val idempotencyKey: String,
    val createdAtEpochMs: Long
)
