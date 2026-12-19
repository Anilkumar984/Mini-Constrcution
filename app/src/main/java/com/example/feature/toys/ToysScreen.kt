package com.example.feature.toys

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.MoneyUtils
import com.example.core.domain.PricingMethod
import com.example.core.domain.RoundingModeType
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.components.ToyStatusChip
import com.example.ui.theme.MonoFontFamily

@Composable
fun ToysScreen(
    state: MainUiState,
    onSaveToy: (Toy, Boolean) -> Unit,
    onUpdateStatus: (String, ToyStatus, String) -> Unit,
    onStartSession: (Toy) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ToyStatus?>(null) }
    var editingToy by remember { mutableStateOf<Toy?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(state.toys, query, statusFilter) {
        state.toys.filter { toy ->
            val matchesQ = query.isBlank() ||
                toy.name.contains(query, ignoreCase = true) ||
                toy.toyCode.contains(query, ignoreCase = true) ||
                toy.category.contains(query, ignoreCase = true)
            val matchesStatus = statusFilter == null || toy.status == statusFilter
            matchesQ && matchesStatus
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Toy Inventory",
                subtitle = "${state.toys.size} unlimited configurable toys",
                trailing = {
                    if (state.myRole.canManageToys) {
                        Button(
                            onClick = {
                                editingToy = null
                                showEditor = true
                            },
                            modifier = Modifier.testTag("toys_add_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Toy")
                        }
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Search name, ID, or category…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toys_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${state.toys.size})") }
                )
                ToyStatus.entries.forEach { st ->
                    val count = state.toys.count { it.status == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_fleet),
                            contentDescription = stringResource(R.string.cd_empty_fleet),
                            modifier = Modifier
                                .height(150.dp)
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Fit
                        )
                        Text("Your bay is ready", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Add excavators, dumpers, cranes, or bulldozers with independent rates and billing increments.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { toy ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ToyCategoryIconBadge(
                                    category = toy.category,
                                    containerSize = 46.dp,
                                    iconSize = 32.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(toy.name, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "${toy.toyCode} • ${toy.category}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            ToyStatusChip(toy.status)
                        }

                        if (toy.description.isNotBlank()) {
                            Text(
                                text = toy.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${MoneyUtils.formatInr(toy.rentalRate)} / ${toy.pricingMethod.label}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily)
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Rules", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${toy.roundingMode.label} • Grace ${toy.gracePeriodMinutes}m",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (toy.status == ToyStatus.AVAILABLE && state.myRole.canOperateSessions) {
                                Button(
                                    onClick = { onStartSession(toy) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rent Now")
                                }
                            }
                            if (state.myRole.canManageToys) {
                                if (toy.status == ToyStatus.AVAILABLE) {
                                    OutlinedButton(onClick = { onUpdateStatus(toy.id, ToyStatus.MAINTENANCE, "Routine check") }) {
                                        Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Service")
                                    }
                                } else if (toy.status == ToyStatus.MAINTENANCE) {
                                    Button(onClick = { onUpdateStatus(toy.id, ToyStatus.AVAILABLE, "") }) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Mark Ready")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingToy = toy
                                        showEditor = true
                                    }
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit toy")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ToyEditorDialog(
            groupId = state.activeGroup?.id.orEmpty(),
            existing = editingToy,
            defaultMethod = state.settings?.defaultPricingMethod ?: PricingMethod.PER_10_MIN,
            onDismiss = { showEditor = false },
            onSave = { toy, isNew ->
                onSaveToy(toy, isNew)
                showEditor = false
            }
        )
    }
}

@Composable
private fun ToyEditorDialog(
    groupId: String,
    existing: Toy?,
    defaultMethod: PricingMethod,
    onDismiss: () -> Unit,
    onSave: (Toy, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember { mutableStateOf(existing?.toyCode.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Excavator") }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var rate by remember { mutableStateOf(existing?.rentalRate?.toString() ?: "50") }
    var minCharge by remember { mutableStateOf(existing?.minimumCharge?.toString() ?: "75") }
    var grace by remember { mutableStateOf(existing?.gracePeriodMinutes?.toString() ?: "1") }
    var fixedMins by remember { mutableStateOf(existing?.fixedPackageMinutes?.toString() ?: "30") }
    var method by remember { mutableStateOf(existing?.pricingMethod ?: defaultMethod) }
    var rounding by remember { mutableStateOf(existing?.roundingMode ?: RoundingModeType.ROUND_UP) }

    // Minimum session time selection (15 mins default)
    var minimumSessionOption by remember {
        mutableStateOf(
            when {
                existing == null -> 15
                existing.minimumCharge > 0.0 && existing.rentalRate > 0.0 -> {
                    val approxMins = (existing.minimumCharge / existing.rentalRate) * existing.pricingMethod.defaultIncrementMinutes
                    when {
                        approxMins in 13.0..17.0 -> 15
                        approxMins in 8.0..12.0 -> 10
                        approxMins in 25.0..35.0 -> 30
                        else -> 15
                    }
                }
                else -> 0
            }
        )
    }

    // Helper to recalculate minimum charge when rate or minimum minutes changes
    fun updateCalculatedMinCharge(rateStr: String, methodVal: PricingMethod, minMins: Int) {
        val r = rateStr.toDoubleOrNull() ?: 0.0
        val inc = methodVal.defaultIncrementMinutes
        if (minMins <= 0 || r <= 0.0 || inc <= 0) {
            minCharge = "0"
            return
        }
        val calculated = kotlin.math.ceil(minMins.toDouble() / inc.toDouble()) * r
        minCharge = calculated.toInt().toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Toy to Fleet" else "Edit Toy Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Name & Unique ID
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Toy Name *") },
                    placeholder = { Text("e.g. CAT Excavator 01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("toy_name_input")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Unique Toy ID / Code *") },
                    placeholder = { Text("e.g. EXC-01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("toy_code_input")
                )

                // Category Quick Chips
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Excavator", "Dumper", "Crane", "Bulldozer", "Loader", "Truck").forEach { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                // PRICING: RATE & DURATION (MINUTES)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1. Price & Minutes Setup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = rate,
                            onValueChange = {
                                rate = it
                                updateCalculatedMinCharge(it, method, minimumSessionOption)
                            },
                            label = { Text("Price (₹)") },
                            placeholder = { Text("50") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("toy_rate_input")
                        )

                        Text("For Every (Minutes):", style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val durationOptions = listOf(
                                PricingMethod.PER_10_MIN to "10 Minutes",
                                PricingMethod.PER_15_MIN to "15 Minutes",
                                PricingMethod.PER_5_MIN to "5 Minutes",
                                PricingMethod.PER_HOUR to "Per Hour",
                                PricingMethod.PER_MIN to "1 Minute",
                                PricingMethod.FIXED_PACKAGE to "Fixed Pkg"
                            )
                            durationOptions.forEach { (pm, label) ->
                                FilterChip(
                                    selected = method == pm,
                                    onClick = {
                                        method = pm
                                        updateCalculatedMinCharge(rate, pm, minimumSessionOption)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        if (method == PricingMethod.FIXED_PACKAGE) {
                            OutlinedTextField(
                                value = fixedMins,
                                onValueChange = { fixedMins = it },
                                label = { Text("Package Duration (Minutes)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // MINIMUM SESSION TIME OPTION (15 MIN DEFAULT)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "2. Minimum Play Time per Session",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            text = "Every session will charge at least this minimum time:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val minTimeOptions = listOf(
                                15 to "15 min (Recommended)",
                                10 to "10 min",
                                30 to "30 min",
                                0 to "No Minimum (₹0)"
                            )
                            minTimeOptions.forEach { (mins, label) ->
                                FilterChip(
                                    selected = minimumSessionOption == mins,
                                    onClick = {
                                        minimumSessionOption = mins
                                        updateCalculatedMinCharge(rate, method, mins)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = minCharge,
                                onValueChange = { minCharge = it },
                                label = { Text("Minimum Charge (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = grace,
                                onValueChange = { grace = it },
                                label = { Text("Grace (min)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // LIVE SUMMARY PREVIEW
                val currentRateVal = rate.toDoubleOrNull() ?: 0.0
                val currentMinVal = minCharge.toDoubleOrNull() ?: 0.0
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Summary Preview for Customers:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            text = "• ₹${currentRateVal.toInt()} per ${method.label}\n" +
                                (if (minimumSessionOption > 0) "• Minimum session: $minimumSessionOption mins (Starts at ₹${currentMinVal.toInt()})\n" else "• No minimum session\n") +
                                "• ${rounding.label} after grace of ${grace.toIntOrNull() ?: 0} min",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Rounding Mode
                Text("Billing Rounding", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoundingModeType.entries.forEach { rm ->
                        FilterChip(
                            selected = rounding == rm,
                            onClick = { rounding = rm },
                            label = { Text(rm.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val toy = Toy(
                        id = existing?.id.orEmpty(),
                        groupId = groupId,
                        toyCode = code.trim(),
                        name = name.trim(),
                        category = category.trim().ifBlank { "Excavator" },
                        description = description.trim(),
                        imageUrl = existing?.imageUrl,
                        pricingMethod = method,
                        rentalRate = rate.toDoubleOrNull() ?: 0.0,
                        minimumCharge = minCharge.toDoubleOrNull() ?: 0.0,
                        billingIncrementMinutes = method.defaultIncrementMinutes,
                        gracePeriodMinutes = grace.toIntOrNull() ?: 0,
                        roundingMode = rounding,
                        fixedPackageMinutes = if (method == PricingMethod.FIXED_PACKAGE) fixedMins.toIntOrNull() else null,
                        status = existing?.status ?: ToyStatus.AVAILABLE,
                        maintenanceNotes = existing?.maintenanceNotes.orEmpty()
                    )
                    onSave(toy, existing == null)
                },
                enabled = name.isNotBlank() && code.isNotBlank() && (rate.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("toy_save_button")
            ) {
                Text("Save Toy")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
