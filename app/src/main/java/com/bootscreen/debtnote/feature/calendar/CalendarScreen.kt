package com.bootscreen.debtnote.feature.calendar

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.tabular
import com.bootscreen.debtnote.core.money.Money
import com.bootscreen.debtnote.core.money.MoneyFormatter
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.domain.model.CalendarSchedule
import com.bootscreen.debtnote.domain.model.ScheduledLoan
import com.bootscreen.debtnote.domain.model.TimelineGroup
import com.bootscreen.debtnote.feature.ledger.LedgerViewModel
import com.bootscreen.debtnote.feature.ledger.LoanDetailsDialog
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private enum class CalendarMode { MONTH, TIMELINE, SCHEDULE }

@Composable
fun CalendarScreen(viewModel: LedgerViewModel = hiltViewModel()) {
    val loans by viewModel.loans.collectAsState()
    val paymentTotals by viewModel.paymentTotals.collectAsState()
    val today = viewModel.today
    val entries = remember(loans, paymentTotals) {
        CalendarSchedule.activeEntries(loans, paymentTotals)
    }
    var mode by remember { mutableStateOf(CalendarMode.MONTH) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    var details by remember { mutableStateOf<ScheduledLoan?>(null) }

    Column(Modifier.fillMaxSize()) {
        Text(
            "See what is due and when.",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PrimaryTabRow(
            selectedTabIndex = mode.ordinal,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Tab(selected = mode == CalendarMode.MONTH, onClick = { mode = CalendarMode.MONTH }, text = { Text("Month") })
            Tab(selected = mode == CalendarMode.TIMELINE, onClick = { mode = CalendarMode.TIMELINE }, text = { Text("Timeline") })
            Tab(selected = mode == CalendarMode.SCHEDULE, onClick = { mode = CalendarMode.SCHEDULE }, text = { Text("Schedule") })
        }
        when (mode) {
            CalendarMode.MONTH -> {
                MonthView(
                    month = visibleMonth,
                    today = today,
                    selectedDate = selectedDate,
                    entries = entries,
                    onPrevious = {
                        val month = visibleMonth.minusMonths(1)
                        visibleMonth = month
                        selectedDate = month.atDay(minOf(selectedDate.dayOfMonth, month.lengthOfMonth()))
                    },
                    onNext = {
                        val month = visibleMonth.plusMonths(1)
                        visibleMonth = month
                        selectedDate = month.atDay(minOf(selectedDate.dayOfMonth, month.lengthOfMonth()))
                    },
                    onSelectDate = { selectedDate = it }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val selectedEntries = CalendarSchedule.entriesForDate(entries, selectedDate)
                Column(Modifier.weight(1f)) {
                    Text(
                        selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selectedEntries.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
                            Text("No repayments due on this day.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(selectedEntries, key = { it.loan.id }) { entry ->
                                ScheduleEntryCard(entry, onClick = { details = entry })
                            }
                        }
                    }
                }
            }
            CalendarMode.TIMELINE -> {
                TimelineView(
                    entries = entries,
                    today = today,
                    onSelect = { details = it },
                    modifier = Modifier.weight(1f)
                )
            }
            CalendarMode.SCHEDULE -> {
                DefaultScheduleTab(
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    details?.let { entry ->
        LoanDetailsDialog(entry.loan, viewModel, today) { details = null }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DefaultScheduleTab(
    viewModel: LedgerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rules by viewModel.reminderRulesFlow.collectAsState()
    val reminderSettings by viewModel.reminderSettingsFlow.collectAsState()
    val global = rules.filter { it.loanId == null && it.enabled }
    var selectedDays by remember(global) {
        mutableStateOf(global.map { it.daysBefore }.toSet().ifEmpty { setOf(3, 1, 0) })
    }
    var time by remember(global) {
        mutableStateOf(global.firstOrNull()?.minuteOfDay?.let(::formatTime) ?: "09:00")
    }
    var overdueEveryDays by remember(reminderSettings) { mutableStateOf(reminderSettings.overdueEveryDays) }
    var hideSensitive by remember(reminderSettings) { mutableStateOf(reminderSettings.hideSensitiveOnLockScreen) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        savedBanner?.let { banner ->
            DebtNoteCard(
                cornerRadius = 14.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        banner,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(onClick = { savedBanner = null }) { Text("Dismiss") }
                }
            }
        }

        DebtNoteCard {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Notification access", style = MaterialTheme.typography.titleMedium)
                val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                Text(if (enabled) "Notifications are enabled." else "Notifications are blocked.")
                if (!enabled) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Enable notifications") }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val exact = context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
                    Text(
                        if (exact) "Exact alarms are allowed." else "Exact alarms are unavailable. DebtNote will fall back to inexact alarms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!exact) {
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }) { Text("Allow exact alarms") }
                    }
                }
            }
        }

        DebtNoteCard {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Default schedule", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Choose any combination from 0 to 30 days before the due date. The default is 3 days, 1 day and the due date at 9:00 AM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (0..30).forEach { day ->
                        FilterChip(
                            selected = day in selectedDays,
                            onClick = { selectedDays = if (day in selectedDays) selectedDays - day else selectedDays + day },
                            label = { Text(if (day == 0) "Due date" else "${day}d") }
                        )
                    }
                }
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Time (24-hour HH:MM)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Text("Overdue nudges", style = MaterialTheme.typography.titleSmall)
                listOf(null, 1, 2, 7).forEach { interval ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { overdueEveryDays = interval },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = overdueEveryDays == interval,
                            onClick = { overdueEveryDays = interval }
                        )
                        Text(
                            when (interval) {
                                null -> "Off"
                                1 -> "Every day"
                                2 -> "Every 2 days"
                                else -> "Weekly"
                            }
                        )
                    }
                }
                Text(
                    "Nudges stop after 14 reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { hideSensitive = !hideSensitive },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(hideSensitive, { hideSensitive = it })
                    Text("Hide names and amounts on the lock screen")
                }
                Button(
                    onClick = {
                        parseTime(time)?.let {
                            viewModel.saveGlobalReminderSettings(selectedDays, it, overdueEveryDays, hideSensitive)
                            savedBanner = "Default schedule saved."
                        }
                    },
                    enabled = selectedDays.isNotEmpty() && parseTime(time) != null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save schedule") }
            }
        }
    }
}

private fun formatTime(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

private fun parseTime(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}

@Composable
private fun MonthView(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    entries: List<ScheduledLoan>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) { Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month") }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onNext) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month") }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                Box(Modifier.weight(1f).height(26.dp), contentAlignment = Alignment.Center) {
                    Text(day, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        CalendarSchedule.monthCells(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            val selected = date == selectedDate
                            val isToday = date == today
                            val hasBorrowed = CalendarSchedule.hasTypeOnDate(entries, date, LoanType.BORROWED)
                            val hasLent = CalendarSchedule.hasTypeOnDate(entries, date, LoanType.LENT)
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        CircleShape
                                    )
                                    .then(
                                        if (isToday && !selected) {
                                            Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .semantics {
                                        contentDescription = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")) +
                                            if (selected) ", selected" else ""
                                    }
                                    .clickable { onSelectDate(date) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodyMedium.tabular,
                                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(6.dp)) {
                                    if (hasBorrowed) Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                                    if (hasLent) Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(MaterialTheme.colorScheme.primary, "You pay")
            LegendDot(MaterialTheme.colorScheme.secondary, "You receive")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TimelineView(
    entries: List<ScheduledLoan>,
    today: LocalDate,
    onSelect: (ScheduledLoan) -> Unit,
    modifier: Modifier = Modifier
) {
    val groups = CalendarSchedule.timelineGroups(entries, today)
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TimelineGroup.entries.forEach { group ->
            val groupEntries = groups[group].orEmpty()
            if (groupEntries.isNotEmpty()) {
                item(key = "header_${group.name}") {
                    Text(
                        group.title,
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(groupEntries, key = { it.loan.id }) { entry ->
                    ScheduleEntryCard(entry, onClick = { onSelect(entry) })
                }
            }
        }
        if (entries.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                    Text("No unpaid repayments to show.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ScheduleEntryCard(entry: ScheduledLoan, onClick: () -> Unit) {
    val isBorrowed = entry.loan.type == LoanType.BORROWED
    DebtNoteCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        cornerRadius = 16.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(8.dp).background(
                    if (isBorrowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    CircleShape
                )
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    entry.loan.counterpartyName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    (if (isBorrowed) "You pay" else "You receive") + " · " +
                        entry.loan.dueDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                MoneyFormatter.format(Money(entry.outstandingMinor)),
                style = MaterialTheme.typography.titleSmall.tabular,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
