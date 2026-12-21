package com.example.feature.sessions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.BillingResult
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.RentalSession
import com.example.ui.theme.MonoFontFamily

@Composable
internal fun EditSessionDetailsDialog(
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun AdminEditClosedSessionDialog(
    session: RentalSession,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Double, Double, Double, String) -> Unit
) {
    var customerName by remember(session.id) { mutableStateOf(session.customerName) }
    var customerPhone by remember(session.id) { mutableStateOf(session.customerPhone.orEmpty()) }
    var billableMinutes by remember(session.id) { mutableStateOf(session.billableMinutes.toString()) }
    var subtotalText by remember(session.id) { mutableStateOf(fmtInputAmount(session.subtotalAmount)) }
    var discountText by remember(session.id) { mutableStateOf(fmtInputAmount(session.discountAmount)) }
    var adjustmentText by remember(session.id) { mutableStateOf(fmtInputAmount(session.adjustmentAmount)) }
    var reason by remember(session.id) { mutableStateOf(session.adjustmentReason) }

    val minsVal = (billableMinutes.toIntOrNull() ?: session.billableMinutes).coerceAtLeast(0)
    val subVal = (subtotalText.toDoubleOrNull() ?: session.subtotalAmount).coerceAtLeast(0.0)
    val discVal = (discountText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val adjVal = adjustmentText.toDoubleOrNull() ?: 0.0
    val newTotal = (subVal - discVal + adjVal).coerceAtLeast(0.0)
    val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
    val newRemaining = newTotal - netPaid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Closed Session (Admin)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Updated Total Bill", style = MaterialTheme.typography.labelLarge)
                            Text(MoneyUtils.formatInr(newTotal), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net Paid So Far", style = MaterialTheme.typography.bodySmall)
                            Text(MoneyUtils.formatInr(netPaid), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                        }
                        HorizontalDivider(Modifier.padding(vertical = 2.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (newRemaining > 0.009) "Remaining Due" else if (newRemaining < -0.009) "Overpaid / Credit" else "Remaining",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = MoneyUtils.formatInr(kotlin.math.abs(newRemaining)),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = if (newRemaining > 0.009) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Phone Number (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = billableMinutes,
                    onValueChange = { billableMinutes = it.filter(Char::isDigit) },
                    label = { Text("Billable Minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtotalText,
                    onValueChange = { subtotalText = it },
                    label = { Text("Session Amount / Subtotal (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_edit_subtotal")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("Discount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = adjustmentText,
                        onValueChange = { adjustmentText = it },
                        label = { Text("Adjust (+/- ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason / Fix Note") },
                    placeholder = { Text("e.g. Fixed extra session charge") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customerName.ifBlank { "Walk-in Customer" },
                        customerPhone,
                        minsVal,
                        subVal,
                        discVal,
                        adjVal,
                        reason
                    )
                },
                modifier = Modifier.testTag("admin_save_closed_session_button")
            ) { Text("Save Correction") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun AdminEditPaymentDialog(
    payment: PaymentRecord,
    onDismiss: () -> Unit,
    onSave: (Double, PaymentMethod, PaymentType, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var amountText by remember(payment.id) { mutableStateOf(fmtInputAmount(payment.amount)) }
    var method by remember(payment.id) { mutableStateOf(payment.paymentMethod) }
    var type by remember(payment.id) { mutableStateOf(payment.paymentType) }
    var note by remember(payment.id) { mutableStateOf(payment.referenceNote) }
    var confirmDelete by remember(payment.id) { mutableStateOf(false) }
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (confirmDelete) "Remove Payment Entry?" else "Edit Payment (Admin)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (confirmDelete) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = "This will delete ${MoneyUtils.formatInr(payment.amount)} (${payment.paymentMethod.label}) and automatically recalculate the session's paid & remaining amounts.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reason for removing (optional)") },
                        placeholder = { Text("e.g. Duplicate entry") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (₹) *") },
                        isError = parsedAmount <= 0.0,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_payment_amount")
                    )
                    Text("Payment Mode", style = MaterialTheme.typography.labelSmall)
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
                    Text("Payment Type", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentType.entries.forEach { pt ->
                            FilterChip(
                                selected = type == pt,
                                onClick = { type = pt },
                                label = { Text(pt.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reference / Fix Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove Duplicate / Wrong Payment")
                    }
                }
            }
        },
        confirmButton = {
            if (confirmDelete) {
                Button(
                    onClick = { onDelete(note) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_confirm_delete_payment_button")
                ) { Text("Delete Payment") }
            } else {
                Button(
                    onClick = { onSave(parsedAmount, method, type, note) },
                    enabled = parsedAmount > 0.0,
                    modifier = Modifier.testTag("admin_save_payment_button")
                ) { Text("Save Payment") }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (confirmDelete) confirmDelete = false else onDismiss() }) {
                Text(if (confirmDelete) "Back" else "Cancel")
            }
        }
    )
}

@Composable
internal fun SettleAndStopSessionDialog(
    session: RentalSession,
    billing: BillingResult,
    onDismiss: () -> Unit,
    onCompleteWithZero: (Double, Double, String) -> Unit,
    onCollectAndComplete: (Double, PaymentMethod, Double, Double, String) -> Unit,
    onShowQr: ((Double) -> Unit)? = null
) {
    var showAdjustments by remember { mutableStateOf(false) }
    var discount by remember { mutableStateOf("0") }
    var adjustment by remember { mutableStateOf("0") }
    var reason by remember { mutableStateOf("") }

    val plannedCharge = remember(session) { BillingEngine.plannedChargeForSession(session)?.toDouble() }
    val discVal = (discount.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val adjVal = adjustment.toDoubleOrNull() ?: 0.0
    val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
    val rawSubtotal = billing.subtotal.toDouble()
    val effectiveTotal = (rawSubtotal - discVal + adjVal).coerceAtLeast(0.0)
    val balanceDue = (effectiveTotal - netPaid).coerceAtLeast(0.0)
    val hasZeroBalance = balanceDue <= 0.009

    var collectAmount by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    val enteredAmount = (collectAmount.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val remainingAfterPay = (balanceDue - enteredAmount).coerceAtLeast(0.0)
    val extraChange = (enteredAmount - balanceDue).coerceAtLeast(0.0)
    val overranPlanned = plannedCharge != null && rawSubtotal > plannedCharge + 0.009 && adjVal == 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (hasZeroBalance) "Complete Session (₹0 Due)" else "Close & Settle Session")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Box
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Billable Time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${billing.billableMinutes} min", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Session Amount", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(effectiveTotal), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Already Paid (Advance)", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(netPaid), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Remaining Amount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = MoneyUtils.formatInr(balanceDue),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = if (hasZeroBalance) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Helpful 1-tap fix if timer ran past planned session time and jumped to 2x
                if (overranPlanned && plannedCharge != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Timer went past ${session.plannedMinutes} min. Only charging for 1 session?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val delta = plannedCharge - rawSubtotal
                                    adjustment = fmtInputAmount(delta)
                                    reason = "Adjusted to ${session.plannedMinutes}m single session"
                                    showAdjustments = true
                                },
                                label = { Text("Charge 1 Session (${MoneyUtils.formatInr(plannedCharge)})") }
                            )
                        }
                    }
                }

                if (hasZeroBalance) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = "Paid in full! Remaining amount is ₹0. Tap below to complete this session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = collectAmount.isNotBlank() && kotlin.math.abs(enteredAmount - balanceDue) < 0.01,
                            onClick = { collectAmount = fmtInputAmount(balanceDue) },
                            label = { Text("Full (${MoneyUtils.formatInr(balanceDue)})") }
                        )
                        FilterChip(
                            selected = collectAmount == "0",
                            onClick = { collectAmount = "0" },
                            label = { Text("₹0 (Keep Pending)") }
                        )
                    }

                    OutlinedTextField(
                        value = collectAmount,
                        onValueChange = { collectAmount = it },
                        label = { Text("Amount Received Now (₹)") },
                        placeholder = { Text("Enter amount (exact, partial, or 0)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settle_collect_amount")
                    )

                    // Live Remaining Calculation Box
                    Surface(
                        color = if (remainingAfterPay <= 0.009 && collectAmount.isNotBlank())
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Received Now", style = MaterialTheme.typography.bodySmall)
                                Text(MoneyUtils.formatInr(enteredAmount), style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = if (extraChange > 0.009) "Change / Extra" else "Remaining After Payment",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (extraChange > 0.009) MoneyUtils.formatInr(extraChange) else MoneyUtils.formatInr(remainingAfterPay),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = if (remainingAfterPay <= 0.009) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = when {
                                    extraChange > 0.009 -> "Overpaid by ${MoneyUtils.formatInr(extraChange)} (change / credit)."
                                    remainingAfterPay <= 0.009 && enteredAmount > 0.0 -> "Fully settled — session closes with ₹0 remaining."
                                    enteredAmount > 0.0 -> "Partial payment accepted. ${MoneyUtils.formatInr(remainingAfterPay)} stays in Pending Pay."
                                    else -> "Enter amount received, or tap 'Close Pending' below to finish now."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text("Payment Mode:", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethod.entries.forEach { pm ->
                            FilterChip(
                                selected = paymentMethod == pm,
                                onClick = { paymentMethod = pm },
                                label = { Text(pm.label) },
                                modifier = Modifier.testTag("settle_mode_${pm.name.lowercase()}")
                            )
                        }
                    }

                    if (paymentMethod == PaymentMethod.UPI && onShowQr != null) {
                        val qrAmt = if (enteredAmount > 0.0) enteredAmount else balanceDue
                        Button(
                            onClick = { onShowQr(qrAmt) },
                            modifier = Modifier.fillMaxWidth().testTag("settle_show_qr_button")
                        ) {
                            Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Show Full-Screen QR (${MoneyUtils.formatInr(qrAmt)})")
                        }
                    }

                    // Explicit secondary options: keep pending or waive remaining completely
                    OutlinedButton(
                        onClick = { onCompleteWithZero(discVal, adjVal, reason) },
                        modifier = Modifier.fillMaxWidth().testTag("close_session_keep_pending_button")
                    ) {
                        Text("Close Session Now (Keep ${MoneyUtils.formatInr(balanceDue)} Pending)")
                    }
                    TextButton(
                        onClick = {
                            val waiveNote = "Waived ${MoneyUtils.formatInr(balanceDue)}"
                            val mergedReason = if (reason.isBlank()) waiveNote else "${reason.trim()} • $waiveNote"
                            onCompleteWithZero(discVal + balanceDue, adjVal, mergedReason)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("close_session_waive_remaining_button")
                    ) {
                        Text("Complete Without Remaining (Waive ${MoneyUtils.formatInr(balanceDue)})")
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
                ) { Text("Complete Session") }
            } else {
                Button(
                    onClick = {
                        if (enteredAmount > 0.0) {
                            onCollectAndComplete(enteredAmount, paymentMethod, discVal, adjVal, reason)
                        } else {
                            onCompleteWithZero(discVal, adjVal, reason)
                        }
                    },
                    modifier = Modifier.testTag("collect_and_complete_button")
                ) {
                    Text(
                        if (enteredAmount > 0.0) "Collect ${MoneyUtils.formatInr(enteredAmount)} & Close"
                        else "Close Pending (${MoneyUtils.formatInr(balanceDue)})"
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun PaymentDialog(
    title: String,
    defaultAmount: String,
    confirmLabel: String,
    noteLabel: String,
    suggestedAmount: Double = 0.0,
    helperTitle: String? = null,
    helperBody: String? = null,
    isZeroDue: Boolean = false,
    onCompleteWithZero: (() -> Unit)? = null,
    onRecordAndClose: ((Double, PaymentMethod, String) -> Unit)? = null,
    waiveLabel: String? = null,
    onWaiveRemaining: (() -> Unit)? = null,
    onShowQr: ((Double) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, String) -> Unit
) {
    var amount by remember { mutableStateOf(defaultAmount) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    val parsedAmount = (amount.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val remainingAfter = (suggestedAmount - parsedAmount).coerceAtLeast(0.0)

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
                                fontWeight = FontWeight.Bold,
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
                        selected = kotlin.math.abs(parsedAmount - suggestedAmount) < 0.01,
                        onClick = { amount = fmtInputAmount(suggestedAmount) },
                        label = { Text("Fill Full Remaining (${MoneyUtils.formatInr(suggestedAmount)})") }
                    )
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(if (isZeroDue) "Optional Extra Amount (₹)" else "Amount Received (₹) *") },
                    placeholder = { Text("Enter amount received") },
                    isError = !isZeroDue && (amount.isBlank() || parsedAmount <= 0.0),
                    supportingText = {
                        if (suggestedAmount > 0.0 && parsedAmount > 0.0) {
                            Text(
                                if (remainingAfter <= 0.009) "Remaining after payment: ₹0 (Fully Paid)"
                                else "Remaining after payment: ${MoneyUtils.formatInr(remainingAfter)}"
                            )
                        } else if (!isZeroDue) {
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
                if (method == PaymentMethod.UPI && onShowQr != null) {
                    val qrAmt = if (parsedAmount > 0.0) parsedAmount else suggestedAmount
                    Button(
                        onClick = { onShowQr(qrAmt) },
                        modifier = Modifier.fillMaxWidth().testTag("payment_dialog_show_qr_button")
                    ) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (qrAmt > 0.0) "Show Full-Screen QR (${MoneyUtils.formatInr(qrAmt)})" else "Show Full-Screen QR")
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(noteLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (onRecordAndClose != null && parsedAmount > 0.0) {
                    OutlinedButton(
                        onClick = { onRecordAndClose(parsedAmount, method, note) },
                        modifier = Modifier.fillMaxWidth().testTag("record_and_close_button")
                    ) {
                        Text("Save ${MoneyUtils.formatInr(parsedAmount)} & Close Session")
                    }
                }
                if (onWaiveRemaining != null && !isZeroDue) {
                    TextButton(
                        onClick = onWaiveRemaining,
                        modifier = Modifier.fillMaxWidth().testTag("payment_dialog_waive_remaining_button")
                    ) {
                        Text(waiveLabel ?: "Complete Without Remaining (₹0)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsedAmount, method, note) },
                enabled = parsedAmount > 0.0
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun WaivePendingBalanceDialog(
    session: RentalSession,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember(session.id) { mutableStateOf("") }
    val netPaid = (session.paidAmount - session.refundedAmount).coerceAtLeast(0.0)
    val remaining = (session.totalAmount - netPaid).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete Without Remaining?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Session", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${session.snapToyName} • ${session.customerName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Bill", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(session.totalAmount), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Already Paid", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(netPaid), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Waived / Skipped", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            Text(MoneyUtils.formatInr(remaining), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.error)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 3.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Remaining After", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "₹0 (Completed)",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "No cash or UPI payment will be added. This removes ${MoneyUtils.formatInr(remaining)} from Pending Pay and records the waiver in the Activity Log.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    placeholder = { Text("e.g. Discount agreed, regular customer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("waive_balance_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                modifier = Modifier.testTag("confirm_waive_balance_button")
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Complete with ₹0 Remaining")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun fmtInputAmount(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.2f".format(value)
