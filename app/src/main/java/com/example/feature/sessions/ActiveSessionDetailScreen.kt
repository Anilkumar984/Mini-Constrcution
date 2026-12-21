package com.example.feature.sessions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.SessionStatus
import com.example.ui.MainUiState
import com.example.ui.components.PaymentQrDialog
import com.example.ui.components.SessionStatusChip
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SlateDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveSessionDetailScreen(
    state: MainUiState,
    sessionId: String,
    onBack: () -> Unit,
    onLoadEvents: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onExtend: (String, Int) -> Unit,
    onStop: (String, Double, Double, String) -> Unit,
    onStopWithPayment: (String, Double, PaymentMethod, Double, Double, String) -> Unit = { id, _, _, d, a, r -> onStop(id, d, a, r) },
    onRecordPayment: (String, Double, PaymentMethod, String) -> Unit,
    onRecordRefund: (String, Double, PaymentMethod, String) -> Unit,
    onUpdateDetails: (String, String, String, Int?, String) -> Unit = { _, _, _, _, _ -> },
    onAdminUpdateClosedSession: (String, String, String, Int, Double, Double, Double, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onAdminUpdatePayment: (String, String, Double, PaymentMethod, PaymentType, String) -> Unit = { _, _, _, _, _, _ -> },
    onAdminDeletePayment: (String, String, String) -> Unit = { _, _, _ -> },
    onWaiveBalance: (String, String) -> Unit = { _, _ -> },
    onOpenPaymentQrSettings: () -> Unit = {},
    onStopAlarm: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val session = state.sessions.firstOrNull { it.id == sessionId }
    val payments = remember(state.payments, sessionId) { state.payments.filter { it.sessionId == sessionId } }
    val refunds = remember(state.refunds, sessionId) { state.refunds.filter { it.sessionId == sessionId } }
    val isAdmin = state.myRole.canManageTeam // OWNER or ADMIN

    var showStopDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showRefundDialog by remember { mutableStateOf(false) }
    var showEditDetailsDialog by remember { mutableStateOf(false) }
    var showAdminClosedEditDialog by remember { mutableStateOf(false) }
    var showWaiveDialog by remember { mutableStateOf(false) }
    var editingPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var showQrDialog by remember { mutableStateOf(false) }
    var qrAmountToShow by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(sessionId) { onLoadEvents(sessionId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val toyCategory = state.toys.firstOrNull { it.id == session?.toyId }?.category ?: session?.snapToyName.orEmpty()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (session != null) {
                            ToyCategoryIconBadge(
                                category = toyCategory,
                                containerSize = 34.dp,
                                iconSize = 24.dp
                            )
                        }
                        Text(session?.snapToyName ?: "Session Details")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    if (session != null) {
                        if (!session.status.isLive && isAdmin) {
                            IconButton(
                                onClick = { showAdminClosedEditDialog = true },
                                modifier = Modifier.testTag("admin_edit_closed_session_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Admin edit closed session")
                            }
                        } else if (session.status.isLive && state.myRole.canOperateSessions) {
                            IconButton(
                                onClick = { showEditDetailsDialog = true },
                                modifier = Modifier.testTag("edit_session_details_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit session details")
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (session == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Session not found.")
            }
            return@Scaffold
        }

        val calc = BillingEngine.calculateForSession(session, state.nowInstant)
        val plannedMins = session.plannedMinutes ?: 0
        val isTimeUp = session.status == SessionStatus.ACTIVE && plannedMins > 0 && calc.elapsedSeconds >= (plannedMins * 60L)
        val bal = if (session.status.isLive) calc.balance else MoneyUtils.bd(session.balanceAmount)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isTimeUp) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = "⏰ Time's Up (${plannedMins} min completed)!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "Customer wants to play more? Tap to add time, or tap Stop & Close to finish:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (session.id in state.ringingSessionIds) {
                                Button(
                                    onClick = { onStopAlarm(session.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.testTag("detail_stop_alarm_button")
                                ) {
                                    Icon(Icons.Outlined.NotificationsOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop Alarm", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (state.myRole.canOperateSessions) {
                                OutlinedButton(
                                    onClick = { onPause(session.id) },
                                    enabled = state.isOnline && !state.isBusy,
                                    modifier = Modifier.testTag("detail_timeup_pause_button")
                                ) {
                                    Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pause")
                                }
                                Button(
                                    onClick = {
                                        onStopAlarm(session.id)
                                        showStopDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    enabled = state.isOnline && !state.isBusy,
                                    modifier = Modifier.testTag("detail_timeup_stop_button")
                                ) {
                                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop & Settle")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15, 30).forEach { extraMins ->
                                Button(
                                    onClick = { onExtend(session.id, extraMins) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    enabled = state.isOnline && !state.isBusy
                                ) {
                                    Icon(Icons.Outlined.MoreTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+$extraMins min")
                                }
                            }
                        }
                    }
                }
            }

            // Big Timer Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(if (isTimeUp) Color(0xFF3B1E22) else SlateDark)
                    .padding(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SessionStatusChip(session.status)
                        if (isTimeUp) {
                            Surface(
                                color = MaterialTheme.colorScheme.error,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "TIME UP",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Text(
                        text = TimezoneUtils.formatElapsed(calc.elapsedSeconds),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 48.sp
                        ),
                        color = if (isTimeUp) Color(0xFFFAD2CF) else Color.White
                    )
                    Text(
                        text = (if (plannedMins > 0) "Planned: ${plannedMins}m • " else "") +
                            "Billable: ${if (session.status.isLive) calc.billableMinutes else session.billableMinutes} min • Started ${TimezoneUtils.formatTimeOnly(session.startedAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyUtils.formatInr(if (session.status.isLive) calc.total else MoneyUtils.bd(session.totalAmount)),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                        color = Color(0xFF8AB4F8)
                    )
                    if (bal.toDouble() > 0.009) {
                        Text(
                            text = "Remaining: ${MoneyUtils.formatInr(bal)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = Color(0xFFFAD2CF)
                        )
                    } else {
                        Text(
                            text = "Remaining: ₹0 (Settled)",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF81C995)
                        )
                    }
                    Text(
                        text = "Rate: ${MoneyUtils.formatInr(session.snapRentalRate)} / ${session.snapPricingMethod.label} (${session.snapRoundingMode.label})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }

            // Live Controls
            if (session.status.isLive && state.myRole.canOperateSessions) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (session.status == SessionStatus.ACTIVE) {
                        OutlinedButton(
                            onClick = { onPause(session.id) },
                            enabled = state.isOnline && !state.isBusy,
                            modifier = Modifier.weight(1f).height(50.dp).testTag("session_pause_button")
                        ) {
                            Icon(Icons.Outlined.Pause, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Pause")
                        }
                    } else {
                        Button(
                            onClick = { onResume(session.id) },
                            enabled = state.isOnline && !state.isBusy,
                            modifier = Modifier.weight(1f).height(50.dp).testTag("session_resume_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Resume")
                        }
                    }
                    Button(
                        onClick = { showStopDialog = true },
                        enabled = state.isOnline && !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("session_stop_button")
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Close & Settle")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.MoreTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Add Time:", style = MaterialTheme.typography.labelLarge)
                    listOf(5, 10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = false,
                            onClick = { onExtend(session.id, mins) },
                            label = { Text("+${mins}m") },
                            enabled = state.isOnline && !state.isBusy
                        )
                    }
                }
            }

            // Financial Summary
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bill Summary", style = MaterialTheme.typography.titleLarge)
                        if (!session.status.isLive && isAdmin) {
                            TextButton(onClick = { showAdminClosedEditDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Admin Edit")
                            }
                        } else if (session.status.isLive && state.myRole.canOperateSessions) {
                            TextButton(onClick = { showEditDetailsDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit Details")
                            }
                        }
                    }
                    KeyValRow("Customer", "${session.customerName}${if (!session.customerPhone.isNullOrBlank()) " (${session.customerPhone})" else ""}")
                    KeyValRow("Started By", session.resolvedOperatorName(state.members))
                    if (session.adjustmentReason.isNotBlank()) {
                        KeyValRow("Notes", session.adjustmentReason)
                    }
                    if (state.myRole.canOperateSessions && session.operatorId != state.authSession?.userId) {
                        Text(
                            text = "Team handoff enabled: any Owner, Admin, or Operator can update details or close this session.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider()
                    KeyValRow("Subtotal", MoneyUtils.formatInr(if (session.status.isLive) calc.subtotal else MoneyUtils.bd(session.subtotalAmount)), mono = true)
                    if (session.discountAmount > 0.0) {
                        KeyValRow("Discount", "-${MoneyUtils.formatInr(session.discountAmount)}", mono = true)
                    }
                    if (session.adjustmentAmount != 0.0) {
                        KeyValRow("Adjustment", MoneyUtils.formatInr(session.adjustmentAmount), mono = true)
                    }
                    KeyValRow("Total Bill", MoneyUtils.formatInr(if (session.status.isLive) calc.total else MoneyUtils.bd(session.totalAmount)), mono = true)
                    KeyValRow("Total Paid", MoneyUtils.formatInr(session.paidAmount), mono = true)
                    if (session.refundedAmount > 0.0) {
                        KeyValRow("Refunded", MoneyUtils.formatInr(session.refundedAmount), mono = true)
                    }
                    HorizontalDivider()
                    KeyValRow(
                        label = if (bal.toDouble() < -0.009) "Overpaid / Credit" else "Remaining Amount",
                        value = MoneyUtils.formatInr(kotlin.math.abs(bal.toDouble())),
                        mono = true,
                        highlight = bal.toDouble() > 0.009
                    )
                }
            }

            // Payment & Refund Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.myRole.canRecordPayments) {
                    Button(
                        onClick = { showPaymentDialog = true },
                        enabled = state.isOnline && !state.isBusy,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("record_payment_button")
                    ) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (!session.status.isLive && bal.toDouble() > 0.009) "Collect Remaining" else "Record Payment")
                    }
                }
                if (state.myRole.canIssueRefunds && session.paidAmount > session.refundedAmount) {
                    OutlinedButton(
                        onClick = { showRefundDialog = true },
                        enabled = state.isOnline && !state.isBusy,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("record_refund_button")
                    ) {
                        Icon(Icons.Outlined.MoneyOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Refund")
                    }
                }
            }

            if (bal.toDouble() > 0.009) {
                OutlinedButton(
                    onClick = {
                        qrAmountToShow = bal.toDouble()
                        showQrDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("session_show_qr_full_button")
                ) {
                    Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pay Remaining via UPI QR (${MoneyUtils.formatInr(bal)})")
                }
            }

            if (!session.status.isLive && bal.toDouble() > 0.009 && state.myRole.canOperateSessions) {
                OutlinedButton(
                    onClick = { showWaiveDialog = true },
                    enabled = state.isOnline && !state.isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("complete_without_remaining_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Complete Without Remaining (Waive ${MoneyUtils.formatInr(bal)})")
                }
            }

            // Payment Ledger (Admin/Owner can edit or remove entries)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Payment Ledger (${payments.size})", style = MaterialTheme.typography.titleMedium)
                        if (isAdmin && payments.isNotEmpty()) {
                            Text("Tap edit to fix", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (payments.isEmpty()) {
                        Text("No payments recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        payments.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.paymentType.label} • ${p.paymentMethod.label}", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "${p.operatorName} • ${TimezoneUtils.formatDateTime(p.paidAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (p.referenceNote.isNotBlank()) {
                                        Text(
                                            text = p.referenceNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        MoneyUtils.formatInr(p.amount),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    if (isAdmin) {
                                        IconButton(
                                            onClick = { editingPayment = p },
                                            enabled = state.isOnline && !state.isBusy,
                                            modifier = Modifier.testTag("admin_edit_payment_${p.id}")
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit payment", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (refunds.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Refunds (${refunds.size})", style = MaterialTheme.typography.titleMedium)
                        refunds.forEach { r ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${r.paymentMethod.label} • ${r.reason.ifBlank { "Refund" }}", style = MaterialTheme.typography.labelLarge)
                                    Text(TimezoneUtils.formatDateTime(r.refundedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("-${MoneyUtils.formatInr(r.amount)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (state.sessionEvents.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Activity Log", style = MaterialTheme.typography.titleMedium)
                        state.sessionEvents.forEach { ev ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ev.eventType}: ${ev.note}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(TimezoneUtils.formatTimeOnly(ev.eventAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showStopDialog && session != null) {
        val currentCalc = BillingEngine.calculateForSession(session, state.nowInstant)
        SettleAndStopSessionDialog(
            session = session,
            billing = currentCalc,
            onDismiss = { showStopDialog = false },
            onCompleteWithZero = { discount, adjust, reason ->
                onStop(session.id, discount, adjust, reason)
                showStopDialog = false
            },
            onCollectAndComplete = { amount, method, discount, adjust, reason ->
                onStopWithPayment(session.id, amount, method, discount, adjust, reason)
                showStopDialog = false
            },
            onShowQr = { amt ->
                qrAmountToShow = amt.takeIf { it > 0.009 }
                showQrDialog = true
            }
        )
    }

    if (showPaymentDialog && session != null) {
        val liveCalc = BillingEngine.calculateForSession(session, state.nowInstant)
        val totalNow = if (session.status.isLive) liveCalc.total.toDouble() else session.totalAmount
        val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
        val dueNow = (totalNow - netPaid).coerceAtLeast(0.0)
        val canCompleteZero = session.status.isLive && dueNow <= 0.009

        PaymentDialog(
            title = "Record Payment",
            defaultAmount = "",
            suggestedAmount = dueNow,
            confirmLabel = if (dueNow <= 0.009) "Record Extra Payment" else "Save Payment",
            noteLabel = "Reference / Note (optional)",
            helperTitle = if (dueNow <= 0.009) "Advance Paid — ₹0 Remaining" else "Remaining Amount: ${MoneyUtils.formatInr(dueNow)}",
            helperBody = if (dueNow <= 0.009) {
                "Total Bill: ${MoneyUtils.formatInr(totalNow)} • Paid: ${MoneyUtils.formatInr(netPaid)}. No extra payment is needed."
            } else {
                "Total Bill: ${MoneyUtils.formatInr(totalNow)} • Paid So Far: ${MoneyUtils.formatInr(netPaid)}. Enter any amount received (partial or full)."
            },
            isZeroDue = dueNow <= 0.009,
            onCompleteWithZero = if (canCompleteZero) {
                {
                    onStop(session.id, session.discountAmount, session.adjustmentAmount, session.adjustmentReason)
                    showPaymentDialog = false
                }
            } else null,
            onRecordAndClose = if (session.status.isLive && state.myRole.canOperateSessions) {
                { amount, method, _ ->
                    onStopWithPayment(session.id, amount, method, session.discountAmount, session.adjustmentAmount, session.adjustmentReason)
                    showPaymentDialog = false
                }
            } else null,
            waiveLabel = if (!session.status.isLive && dueNow > 0.009) "Complete Without Remaining (Waive ${MoneyUtils.formatInr(dueNow)})" else null,
            onWaiveRemaining = if (!session.status.isLive && dueNow > 0.009 && state.myRole.canOperateSessions) {
                {
                    showPaymentDialog = false
                    showWaiveDialog = true
                }
            } else null,
            onDismiss = { showPaymentDialog = false },
            onShowQr = { amt ->
                qrAmountToShow = amt.takeIf { it > 0.009 }
                showQrDialog = true
            },
            onConfirm = { amount, method, note ->
                onRecordPayment(session.id, amount, method, note)
                showPaymentDialog = false
            }
        )
    }

    if (showRefundDialog && session != null) {
        PaymentDialog(
            title = "Issue Refund",
            defaultAmount = "",
            confirmLabel = "Confirm Refund",
            noteLabel = "Refund Reason",
            onDismiss = { showRefundDialog = false },
            onConfirm = { amount, method, reason ->
                onRecordRefund(session.id, amount, method, reason)
                showRefundDialog = false
            }
        )
    }

    if (showEditDetailsDialog && session != null) {
        EditSessionDetailsDialog(
            session = session,
            onDismiss = { showEditDetailsDialog = false },
            onSave = { name, phone, planned, notes ->
                onUpdateDetails(session.id, name, phone, planned, notes)
                showEditDetailsDialog = false
            }
        )
    }

    if (showAdminClosedEditDialog && session != null) {
        AdminEditClosedSessionDialog(
            session = session,
            onDismiss = { showAdminClosedEditDialog = false },
            onSave = { name, phone, mins, subtotal, discount, adjust, reason ->
                onAdminUpdateClosedSession(session.id, name, phone, mins, subtotal, discount, adjust, reason)
                showAdminClosedEditDialog = false
            }
        )
    }

    if (editingPayment != null && session != null) {
        val p = editingPayment!!
        AdminEditPaymentDialog(
            payment = p,
            onDismiss = { editingPayment = null },
            onSave = { amount, method, type, note ->
                onAdminUpdatePayment(session.id, p.id, amount, method, type, note)
                editingPayment = null
            },
            onDelete = { reason ->
                onAdminDeletePayment(session.id, p.id, reason)
                editingPayment = null
            }
        )
    }

    if (showWaiveDialog && session != null) {
        WaivePendingBalanceDialog(
            session = session,
            onDismiss = { showWaiveDialog = false },
            onConfirm = { reason ->
                onWaiveBalance(session.id, reason)
                showWaiveDialog = false
            }
        )
    }

    if (showQrDialog) {
        PaymentQrDialog(
            settings = state.settings,
            groupName = state.activeGroup?.name.orEmpty(),
            amountDue = qrAmountToShow,
            title = if (qrAmountToShow != null) "Scan & Pay Remaining" else "Quick Payment QR",
            canManageQr = state.myRole.canManageTeam,
            onManageQr = onOpenPaymentQrSettings,
            onDismiss = { showQrDialog = false }
        )
    }
}

@Composable
private fun KeyValRow(label: String, value: String, mono: Boolean = false, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily)
            else MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
