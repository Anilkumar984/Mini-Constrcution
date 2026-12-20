package com.example.feature.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.NamedTotal
import com.example.core.domain.PaymentMethod
import com.example.ui.MainUiState
import com.example.ui.ReportPeriod
import com.example.ui.components.DateRangePickerModal
import com.example.ui.components.SectionHeader
import com.example.ui.components.SessionStatusChip
import com.example.ui.components.SingleDatePickerDialog
import com.example.ui.theme.MonoFontFamily
import java.time.LocalDate

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onSelectCustomRange: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onOpenSession: (String) -> Unit = {},
    onExportCsv: (String) -> Unit,
    onExportExcel: (String) -> Unit
) {
    val report = state.reportSummary
    val startDate = report?.startDate ?: state.customStartDate
    val endDate = report?.endDate ?: state.customEndDate
    val rangeLabel = if (startDate == endDate) {
        TimezoneUtils.formatDate(startDate)
    } else {
        "${TimezoneUtils.formatDate(startDate)} to ${TimezoneUtils.formatDate(endDate)}"
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Summary, 1=Sessions, 2=Payments
    var showSingleDatePicker by remember { mutableStateOf(false) }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }

    val sessionsInRange = remember(state.sessions, startDate, endDate) {
        state.sessions
            .filter { s ->
                val d = TimezoneUtils.toKolkataDate(s.startedAt)
                !d.isBefore(startDate) && !d.isAfter(endDate)
            }
            .sortedByDescending { it.startedAt }
    }
    val paymentsInRange = remember(state.payments, startDate, endDate) {
        state.payments
            .filter { p ->
                val d = TimezoneUtils.toKolkataDate(p.paidAt)
                !d.isBefore(startDate) && !d.isAfter(endDate)
            }
            .sortedByDescending { it.paidAt }
    }
    val refundsInRange = remember(state.refunds, startDate, endDate) {
        state.refunds
            .filter { r ->
                val d = TimezoneUtils.toKolkataDate(r.refundedAt)
                !d.isBefore(startDate) && !d.isAfter(endDate)
            }
            .sortedByDescending { it.refundedAt }
    }
    val sessionById = remember(state.sessions) { state.sessions.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Reports & History",
                subtitle = "$rangeLabel (IST)"
            )
        }

        // Quick Date Presets
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = state.reportPeriod == period,
                        onClick = {
                            if (period == ReportPeriod.CUSTOM) {
                                showRangePicker = true
                            } else {
                                onSelectPeriod(period)
                            }
                        },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                    )
                }
            }
        }

        // Interactive Date & Range Selector Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showFromPicker = true },
                            modifier = Modifier.weight(1f).testTag("report_from_date_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                                Text("From Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(TimezoneUtils.formatDate(startDate), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                            }
                        }
                        OutlinedButton(
                            onClick = { showToPicker = true },
                            modifier = Modifier.weight(1f).testTag("report_to_date_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                                Text("To Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(TimezoneUtils.formatDate(endDate), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = { showSingleDatePicker = true },
                            modifier = Modifier.weight(1f).testTag("report_pick_single_date_button")
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pick Single Date")
                        }
                        TextButton(
                            onClick = { showRangePicker = true },
                            modifier = Modifier.weight(1f).testTag("report_pick_range_button")
                        ) {
                            Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pick Range")
                        }
                    }
                }
            }
        }

        // Section Tabs: Summary / Sessions / Payments
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("Summary") },
                    modifier = Modifier.testTag("report_tab_summary")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Sessions (${sessionsInRange.size})") },
                    modifier = Modifier.testTag("report_tab_sessions")
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("Payments (${paymentsInRange.size})") },
                    modifier = Modifier.testTag("report_tab_payments")
                )
            }
        }

        when (activeTab) {
            0 -> {
                if (report != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Net Collection", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = MoneyUtils.formatInr(report.netCollection),
                                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Sessions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${report.sessionCount}",
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily)
                                        )
                                    }
                                }

                                ReportRow("Total Billed", MoneyUtils.formatInr(report.totalBilled))
                                ReportRow("Collected (Advances + Payments)", MoneyUtils.formatInr(report.totalCollected))
                                ReportRow("Pending Payments", MoneyUtils.formatInr(report.pendingPayments), isError = report.pendingPayments.toDouble() > 0)
                                ReportRow("Discounts / Waived", MoneyUtils.formatInr(report.totalDiscounts))
                                ReportRow("Refunds Issued", MoneyUtils.formatInr(report.totalRefunds), isError = report.totalRefunds.toDouble() > 0)
                                ReportRow("Expenses", MoneyUtils.formatInr(report.totalExpenses))
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onExportCsv("$rangeLabel Report") },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button")
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                            Button(
                                onClick = { onExportExcel("$rangeLabel Report") },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_excel_button")
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Excel (.xlsx)")
                            }
                        }
                    }

                    item { BreakdownCard("Payment Method Breakdown", report.paymentMethodBreakdown) }
                    item { BreakdownCard("Toy-wise Collection", report.toyBreakdown) }
                    item { BreakdownCard("Operator-wise Collection", report.operatorBreakdown) }
                }
            }

            1 -> {
                if (sessionsInRange.isEmpty()) {
                    item {
                        EmptyPeriodCard(
                            icon = { Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp)) },
                            message = "No sessions found for $rangeLabel."
                        )
                    }
                } else {
                    items(sessionsInRange, key = { it.id }) { s ->
                        val due = s.balanceAmount.coerceAtLeast(0.0)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(s.id) }
                                .testTag("report_session_${s.id}"),
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.snapToyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${s.customerName} • ${TimezoneUtils.formatDateTime(s.startedAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Started by ${s.resolvedOperatorName(state.members)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    SessionStatusChip(s.status)
                                }
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MiniStat("Total", MoneyUtils.formatInr(s.totalAmount), MaterialTheme.colorScheme.onSurface)
                                    MiniStat("Paid", MoneyUtils.formatInr(s.paidAmount), MaterialTheme.colorScheme.tertiary)
                                    MiniStat("Due", MoneyUtils.formatInr(due), if (due > 0.009) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    val cashTotal = paymentsInRange.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount }
                    val upiTotal = paymentsInRange.filter { it.paymentMethod == PaymentMethod.UPI }.sumOf { it.amount }
                    val otherTotal = paymentsInRange.filter { it.paymentMethod == PaymentMethod.OTHER }.sumOf { it.amount }
                    val totalIn = paymentsInRange.sumOf { it.amount }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Payments Collected", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    MoneyUtils.formatInr(totalIn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniStat("Cash", MoneyUtils.formatInr(cashTotal), MaterialTheme.colorScheme.onSurface)
                                MiniStat("UPI", MoneyUtils.formatInr(upiTotal), MaterialTheme.colorScheme.onSurface)
                                MiniStat("Other", MoneyUtils.formatInr(otherTotal), MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                if (paymentsInRange.isEmpty()) {
                    item {
                        EmptyPeriodCard(
                            icon = { Icon(Icons.Outlined.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp)) },
                            message = "No payments recorded for $rangeLabel."
                        )
                    }
                } else {
                    items(paymentsInRange, key = { it.id }) { p ->
                        val linked = sessionById[p.sessionId]
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(p.sessionId) }
                                .testTag("report_payment_${p.id}"),
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${linked?.snapToyName ?: "Session"} • ${linked?.customerName ?: "Customer"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${p.paymentType.label} • ${p.paymentMethod.label} • ${p.operatorName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = TimezoneUtils.formatDateTime(p.paidAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (p.referenceNote.isNotBlank()) {
                                        Text(
                                            text = p.referenceNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = MoneyUtils.formatInr(p.amount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                if (refundsInRange.isNotEmpty()) {
                    item {
                        Text(
                            text = "Refunds (${refundsInRange.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(refundsInRange, key = { it.id }) { r ->
                        val linked = sessionById[r.sessionId]
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(r.sessionId) },
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${linked?.snapToyName ?: "Session"} • ${r.paymentMethod.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${r.reason.ifBlank { "Refund" }} • ${TimezoneUtils.formatDateTime(r.refundedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "-${MoneyUtils.formatInr(r.amount)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSingleDatePicker) {
        SingleDatePickerDialog(
            initialDate = startDate,
            title = "Select Single Date",
            onDismiss = { showSingleDatePicker = false },
            onSelect = { date ->
                onSelectCustomRange(date, date)
                showSingleDatePicker = false
            }
        )
    }

    if (showFromPicker) {
        SingleDatePickerDialog(
            initialDate = startDate,
            title = "Select Start (From) Date",
            onDismiss = { showFromPicker = false },
            onSelect = { date ->
                val newEnd = if (date.isAfter(endDate)) date else endDate
                onSelectCustomRange(date, newEnd)
                showFromPicker = false
            }
        )
    }

    if (showToPicker) {
        SingleDatePickerDialog(
            initialDate = endDate,
            title = "Select End (To) Date",
            onDismiss = { showToPicker = false },
            onSelect = { date ->
                val newStart = if (date.isBefore(startDate)) date else startDate
                onSelectCustomRange(newStart, date)
                showToPicker = false
            }
        )
    }

    if (showRangePicker) {
        DateRangePickerModal(
            initialStart = startDate,
            initialEnd = endDate,
            title = "Select Date Range",
            onDismiss = { showRangePicker = false },
            onSelect = { s, e ->
                onSelectCustomRange(s, e)
                showRangePicker = false
            }
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), color = valueColor)
    }
}

@Composable
private fun EmptyPeriodCard(icon: @Composable () -> Unit, message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String, isError: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BreakdownCard(title: String, rows: List<NamedTotal>) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (rows.isEmpty()) {
                Text("No collections in this period.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val maxAmt = rows.maxOf { it.amount.toDouble() }.coerceAtLeast(1.0)
                rows.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.label} (${item.count})", style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyUtils.formatInr(item.amount), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                        }
                        LinearProgressIndicator(
                            progress = { (item.amount.toDouble() / maxAmt).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                    }
                }
            }
        }
    }
}
