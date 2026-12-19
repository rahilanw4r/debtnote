package com.bootscreen.debtnote.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.InitialsAvatar
import com.bootscreen.debtnote.core.designsystem.tabular
import com.bootscreen.debtnote.core.money.Money
import com.bootscreen.debtnote.core.money.MoneyFormatter
import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.domain.model.BuildDashboard
import com.bootscreen.debtnote.feature.ledger.LedgerViewModel
import com.bootscreen.debtnote.feature.ledger.LoanDetailsDialog
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    onOpenBorrowed: () -> Unit,
    onOpenLent: () -> Unit,
    viewModel: LedgerViewModel = hiltViewModel()
) {
    var showThirtyDays by rememberSaveable { mutableStateOf(false) }
    var selectedLoan by remember { mutableStateOf<LoanEntity?>(null) }
    val security by viewModel.securitySettingsFlow.collectAsState()
    val hideAmounts = security.hideDashboardAmounts
    val loans by viewModel.loans.collectAsState()
    val paymentTotals by viewModel.paymentTotals.collectAsState()
    val summary = remember(loans, paymentTotals, viewModel.today, showThirtyDays) {
        BuildDashboard.calculate(
            loans = loans,
            paymentTotals = paymentTotals,
            today = viewModel.today,
            upcomingDays = if (showThirtyDays) 30 else 7,
            upcomingLimit = if (showThirtyDays) 50 else 5
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Your money, at a glance",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "A clear picture of what you owe and what is owed to you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    viewModel.saveSecuritySettings(
                        appLock = security.appLockEnabled,
                        hideAmounts = !hideAmounts,
                        secureRecents = security.secureRecents
                    )
                }) {
                    Icon(
                        imageVector = if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (hideAmounts) "Show amounts" else "Hide amounts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryTile(
                    title = "You owe",
                    amount = summary.borrowedOutstandingMinor,
                    supporting = "Borrowed outstanding",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBorrowed,
                    hideAmounts = hideAmounts
                )
                SummaryTile(
                    title = "You're owed",
                    amount = summary.lentOutstandingMinor,
                    supporting = "Lent outstanding",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLent,
                    hideAmounts = hideAmounts
                )
            }
        }

        if (security.showNetPosition) item {
            DebtNoteCard(cornerRadius = 20.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Net position",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        val netColor = when {
                            summary.netPositionMinor > 0L -> MaterialTheme.colorScheme.secondary
                            summary.netPositionMinor < 0L -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Text(
                            text = if (hideAmounts) "••••••" else formatNet(summary.netPositionMinor),
                            style = MaterialTheme.typography.titleLarge.tabular,
                            fontWeight = FontWeight.Bold,
                            color = netColor
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OverviewRow("Total borrowed", summary.borrowedPrincipalMinor, hideAmounts)
                    OverviewRow("Total lent", summary.lentPrincipalMinor, hideAmounts)
                    if (summary.overdueCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Overdue",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        "${summary.overdueCount} ${if (summary.overdueCount == 1) "entry" else "entries"} · ${displayMoney(summary.overdueOutstandingMinor, hideAmounts)}",
                                        style = MaterialTheme.typography.bodyMedium.tabular,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                TextButton(onClick = onOpenBorrowed) { Text("Review") }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                "No overdue entries right now.",
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Upcoming repayments",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (showThirtyDays) "Due today or within 30 days" else "Due today or within 7 days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { showThirtyDays = !showThirtyDays }) {
                    Text(if (showThirtyDays) "Show 7 days" else "Show 30 days")
                }
            }
        }

        if (summary.upcoming.isEmpty()) {
            item {
                DebtNoteCard(cornerRadius = 18.dp) {
                    Text(
                        if (showThirtyDays) "Nothing due in the next 30 days." else "Nothing due in the next 7 days.",
                        Modifier.fillMaxWidth().padding(18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(summary.upcoming, key = { it.loan.id }) { entry ->
                val isBorrowed = entry.loan.type == LoanType.BORROWED
                val accent = if (isBorrowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                DebtNoteCard(
                    cornerRadius = 18.dp,
                    onClick = { selectedLoan = entry.loan }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialsAvatar(name = entry.loan.counterpartyName, accentColor = accent, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                entry.loan.counterpartyName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                (if (isBorrowed) "You pay" else "You receive") +
                                    " · " + entry.nextDueDate.format(DateTimeFormatter.ofPattern("d MMM")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            displayMoney(entry.nextDueAmountMinor, hideAmounts),
                            style = MaterialTheme.typography.titleMedium.tabular,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onOpenBorrowed,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Add borrowed") }
                OutlinedButton(
                    onClick = onOpenLent,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Add lent") }
            }
        }
    }

    selectedLoan?.let { loan ->
        LoanDetailsDialog(loan = loan, viewModel = viewModel, today = viewModel.today) {
            selectedLoan = null
        }
    }
}

@Composable
private fun SummaryTile(
    title: String,
    amount: Long,
    supporting: String,
    accentColor: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    hideAmounts: Boolean
) {
    DebtNoteCard(modifier = modifier, onClick = onClick, cornerRadius = 20.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(modifier = Modifier.size(8.dp), shape = RoundedCornerShape(50), color = accentColor) {}
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                displayMoney(amount, hideAmounts),
                style = MaterialTheme.typography.titleLarge.tabular,
                fontWeight = FontWeight.Bold
            )
            Text(supporting, style = MaterialTheme.typography.labelMedium, color = accentColor)
        }
    }
}

@Composable
private fun OverviewRow(label: String, amount: Long, hideAmounts: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(displayMoney(amount, hideAmounts), style = MaterialTheme.typography.bodyMedium.tabular, fontWeight = FontWeight.Medium)
    }
}

private fun formatNet(netMinor: Long): String {
    val formatted = MoneyFormatter.format(Money(kotlin.math.abs(netMinor)))
    return when {
        netMinor > 0L -> "+$formatted"
        netMinor < 0L -> "-$formatted"
        else -> formatted
    }
}

private fun displayMoney(amount: Long, hidden: Boolean): String =
    if (hidden) "••••••" else MoneyFormatter.format(Money(amount))
