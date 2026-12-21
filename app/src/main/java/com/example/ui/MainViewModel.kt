package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MiniConstructionApp
import com.example.core.backup.BackupWorker
import com.example.core.common.AlarmPreferences
import com.example.core.common.AlarmTone
import com.example.core.common.TimezoneUtils
import com.example.core.database.PendingDraft
import com.example.core.domain.AuditLogRecord
import com.example.core.domain.AuthSession
import com.example.core.domain.BackupLogRecord
import com.example.core.domain.BackupSchedule
import com.example.core.domain.BillingEngine
import com.example.core.domain.BusinessGroup
import com.example.core.domain.BusinessSettings
import com.example.core.domain.ConnectionStatus
import com.example.core.domain.DashboardSummary
import com.example.core.domain.ExpenseRecord
import com.example.core.domain.GroupMember
import com.example.core.domain.Invitation
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.RefundRecord
import com.example.core.domain.RentalSession
import com.example.core.domain.ReportAggregator
import com.example.core.domain.ReportSummary
import com.example.core.domain.SessionEvent
import com.example.core.domain.SessionStatus
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.core.domain.UserRole
import com.example.core.export.ExportManager
import com.example.core.export.ExportPayload
import com.example.core.security.SupabaseConfig
import com.example.ui.theme.AppEmojiStyle
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.AppIconStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.DEFAULT_FONT_SCALE
import com.example.ui.theme.DEFAULT_ICON_SCALE
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

enum class ReportPeriod(val label: String) {
    DAILY("Today"),
    YESTERDAY("Yesterday"),
    WEEKLY("7 Days"),
    MONTHLY("30 Days"),
    CUSTOM("Custom")
}

data class MainUiState(
    val isInitialized: Boolean = true,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val authSession: AuthSession? = null,
    val groups: List<BusinessGroup> = emptyList(),
    val activeGroup: BusinessGroup? = null,
    val settings: BusinessSettings? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.ONLINE,
    val lastSyncAt: String? = null,
    val followSystemTheme: Boolean = true,
    val darkTheme: Boolean = false,
    val themePalette: AppThemePalette = AppThemePalette.GOOGLE,
    val fontFamily: AppFontFamily = AppFontFamily.PLUS_JAKARTA,
    val fontScale: Float = DEFAULT_FONT_SCALE,
    val iconScale: Float = DEFAULT_ICON_SCALE,
    val iconStyle: AppIconStyle = AppIconStyle.APPLE,
    val emojiStyle: AppEmojiStyle = AppEmojiStyle.APPLE,
    val pwaUrl: String = "",
    val backupSchedule: BackupSchedule = BackupSchedule.DAILY,
    val toys: List<Toy> = emptyList(),
    val sessions: List<RentalSession> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val refunds: List<RefundRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val members: List<GroupMember> = emptyList(),
    val invitations: List<Invitation> = emptyList(),
    val auditLogs: List<AuditLogRecord> = emptyList(),
    val backupLogs: List<BackupLogRecord> = emptyList(),
    val drafts: List<PendingDraft> = emptyList(),
    val sessionEvents: List<SessionEvent> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(),
    val reportPeriod: ReportPeriod = ReportPeriod.DAILY,
    val customStartDate: LocalDate = TimezoneUtils.todayKolkata().minusDays(6),
    val customEndDate: LocalDate = TimezoneUtils.todayKolkata(),
    val reportSummary: ReportSummary? = null,
    val nowInstant: Instant = Instant.now(),
    val ringingSessionIds: Set<String> = emptySet(),
    val isAlarmRinging: Boolean = false,
    val isTestAlarmPlaying: Boolean = false,
    val alarmPrefs: AlarmPreferences = AlarmPreferences()
) {
    val myRole: UserRole get() = activeGroup?.myRole ?: UserRole.VIEWER
    val isOnline: Boolean get() = connectionStatus != ConnectionStatus.OFFLINE
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MiniConstructionApp
    private val repo = app.container.repository
    private val audioAlert = app.container.audioAlertManager
    private val alertedSessionTimes = mutableSetOf<String>()

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    init {
        observeTicker()
        observeCoreFlows()
        observeDomainData()
    }

    private fun observeTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = Instant.now()
                _state.update { it.copy(nowInstant = now) }
                checkSessionCompletionAlerts(now)
            }
        }
    }

    private suspend fun checkSessionCompletionAlerts(now: Instant) {
        val currentState = _state.value
        val activeSessions = currentState.sessions.filter { it.status == SessionStatus.ACTIVE && (it.plannedMinutes ?: 0) > 0 }
        val activeById = activeSessions.associateBy { it.id }

        // Automatically clear any ringing session that was paused, stopped, or extended (even on another device)
        val staleRinging = currentState.ringingSessionIds.filter { sid ->
            val s = activeById[sid] ?: return@filter true
            val planned = s.plannedMinutes ?: return@filter true
            BillingEngine.elapsedSeconds(s, now) < planned * 60L
        }
        if (staleRinging.isNotEmpty()) {
            val remaining = currentState.ringingSessionIds - staleRinging.toSet()
            _state.update { it.copy(ringingSessionIds = remaining) }
            if (remaining.isEmpty() && !_state.value.isTestAlarmPlaying) {
                audioAlert.stopAlarm()
            }
        }

        // Trigger alarm loop when any active session crosses its planned play time
        val newlyExpired = mutableListOf<RentalSession>()
        for (session in activeSessions) {
            val planned = session.plannedMinutes ?: continue
            val elapsedSec = BillingEngine.elapsedSeconds(session, now)
            val targetSec = planned * 60L
            val alertKey = "${session.id}:$planned"
            if (elapsedSec >= targetSec && !alertedSessionTimes.contains(alertKey)) {
                alertedSessionTimes.add(alertKey)
                newlyExpired.add(session)
            }
        }
        if (newlyExpired.isNotEmpty()) {
            val newIds = newlyExpired.map { it.id }.toSet()
            _state.update {
                it.copy(
                    ringingSessionIds = it.ringingSessionIds + newIds,
                    isTestAlarmPlaying = false
                )
            }
            audioAlert.startAlarmLoop()
        }
    }

    private fun observeCoreFlows() {
        viewModelScope.launch {
            combine(
                repo.authSession,
                repo.activeGroupId,
                repo.isOnline,
                repo.followSystemTheme,
                repo.darkTheme
            ) { auth, gid, online, followSys, dark ->
                CoreSnapshot(auth, gid, online, followSys, dark)
            }.collectLatest { snap ->
                val wasAuth = _state.value.authSession != null
                _state.update {
                    it.copy(
                        isInitialized = true,
                        authSession = snap.auth,
                        connectionStatus = if (snap.online) ConnectionStatus.ONLINE else ConnectionStatus.OFFLINE,
                        followSystemTheme = snap.followSys,
                        darkTheme = snap.dark
                    )
                }
                if (snap.auth != null && snap.online && (!wasAuth || _state.value.groups.isEmpty())) {
                    refreshGroupsAndSync(snap.gid)
                }
            }
        }
        viewModelScope.launch {
            repo.themePalette.collectLatest { raw ->
                _state.update { it.copy(themePalette = AppThemePalette.from(raw)) }
            }
        }
        viewModelScope.launch {
            repo.fontFamily.collectLatest { raw ->
                _state.update { it.copy(fontFamily = AppFontFamily.from(raw)) }
            }
        }
        viewModelScope.launch {
            repo.fontScale.collectLatest { scale ->
                _state.update { it.copy(fontScale = scale) }
            }
        }
        viewModelScope.launch {
            repo.iconScale.collectLatest { scale ->
                _state.update { it.copy(iconScale = scale) }
            }
        }
        viewModelScope.launch {
            repo.iconStyle.collectLatest { raw ->
                _state.update { it.copy(iconStyle = AppIconStyle.from(raw)) }
            }
        }
        viewModelScope.launch {
            repo.emojiStyle.collectLatest { raw ->
                _state.update { it.copy(emojiStyle = AppEmojiStyle.from(raw)) }
            }
        }
        viewModelScope.launch {
            repo.pwaUrl.collectLatest { url ->
                _state.update { it.copy(pwaUrl = url) }
            }
        }
        viewModelScope.launch {
            repo.backupSchedule.collectLatest { sched ->
                _state.update { it.copy(backupSchedule = sched) }
            }
        }
        viewModelScope.launch {
            repo.lastSyncAt.collectLatest { ts ->
                _state.update { it.copy(lastSyncAt = ts) }
            }
        }
        viewModelScope.launch {
            audioAlert.isRinging.collectLatest { ringing ->
                _state.update { cur ->
                    cur.copy(
                        isAlarmRinging = ringing,
                        isTestAlarmPlaying = if (ringing) cur.isTestAlarmPlaying else false
                    )
                }
            }
        }
        viewModelScope.launch {
            audioAlert.preferences.collectLatest { prefs ->
                _state.update { it.copy(alarmPrefs = prefs) }
            }
        }
    }

    private fun observeDomainData() {
        viewModelScope.launch {
            combine(repo.toys, repo.sessions, repo.payments, repo.refunds, repo.expenses) { toys, sessions, payments, refunds, expenses ->
                FinancialBundle(toys, sessions, payments, refunds, expenses)
            }.collectLatest { b ->
                val dash = ReportAggregator.buildDashboard(b.toys, b.sessions, b.payments, b.refunds, b.expenses)
                _state.update { cur ->
                    cur.copy(
                        toys = b.toys,
                        sessions = b.sessions,
                        payments = b.payments,
                        refunds = b.refunds,
                        expenses = b.expenses,
                        dashboard = dash,
                        reportSummary = computeReport(
                            cur.reportPeriod, cur.customStartDate, cur.customEndDate,
                            b.sessions, b.payments, b.refunds, b.expenses
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(repo.members, repo.auditLogs, repo.backupLogs, repo.drafts) { members, audits, backups, drafts ->
                MetaBundle(members, audits, backups, drafts)
            }.collectLatest { m ->
                _state.update { it.copy(members = m.members, auditLogs = m.audits, backupLogs = m.backups, drafts = m.drafts) }
            }
        }
    }

    private fun computeReport(
        period: ReportPeriod,
        customStart: LocalDate,
        customEnd: LocalDate,
        sessions: List<RentalSession>,
        payments: List<PaymentRecord>,
        refunds: List<RefundRecord>,
        expenses: List<ExpenseRecord>
    ): ReportSummary {
        val today = TimezoneUtils.todayKolkata()
        val (start, end) = when (period) {
            ReportPeriod.DAILY -> today to today
            ReportPeriod.YESTERDAY -> today.minusDays(1) to today.minusDays(1)
            ReportPeriod.WEEKLY -> today.minusDays(6) to today
            ReportPeriod.MONTHLY -> today.minusDays(29) to today
            ReportPeriod.CUSTOM -> if (customEnd.isBefore(customStart)) customEnd to customStart else customStart to customEnd
        }
        return ReportAggregator.buildReport(start, end, sessions, payments, refunds, expenses)
    }

    fun clearMessages() = _state.update { it.copy(errorMessage = null, infoMessage = null) }

    private fun runAction(
        showBusy: Boolean = true,
        successMessage: String? = null,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            if (showBusy) _state.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            runCatching { block() }
                .onSuccess {
                    _state.update { it.copy(isBusy = false, infoMessage = successMessage ?: it.infoMessage) }
                    onSuccess?.invoke()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Operation failed."
                        )
                    }
                }
        }
    }

    // ---- AUTH ----

    fun signIn(email: String, password: String) = runAction(successMessage = "Signed in!") {
        repo.signIn(email, password)
        refreshGroupsAndSync(null)
    }

    fun signUp(fullName: String, email: String, password: String) = runAction {
        val session = repo.signUp(fullName, email, password)
        if (session == null) {
            _state.update { it.copy(infoMessage = "Account created! Please check your email to confirm, then sign in.") }
        } else {
            _state.update { it.copy(infoMessage = "Welcome to Mini Construction Zone!") }
            refreshGroupsAndSync(null)
        }
    }

    fun resetPassword(email: String) = runAction(successMessage = "Password reset link sent to $email.") {
        repo.resetPassword(email)
    }

    fun signOut() = runAction {
        repo.signOut()
        _state.update {
            it.copy(groups = emptyList(), activeGroup = null, settings = null, invitations = emptyList())
        }
    }

    // ---- GROUPS & TEAM ----

    fun refreshGroupsAndSync(preferredGroupId: String? = _state.value.activeGroup?.id) {
        viewModelScope.launch {
            if (!_state.value.isOnline) return@launch
            _state.update { it.copy(connectionStatus = ConnectionStatus.SYNCING) }
            runCatching {
                val groups = repo.fetchGroups()
                val chosen = groups.firstOrNull { it.id == preferredGroupId } ?: groups.firstOrNull()
                _state.update { it.copy(groups = groups, activeGroup = chosen) }
                if (chosen != null) {
                    repo.selectGroup(chosen.id)
                    val settings = repo.fetchSettings()
                    val invites = if (chosen.myRole.canManageTeam) repo.fetchInvitations().take(1) else emptyList()
                    _state.update { it.copy(settings = settings, invitations = invites) }
                }
                _state.update { it.copy(connectionStatus = ConnectionStatus.ONLINE) }
            }.onFailure { err ->
                _state.update { it.copy(connectionStatus = ConnectionStatus.ONLINE, errorMessage = err.message) }
            }
        }
    }

    fun syncNow() = runAction(showBusy = false) {
        _state.update { it.copy(connectionStatus = ConnectionStatus.SYNCING) }
        repo.syncActiveGroup()
        val chosen = _state.value.activeGroup
        if (chosen != null) {
            val settings = repo.fetchSettings()
            val invites = if (chosen.myRole.canManageTeam) repo.fetchInvitations().take(1) else emptyList()
            _state.update { it.copy(settings = settings, invitations = invites) }
        }
        _state.update { it.copy(connectionStatus = ConnectionStatus.ONLINE, infoMessage = "All data synced.") }
    }

    fun createGroup(name: String) = runAction(successMessage = "Business group created!") {
        val group = repo.createGroup(name)
        refreshGroupsAndSync(group.id)
    }

    fun joinGroupByInvite(code: String) = runAction(successMessage = "Joined team successfully!") {
        val gid = repo.acceptInvitation(code)
        refreshGroupsAndSync(gid)
    }

    fun selectGroup(group: BusinessGroup) = runAction {
        _state.update { it.copy(activeGroup = group) }
        repo.selectGroup(group.id)
        val settings = repo.fetchSettings()
        val invites = if (group.myRole.canManageTeam) repo.fetchInvitations().take(1) else emptyList()
        _state.update { it.copy(settings = settings, invitations = invites) }
    }

    fun refreshTeam() {
        viewModelScope.launch {
            if (!_state.value.isOnline) return@launch
            runCatching {
                repo.syncActiveGroup()
                val chosen = _state.value.activeGroup
                if (chosen != null && chosen.myRole.canManageTeam) {
                    val existing = repo.fetchInvitations()
                    val single = if (existing.isNotEmpty()) listOf(existing.first())
                    else listOf(repo.ensureGroupInvite(UserRole.OPERATOR, regenerate = false))
                    _state.update { it.copy(invitations = single) }
                }
            }
        }
    }

    fun ensureGroupInvite(role: UserRole = UserRole.OPERATOR, regenerate: Boolean = false) = runAction(
        successMessage = if (regenerate) "New group invite code generated!" else "Group invite code updated!"
    ) {
        val inv = repo.ensureGroupInvite(role, regenerate)
        _state.update { it.copy(invitations = listOf(inv)) }
    }

    fun createInvitation(role: UserRole, email: String?) = ensureGroupInvite(role, regenerate = true)

    fun updateMemberRole(memberId: String, role: UserRole) = runAction(successMessage = "Role updated.") {
        repo.updateMemberRole(memberId, role)
    }

    fun updateMemberDisplayName(memberId: String, displayName: String) = runAction(successMessage = "Name updated.") {
        repo.updateMemberDisplayName(memberId, displayName)
    }

    fun updateBusinessSettings(settings: BusinessSettings) = runAction(successMessage = "Business settings saved.") {
        repo.updateSettings(settings)
        _state.update { it.copy(settings = settings) }
    }

    fun updatePaymentQr(
        qrUrl: String?,
        upiId: String,
        label: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            runCatching {
                repo.updatePaymentQr(qrUrl, upiId, label)
            }.onSuccess { syncedCloud ->
                val current = _state.value.settings
                val updated = current?.copy(
                    paymentQrUrl = qrUrl?.takeIf { it.isNotBlank() },
                    paymentUpiId = upiId.trim(),
                    paymentQrLabel = label.trim()
                )
                val msg = when {
                    qrUrl.isNullOrBlank() && syncedCloud -> "Payment QR removed for the entire team."
                    qrUrl.isNullOrBlank() -> "Payment QR removed locally. Run 006_payment_qr.sql in Supabase to sync across all devices."
                    syncedCloud -> "Payment QR saved & synced to every team device!"
                    else -> "Saved on this device. Run 006_payment_qr.sql in Supabase SQL Editor to show it on every device."
                }
                _state.update {
                    it.copy(
                        isBusy = false,
                        settings = updated ?: it.settings,
                        infoMessage = msg
                    )
                }
                onDone()
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false, errorMessage = err.message ?: "Could not save Payment QR.") }
            }
        }
    }

    fun updateAlarmPreferences(transform: (AlarmPreferences) -> AlarmPreferences) {
        audioAlert.updatePreferences(transform)
    }

    fun previewAlarmTone(tone: AlarmTone) {
        audioAlert.updatePreferences { it.copy(tone = tone) }
        _state.update {
            it.copy(
                isTestAlarmPlaying = true,
                infoMessage = "Previewing ${tone.label}…"
            )
        }
        audioAlert.previewTone(tone)
    }

    fun testTimeUpAlarm() {
        if (_state.value.isAlarmRinging && _state.value.isTestAlarmPlaying) {
            stopAlarm(null)
            return
        }
        val prefs = _state.value.alarmPrefs
        _state.update {
            it.copy(
                isTestAlarmPlaying = true,
                infoMessage = "Playing ${prefs.tone.label} (${if (prefs.maxVolumeBoost) "MAX" else "${prefs.volumePercent}%"}). Tap Stop Alarm anytime."
            )
        }
        audioAlert.startAlarmLoop(maxCycles = 4)
    }

    fun stopAlarm(sessionId: String? = null) {
        if (sessionId == null) {
            audioAlert.stopAlarm()
            _state.update {
                it.copy(
                    ringingSessionIds = emptySet(),
                    isTestAlarmPlaying = false,
                    infoMessage = "Alarm stopped."
                )
            }
        } else {
            val remaining = _state.value.ringingSessionIds - sessionId
            _state.update { it.copy(ringingSessionIds = remaining) }
            if (remaining.isEmpty() && !_state.value.isTestAlarmPlaying) {
                audioAlert.stopAlarm()
            }
        }
    }

    // ---- TOYS ----

    fun saveToy(toy: Toy, isNew: Boolean, onDone: () -> Unit = {}) =
        runAction(successMessage = if (isNew) "Toy added!" else "Toy updated!", onSuccess = onDone) {
            repo.saveToy(toy, isNew)
        }

    fun updateToyStatus(toyId: String, status: ToyStatus, notes: String = "") =
        runAction(successMessage = "Status set to ${status.label}.") {
            repo.setToyStatus(toyId, status, notes)
        }

    // ---- SESSIONS ----

    fun startSession(
        toyId: String,
        customerName: String,
        customerPhone: String,
        plannedMinutes: Int?,
        advanceAmount: Double,
        advanceMethod: PaymentMethod,
        onStarted: (RentalSession) -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                repo.startSession(
                    toyId = toyId,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    plannedMinutes = plannedMinutes,
                    advanceAmount = advanceAmount,
                    advanceMethod = advanceMethod
                )
            }.onSuccess { session ->
                _state.update { it.copy(isBusy = false, infoMessage = "Session started for ${session.snapToyName}!") }
                onStarted(session)
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false, errorMessage = err.message) }
            }
        }
    }

    fun pauseSession(sessionId: String) = runAction(successMessage = "Session paused.") {
        stopAlarm(sessionId)
        repo.pauseSession(sessionId)
        loadSessionEvents(sessionId)
    }

    fun resumeSession(sessionId: String) = runAction(successMessage = "Session resumed.") {
        repo.resumeSession(sessionId)
        loadSessionEvents(sessionId)
    }

    fun extendSession(sessionId: String, extraMinutes: Int) = runAction(successMessage = "Extended by $extraMinutes min.") {
        stopAlarm(sessionId)
        repo.extendSession(sessionId, extraMinutes)
        loadSessionEvents(sessionId)
    }

    fun stopSession(sessionId: String, discount: Double, adjustment: Double, reason: String) =
        runAction(successMessage = "Session closed!") {
            stopAlarm(sessionId)
            repo.stopSession(sessionId, discount, adjustment, reason)
            loadSessionEvents(sessionId)
        }

    fun stopSessionWithPayment(
        sessionId: String,
        amount: Double,
        method: PaymentMethod,
        discount: Double,
        adjustment: Double,
        reason: String
    ) = runAction(successMessage = if (amount > 0.0) "Payment recorded & session closed!" else "Session closed!") {
        stopAlarm(sessionId)
        if (amount > 0.0) {
            repo.recordPayment(sessionId, amount, method, "Final settlement payment")
        }
        repo.stopSession(sessionId, discount, adjustment, reason)
        loadSessionEvents(sessionId)
    }

    fun updateSessionDetails(
        sessionId: String,
        customerName: String,
        customerPhone: String,
        plannedMinutes: Int?,
        notes: String
    ) = runAction(successMessage = "Session details updated!") {
        repo.updateSessionDetails(sessionId, customerName, customerPhone.ifBlank { null }, plannedMinutes, notes)
        loadSessionEvents(sessionId)
    }

    fun adminUpdateClosedSession(
        sessionId: String,
        customerName: String,
        customerPhone: String,
        billableMinutes: Int,
        subtotalAmount: Double,
        discountAmount: Double,
        adjustmentAmount: Double,
        reason: String
    ) = runAction(successMessage = "Closed session updated!") {
        repo.adminUpdateClosedSession(
            sessionId,
            customerName,
            customerPhone.ifBlank { null },
            billableMinutes,
            subtotalAmount,
            discountAmount,
            adjustmentAmount,
            reason
        )
        loadSessionEvents(sessionId)
    }

    fun adminUpdatePayment(
        sessionId: String,
        paymentId: String,
        amount: Double,
        method: PaymentMethod,
        type: PaymentType,
        note: String
    ) = runAction(successMessage = "Payment updated & balance recalculated!") {
        repo.adminUpdatePayment(paymentId, amount, method, type, note)
        loadSessionEvents(sessionId)
    }

    fun adminDeletePayment(
        sessionId: String,
        paymentId: String,
        reason: String
    ) = runAction(successMessage = "Payment removed & balance recalculated!") {
        repo.adminDeletePayment(paymentId, reason)
        loadSessionEvents(sessionId)
    }

    fun waiveSessionBalance(
        sessionId: String,
        reason: String
    ) = runAction(successMessage = "Session marked completed with ₹0 remaining!") {
        val target = _state.value.sessions.firstOrNull { it.id == sessionId }
            ?: error("Session not found.")
        repo.waiveSessionBalance(target, reason)
        loadSessionEvents(sessionId)
    }

    fun loadSessionEvents(sessionId: String) {
        viewModelScope.launch {
            runCatching { repo.fetchSessionEvents(sessionId) }
                .onSuccess { events -> _state.update { it.copy(sessionEvents = events) } }
        }
    }

    // ---- PAYMENTS & REFUNDS ----

    fun recordPayment(sessionId: String, amount: Double, method: PaymentMethod, note: String) =
        runAction(successMessage = "Payment recorded.") {
            repo.recordPayment(sessionId, amount, method, note)
        }

    fun recordRefund(sessionId: String, amount: Double, method: PaymentMethod, reason: String) =
        runAction(successMessage = "Refund recorded.") {
            repo.recordRefund(sessionId, amount, method, reason)
        }

    // ---- EXPENSES & DRAFTS ----

    fun addExpense(
        category: String,
        description: String,
        amount: Double,
        expenseDate: String,
        method: PaymentMethod,
        receiptUri: String?
    ) = runAction(successMessage = "Expense recorded.") {
        repo.addExpense(category, description, amount, expenseDate, method, receiptUri)
    }

    fun retryDraft(draft: PendingDraft) = runAction(successMessage = "Draft synced to cloud!") {
        repo.retryDraft(draft)
    }

    fun deleteDraft(draftId: String) = runAction(successMessage = "Draft removed.") {
        repo.deleteDraft(draftId)
    }

    // ---- REPORTS, EXPORTS & THEME ----

    fun setReportPeriod(period: ReportPeriod) {
        _state.update { cur ->
            cur.copy(
                reportPeriod = period,
                reportSummary = computeReport(
                    period, cur.customStartDate, cur.customEndDate,
                    cur.sessions, cur.payments, cur.refunds, cur.expenses
                )
            )
        }
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        _state.update { cur ->
            cur.copy(
                reportPeriod = ReportPeriod.CUSTOM,
                customStartDate = start,
                customEndDate = end,
                reportSummary = computeReport(
                    ReportPeriod.CUSTOM, start, end,
                    cur.sessions, cur.payments, cur.refunds, cur.expenses
                )
            )
        }
    }

    fun exportCsv(reportLabel: String = "Full Export") = runAction {
        val cur = _state.value
        val payload = buildExportPayload(cur, reportLabel)
        val csv = ExportManager.buildCsvString(payload)
        val fileName = "mcz_${TimezoneUtils.formatDate(TimezoneUtils.todayKolkata())}_${System.currentTimeMillis() % 10000}.csv"
        val file = ExportManager.writeExportFile(app, fileName, csv.toByteArray(Charsets.UTF_8))
        ExportManager.shareFile(app, file, "text/csv", "Share CSV Report")
        repo.logBackupSafe("MANUAL_CSV", "SUCCESS", fileName, "SHARE_SHEET", null)
        _state.update { it.copy(infoMessage = "CSV exported: $fileName") }
    }

    fun exportExcel(reportLabel: String = "Complete Workbook (7 Sheets)") = runAction {
        val cur = _state.value
        val payload = buildExportPayload(cur, reportLabel)
        val bytes = ExportManager.buildXlsxBytes(payload)
        val fileName = "mcz_${TimezoneUtils.formatDate(TimezoneUtils.todayKolkata())}_${System.currentTimeMillis() % 10000}.xlsx"
        val file = ExportManager.writeExportFile(app, fileName, bytes)
        ExportManager.shareFile(
            app,
            file,
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "Share Excel Workbook"
        )
        repo.logBackupSafe("MANUAL_XLSX", "SUCCESS", fileName, "SHARE_SHEET", null)
        _state.update { it.copy(infoMessage = "Excel workbook exported: $fileName") }
    }

    private fun buildExportPayload(cur: MainUiState, label: String) = ExportPayload(
        businessName = cur.activeGroup?.name ?: "Mini Construction Zone",
        reportLabel = label,
        summary = cur.dashboard,
        toys = cur.toys,
        sessions = cur.sessions,
        payments = cur.payments,
        expenses = cur.expenses,
        members = cur.members,
        auditLogs = cur.auditLogs
    )

    fun setTheme(followSystem: Boolean, darkTheme: Boolean) {
        viewModelScope.launch { repo.setTheme(followSystem, darkTheme) }
    }

    fun setThemePalette(palette: AppThemePalette) {
        viewModelScope.launch { repo.setThemePalette(palette.name) }
    }

    fun setFontFamily(family: AppFontFamily) {
        viewModelScope.launch { repo.setFontFamily(family.name) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { repo.setFontScale(scale) }
    }

    fun setIconScale(scale: Float) {
        viewModelScope.launch { repo.setIconScale(scale) }
    }

    fun setIconStyle(style: AppIconStyle) {
        viewModelScope.launch { repo.setIconStyle(style.name) }
    }

    fun setEmojiStyle(style: AppEmojiStyle) {
        viewModelScope.launch { repo.setEmojiStyle(style.name) }
    }

    fun resetAppearance() {
        viewModelScope.launch {
            repo.resetDisplayPrefs()
            _state.update { it.copy(infoMessage = "Appearance reset to default.") }
        }
    }

    fun setPwaUrl(url: String) {
        viewModelScope.launch {
            repo.setPwaUrl(url)
            _state.update { it.copy(infoMessage = if (url.isBlank()) "PWA link cleared." else "PWA link saved.") }
        }
    }

    fun setBackupSchedule(schedule: BackupSchedule) {
        viewModelScope.launch {
            repo.setBackupSchedule(schedule)
            BackupWorker.schedule(app, schedule)
            _state.update { it.copy(infoMessage = "Auto-backup set to ${schedule.label}.") }
        }
    }

    override fun onCleared() {
        repo.disconnectRealtime()
        audioAlert.release()
        super.onCleared()
    }

    private data class CoreSnapshot(
        val auth: AuthSession?,
        val gid: String?,
        val online: Boolean,
        val followSys: Boolean,
        val dark: Boolean
    )

    private data class FinancialBundle(
        val toys: List<Toy>,
        val sessions: List<RentalSession>,
        val payments: List<PaymentRecord>,
        val refunds: List<RefundRecord>,
        val expenses: List<ExpenseRecord>
    )

    private data class MetaBundle(
        val members: List<GroupMember>,
        val audits: List<AuditLogRecord>,
        val backups: List<BackupLogRecord>,
        val drafts: List<PendingDraft>
    )
}
