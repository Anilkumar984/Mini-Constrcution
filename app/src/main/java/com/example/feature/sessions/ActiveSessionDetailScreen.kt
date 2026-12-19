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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.BillingResult
import com.example.core.domain.PaymentMethod
import com.example.core.domain.RentalSession
import com.example.core.domain.SessionStatus
import com.example.ui.MainUiState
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
    onUpdateDetails: (String, String, String, Int?, String) -> Unit = { _, _, _, _, _ -> }
) {
    BackHandler(onBack = onBack)

    val session = state.sessions.firstOrNull { it.id == sessionId }
    val payments = remember(state.payments, sessionId) { state.payments.filter { it.sessionId == sessionId } }
    val refunds = remember(state.refunds, sessionId) { state.refunds.filter { it.sessionId == sessionId } }

    var showStopDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showRefundDialog by remember { mutableStateOf(false) }
    var showEditDetailsDialog by remember { mutableStateOf(false) }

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
                    if (session != null && state.myRole.canOperateSessions) {
                        IconButton(
                            onClick = { showEditDetailsDialog = true },
                            modifier = Modifier.testTag("edit_session_details_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit session details")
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val plannedMins = session.plannedMinutes ?: 0
            val isTimeUp = session.status == SessionStatus.ACTIVE && plannedMins > 0 && calc.elapsedSeconds >= (plannedMins * 60L)

            // Prominent Time's Up Banner when planned time finishes
            if (isTimeUp) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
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
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "Customer wants to play more? Tap to add time to this session immediately:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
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

            // Big Server-Timestamp Timer Card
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
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "COMPLETED",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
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
                            "Billable: ${calc.billableMinutes} min • Started ${TimezoneUtils.formatTimeOnly(session.startedAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyUtils.formatInr(if (session.status.isLive) calc.total else MoneyUtils.bd(session.totalAmount)),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                        color = Color(0xFF8AB4F8)
                    )
                    Text(
                        text = "Snapshot: ${MoneyUtils.formatInr(session.snapRentalRate)} / ${session.snapPricingMethod.label} (${session.snapRoundingMode.label})",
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
                        Text("Stop & Bill")
                    }
                }

                // Quick Extend buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        if (state.myRole.canOperateSessions) {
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
                            text = "Team handoff enabled: any Owner, Admin, or Operator can update details or complete this session.",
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
                    val bal = if (session.status.isLive) calc.balance else MoneyUtils.bd(session.balanceAmount)
                    KeyValRow("Balance Due", MoneyUtils.formatInr(bal), mono = true, highlight = bal.toDouble() > 0.0)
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
                        Text("Record Payment")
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

            // Payment History
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Payment Ledger (${payments.size})", style = MaterialTheme.typography.titleMedium)
                    if (payments.isEmpty()) {
                        Text("No payments recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        payments.forEach { p ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${p.paymentType.label} • ${p.paymentMethod.label}", style = MaterialTheme.typography.labelLarge)
                                    Text("${p.operatorName} • ${TimezoneUtils.formatDateTime(p.paidAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(MoneyUtils.formatInr(p.amount), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                    if (refunds.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Refunds (${refunds.size})", style = MaterialTheme.typography.titleMedium)
                        refunds.forEach { r ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${r.paymentMethod.label} • ${r.reason.ifBlank { "Refund" }}", style = MaterialTheme.typography.labelLarge)
                                    Text(TimezoneUtils.formatDateTime(r.refundedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("-${MoneyUtils.formatInr(r.amount)}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Events timeline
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
            }
        )
    }

    if (showPaymentDialog && session != null) {
        val liveCalc = BillingEngine.calculateForSession(session, state.nowInstant)
        val totalNow = if (session.status.isLive) liveCalc.total.toDouble() else session.totalAmount
        val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
        val dueNow = (totalNow - netPaid).coerceAtLeast(0.0)
        val canCompleteZero = session.status.isLive && dueNow <= 0.0

        PaymentDialog(
            title = "Record Payment",
            defaultAmount = "",
            suggestedAmount = dueNow,
            confirmLabel = if (dueNow <= 0.0) "Record Extra Payment" else "Confirm Payment",
            noteLabel = "Reference / Note (optional)",
            helperTitle = if (dueNow <= 0.0) "Advance Paid — ₹0 Balance Due" else "Payment Due: ${MoneyUtils.formatInr(dueNow)}",
            helperBody = if (dueNow <= 0.0) {
                "Total Bill: ${MoneyUtils.formatInr(totalNow)} • Advance Received: ${MoneyUtils.formatInr(netPaid)}. No extra amount is needed to finish this session."
            } else {
                "Total Bill: ${MoneyUtils.formatInr(totalNow)} • Paid So Far: ${MoneyUtils.formatInr(netPaid)}. Enter the received amount before completing."
            },
            isZeroDue = dueNow <= 0.0,
            onCompleteWithZero = if (canCompleteZero) {
                {
                    onStop(session.id, session.discountAmount, session.adjustmentAmount, session.adjustmentReason)
                    showPaymentDialog = false
                }
            } else null,
            onDismiss = { showPaymentDialog = false },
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
}

@Composable
private fun EditSessionDetailsDialog(
    session: RentalSession,
    onDismiss: () -> Unit,
    onSave: (String, String, Int?, String) -> Unit
) {
    var customerName by remember(session.id) { mutableStateOf(session.customerName) }
    var customerPhone by remember(session.id) { mutableStateOf(session.customerPhone.orEmpty()) }
    var plannedMinutes by remember(session.id) { mutableStateOf(session.plannedMinutes?.toString().orEmpty()) }
    var notes by remember(session.id) { mutableStateOf(session.adjustmentReason) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Session Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_session_customer_name")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Phone Number (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (session.status.isLive) {
                    OutlinedTextField(
                        value = plannedMinutes,
                        onValueChange = { plannedMinutes = it.filter(Char::isDigit) },
                        label = { Text("Planned Minutes (blank = Open Play)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = plannedMinutes.toIntOrNull()?.takeIf { it > 0 }
                    onSave(customerName.ifBlank { "Walk-in Customer" }, customerPhone, mins, notes)
                },
                modifier = Modifier.testTag("save_session_details_button")
            ) { Text("Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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

@Composable
private fun SettleAndStopSessionDialog(
    session: RentalSession,
    billing: BillingResult,
    onDismiss: () -> Unit,
    onCompleteWithZero: (Double, Double, String) -> Unit,
    onCollectAndComplete: (Double, PaymentMethod, Double, Double, String) -> Unit
) {
    var showAdjustments by remember { mutableStateOf(false) }
    var discount by remember { mutableStateOf("0") }
    var adjustment by remember { mutableStateOf("0") }
    var reason by remember { mutableStateOf("") }

    val discVal = (discount.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val adjVal = adjustment.toDoubleOrNull() ?: 0.0
    val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
    val effectiveTotal = (billing.subtotal.toDouble() - discVal + adjVal).coerceAtLeast(0.0)
    val balanceDue = (effectiveTotal - netPaid).coerceAtLeast(0.0)
    val hasZeroBalance = balanceDue <= 0.0

    // Intentionally blank when balance > 0 so operator MUST enter received amount (no accidental tap-through!)
    var collectAmount by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    val enteredAmount = collectAmount.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (hasZeroBalance) "Complete Session (₹0 Due)" else "Collect Payment to Complete")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Elapsed / Billable:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${billing.billableMinutes} min", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Session Bill:", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(effectiveTotal), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Advance / Paid So Far:", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(netPaid), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Balance Due:", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text(
                                text = MoneyUtils.formatInr(balanceDue),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = if (hasZeroBalance) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (hasZeroBalance) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = "Advance already received! Because payment covers the session bill, you can complete this session with ₹0 additional payment.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (netPaid > 0.0) "Extra Balance Due: ${MoneyUtils.formatInr(balanceDue)}"
                                else "No Advance Taken — Full Payment Due: ${MoneyUtils.formatInr(balanceDue)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "You must enter the received amount below before this session can be completed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = enteredAmount == balanceDue,
                            onClick = { collectAmount = if (balanceDue % 1.0 == 0.0) balanceDue.toInt().toString() else "%.2f".format(balanceDue) },
                            label = { Text("Fill Exact Due (${MoneyUtils.formatInr(balanceDue)})") }
                        )
                    }

                    OutlinedTextField(
                        value = collectAmount,
                        onValueChange = { collectAmount = it },
                        label = { Text("Received Amount (₹) *") },
                        placeholder = { Text("Enter amount received") },
                        isError = collectAmount.isBlank() || enteredAmount <= 0.0,
                        supportingText = {
                            val msg = when {
                                collectAmount.isBlank() || enteredAmount <= 0.0 -> "Required: Enter received amount (> ₹0) to complete."
                                enteredAmount < balanceDue -> "Partial payment: ${MoneyUtils.formatInr(balanceDue - enteredAmount)} will remain pending."
                                enteredAmount > balanceDue -> "Received more than due (${MoneyUtils.formatInr(enteredAmount - balanceDue)} change/credit)."
                                else -> "Matches exact balance due — session will close fully paid."
                            }
                            Text(msg)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settle_collect_amount")
                    )

                    Text("Received Via:", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethod.entries.forEach { pm ->
                            FilterChip(
                                selected = paymentMethod == pm,
                                onClick = { paymentMethod = pm },
                                label = { Text(pm.label) }
                            )
                        }
                    }
                }

                TextButton(onClick = { showAdjustments = !showAdjustments }) {
                    Text(if (showAdjustments) "Hide Discount / Adjustment" else "Add Discount / Adjustment (optional)")
                }

                if (showAdjustments) {
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it },
                        label = { Text("Discount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = adjustment,
                        onValueChange = { adjustment = it },
                        label = { Text("Manual Adjustment (+ / - ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (hasZeroBalance) {
                Button(
                    onClick = { onCompleteWithZero(discVal, adjVal, reason) },
                    modifier = Modifier.testTag("complete_zero_balance_button")
                ) {
                    Text("Complete with ₹0")
                }
            } else {
                Button(
                    onClick = { onCollectAndComplete(enteredAmount, paymentMethod, discVal, adjVal, reason) },
                    enabled = enteredAmount > 0.0,
                    modifier = Modifier.testTag("collect_and_complete_button")
                ) {
                    Text(
                        if (enteredAmount > 0.0) "Collect ${MoneyUtils.formatInr(enteredAmount)} & Complete"
                        else "Enter Amount First"
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PaymentDialog(
    title: String,
    defaultAmount: String,
    confirmLabel: String,
    noteLabel: String,
    suggestedAmount: Double = 0.0,
    helperTitle: String? = null,
    helperBody: String? = null,
    isZeroDue: Boolean = false,
    onCompleteWithZero: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, String) -> Unit
) {
    var amount by remember { mutableStateOf(defaultAmount) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    val parsedAmount = amount.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!helperTitle.isNullOrBlank()) {
                    Surface(
                        color = if (isZeroDue) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = helperTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = if (isZeroDue) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (!helperBody.isNullOrBlank()) {
                                Text(
                                    text = helperBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isZeroDue) MaterialTheme.colorScheme.onTertiaryContainer
                                    else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (onCompleteWithZero != null) {
                    Button(
                        onClick = onCompleteWithZero,
                        modifier = Modifier.fillMaxWidth().testTag("record_payment_complete_zero_button")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Complete Session with ₹0")
                    }
                }

                if (suggestedAmount > 0.0) {
                    FilterChip(
                        selected = parsedAmount == suggestedAmount,
                        onClick = {
                            amount = if (suggestedAmount % 1.0 == 0.0) suggestedAmount.toInt().toString()
                            else "%.2f".format(suggestedAmount)
                        },
                        label = { Text("Fill Full Due (${MoneyUtils.formatInr(suggestedAmount)})") }
                    )
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(if (isZeroDue) "Optional Extra Amount (₹)" else "Received Amount (₹) *") },
                    placeholder = { Text("Enter amount") },
                    isError = !isZeroDue && (amount.isBlank() || parsedAmount <= 0.0),
                    supportingText = {
                        if (!isZeroDue && (amount.isBlank() || parsedAmount <= 0.0)) {
                            Text("Enter the amount received from customer (> ₹0).")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(noteLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsedAmount, method, note) },
                enabled = parsedAmount > 0.0
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
