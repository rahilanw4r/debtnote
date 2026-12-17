package com.bootscreen.debtnote.feature.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.ReminderMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoanReminderSettingsDialog(loan: LoanEntity, viewModel: LedgerViewModel, onDismiss: () -> Unit) {
    val allRules by viewModel.reminderRulesFlow.collectAsState()
    val global = allRules.filter { it.loanId == null && it.enabled }
    val custom = allRules.filter { it.loanId == loan.id && it.enabled }
    var mode by remember(loan.id) { mutableStateOf(loan.reminderMode) }
    var days by remember(loan.id, custom) {
        mutableStateOf(
            custom.map { it.daysBefore }.toSet().ifEmpty {
                global.map { it.daysBefore }.toSet().ifEmpty { setOf(3, 1, 0) }
            }
        )
    }
    var time by remember(loan.id, custom, global) {
        val minute = custom.firstOrNull()?.minuteOfDay ?: global.firstOrNull()?.minuteOfDay ?: 540
        mutableStateOf("%02d:%02d".format(minute / 60, minute % 60))
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder settings") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(ReminderMode.DEFAULT, ReminderMode.CUSTOM, ReminderMode.OFF).forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { mode = option; error = null },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == option, onClick = { mode = option; error = null })
                        Text(
                            when (option) {
                                ReminderMode.DEFAULT -> "Use default schedule"
                                ReminderMode.CUSTOM -> "Custom schedule"
                                ReminderMode.OFF -> "Reminders off"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (mode == ReminderMode.CUSTOM) {
                    Text("Days before due date", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (0..30).forEach { day ->
                            FilterChip(
                                selected = day in days,
                                onClick = { days = if (day in days) days - day else days + day; error = null },
                                label = { Text(if (day == 0) "Due date" else "${day}d") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Time (24h HH:MM)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minute = parseTime(time)
                when {
                    mode == ReminderMode.CUSTOM && days.isEmpty() -> error = "Select at least one reminder day."
                    mode == ReminderMode.CUSTOM && minute == null -> error = "Enter a valid time such as 09:00."
                    else -> {
                        viewModel.updateReminderSettings(loan, mode, days, minute ?: 540)
                        onDismiss()
                    }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun parseTime(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}
