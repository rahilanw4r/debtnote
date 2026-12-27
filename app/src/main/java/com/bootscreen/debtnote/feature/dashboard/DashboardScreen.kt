package com.bootscreen.debtnote.feature.dashboard

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bootscreen.debtnote.core.designsystem.AppFooter
import com.bootscreen.debtnote.core.designsystem.CoinBuddyIllustration
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.IconTile
import com.bootscreen.debtnote.core.designsystem.InitialsAvatar
import com.bootscreen.debtnote.core.designsystem.LocalDebtNoteAccents
import com.bootscreen.debtnote.core.designsystem.PillPrimaryButton
import com.bootscreen.debtnote.core.designsystem.PillSecondaryButton
import com.bootscreen.debtnote.core.designsystem.PillSegmentedControl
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
    onQuickAddBorrowed: () -> Unit = onOpenBorrowed,
    onQuickAddLent: () -> Unit = onOpenLent,
    viewModel: LedgerViewModel = hiltViewModel()
) {
    val accents = LocalDebtNoteAccents.current
    var showThirtyDays by rememberSaveable { mutableStateOf(false) }
    var selectedLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val security by viewModel.securitySettingsFlow.collectAsState()
    val backupStatus by viewModel.backupStatus.collectAsState()
    val hideAmounts = security.hideDashboardAmounts
    val loans by viewModel.loans.collectAsState()
    val paymentTotals by viewModel.paymentTotals.collectAsState()
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.exportEncryptedBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (loans.isEmpty()) viewModel.importEncryptedBackup(uri)
            else pendingImport = uri
        }
    }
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero welcome card with ultra-bold figure and cute coin buddy
        item {
            DebtNoteCard(cornerRadius = 28.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Money at a glance",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (hideAmounts) "••••••" else MoneyFormatter.format(Money(summary.borrowedOutstandingMinor)),
                                style = MaterialTheme.typography.displaySmall.tabular,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Total you owe",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Only show eye toggle when masking is OFF; when enabled in Settings, keep it hidden.
                            if (!hideAmounts) {
                                Surface(
                                    onClick = {
                                        viewModel.saveSecuritySettings(
                                            appLock = security.appLockEnabled,
                                            hideAmounts = true,
                                            secureRecents = security.secureRecents
                                        )
                                    },
                                    modifier = Modifier.size(38.dp),
                                    shape = CircleShape,
                                    color = accents.pill,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Visibility,
                                            contentDescription = "Hide amounts",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            CoinBuddyIllustration(size = 54.dp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PillPrimaryButton(
                            text = "Add borrowed",
                            onClick = onQuickAddBorrowed,
                            modifier = Modifier.weight(1.15f),
                            height = 48.dp
                        )
                        PillSecondaryButton(
                            text = "Add lent",
                            onClick = onQuickAddLent,
                            modifier = Modifier.weight(0.9f),
                            height = 48.dp
                        )
                    }
                }
            }
        }

        // Split summary tiles
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryTile(
                    title = "You owe",
                    amount = summary.borrowedOutstandingMinor,
                    supporting = "Borrowed",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accentColor = accents.orange,
                    accentBg = accents.orangeContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBorrowed,
                    hideAmounts = hideAmounts
                )
                SummaryTile(
                    title = "You're owed",
                    amount = summary.lentOutstandingMinor,
                    supporting = "Lent",
                    icon = Icons.Outlined.Savings,
                    accentColor = accents.lavender,
                    accentBg = accents.lavenderContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLent,
                    hideAmounts = hideAmounts
                )
            }
        }

        // Overdue banner (shown only when there are overdue entries)
        if (summary.overdueCount > 0) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Overdue",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                "${summary.overdueCount} ${if (summary.overdueCount == 1) "entry" else "entries"} · ${displayMoney(summary.overdueOutstandingMinor, hideAmounts)}",
                                style = MaterialTheme.typography.bodySmall.tabular,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        TextButton(onClick = onOpenBorrowed) {
                            Text("Review", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        // Upcoming section header with pill segmented toggle
        item {
            Column(
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Upcoming",
                    style = MaterialTheme.typography.titleLarge
                )
                PillSegmentedControl(
                    options = listOf("Next 7 days", "Next 30 days"),
                    selectedIndex = if (showThirtyDays) 1 else 0,
                    onSelect = { showThirtyDays = it == 1 }
                )
            }
        }

        if (summary.upcoming.isEmpty()) {
            item {
                DebtNoteCard(cornerRadius = 26.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CoinBuddyIllustration(size = 76.dp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "All clear!",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (showThirtyDays) "Nothing due in the next 30 days." else "Nothing due in the next 7 days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                summary.upcoming,
                key = { index, entry -> "upcoming_${entry.loan.id}_${entry.nextDueDate}_$index" }
            ) { _, entry ->
                val isBorrowed = entry.loan.type == LoanType.BORROWED
                val accent = if (isBorrowed) accents.orange else accents.lavender
                DebtNoteCard(
                    cornerRadius = 22.dp,
                    onClick = { selectedLoan = entry.loan }
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialsAvatar(name = entry.loan.counterpartyName, accentColor = accent, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                entry.loan.counterpartyName,
                                style = MaterialTheme.typography.titleSmall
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
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            DebtNoteCard(
                cornerRadius = 24.dp,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconTile(
                            icon = Icons.Outlined.Lock,
                            tint = accents.lavender,
                            containerColor = accents.lavenderContainer,
                            size = 38.dp,
                            iconSize = 18.dp,
                            cornerRadius = 12.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Encrypted backup", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (loans.isEmpty()) {
                                    "Restore a saved backup or export your file."
                                } else {
                                    "Keep an offline copy of your entries."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PillPrimaryButton(
                            text = if (loans.isEmpty()) "Restore backup" else "Export backup",
                            onClick = {
                                if (loans.isEmpty()) {
                                    importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                } else {
                                    exportLauncher.launch("DebtNote-backup.debtnote")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        PillSecondaryButton(
                            text = if (loans.isEmpty()) "Export" else "Restore",
                            onClick = {
                                if (loans.isEmpty()) {
                                    exportLauncher.launch("DebtNote-backup.debtnote")
                                } else {
                                    importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                }
                            },
                            modifier = Modifier.weight(0.75f),
                            height = 44.dp
                        )
                    }
                    if (backupStatus != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = backupStatus!!,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = viewModel::clearBackupStatus) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }

        item { AppFooter() }
    }

    if (pendingImport != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace existing data?") },
            text = {
                Text("Restoring this backup replaces all current borrowed and lent entries, payments and reminder rules. Export a backup of your current data first if you may need it.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport?.let { viewModel.importEncryptedBackup(it) }
                    pendingImport = null
                }) { Text("Replace and restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Cancel") }
            }
        )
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
    icon: ImageVector,
    accentColor: Color,
    accentBg: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    hideAmounts: Boolean
) {
    DebtNoteCard(modifier = modifier, onClick = onClick, cornerRadius = 24.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconTile(
                icon = icon,
                tint = accentColor,
                containerColor = accentBg,
                size = 38.dp,
                iconSize = 18.dp,
                cornerRadius = 12.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    displayMoney(amount, hideAmounts),
                    style = MaterialTheme.typography.titleLarge.tabular,
                    maxLines = 1
                )
                Text(
                    supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OverviewRow(label: String, amount: Long, hideAmounts: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            displayMoney(amount, hideAmounts),
            style = MaterialTheme.typography.bodyMedium.tabular,
            fontWeight = FontWeight.SemiBold
        )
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
