package com.example.feature.reports

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.NamedTotal
import com.example.ui.MainUiState
import com.example.ui.ReportPeriod
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onExportCsv: (String) -> Unit,
    onExportExcel: (String) -> Unit
) {
    val report = state.reportSummary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Financial Reports",
                subtitle = if (report != null) {
                    "${TimezoneUtils.formatDate(report.startDate)} to ${TimezoneUtils.formatDate(report.endDate)} (IST)"
                } else "Asia/Kolkata timezone"
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(ReportPeriod.DAILY, ReportPeriod.WEEKLY, ReportPeriod.MONTHLY).forEach { period ->
                    FilterChip(
                        selected = state.reportPeriod == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                    )
                }
            }
        }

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
                        ReportRow("Discounts Given", MoneyUtils.formatInr(report.totalDiscounts))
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
                        onClick = { onExportCsv("${state.reportPeriod.label} Report") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button")
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                    Button(
                        onClick = { onExportExcel("${state.reportPeriod.label} Report") },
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
