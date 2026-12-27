package com.bootscreen.debtnote.feature.calendar

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.debtnote.core.designsystem.AppFooter
import com.bootscreen.debtnote.core.designsystem.CalendarBuddyIllustration
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.LocalDebtNoteAccents
import com.bootscreen.debtnote.core.designsystem.PillPrimaryButton
import com.bootscreen.debtnote.core.designsystem.PillSegmentedControl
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "See what is due and when.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PillSegmentedControl(
                options = listOf("Month", "Timeline", "Schedule"),
                selectedIndex = mode.ordinal,
                onSelect = { mode = CalendarMode.entries[it] }
            )
        }

        when (mode) {
            CalendarMode.MONTH -> {
                val selectedEntries = CalendarSchedule.entriesForDate(entries, selectedDate)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        MonthView(
                            month = visibleMonth,
                            today = today,
                            selectedDate = selectedDate,
                            entries = entries,
                            onPrevious = {
                                visibleMonth = visibleMonth.minusMonths(1)
                            },
                            onNext = {
                                visibleMonth = visibleMonth.plusMonths(1)
                            },
                            onSelectDate = { selectedDate = it }
                        )
                    }
                    item {
                        Text(
                            selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    if (selectedEntries.isEmpty()) {
                        item {
                            DebtNoteCard(cornerRadius = 24.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CalendarBuddyIllustration(size = 72.dp)
                                    Text(
                                        "No repayments due",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "Enjoy a quiet day.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            selectedEntries,
                            key = { index, entry -> "month_${entry.loan.id}_${entry.dueDate}_$index" }
                        ) { _, entry ->
                            ScheduleEntryCard(entry, onClick = { details = entry })
                        }
                    }
                    item { AppFooter() }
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
    val accents = LocalDebtNoteAccents.current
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
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        savedBanner?.let { banner ->
            DebtNoteCard(
                cornerRadius = 20.dp,
                containerColor = accents.mintContainer
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        banner,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.mint,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { savedBanner = null }) { Text("Dismiss") }
                }
            }
        }

        DebtNoteCard(cornerRadius = 24.dp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Notification access", style = MaterialTheme.typography.titleMedium)
                val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                Text(
                    if (enabled) "Notifications are enabled." else "Notifications are blocked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!enabled) {
                    PillPrimaryButton(
                        text = "Enable notifications",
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
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    )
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

        DebtNoteCard(cornerRadius = 24.dp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Default schedule", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Choose any combination from 0 to 30 days before the due date.",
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
                            label = { Text(if (day == 0) "Due date" else "${day}d") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = accents.pill,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Time (24-hour HH:MM)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
                Text("Overdue nudges", style = MaterialTheme.typography.titleSmall)
                listOf(null, 1, 2, 7).forEach { interval ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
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
                            },
                            style = MaterialTheme.typography.bodyMedium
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
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { hideSensitive = !hideSensitive },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(hideSensitive, { hideSensitive = it })
                    Text("Hide names and amounts on the lock screen", style = MaterialTheme.typography.bodyMedium)
                }
                PillPrimaryButton(
                    text = "Save schedule",
                    onClick = {
                        parseTime(time)?.let {
                            viewModel.saveGlobalReminderSettings(selectedDays, it, overdueEveryDays, hideSensitive)
                            savedBanner = "Default schedule saved."
                        }
                    },
                    enabled = selectedDays.isNotEmpty() && parseTime(time) != null,
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp
                )
            }
        }
        AppFooter()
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
    val accents = LocalDebtNoteAccents.current
    DebtNoteCard(cornerRadius = 26.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onPrevious,
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = accents.pill,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month", modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Surface(
                    onClick = onNext,
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = accents.pill,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month", modifier = Modifier.size(18.dp))
                    }
                }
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
                                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            CircleShape
                                        )
                                        .then(
                                            if (isToday && !selected) {
                                                Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f), CircleShape)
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
                                        style = MaterialTheme.typography.bodySmall.tabular,
                                        fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(5.dp)) {
                                        if (hasBorrowed) Box(Modifier.size(4.5.dp).background(if (selected) MaterialTheme.colorScheme.onPrimary else accents.orange, CircleShape))
                                        if (hasLent) Box(Modifier.size(4.5.dp).background(if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f) else accents.lavender, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(accents.orange, "You pay")
                LegendDot(accents.lavender, "You receive")
            }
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TimelineGroup.entries.forEach { group ->
            val groupEntries = groups[group].orEmpty()
            if (groupEntries.isNotEmpty()) {
                item(key = "header_${group.name}") {
                    Text(
                        group.title,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                itemsIndexed(
                    groupEntries,
                    key = { index, entry -> "timeline_${group.name}_${entry.loan.id}_${entry.dueDate}_$index" }
                ) { _, entry ->
                    ScheduleEntryCard(entry, onClick = { onSelect(entry) })
                }
            }
        }
        if (entries.isEmpty()) {
            item {
                DebtNoteCard(cornerRadius = 26.dp) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CalendarBuddyIllustration(size = 84.dp)
                        Text("No unpaid repayments", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Your schedule is completely clear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { AppFooter() }
    }
}

@Composable
private fun ScheduleEntryCard(entry: ScheduledLoan, onClick: () -> Unit) {
    val accents = LocalDebtNoteAccents.current
    val isBorrowed = entry.loan.type == LoanType.BORROWED
    DebtNoteCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        cornerRadius = 22.dp
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .background(
                        if (isBorrowed) accents.orange else accents.lavender,
                        CircleShape
                    )
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    entry.loan.counterpartyName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1
                )
                Text(
                    (if (isBorrowed) "You pay" else "You receive") + " · " +
                        entry.dueDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                MoneyFormatter.format(Money(entry.outstandingMinor)),
                style = MaterialTheme.typography.titleMedium.tabular,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
