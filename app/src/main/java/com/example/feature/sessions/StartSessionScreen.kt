package com.example.feature.sessions

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.MoneyUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.PaymentMethod
import com.example.core.domain.ToyStatus
import com.example.ui.MainUiState
import com.example.ui.components.PaymentQrDialog
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartSessionScreen(
    state: MainUiState,
    preselectedToyId: String?,
    onBack: () -> Unit,
    onStart: (
        toyId: String,
        customerName: String,
        customerPhone: String,
        plannedMinutes: Int?,
        advanceAmount: Double,
        advanceMethod: PaymentMethod
    ) -> Unit,
    onOpenPaymentQrSettings: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var showQrDialog by remember { mutableStateOf(false) }

    val availableToys = remember(state.toys) { state.toys.filter { it.status == ToyStatus.AVAILABLE } }
    var selectedToyId by remember(preselectedToyId, availableToys) {
        mutableStateOf(
            preselectedToyId?.takeIf { id -> availableToys.any { it.id == id } }
                ?: availableToys.firstOrNull()?.id
        )
    }

    val selectedToy = remember(selectedToyId, availableToys) {
        availableToys.firstOrNull { it.id == selectedToyId }
    }

    // Default 15 minutes minimum!
    var selectedDurationMinutes by remember { mutableIntStateOf(15) }
    var isOpenPlay by remember { mutableStateOf(false) }

    // Estimate price based on selected duration
    val estimatedPrice by remember(selectedToy, selectedDurationMinutes, isOpenPlay) {
        derivedStateOf {
            if (selectedToy == null) java.math.BigDecimal.ZERO
            else {
                val mins = if (isOpenPlay) 15 else selectedDurationMinutes
                BillingEngine.estimateToyPrice(selectedToy, mins)
            }
        }
    }

    // Advance payment options: Full Advance (default), No Advance, or Custom
    var advanceChoice by remember { mutableIntStateOf(0) } // 0=Full advance, 1=No advance, 2=Custom
    var customAdvanceText by remember { mutableStateOf("") }
    var advanceMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    // Customer details (optional - defaults to Walk-in Customer)
    var showCustomerDetails by remember { mutableStateOf(false) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }

    val effectiveAdvanceAmount = when (advanceChoice) {
        0 -> estimatedPrice.toDouble()
        1 -> 0.0
        else -> customAdvanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Start Session") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.isOnline) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = stringResource(R.string.offline_action_blocked),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // 1. SELECT TOY
            Text("1. Select Toy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (availableToys.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "No toys are available right now. Mark one ready in Toys tab or stop a session.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableToys.forEach { toy ->
                        val selected = selectedToyId == toy.id
                        Surface(
                            modifier = Modifier
                                .clickable { selectedToyId = toy.id }
                                .testTag("pick_toy_${toy.toyCode}"),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ToyCategoryIconBadge(
                                        category = toy.category,
                                        containerSize = 34.dp,
                                        iconSize = 24.dp
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = toy.toyCode.ifBlank { toy.name },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (selected) {
                                                Icon(
                                                    Icons.Outlined.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${MoneyUtils.formatInr(toy.rentalRate)} / ${toy.pricingMethod.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. PLAY DURATION (MINIMAL SELECTION: 15 MIN MINIMUM OPTION!)
            if (selectedToy != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("2. Play Time Selection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Rate: ${MoneyUtils.formatInr(selectedToy.rentalRate)} / ${selectedToy.pricingMethod.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Duration Chips with 15 MIN MINIMUM highlighted!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val durations = listOf(
                                15 to "15 min (Minimum)",
                                30 to "30 min",
                                45 to "45 min",
                                60 to "60 min"
                            )
                            durations.forEach { (mins, label) ->
                                val selected = !isOpenPlay && selectedDurationMinutes == mins
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        isOpenPlay = false
                                        selectedDurationMinutes = mins
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.testTag("duration_chip_${mins}")
                                )
                            }
                            FilterChip(
                                selected = isOpenPlay,
                                onClick = { isOpenPlay = true },
                                label = { Text("Open Play") },
                                modifier = Modifier.testTag("duration_chip_open")
                            )
                        }

                        // Live estimate preview card
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isOpenPlay) "Minimum charge (15m baseline)" else "Estimated Play Charge",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    val targetMins = if (isOpenPlay) 15 else selectedDurationMinutes
                                    val unitMins = selectedToy.pricingMethod.defaultIncrementMinutes.coerceAtLeast(1)
                                    val units = if (selectedToy.pricingMethod == com.example.core.domain.PricingMethod.FIXED_PACKAGE) 1
                                    else kotlin.math.ceil(targetMins.toDouble() / unitMins).toInt().coerceAtLeast(1)
                                    val blockHint = if (
                                        selectedToy.roundingMode == com.example.core.domain.RoundingModeType.ROUND_UP &&
                                        units > 1 &&
                                        selectedToy.pricingMethod != com.example.core.domain.PricingMethod.FIXED_PACKAGE
                                    ) " ($units × ${unitMins}m blocks @ ${MoneyUtils.formatInr(selectedToy.rentalRate)})" else ""
                                    Text(
                                        text = if (isOpenPlay) "Open time (beeps on request)$blockHint" else "$selectedDurationMinutes min session$blockHint",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = MoneyUtils.formatInr(estimatedPrice),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // 3. ADVANCE PAYMENT (1-TAP SIMPLE SELECTION)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("3. Advance Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = advanceChoice == 0,
                                onClick = { advanceChoice = 0 },
                                label = { Text("Full Advance (${MoneyUtils.formatInr(estimatedPrice)})") },
                                modifier = Modifier.testTag("advance_full_chip")
                            )
                            FilterChip(
                                selected = advanceChoice == 1,
                                onClick = { advanceChoice = 1 },
                                label = { Text("No Advance (₹0)") },
                                modifier = Modifier.testTag("advance_none_chip")
                            )
                            FilterChip(
                                selected = advanceChoice == 2,
                                onClick = { advanceChoice = 2 },
                                label = { Text("Custom Amount") }
                            )
                        }

                        if (advanceChoice == 2) {
                            OutlinedTextField(
                                value = customAdvanceText,
                                onValueChange = { customAdvanceText = it },
                                label = { Text("Enter Advance Amount (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("session_advance_input")
                            )
                        }

                        if (advanceChoice != 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Payment Mode:", style = MaterialTheme.typography.labelMedium)
                                PaymentMethod.entries.forEach { method ->
                                    FilterChip(
                                        selected = advanceMethod == method,
                                        onClick = { advanceMethod = method },
                                        label = { Text(method.label) },
                                        modifier = Modifier.testTag("advance_mode_${method.name.lowercase()}")
                                    )
                                }
                            }
                            if (advanceMethod == PaymentMethod.UPI) {
                                val hasQr = !state.settings?.paymentQrUrl.isNullOrBlank()
                                Button(
                                    onClick = { showQrDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_session_show_qr_button")
                                ) {
                                    Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (effectiveAdvanceAmount > 0.0) "Show Payment QR (${MoneyUtils.formatInr(effectiveAdvanceAmount)})"
                                        else "Show Payment QR"
                                    )
                                }
                                if (!hasQr) {
                                    Text(
                                        text = if (state.myRole.canManageTeam) {
                                            "Tip: Upload your shop UPI QR once in Settings → Payment QR & Alarm."
                                        } else {
                                            "Ask your Admin or Owner to upload the UPI QR in Settings."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. CUSTOMER DETAILS (OPTIONAL - NO TYPING NEEDED BY DEFAULT)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Customer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (customerName.isBlank()) "Default: Walk-in Customer" else customerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { showCustomerDetails = !showCustomerDetails }) {
                                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (showCustomerDetails) "Hide" else "Add Name / Phone")
                            }
                        }

                        AnimatedVisibility(visible = showCustomerDetails) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = customerName,
                                    onValueChange = { customerName = it },
                                    label = { Text("Customer Name (optional)") },
                                    placeholder = { Text("e.g. Aarav / Parent Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("session_customer_name")
                                )
                                OutlinedTextField(
                                    value = customerPhone,
                                    onValueChange = { customerPhone = it },
                                    label = { Text("Phone Number (optional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("session_customer_phone")
                                )
                            }
                        }
                    }
                }
            }

            // BIG 1-TAP START SESSION BUTTON
            Button(
                onClick = {
                    val toyId = selectedToyId ?: return@Button
                    val finalPlanned = if (isOpenPlay) null else selectedDurationMinutes
                    onStart(
                        toyId,
                        customerName.ifBlank { "Walk-in Customer" },
                        customerPhone,
                        finalPlanned,
                        effectiveAdvanceAmount,
                        advanceMethod
                    )
                },
                enabled = !state.isBusy && state.isOnline && selectedToyId != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_session_confirm_button"),
                shape = MaterialTheme.shapes.large
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    val durationText = if (isOpenPlay) "OPEN TIME" else "${selectedDurationMinutes} MINS"
                    Text(
                        text = "START SESSION • $durationText (${MoneyUtils.formatInr(estimatedPrice)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showQrDialog) {
        PaymentQrDialog(
            settings = state.settings,
            groupName = state.activeGroup?.name.orEmpty(),
            amountDue = effectiveAdvanceAmount.takeIf { it > 0.009 },
            title = if (effectiveAdvanceAmount > 0.009) "Scan & Pay Advance" else "Quick Payment QR",
            canManageQr = state.myRole.canManageTeam,
            onManageQr = onOpenPaymentQrSettings,
            onDismiss = { showQrDialog = false }
        )
    }
}
