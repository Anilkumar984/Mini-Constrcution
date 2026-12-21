package com.example.data

import com.example.core.common.NetworkMonitor
import com.example.core.common.TimezoneUtils
import com.example.core.database.CachedAuditLog
import com.example.core.database.CachedBackupLog
import com.example.core.database.CachedExpense
import com.example.core.database.CachedGroupMember
import com.example.core.database.CachedPayment
import com.example.core.database.CachedRefund
import com.example.core.database.CachedSession
import com.example.core.database.CachedToy
import com.example.core.database.PendingDraft
import com.example.core.database.ZoneDao
import com.example.core.domain.AuditLogRecord
import com.example.core.domain.AuthSession
import com.example.core.domain.BackupLogRecord
import com.example.core.domain.BackupSchedule
import com.example.core.domain.BusinessGroup
import com.example.core.domain.BusinessSettings
import com.example.core.domain.ExpenseRecord
import com.example.core.domain.GroupMember
import com.example.core.domain.Invitation
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.RefundRecord
import com.example.core.domain.RentalSession
import com.example.core.domain.SessionEvent
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.core.domain.UserRole
import com.example.core.network.SupabaseClient
import com.example.core.network.SupabaseException
import com.example.core.network.SupabaseRealtimeClient
import com.example.core.security.SessionPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

data class ExportSnapshot(
    val businessName: String,
    val toys: List<Toy>,
    val sessions: List<RentalSession>,
    val payments: List<PaymentRecord>,
    val refunds: List<RefundRecord>,
    val expenses: List<ExpenseRecord>,
    val members: List<GroupMember>,
    val auditLogs: List<AuditLogRecord>
)

@OptIn(ExperimentalCoroutinesApi::class)
class MiniZoneRepository(
    private val api: SupabaseClient,
    private val dao: ZoneDao,
    private val prefs: SessionPreferences,
    private val network: NetworkMonitor
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val realtime = SupabaseRealtimeClient(repoScope) {
        repoScope.launch {
            runCatching { syncActiveGroup() }
        }
    }

    val authSession: Flow<AuthSession?> = prefs.authSession
    val activeGroupId: Flow<String?> = prefs.activeGroupId
    val isOnline: Flow<Boolean> = network.isOnline
    val darkTheme: Flow<Boolean> = prefs.darkTheme
    val followSystemTheme: Flow<Boolean> = prefs.followSystemTheme
    val themePalette: Flow<String> = prefs.themePalette
    val fontFamily: Flow<String> = prefs.fontFamily
    val fontScale: Flow<Float> = prefs.fontScale
    val iconScale: Flow<Float> = prefs.iconScale
    val iconStyle: Flow<String> = prefs.iconStyle
    val emojiStyle: Flow<String> = prefs.emojiStyle
    val backupSchedule: Flow<BackupSchedule> = prefs.backupSchedule
    val lastSyncAt: Flow<String?> = prefs.lastSyncAt
    val pwaUrl: Flow<String> = prefs.pwaUrl

    val toys: Flow<List<Toy>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeToys(gid).map { list -> list.map { it.toDomain() } }
    }

    val sessions: Flow<List<RentalSession>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeSessions(gid).map { list -> list.map { it.toDomain() } }
    }

    val payments: Flow<List<PaymentRecord>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observePayments(gid).map { list -> list.map { it.toDomain() } }
    }

    val refunds: Flow<List<RefundRecord>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeRefunds(gid).map { list -> list.map { it.toDomain() } }
    }

    val expenses: Flow<List<ExpenseRecord>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeExpenses(gid).map { list -> list.map { it.toDomain() } }
    }

    val members: Flow<List<GroupMember>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeMembers(gid).map { list -> list.map { it.toDomain() } }
    }

    val auditLogs: Flow<List<AuditLogRecord>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeAuditLogs(gid).map { list -> list.map { it.toDomain() } }
    }

    val backupLogs: Flow<List<BackupLogRecord>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeBackupLogs(gid).map { list -> list.map { it.toDomain() } }
    }

    val drafts: Flow<List<PendingDraft>> = activeGroupId.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) flowOf(emptyList())
        else dao.observeDrafts(gid)
    }

    suspend fun currentGroupIdOnce(): String? = prefs.activeGroupId.first()

    private fun requireOnline(actionLabel: String) {
        if (!network.isOnlineNow()) {
            throw SupabaseException(
                "$actionLabel requires an active internet connection so server timestamps and duplicate checks are verified."
            )
        }
    }

    private suspend fun validSession(): AuthSession {
        val current = prefs.getAuthSession() ?: throw SupabaseException("Please sign in to continue.")
        val nowSec = Instant.now().epochSecond
        return if (current.expiresAtEpochSec > 0 && nowSec >= current.expiresAtEpochSec - 60 && current.refreshToken.isNotBlank()) {
            try {
                val refreshed = api.refreshToken(current.refreshToken)
                prefs.saveAuthSession(refreshed)
                refreshed
            } catch (_: Exception) {
                prefs.clearAuth()
                realtime.disconnect()
                throw SupabaseException("Your session expired. Please sign in again.", 401)
            }
        } else {
            current
        }
    }

    private suspend fun <T> withFreshToken(block: suspend (AuthSession) -> T): T {
        val session = validSession()
        return try {
            block(session)
        } catch (e: SupabaseException) {
            if (e.code == 401 && session.refreshToken.isNotBlank()) {
                val refreshed = api.refreshToken(session.refreshToken)
                prefs.saveAuthSession(refreshed)
                block(refreshed)
            } else {
                throw e
            }
        }
    }

    // ---- AUTH ----

    suspend fun signIn(email: String, password: String): AuthSession {
        requireOnline("Sign in")
        val session = api.signIn(email, password)
        prefs.saveAuthSession(session)
        return session
    }

    suspend fun signUp(fullName: String, email: String, password: String): AuthSession? {
        requireOnline("Registration")
        val session = api.signUp(fullName, email, password)
        if (session != null) prefs.saveAuthSession(session)
        return session
    }

    suspend fun resetPassword(email: String) {
        requireOnline("Password reset")
        api.resetPassword(email)
    }

    suspend fun signOut() {
        realtime.disconnect()
        val session = prefs.getAuthSession()
        if (session != null && network.isOnlineNow()) {
            api.signOut(session.accessToken)
        }
        dao.wipeAllCaches()
        prefs.clearAuth()
    }

    // ---- GROUPS & TEAM ----

    suspend fun fetchGroups(): List<BusinessGroup> = withFreshToken { session ->
        api.fetchMyGroups(session.accessToken, session.userId)
    }

    suspend fun selectGroup(groupId: String) {
        prefs.saveActiveGroupId(groupId)
        val session = prefs.getAuthSession()
        if (session != null && network.isOnlineNow()) {
            realtime.connect(groupId, session.accessToken)
            syncActiveGroup()
        }
    }

    suspend fun createGroup(name: String): BusinessGroup {
        requireOnline("Creating a business group")
        val group = withFreshToken { session -> api.createGroup(session.accessToken, name) }
        selectGroup(group.id)
        return group
    }

    suspend fun acceptInvitation(code: String): String {
        requireOnline("Joining a team")
        val groupId = withFreshToken { session -> api.acceptInvitation(session.accessToken, code) }
        selectGroup(groupId)
        return groupId
    }

    suspend fun createInvitation(role: UserRole, email: String?): Invitation {
        requireOnline("Inviting team members")
        val groupId = currentGroupIdOnce() ?: throw SupabaseException("No active business group.")
        val code = generateInviteCode()
        return withFreshToken { session ->
            api.createInvitation(session.accessToken, groupId, session.userId, role, email, code)
        }
    }

    suspend fun ensureGroupInvite(role: UserRole = UserRole.OPERATOR, regenerate: Boolean = false): Invitation {
        requireOnline("Managing group invite code")
        val groupId = currentGroupIdOnce() ?: throw SupabaseException("No active business group.")
        val code = generateInviteCode()
        return withFreshToken { session ->
            api.getOrCreateGroupInvite(session.accessToken, groupId, session.userId, role, regenerate, code)
        }
    }

    suspend fun fetchInvitations(): List<Invitation> {
        val groupId = currentGroupIdOnce() ?: return emptyList()
        return withFreshToken { session -> api.fetchInvitations(session.accessToken, groupId) }
    }

    suspend fun updateMemberRole(memberId: String, role: UserRole) {
        requireOnline("Changing member roles")
        withFreshToken { session -> api.updateMemberRole(session.accessToken, memberId, role) }
        syncActiveGroup()
    }

    suspend fun updateMemberDisplayName(memberId: String, displayName: String) {
        requireOnline("Updating member name")
        withFreshToken { session -> api.updateMemberDisplayName(session.accessToken, memberId, displayName) }
        syncActiveGroup()
    }

    suspend fun fetchSettings(): BusinessSettings? {
        val groupId = currentGroupIdOnce() ?: return null
        val remote = withFreshToken { session -> api.fetchSettings(session.accessToken, groupId) }
        if (remote != null) {
            if (!remote.paymentQrUrl.isNullOrBlank() || remote.paymentUpiId.isNotBlank() || remote.paymentQrLabel.isNotBlank()) {
                prefs.saveCachedPaymentQr(groupId, remote.paymentQrUrl, remote.paymentUpiId, remote.paymentQrLabel)
                return remote
            }
            val (cachedUrl, cachedUpi, cachedLbl) = prefs.getCachedPaymentQr(groupId)
            return if (!cachedUrl.isNullOrBlank() || cachedUpi.isNotBlank() || cachedLbl.isNotBlank()) {
                remote.copy(
                    paymentQrUrl = cachedUrl,
                    paymentUpiId = cachedUpi,
                    paymentQrLabel = cachedLbl
                )
            } else remote
        }
        return null
    }

    suspend fun updateSettings(settings: BusinessSettings) {
        requireOnline("Updating business settings")
        withFreshToken { session -> api.updateSettings(session.accessToken, settings) }
    }

    /**
     * Saves the group's Payment QR both locally and to Supabase so every member sees it.
     * Returns true if synced to Supabase cloud, false if saved locally only (migration pending).
     */
    suspend fun updatePaymentQr(qrUrl: String?, upiId: String, label: String): Boolean {
        val groupId = currentGroupIdOnce() ?: error("No active business group selected.")
        prefs.saveCachedPaymentQr(groupId, qrUrl, upiId, label)
        if (!network.isOnlineNow()) return false
        return try {
            withFreshToken { session ->
                api.updateGroupPaymentQr(session.accessToken, groupId, qrUrl, upiId, label)
            }
            true
        } catch (err: Throwable) {
            val msg = err.message.orEmpty().lowercase()
            val missingMigration = msg.contains("update_group_payment_qr") ||
                msg.contains("pgrst202") ||
                msg.contains("payment_qr_url")
            if (missingMigration) false else throw err
        }
    }

    // ---- SYNC ----

    suspend fun syncActiveGroup() {
        val groupId = currentGroupIdOnce() ?: return
        if (!network.isOnlineNow()) return
        withFreshToken { session ->
            realtime.connect(groupId, session.accessToken)
            coroutineScope {
                val toysD = async { api.fetchToys(session.accessToken, groupId) }
                val sessionsD = async { api.fetchSessions(session.accessToken, groupId) }
                val paymentsD = async { api.fetchPayments(session.accessToken, groupId) }
                val refundsD = async { api.fetchRefunds(session.accessToken, groupId) }
                val expensesD = async { api.fetchExpenses(session.accessToken, groupId) }
                val membersD = async { api.fetchMembers(session.accessToken, groupId) }
                val auditD = async { api.fetchAuditLogs(session.accessToken, groupId) }
                val backupD = async { api.fetchBackupLogs(session.accessToken, groupId) }

                dao.replaceToys(groupId, toysD.await().map { CachedToy.fromDomain(it) })
                dao.replaceSessions(groupId, sessionsD.await().map { CachedSession.fromDomain(it) })
                dao.replacePayments(groupId, paymentsD.await().map { CachedPayment.fromDomain(it) })
                dao.replaceRefunds(groupId, refundsD.await().map { CachedRefund.fromDomain(it) })
                dao.replaceExpenses(groupId, expensesD.await().map { CachedExpense.fromDomain(it) })
                dao.replaceMembers(groupId, membersD.await().map { CachedGroupMember.fromDomain(it) })
                dao.replaceAuditLogs(groupId, auditD.await().map { CachedAuditLog.fromDomain(it) })
                dao.replaceBackupLogs(groupId, backupD.await().map { CachedBackupLog.fromDomain(it) })
            }
            prefs.setLastSyncAt(Instant.now().toString())
        }
    }

    fun disconnectRealtime() = realtime.disconnect()

    // ---- TOYS ----

    suspend fun saveToy(toy: Toy, isNew: Boolean) {
        requireOnline("Saving toy")
        withFreshToken { session -> api.upsertToy(session.accessToken, toy, isNew) }
        syncActiveGroup()
    }

    suspend fun setToyStatus(toyId: String, status: ToyStatus, notes: String = "") {
        requireOnline("Updating toy status")
        withFreshToken { session -> api.updateToyStatus(session.accessToken, toyId, status, notes) }
        syncActiveGroup()
    }

    // ---- SESSIONS ----

    suspend fun startSession(
        toyId: String,
        customerName: String?,
        customerPhone: String?,
        plannedMinutes: Int?,
        advanceAmount: Double,
        advanceMethod: PaymentMethod,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): RentalSession {
        requireOnline("Starting a session")
        val groupId = currentGroupIdOnce() ?: throw SupabaseException("No active business group.")
        val result = withFreshToken { session ->
            api.startSession(
                token = session.accessToken,
                groupId = groupId,
                toyId = toyId,
                customerName = customerName,
                customerPhone = customerPhone,
                plannedMinutes = plannedMinutes,
                advanceAmount = advanceAmount,
                advanceMethod = advanceMethod,
                idempotencyKey = idempotencyKey
            )
        }
        syncActiveGroup()
        return result
    }

    suspend fun pauseSession(sessionId: String): RentalSession {
        requireOnline("Pausing a session")
        val result = withFreshToken { session -> api.pauseSession(session.accessToken, sessionId) }
        syncActiveGroup()
        return result
    }

    suspend fun resumeSession(sessionId: String): RentalSession {
        requireOnline("Resuming a session")
        val result = withFreshToken { session -> api.resumeSession(session.accessToken, sessionId) }
        syncActiveGroup()
        return result
    }

    suspend fun extendSession(sessionId: String, extraMinutes: Int): RentalSession {
        requireOnline("Extending a session")
        val result = withFreshToken { session -> api.extendSession(session.accessToken, sessionId, extraMinutes) }
        syncActiveGroup()
        return result
    }

    suspend fun stopSession(
        sessionId: String,
        discountAmount: Double,
        adjustmentAmount: Double,
        adjustmentReason: String
    ): RentalSession {
        requireOnline("Stopping a session")
        val result = withFreshToken { session ->
            api.stopSession(session.accessToken, sessionId, discountAmount, adjustmentAmount, adjustmentReason)
        }
        syncActiveGroup()
        return result
    }

    suspend fun updateSessionDetails(
        sessionId: String,
        customerName: String,
        customerPhone: String?,
        plannedMinutes: Int?,
        notes: String
    ): RentalSession {
        requireOnline("Updating session details")
        val result = withFreshToken { session ->
            api.updateSessionDetails(session.accessToken, sessionId, customerName, customerPhone, plannedMinutes, notes)
        }
        syncActiveGroup()
        return result
    }

    suspend fun adminUpdateClosedSession(
        sessionId: String,
        customerName: String,
        customerPhone: String?,
        billableMinutes: Int,
        subtotalAmount: Double,
        discountAmount: Double,
        adjustmentAmount: Double,
        reason: String
    ): RentalSession {
        requireOnline("Updating closed session")
        val result = withFreshToken { session ->
            api.adminUpdateClosedSession(
                session.accessToken,
                sessionId,
                customerName,
                customerPhone,
                billableMinutes,
                subtotalAmount,
                discountAmount,
                adjustmentAmount,
                reason
            )
        }
        syncActiveGroup()
        return result
    }

    suspend fun adminUpdatePayment(
        paymentId: String,
        amount: Double,
        method: PaymentMethod,
        type: PaymentType,
        note: String
    ): PaymentRecord {
        requireOnline("Updating payment")
        val result = withFreshToken { session ->
            api.adminUpdatePayment(session.accessToken, paymentId, amount, method, type, note)
        }
        syncActiveGroup()
        return result
    }

    suspend fun adminDeletePayment(paymentId: String, reason: String) {
        requireOnline("Deleting payment")
        withFreshToken { session ->
            api.adminDeletePayment(session.accessToken, paymentId, reason)
        }
        syncActiveGroup()
    }

    suspend fun waiveSessionBalance(session: RentalSession, reason: String): RentalSession {
        requireOnline("Completing pending session")
        val cleanReason = reason.trim().ifBlank { "Completed without collecting remaining amount" }
        val result = withFreshToken { auth ->
            try {
                api.waiveSessionBalance(auth.accessToken, session.id, cleanReason)
            } catch (e: SupabaseException) {
                val missingRpc = e.code == 404 || (e.message?.contains("waive_session_balance", ignoreCase = true) == true &&
                    (e.message?.contains("could not find", ignoreCase = true) == true || e.message?.contains("PGRST202", ignoreCase = true) == true))
                if (!missingRpc) throw e
                val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
                val remaining = (session.totalAmount - netPaid).coerceAtLeast(0.0)
                val mergedNote = if (session.adjustmentReason.isBlank()) {
                    "Waived ₹${"%.2f".format(remaining).removeSuffix(".00")}: $cleanReason"
                } else {
                    "${session.adjustmentReason.trim()} • Waived ₹${"%.2f".format(remaining).removeSuffix(".00")}: $cleanReason"
                }
                try {
                    api.adminUpdateClosedSession(
                        auth.accessToken,
                        session.id,
                        session.customerName,
                        session.customerPhone,
                        session.billableMinutes,
                        session.subtotalAmount,
                        session.discountAmount + remaining,
                        session.adjustmentAmount,
                        mergedNote
                    )
                } catch (_: SupabaseException) {
                    throw SupabaseException("Please run 005_waive_pending_balance.sql in Supabase SQL Editor to enable completing pending sessions without payment.", e.code)
                }
            }
        }
        syncActiveGroup()
        return result
    }

    suspend fun fetchSessionEvents(sessionId: String): List<SessionEvent> {
        if (!network.isOnlineNow()) return emptyList()
        return withFreshToken { session -> api.fetchSessionEvents(session.accessToken, sessionId) }
    }

    // ---- PAYMENTS & REFUNDS ----

    suspend fun recordPayment(
        sessionId: String,
        amount: Double,
        method: PaymentMethod,
        note: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): PaymentRecord {
        requireOnline("Recording a payment")
        val result = withFreshToken { session ->
            api.recordPayment(session.accessToken, sessionId, amount, method, note, idempotencyKey)
        }
        syncActiveGroup()
        return result
    }

    suspend fun recordRefund(
        sessionId: String,
        amount: Double,
        method: PaymentMethod,
        reason: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): RefundRecord {
        requireOnline("Issuing a refund")
        val result = withFreshToken { session ->
            api.recordRefund(session.accessToken, sessionId, amount, method, reason, idempotencyKey)
        }
        syncActiveGroup()
        return result
    }

    // ---- EXPENSES & OFFLINE DRAFTS ----

    suspend fun addExpense(
        category: String,
        description: String,
        amount: Double,
        expenseDate: String = TimezoneUtils.formatDate(TimezoneUtils.todayKolkata()),
        paymentMethod: PaymentMethod,
        receiptImageUrl: String?
    ): ExpenseRecord {
        val groupId = currentGroupIdOnce() ?: throw SupabaseException("No active business group.")
        if (!network.isOnlineNow()) {
            val draftPayload = JSONObject()
                .put("category", category)
                .put("description", description)
                .put("amount", amount)
                .put("expenseDate", expenseDate)
                .put("paymentMethod", paymentMethod.name)
                .put("receiptImageUrl", receiptImageUrl ?: "")
            dao.insertDraft(
                PendingDraft(
                    id = UUID.randomUUID().toString(),
                    groupId = groupId,
                    draftType = "EXPENSE",
                    title = "$category (₹${amount.toInt()})",
                    payloadJson = draftPayload.toString(),
                    idempotencyKey = UUID.randomUUID().toString(),
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
            throw SupabaseException("Offline: expense saved to Drafts and NOT yet synced to cloud.")
        }
        val result = withFreshToken { session ->
            api.addExpense(
                token = session.accessToken,
                groupId = groupId,
                category = category,
                description = description,
                amount = amount,
                expenseDate = expenseDate,
                paymentMethod = paymentMethod,
                recordedBy = session.userId,
                recordedByName = session.fullName,
                receiptImageUrl = receiptImageUrl
            )
        }
        syncActiveGroup()
        return result
    }

    suspend fun retryDraft(draft: PendingDraft) {
        requireOnline("Syncing draft")
        if (draft.draftType == "EXPENSE") {
            val o = JSONObject(draft.payloadJson)
            addExpense(
                category = o.optString("category"),
                description = o.optString("description"),
                amount = o.optDouble("amount", 0.0),
                expenseDate = o.optString("expenseDate"),
                paymentMethod = PaymentMethod.from(o.optString("paymentMethod")),
                receiptImageUrl = o.optString("receiptImageUrl").ifBlank { null }
            )
            dao.deleteDraft(draft.id)
        }
    }

    suspend fun deleteDraft(draftId: String) = dao.deleteDraft(draftId)

    // ---- EXPORTS & BACKUPS ----

    suspend fun loadSnapshotForExport(groupId: String, businessName: String = "Mini Construction Zone"): ExportSnapshot {
        return ExportSnapshot(
            businessName = businessName,
            toys = dao.getToysOnce(groupId).map { it.toDomain() },
            sessions = dao.getSessionsOnce(groupId).map { it.toDomain() },
            payments = dao.getPaymentsOnce(groupId).map { it.toDomain() },
            refunds = dao.getRefundsOnce(groupId).map { it.toDomain() },
            expenses = dao.getExpensesOnce(groupId).map { it.toDomain() },
            members = dao.getMembersOnce(groupId).map { it.toDomain() },
            auditLogs = dao.getAuditLogsOnce(groupId).map { it.toDomain() }
        )
    }

    suspend fun logBackupSafe(
        backupType: String,
        status: String,
        fileName: String,
        destination: String,
        errorMessage: String?
    ) {
        val groupId = currentGroupIdOnce() ?: return
        runCatching {
            withFreshToken { session ->
                api.logBackup(
                    token = session.accessToken,
                    groupId = groupId,
                    backupType = backupType,
                    status = status,
                    fileName = fileName,
                    destination = destination,
                    errorMessage = errorMessage,
                    createdBy = session.userId
                )
            }
            syncActiveGroup()
        }
    }

    suspend fun setTheme(followSystem: Boolean, darkTheme: Boolean) = prefs.setTheme(followSystem, darkTheme)

    suspend fun setThemePalette(paletteName: String) = prefs.setThemePalette(paletteName)

    suspend fun setFontFamily(familyName: String) = prefs.setFontFamily(familyName)

    suspend fun setFontScale(scale: Float) = prefs.setFontScale(scale)

    suspend fun setIconScale(scale: Float) = prefs.setIconScale(scale)

    suspend fun setIconStyle(styleName: String) = prefs.setIconStyle(styleName)

    suspend fun setEmojiStyle(styleName: String) = prefs.setEmojiStyle(styleName)

    suspend fun resetDisplayPrefs() = prefs.resetDisplayPrefs()

    suspend fun setPwaUrl(url: String) = prefs.setPwaUrl(url)

    suspend fun setBackupSchedule(schedule: BackupSchedule) = prefs.setBackupSchedule(schedule)

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = SecureRandom()
        return buildString {
            repeat(8) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
    }
}
