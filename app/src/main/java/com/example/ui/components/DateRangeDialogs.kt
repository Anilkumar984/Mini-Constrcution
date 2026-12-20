package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private fun LocalDate.toUtcMillis(): Long =
    this.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleDatePickerDialog(
    initialDate: LocalDate,
    title: String = "Select Date",
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialDate.toUtcMillis())

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val chosen = pickerState.selectedDateMillis?.toUtcLocalDate() ?: initialDate
                    onSelect(chosen)
                }
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerModal(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    title: String = "Select Date Range",
    onDismiss: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val startMs = if (initialStart.isAfter(initialEnd)) initialEnd.toUtcMillis() else initialStart.toUtcMillis()
    val endMs = if (initialStart.isAfter(initialEnd)) initialStart.toUtcMillis() else initialEnd.toUtcMillis()

    val rangeState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = startMs,
        initialSelectedEndDateMillis = endMs
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val s = rangeState.selectedStartDateMillis?.toUtcLocalDate() ?: initialStart
                    val e = rangeState.selectedEndDateMillis?.toUtcLocalDate() ?: s
                    if (e.isBefore(s)) onSelect(e, s) else onSelect(s, e)
                },
                enabled = rangeState.selectedStartDateMillis != null
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DateRangePicker(
            state = rangeState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            showModeToggle = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
        )
    }
}
