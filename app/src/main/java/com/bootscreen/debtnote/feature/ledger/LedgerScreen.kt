package com.bootscreen.debtnote.feature.ledger

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.shape.CircleShape
import com.bootscreen.debtnote.core.designsystem.AppFooter
import com.bootscreen.debtnote.core.designsystem.DebtNoteCard
import com.bootscreen.debtnote.core.designsystem.EmptyLedgerIllustration
import com.bootscreen.debtnote.core.designsystem.InitialsAvatar
import com.bootscreen.debtnote.core.designsystem.LocalDebtNoteAccents
import com.bootscreen.debtnote.core.designsystem.PillPrimaryButton
import com.bootscreen.debtnote.core.designsystem.PillSecondaryButton
import com.bootscreen.debtnote.core.designsystem.StatusPill
import com.bootscreen.debtnote.core.designsystem.tabular
import com.bootscreen.debtnote.core.money.Money
import com.bootscreen.debtnote.core.money.MoneyFormatter
import com.bootscreen.debtnote.core.receipt.PaymentReceiptGenerator
import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentEntity
import com.bootscreen.debtnote.domain.model.ComputeLoanStatus
import com.bootscreen.debtnote.domain.model.LoanStatus
import com.bootscreen.debtnote.domain.model.RepaymentSchedule
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LoanSort { DUE_DATE, AMOUNT, NAME }
private enum class StatusFilter { ALL, UPCOMING, DUE_TODAY, OVERDUE, PARTIALLY_PAID, PAID }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    initialType: LoanType = LoanType.BORROWED,
    showTypeTabs: Boolean = true,
    openAddTrigger: Int = 0,
    onAddTriggerConsumed: () -> Unit = {},
    prefillNote: String? = null,
    onConsumePrefill: () -> Unit = {},
    viewModel: LedgerViewModel = hiltViewModel()
) {
    val accents = LocalDebtNoteAccents.current
    val loans by viewModel.loans.collectAsState()
    val paymentTotals by viewModel.paymentTotals.collectAsState()
    val paidByLoan = remember(paymentTotals) { paymentTotals.associate { it.loanId to it.paidMinor } }
    var selectedType by rememberSaveable { mutableStateOf(initialType) }
    var search by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(LoanSort.DUE_DATE) }
    var filter by rememberSaveable { mutableStateOf(StatusFilter.ALL) }
    var hidePaid by rememberSaveable { mutableStateOf(true) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LoanEntity?>(null) }
    var deleting by remember { mutableStateOf<LoanEntity?>(null) }
    var details by remember { mutableStateOf<LoanEntity?>(null) }
    var formPrefillNote by remember { mutableStateOf<String?>(null) }
    val today = viewModel.today

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger > 0) {
            editing = null
            formPrefillNote = prefillNote
            if (prefillNote != null) onConsumePrefill()
            onAddTriggerConsumed()
            showForm = true
        }
    }

    val visibleLoans = remember(loans, paymentTotals, selectedType, search, sort, filter, hidePaid, today) {
        val filtered = loans.asSequence()
            .filter { it.type == selectedType }
            .filter { it.counterpartyName.contains(search.trim(), ignoreCase = true) }
            .map { loan ->
                val paid = paidByLoan[loan.id] ?: 0L
                loan to ComputeLoanStatus.calculate(loan.totalDueMinor, paid, RepaymentSchedule.nextDueDate(loan, paid), today)
            }
            .filter { (_, snapshot) ->
                (!hidePaid || snapshot.status != LoanStatus.PAID) &&
                    (filter == StatusFilter.ALL || snapshot.status.name == filter.name)
            }
        when (sort) {
            LoanSort.DUE_DATE -> filtered.sortedBy { pair -> RepaymentSchedule.nextDueDate(pair.first, paymentTotals.firstOrNull { it.loanId == pair.first.id }?.paidMinor ?: 0L) }
            LoanSort.AMOUNT -> filtered.sortedByDescending { it.first.totalDueMinor }
            LoanSort.NAME -> filtered.sortedBy { it.first.counterpartyName.lowercase() }
        }.toList()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (showTypeTabs) {
                PrimaryTabRow(selectedTabIndex = if (selectedType == LoanType.BORROWED) 0 else 1) {
                    Tab(
                        selected = selectedType == LoanType.BORROWED,
                        onClick = { selectedType = LoanType.BORROWED },
                        text = { Text("Money Borrowed") }
                    )
                    Tab(
                        selected = selectedType == LoanType.LENT,
                        onClick = { selectedType = LoanType.LENT },
                        text = { Text("Money Lent") }
                    )
                }
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                placeholder = {
                    Text(
                        "Search by name",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterMenu(filter = filter, onSelect = { filter = it })
                SortMenu(sort = sort, onSelect = { sort = it })
                Surface(
                    onClick = { hidePaid = !hidePaid },
                    shape = CircleShape,
                    color = accents.pill,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = if (hidePaid) "Show paid" else "Hide paid",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            if (visibleLoans.isEmpty()) {
                EmptyLedger(
                    type = selectedType,
                    hasSearch = search.isNotBlank(),
                    hasEntries = loans.any { it.type == selectedType },
                    onAdd = {
                        editing = null
                        formPrefillNote = null
                        showForm = true
                    },
                    onClearFilters = {
                        search = ""
                        filter = StatusFilter.ALL
                        hidePaid = false
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(visibleLoans, key = { it.first.id }) { (loan, snapshot) ->
                        LoanCard(
                            loan = loan,
                            status = snapshot.status,
                            outstanding = snapshot.outstandingMinor,
                            nextDueAmount = RepaymentSchedule.nextInstallment(loan, paymentTotals.firstOrNull { it.loanId == loan.id }?.paidMinor ?: 0L)?.remainingMinor ?: 0L,
                            progress = snapshot.progress,
                            today = today,
                            dueDate = RepaymentSchedule.nextDueDate(loan, paymentTotals.firstOrNull { it.loanId == loan.id }?.paidMinor ?: 0L),
                            onDetails = { details = loan },
                            onEdit = { editing = loan; formPrefillNote = null; showForm = true },
                            onDelete = { deleting = loan }
                        )
                    }
                    item { AppFooter() }
                }
            }
        }
    }

    if (showForm) {
        LoanFormDialog(
            type = selectedType,
            existing = editing,
            today = today,
            paidMinor = editing?.id?.let(paidByLoan::get) ?: 0L,
            initialNotes = formPrefillNote,
            onDismiss = { showForm = false; editing = null; formPrefillNote = null },
            onSave = { name, principal, total, chargesLabel, start, due, notes, count, firstDue ->
                viewModel.save(editing, selectedType, name, principal, total, chargesLabel, start, due, notes, count, firstDue)
                showForm = false
                editing = null
                formPrefillNote = null
            }
        )
    }

    details?.let { loan ->
        LoanDetailsDialog(
            loan = loan,
            viewModel = viewModel,
            today = today,
            onEditLoan = {
                details = null
                editing = loan
                showForm = true
            },
            onDeleteLoan = {
                details = null
                deleting = loan
            },
            onDismiss = { details = null }
        )
    }

    deleting?.let { loan ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this entry?") },
            text = { Text("This permanently removes ${loan.counterpartyName} from this ledger.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(loan.id); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FilterMenu(filter: StatusFilter, onSelect: (StatusFilter) -> Unit) {
    val accents = LocalDebtNoteAccents.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(filter.label()) },
            shape = CircleShape,
            colors = AssistChipDefaults.assistChipColors(
                containerColor = accents.pill,
                labelColor = MaterialTheme.colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            StatusFilter.entries.forEach { item ->
                DropdownMenuItem(text = { Text(item.label()) }, onClick = { onSelect(item); expanded = false })
            }
        }
    }
}

@Composable
private fun SortMenu(sort: LoanSort, onSelect: (LoanSort) -> Unit) {
    val accents = LocalDebtNoteAccents.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { expanded = true },
            label = { Text("Sort: " + sort.label()) },
            shape = CircleShape,
            colors = AssistChipDefaults.assistChipColors(
                containerColor = accents.pill,
                labelColor = MaterialTheme.colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LoanSort.entries.forEach { item ->
                DropdownMenuItem(text = { Text(item.label()) }, onClick = { onSelect(item); expanded = false })
            }
        }
    }
}

@Composable
private fun LoanCard(
    loan: LoanEntity,
    status: LoanStatus,
    outstanding: Long,
    nextDueAmount: Long,
    progress: Float,
    today: LocalDate,
    dueDate: LocalDate,
    onDetails: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalDebtNoteAccents.current
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "repayment-progress")
    val accent = if (loan.type == LoanType.BORROWED) accents.orange else accents.lavender
    var menuExpanded by remember { mutableStateOf(false) }

    DebtNoteCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onDetails,
        cornerRadius = 24.dp
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = loan.counterpartyName, accentColor = accent, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        loan.counterpartyName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (loan.type == LoanType.BORROWED) "Lender" else "Person",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(status)
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "More actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit entry") },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete entry", color = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            Text(
                MoneyFormatter.format(Money(if (loan.installmentCount > 1) nextDueAmount else outstanding)),
                style = MaterialTheme.typography.headlineMedium.tabular,
                fontWeight = FontWeight.ExtraBold
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (loan.installmentCount > 1) "Outstanding ${MoneyFormatter.format(Money(outstanding))}" else "Total ${MoneyFormatter.format(Money(loan.totalDueMinor))}",
                    style = MaterialTheme.typography.bodySmall.tabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    dueLabel(dueDate, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status == LoanStatus.OVERDUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = if (status == LoanStatus.OVERDUE) MaterialTheme.colorScheme.error else accent,
                trackColor = accents.pill,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun EmptyLedger(
    type: LoanType,
    hasSearch: Boolean,
    hasEntries: Boolean,
    onAdd: () -> Unit,
    onClearFilters: () -> Unit
) {
    val accents = LocalDebtNoteAccents.current
    val filteredEmpty = hasEntries && !hasSearch
    val accent = if (type == LoanType.BORROWED) accents.orange else accents.lavender
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        DebtNoteCard(cornerRadius = 28.dp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EmptyLedgerIllustration(accentColor = accent)
                Spacer(Modifier.height(18.dp))
                Text(
                    when {
                        hasSearch -> "No matching entries"
                        filteredEmpty -> "No entries match these filters"
                        type == LoanType.BORROWED -> "Nothing borrowed yet"
                        else -> "No money lent yet"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        hasSearch -> "Try a different name or clear your search."
                        filteredEmpty -> "Change the status filter or show paid entries to see more."
                        type == LoanType.BORROWED -> "Add a loan or amount you need to repay. It stays private on this device."
                        else -> "Keep track of money friends or family need to return."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                if (filteredEmpty) {
                    PillSecondaryButton(
                        text = "Clear filters",
                        onClick = onClearFilters,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (!hasSearch) {
                    PillPrimaryButton(
                        text = "Add your first entry",
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        AppFooter()
    }
}

@Composable
private fun LoanFormDialog(
    type: LoanType,
    existing: LoanEntity?,
    today: LocalDate,
    paidMinor: Long,
    initialNotes: String? = null,
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, String?, LocalDate, LocalDate, String?, Int, LocalDate?) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.counterpartyName.orEmpty()) }
    var principal by remember(existing?.id) { mutableStateOf(existing?.principalMinor?.let(::amountText).orEmpty()) }
    val originalTotalInput = remember(existing?.id) {
        existing?.let { amountText(if (it.installmentCount > 1) it.totalDueMinor / it.installmentCount else it.totalDueMinor) }.orEmpty()
    }
    var total by remember(existing?.id) { mutableStateOf(originalTotalInput) }
    var chargesLabel by remember(existing?.id) { mutableStateOf(existing?.chargesLabel.orEmpty()) }
    var start by remember(existing?.id, today) { mutableStateOf(existing?.startDate?.toString() ?: today.toString()) }
    var due by remember(existing?.id, today) { mutableStateOf((existing?.firstInstallmentDate ?: existing?.dueDate ?: today).toString()) }
    var monthlyRepayment by remember(existing?.id) { mutableStateOf((existing?.installmentCount ?: 1) > 1) }
    var installmentCount by remember(existing?.id) { mutableStateOf((existing?.installmentCount ?: 6).toString()) }
    var notes by remember(existing?.id, initialNotes) { mutableStateOf(existing?.notes ?: initialNotes.orEmpty()) }
    var showMoreDetails by remember(existing?.id, initialNotes) {
        mutableStateOf(!existing?.chargesLabel.isNullOrBlank() || !existing?.notes.isNullOrBlank() || !initialNotes.isNullOrBlank())
    }
    var error by remember { mutableStateOf<String?>(null) }
    var showCalculator by remember { mutableStateOf(false) }
    var calculatorTarget by remember { mutableStateOf("principal") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) {
                    if (type == LoanType.BORROWED) "Add borrowed money" else "Add lent money"
                } else {
                    "Edit entry"
                }
            )
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(if (type == LoanType.BORROWED) "Lender or loan app" else "Person's name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principal,
                    onValueChange = { principal = it; error = null },
                    label = { Text(if (type == LoanType.BORROWED) "Amount borrowed (₹)" else "Amount lent (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { calculatorTarget = "principal"; showCalculator = true }) {
                    Text("Open calculator for this amount")
                }
                OutlinedTextField(
                    value = total,
                    onValueChange = { total = it; error = null },
                    label = { Text(if (monthlyRepayment) "Monthly instalment (₹)" else "Total to be repaid (₹)") },
                    supportingText = {
                        Text(if (monthlyRepayment) "Amount due each month. DebtNote calculates the total across the selected months." else "Leave blank to use the principal amount.")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { calculatorTarget = "total"; showCalculator = true }) {
                    Text("Calculate repayment amount")
                }
                DatePickerField(
                    label = if (type == LoanType.BORROWED) "Borrowing date" else "Date given",
                    date = runCatching { LocalDate.parse(start) }.getOrDefault(today),
                    onDateSelected = { start = it.toString(); error = null }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Monthly instalments", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Split the total into scheduled monthly payments.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = monthlyRepayment,
                        onCheckedChange = { enabled ->
                            monthlyRepayment = enabled
                            error = null
                            if (enabled) {
                                val startDate = runCatching { LocalDate.parse(start) }.getOrDefault(today)
                                val selectedDue = runCatching { LocalDate.parse(due) }.getOrDefault(today)
                                if (!selectedDue.isAfter(startDate)) due = startDate.plusMonths(1).toString()
                            }
                        }
                    )
                }
                if (monthlyRepayment) {
                    OutlinedTextField(
                        value = installmentCount,
                        onValueChange = { installmentCount = it.filter(Char::isDigit).take(2); error = null },
                        label = { Text("Number of monthly instalments") },
                        supportingText = { Text("Choose between 2 and 60 months.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                DatePickerField(
                    label = if (monthlyRepayment) "Instalment due date" else "Repayment due date",
                    date = runCatching { LocalDate.parse(due) }.getOrDefault(today),
                    onDateSelected = { due = it.toString(); error = null }
                )
                if (monthlyRepayment) {
                    val countPreview = installmentCount.toIntOrNull()?.takeIf { it in 2..60 }
                    val monthlyAmount = MoneyFormatter.parse(total)?.minorUnits
                    if (countPreview != null && monthlyAmount != null && monthlyAmount > 0L) {
                        val totalPreview = runCatching { Math.multiplyExact(monthlyAmount, countPreview.toLong()) }.getOrNull()
                        if (totalPreview != null) {
                            Text(
                                "Total repayment: ${MoneyFormatter.format(Money(totalPreview))} across $countPreview months.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                TextButton(onClick = { showMoreDetails = !showMoreDetails }) {
                    Text(if (showMoreDetails) "Hide additional details" else "Add interest, charges or notes")
                }
                if (showMoreDetails) {
                    OutlinedTextField(
                        value = chargesLabel,
                        onValueChange = { chargesLabel = it },
                        label = { Text("Interest / charge label (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val principalValue = MoneyFormatter.parse(principal)?.minorUnits
                val enteredTotal = MoneyFormatter.parse(total.ifBlank { if (monthlyRepayment) "" else principal })?.minorUnits
                val startDate = runCatching { LocalDate.parse(start.trim()) }.getOrNull()
                val firstDueDate = runCatching { LocalDate.parse(due.trim()) }.getOrNull()
                val count = if (monthlyRepayment) installmentCount.toIntOrNull() else 1
                val totalValue = if (monthlyRepayment && existing != null && count == existing.installmentCount && total == originalTotalInput) {
                    existing.totalDueMinor
                } else if (monthlyRepayment && enteredTotal != null && count != null) {
                    runCatching { Math.multiplyExact(enteredTotal, count.toLong()) }.getOrNull()
                } else enteredTotal
                when {
                    name.isBlank() -> error = "Enter a name."
                    principalValue == null || principalValue <= 0L -> error = "Enter a valid amount greater than zero."
                    monthlyRepayment && (count == null || count !in 2..60) -> error = "Choose between 2 and 60 monthly instalments."
                    enteredTotal == null || enteredTotal <= 0L -> error = if (monthlyRepayment) "Enter the monthly instalment amount." else "Enter a valid total repayment."
                    totalValue == null -> error = "Repayment total is too large."
                    totalValue < principalValue -> error = "Total repayment across all instalments must be at least the principal."
                    totalValue < paidMinor -> error = "Total repayment cannot be lower than payments already recorded."
                    startDate == null || firstDueDate == null -> error = "Choose valid dates."
                    firstDueDate.isBefore(startDate) -> error = "First instalment cannot be before the borrowing date."
                    else -> {
                        val savedCount = count ?: 1
                        val finalDueDate = if (monthlyRepayment) firstDueDate.plusMonths(savedCount - 1L) else firstDueDate
                        onSave(name, principalValue, totalValue, chargesLabel, startDate, finalDueDate, notes, savedCount, if (monthlyRepayment) firstDueDate else null)
                    }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
    if (showCalculator) {
        SimpleAmountCalculator(
            onDismiss = { showCalculator = false },
            onUseResult = { result ->
                if (calculatorTarget == "principal") principal = result else total = result
                error = null
                showCalculator = false
            }
        )
    }
}

@Composable
private fun SimpleAmountCalculator(
    onDismiss: () -> Unit,
    onUseResult: (String) -> Unit
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var operator by remember { mutableStateOf("+") }
    val operators = listOf("+", "−", "×", "÷")
    val result = remember(first, second, operator) {
        val a = first.trim().toBigDecimalOrNull()
        val b = second.trim().toBigDecimalOrNull()
        if (a == null || b == null) null else runCatching {
            when (operator) {
                "+" -> a.add(b)
                "−" -> a.subtract(b)
                "×" -> a.multiply(b)
                else -> a.divide(b, 2, java.math.RoundingMode.HALF_UP)
            }.stripTrailingZeros().toPlainString()
        }.getOrNull()
    }
    val resultText = result?.let { value ->
        runCatching {
            java.text.NumberFormat.getCurrencyInstance(java.util.Locale("en", "IN")).format(BigDecimal(value))
        }.getOrDefault("₹$value")
    } ?: "₹ —"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "Quick calculator",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Calculate an amount in rupees",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "FIRST AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = first,
                        onValueChange = { first = it },
                        placeholder = { Text("0.00") },
                        leadingIcon = { Text("₹", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        "OPERATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        operators.forEach { symbol ->
                            val selected = operator == symbol
                            Surface(
                                onClick = { operator = symbol },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        symbol,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "SECOND AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = second,
                        onValueChange = { second = it },
                        placeholder = { Text("0.00") },
                        leadingIcon = { Text("₹", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "RESULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            resultText,
                            style = MaterialTheme.typography.headlineSmall.tabular,
                            fontWeight = FontWeight.Bold,
                            color = if (result != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (first.isNotBlank() && second.isNotBlank() && result == null) {
                            Text(
                                "Check the amounts and make sure you are not dividing by zero.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            first = ""
                            second = ""
                            operator = "+"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Clear") }
                    Button(
                        onClick = { result?.let(onUseResult) },
                        enabled = result != null,
                        modifier = Modifier.weight(1.35f),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Use this amount") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showPicker = true },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                date.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showPicker = false
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) { Text("Select date") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
}

private fun amountText(minor: Long): String = BigDecimal.valueOf(minor, 2).toPlainString()

private fun dueLabel(due: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, due)
    val formatted = due.format(DateTimeFormatter.ofPattern("d MMM"))
    return when {
        days < 0 -> "Overdue · $formatted"
        days == 0L -> "Due today · $formatted"
        days == 1L -> "Tomorrow · $formatted"
        else -> "In $days days · $formatted"
    }
}

private fun StatusFilter.label(): String = when (this) {
    StatusFilter.ALL -> "All statuses"
    StatusFilter.UPCOMING -> "Upcoming"
    StatusFilter.DUE_TODAY -> "Due today"
    StatusFilter.OVERDUE -> "Overdue"
    StatusFilter.PARTIALLY_PAID -> "Partially paid"
    StatusFilter.PAID -> "Paid"
}

private fun LoanSort.label(): String = when (this) {
    LoanSort.DUE_DATE -> "Due date"
    LoanSort.AMOUNT -> "Amount"
    LoanSort.NAME -> "Name"
}

@Composable
fun LoanDetailsDialog(
    loan: LoanEntity,
    viewModel: LedgerViewModel,
    today: LocalDate,
    onEditLoan: (() -> Unit)? = null,
    onDeleteLoan: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val loans by viewModel.loans.collectAsState()
    val currentLoan = loans.firstOrNull { it.id == loan.id } ?: loan
    val security by viewModel.securitySettingsFlow.collectAsState()
    val appDarkTheme = when (security.themeMode) {
        "LIGHT" -> false
        "DARK", "AMOLED" -> true
        else -> isSystemInDarkTheme()
    }
    val payments by viewModel.observePayments(currentLoan.id).collectAsState(initial = emptyList())
    val paid = payments.sumOf { it.amountMinor }
    val outstanding = (currentLoan.totalDueMinor - paid).coerceAtLeast(0L)
    var editing by remember { mutableStateOf<PaymentEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var showReminderSettings by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PaymentEntity?>(null) }
    var previewAttachedReceipt by remember { mutableStateOf<String?>(null) }
    var generatedReceiptPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var editingInstallment by remember { mutableStateOf<com.bootscreen.debtnote.domain.model.ScheduledInstallment?>(null) }
    val context = LocalContext.current
    val actionError by viewModel.actionError.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(currentLoan.counterpartyName, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DebtNoteCard(cornerRadius = 14.dp) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Outstanding", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            MoneyFormatter.format(Money(outstanding)),
                            style = MaterialTheme.typography.headlineSmall.tabular,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Paid ${MoneyFormatter.format(Money(paid))} of ${MoneyFormatter.format(Money(currentLoan.totalDueMinor))}",
                            style = MaterialTheme.typography.bodySmall.tabular,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { if (currentLoan.totalDueMinor > 0L) (paid.toFloat() / currentLoan.totalDueMinor.toFloat()).coerceIn(0f, 1f) else 0f },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                if (currentLoan.installmentCount > 1) {
                    val schedule = RepaymentSchedule.installments(currentLoan, paid, payments)
                    val next = schedule.firstOrNull { it.remainingMinor > 0L }
                    DebtNoteCard(cornerRadius = 14.dp) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Monthly repayment schedule", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = {
                                    val shareText = buildString {
                                        appendLine("Repayment schedule · ${currentLoan.counterpartyName}")
                                        appendLine("Total: ${MoneyFormatter.format(Money(currentLoan.totalDueMinor))}")
                                        schedule.forEach { item ->
                                            val state = when {
                                                item.remainingMinor == 0L -> "Paid"
                                                item.paidMinor > 0L -> "Part-paid"
                                                item.dueDate.isBefore(today) -> "Overdue"
                                                else -> "Upcoming"
                                            }
                                            appendLine("Instalment ${item.number}: ${MoneyFormatter.format(Money(item.amountMinor))} · ${item.dueDate.format(DateTimeFormatter.ofPattern("d MMM yyyy"))} · $state")
                                        }
                                    }
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Repayment schedule · ${currentLoan.counterpartyName}")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share repayment schedule"))
                                }) { Icon(Icons.Outlined.Share, contentDescription = "Share repayment schedule") }
                            }
                            Text(
                                "${currentLoan.installmentCount} scheduled instalments · amounts may vary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            next?.let {
                                Text(
                                    "Next payment: ${MoneyFormatter.format(Money(it.remainingMinor))} · ${it.dueDate.format(DateTimeFormatter.ofPattern("d MMM yyyy"))}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            schedule.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Instalment ${item.number}", style = MaterialTheme.typography.bodyMedium)
                                            Text(item.dueDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(MoneyFormatter.format(Money(item.amountMinor)), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                when {
                                                    item.remainingMinor == 0L -> "Paid"
                                                    item.paidMinor > 0L -> "Part-paid · ${MoneyFormatter.format(Money(item.remainingMinor))} left"
                                                    item.dueDate.isBefore(today) -> "Overdue"
                                                    item.dueDate == today -> "Due today"
                                                    else -> "Upcoming"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (item.remainingMinor == 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (item.remainingMinor > 0L) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = { editingInstallment = item }) { Text("Edit") }
                                            TextButton(
                                                enabled = item.number == next?.number,
                                                onClick = {
                                                    viewModel.recordPayment(currentLoan.id, item.remainingMinor, today, "Instalment ${item.number} marked paid")
                                                }
                                            ) { Text(if (item.number == next?.number) "Mark paid" else "Complete earlier instalments first") }
                                        }
                                    }
                                }
                                if (item.number != schedule.size) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }

                currentLoan.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showReminderSettings = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Reminders") }
                    if (onEditLoan != null) {
                        OutlinedButton(
                            onClick = onEditLoan,
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Edit") }
                    }
                    if (onDeleteLoan != null) {
                        TextButton(onClick = onDeleteLoan) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Payment history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                if (payments.isEmpty()) {
                    Text("No payments recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                payments.forEach { payment ->
                    DebtNoteCard(cornerRadius = 14.dp) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    MoneyFormatter.format(Money(payment.amountMinor)),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall.tabular,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    payment.paidOn.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            payment.note?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (payment.receiptImageBase64 != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { previewAttachedReceipt = payment.receiptImageBase64 }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ReceiptThumbnail(payment.receiptImageBase64) {
                                        previewAttachedReceipt = payment.receiptImageBase64
                                    }
                                    Text(
                                        "Attached receipt photo · Tap to view",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { generatedReceiptPayment = payment }) {
                                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Receipt")
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { editing = payment; showForm = true }) { Text("Edit") }
                                TextButton(onClick = { deleting = payment }) { Text("Delete") }
                            }
                        }
                    }
                }

                if (outstanding > 0L) {
                    Button(
                        onClick = { editing = null; showForm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Record payment") }
                    OutlinedButton(
                        onClick = { viewModel.recordPayment(currentLoan.id, outstanding, today, "Marked as fully paid") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Mark as fully paid") }
                } else {
                    Text(
                        "Fully paid",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    editingInstallment?.let { item ->
        InstallmentEditDialog(
            installment = item,
            onDismiss = { editingInstallment = null },
            onSave = { amount, date ->
                viewModel.updateInstallment(currentLoan, item.number, amount, date)
                editingInstallment = null
            }
        )
    }
    if (showReminderSettings) {
        LoanReminderSettingsDialog(currentLoan, viewModel) { showReminderSettings = false }
    }
    if (showForm) {
        PaymentFormDialog(
            outstandingMinor = outstanding + (editing?.amountMinor ?: 0L),
            existing = editing,
            today = today,
            onDismiss = { showForm = false; editing = null },
            onSave = { amount, date, note, receipt ->
                viewModel.recordPayment(currentLoan.id, amount, date, note, editing, receipt)
                showForm = false
                editing = null
            }
        )
    }
    deleting?.let { payment ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete payment?") },
            text = { Text("The outstanding balance will be recalculated.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deletePayment(payment.id); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
    previewAttachedReceipt?.let { ReceiptImageDialog(it) { previewAttachedReceipt = null } }
    generatedReceiptPayment?.let { payment ->
        GeneratedReceiptDialog(
            loan = currentLoan,
            payment = payment,
            totalPaidMinor = paid,
            darkTheme = appDarkTheme,
            onDismiss = { generatedReceiptPayment = null }
        )
    }
    actionError?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearActionError() },
            title = { Text("Could not update instalment") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearActionError() }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun InstallmentEditDialog(
    installment: com.bootscreen.debtnote.domain.model.ScheduledInstallment,
    onDismiss: () -> Unit,
    onSave: (Long, LocalDate) -> Unit
) {
    var amount by remember(installment.number) { mutableStateOf(amountText(installment.amountMinor)) }
    var dueDate by remember(installment.number) { mutableStateOf(installment.dueDate) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit instalment ${installment.number}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it; error = null }, label = { Text("Instalment amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                DatePickerField("Instalment due date", dueDate, { dueDate = it })
                Text("Already paid: ${MoneyFormatter.format(Money(installment.paidMinor))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = MoneyFormatter.parse(amount)?.minorUnits
                when {
                    value == null || value <= 0L -> error = "Enter a valid amount."
                    value < installment.paidMinor -> error = "Amount cannot be below the amount already paid."
                    else -> onSave(value, dueDate)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PaymentFormDialog(
    outstandingMinor: Long,
    existing: PaymentEntity?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Long, LocalDate, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var amount by remember(existing?.id) { mutableStateOf(existing?.amountMinor?.let(::amountText).orEmpty()) }
    var date by remember(existing?.id) { mutableStateOf(existing?.paidOn?.toString() ?: today.toString()) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    var receipt by remember(existing?.id) { mutableStateOf(existing?.receiptImageBase64) }
    var preview by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { encodeReceiptImage(context, uri) } }
                    .onSuccess { receipt = it; error = null }
                    .onFailure { error = it.message ?: "Could not attach this image." }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Record payment" else "Edit payment") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Max: ${MoneyFormatter.format(Money(outstandingMinor))}",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { amount = amountText(outstandingMinor); error = null }) {
                        Text("Use full balance")
                    }
                }
                DatePickerField(
                    label = "Payment date",
                    date = runCatching { LocalDate.parse(date) }.getOrDefault(today),
                    onDateSelected = { date = it.toString(); error = null }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Receipt screenshot / photo", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Attach a screenshot or photo of your payment proof. It stays encrypted on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = { imagePicker.launch(arrayOf("image/*")) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (receipt == null) "Add receipt image" else "Replace receipt image",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (receipt != null) {
                    DebtNoteCard(cornerRadius = 12.dp) {
                        Row(
                            Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReceiptThumbnail(receipt!!) { preview = true }
                            Column(Modifier.weight(1f)) {
                                Text("Receipt attached", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                TextButton(onClick = { preview = true }) { Text("View full image") }
                            }
                            TextButton(onClick = { receipt = null }) { Text("Remove") }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = MoneyFormatter.parse(amount)?.minorUnits
                val paidOn = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
                when {
                    value == null || value <= 0L -> error = "Enter a valid payment amount."
                    value > outstandingMinor -> error = "Payment cannot exceed the outstanding balance."
                    paidOn == null -> error = "Choose a valid payment date."
                    else -> onSave(value, paidOn, note, receipt)
                }
            }) { Text("Save payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
    if (preview && receipt != null) ReceiptImageDialog(receipt!!) { preview = false }
}

@Composable
private fun GeneratedReceiptDialog(
    loan: LoanEntity,
    payment: PaymentEntity,
    totalPaidMinor: Long,
    darkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf<String?>(null) }

    val receiptBitmap = remember(loan.id, payment.id, payment.amountMinor, payment.paidOn, payment.note, totalPaidMinor, darkTheme) {
        PaymentReceiptGenerator.renderBitmap(loan, payment, totalPaidMinor, darkTheme)
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        PaymentReceiptGenerator.saveReceiptToUri(context, receiptBitmap, uri)
                    }
                }.onSuccess {
                    statusText = "Receipt image saved."
                }.onFailure {
                    statusText = it.message ?: "Could not save receipt."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment receipt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    bitmap = receiptBitmap.asImageBitmap(),
                    contentDescription = "Generated payment receipt screenshot",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { saveLauncher.launch("DebtNote-receipt-${payment.id}.png") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        PaymentReceiptGenerator.saveReceiptToCacheForShare(context, receiptBitmap, payment.id)
                                    }
                                }.onSuccess { uri ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share payment receipt"))
                                }.onFailure {
                                    statusText = it.message ?: "Could not share receipt."
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
                statusText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun ReceiptThumbnail(base64: String, onClick: () -> Unit) {
    val bitmap = remember(base64) { decodeReceiptBitmap(base64) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Open payment receipt",
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
            contentScale = ContentScale.Crop
        )
    } else {
        TextButton(onClick = onClick) { Text("Receipt") }
    }
}

@Composable
private fun ReceiptImageDialog(base64: String, onDismiss: () -> Unit) {
    val bitmap = remember(base64) { decodeReceiptBitmap(base64) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Attached receipt") },
        text = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Payment receipt image",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text("This receipt image could not be opened.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

private fun encodeReceiptImage(context: Context, uri: Uri): String {
    // Read once: some document providers do not reliably reopen a transient URI.
    val source = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Cannot read the selected image. Choose it again from Files or Photos.")
    require(source.isNotEmpty()) { "The selected image is empty." }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "This file is not a supported image." }
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = BitmapFactory.decodeByteArray(source, 0, source.size, options)
        ?: error("Cannot decode the selected image. Try another image format.")
    val output = ByteArrayOutputStream()
    try {
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)) { "Could not compress the selected image." }
    } finally {
        bitmap.recycle()
    }
    require(output.size() <= 2 * 1024 * 1024) { "Receipt image is too large. Choose a smaller image." }
    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}

private fun decodeReceiptBitmap(base64: String): ImageBitmap? = runCatching {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()
