package com.bootscreen.debtnote.feature.ledger

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.debtnote.core.time.Clock
import com.bootscreen.debtnote.data.backup.EncryptedBackupManager
import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentEntity
import com.bootscreen.debtnote.data.db.PaymentTotal
import com.bootscreen.debtnote.data.db.ReminderMode
import com.bootscreen.debtnote.data.db.ReminderRuleEntity
import com.bootscreen.debtnote.data.repo.LoanRepository
import com.bootscreen.debtnote.data.repo.PaymentRepository
import com.bootscreen.debtnote.data.repo.ReminderRuleRepository
import com.bootscreen.debtnote.data.repo.ReminderSettingsRepository
import com.bootscreen.debtnote.data.repo.SecuritySettingsRepository
import com.bootscreen.debtnote.reminders.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltViewModel
class LedgerViewModel @Inject constructor(
    private val repository: LoanRepository,
    private val clock: Clock,
    private val paymentRepository: PaymentRepository,
    private val reminderRules: ReminderRuleRepository,
    private val reminderSettings: ReminderSettingsRepository,
    private val securitySettings: SecuritySettingsRepository,
    private val backupManager: EncryptedBackupManager,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {
    private val _backupStatus = MutableStateFlow<String?>(null)
    private val _actionError = MutableStateFlow<String?>(null)
    val actionError = _actionError.asStateFlow()

    fun clearActionError() { _actionError.value = null }
    val backupStatus = _backupStatus.asStateFlow()

    fun exportEncryptedBackup(uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = "Creating encrypted backup..."
            runCatching {
                withContext(Dispatchers.IO) {
                    backupManager.export(uri, EncryptedBackupManager.DEFAULT_PASSPHRASE)
                }
            }
                .onSuccess { _backupStatus.value = "Encrypted backup saved." }
                .onFailure { _backupStatus.value = it.message ?: "Backup export failed." }
        }
    }

    fun importEncryptedBackup(uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = "Restoring backup..."
            runCatching {
                withContext(Dispatchers.IO) {
                    val existingLoans = repository.observeLoans().first()
                    try {
                        existingLoans.forEach { reminderScheduler.cancelLoanAlarms(it.id) }
                        backupManager.import(uri, EncryptedBackupManager.DEFAULT_PASSPHRASE)
                    } finally {
                        reminderScheduler.rescheduleAll()
                    }
                }
            }.onSuccess { _backupStatus.value = "Backup restored. Existing ledger data was replaced." }
                .onFailure { _backupStatus.value = it.message ?: "Backup import failed." }
        }
    }

    fun clearBackupStatus() { _backupStatus.value = null }

    val today: LocalDate get() = clock.today()

    val loans: StateFlow<List<LoanEntity>> = repository.observeLoans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val paymentTotals: StateFlow<List<PaymentTotal>> = paymentRepository.observeTotals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminderRulesFlow = reminderRules.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val securitySettingsFlow = securitySettings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.bootscreen.debtnote.data.repo.SecuritySettings())

    val reminderSettingsFlow = reminderSettings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.bootscreen.debtnote.data.repo.ReminderSettings())

    fun save(
        existing: LoanEntity?, type: LoanType, name: String, principalMinor: Long,
        totalDueMinor: Long, chargesLabel: String?, startDate: LocalDate,
        dueDate: LocalDate, notes: String?, installmentCount: Int = 1,
        firstInstallmentDate: LocalDate? = null
    ) {
        viewModelScope.launch {
            val now = clock.nowMillis()
            repository.save(LoanEntity(
                id = existing?.id ?: 0L, type = type, counterpartyName = name.trim(),
                principalMinor = principalMinor, totalDueMinor = totalDueMinor,
                chargesLabel = chargesLabel?.trim()?.takeIf(String::isNotEmpty),
                startDate = startDate, dueDate = dueDate,
                notes = notes?.trim()?.takeIf(String::isNotEmpty),
                reminderMode = existing?.reminderMode ?: ReminderMode.DEFAULT,
                createdAt = existing?.createdAt ?: now, updatedAt = now,
                installmentCount = installmentCount,
                firstInstallmentDate = firstInstallmentDate,
                installmentPlan = existing?.installmentPlan?.takeIf { existing.installmentCount == installmentCount && existing.totalDueMinor == totalDueMinor && existing.firstInstallmentDate == firstInstallmentDate }
            ))
            reminderScheduler.rescheduleAll()
        }
    }

    fun observePayments(loanId: Long) = paymentRepository.observeForLoan(loanId)

    fun recordPayment(loanId: Long, amountMinor: Long, paidOn: LocalDate, note: String?, existing: PaymentEntity? = null, receiptImageBase64: String? = existing?.receiptImageBase64, installmentNumber: Int? = existing?.installmentNumber) {
        viewModelScope.launch {
            paymentRepository.save(PaymentEntity(
                id = existing?.id ?: 0L, loanId = loanId, amountMinor = amountMinor,
                paidOn = paidOn, note = note?.trim()?.takeIf(String::isNotEmpty),
                createdAt = existing?.createdAt ?: clock.nowMillis(),
                receiptImageBase64 = receiptImageBase64, installmentNumber = installmentNumber
            ), existing?.id)
            reminderScheduler.rescheduleAll()
        }
    }

    fun updateInstallment(loan: LoanEntity, number: Int, amountMinor: Long, dueDate: LocalDate) {
        viewModelScope.launch {
            _actionError.value = null
            runCatching {
                require(amountMinor > 0L) { "Instalment amount must be greater than zero." }
                val payments = paymentRepository.observeForLoan(loan.id).first()
                val paid = payments.fold(0L) { total, payment -> Math.addExact(total, payment.amountMinor) }
                val current = com.bootscreen.debtnote.domain.model.RepaymentSchedule.installments(loan, paid, payments)
                require(number in 1..current.size) { "This instalment no longer exists. Refresh and try again." }
                val target = current[number - 1]
                require(amountMinor >= target.paidMinor) { "Amount cannot be lower than the amount already paid." }
                val revised = current.map { item ->
                    if (item.number == number) item.copy(amountMinor = amountMinor, dueDate = dueDate, remainingMinor = amountMinor - item.paidMinor) else item
                }
                val newTotal = revised.fold(0L) { total, item -> Math.addExact(total, item.amountMinor) }
                require(newTotal >= loan.principalMinor) { "Total repayment cannot be lower than the principal." }
                require(newTotal >= paid) { "Total repayment cannot be lower than payments already recorded." }
                repository.save(loan.copy(
                    totalDueMinor = newTotal,
                    dueDate = revised.last().dueDate,
                    firstInstallmentDate = revised.first().dueDate,
                    installmentPlan = com.bootscreen.debtnote.domain.model.RepaymentSchedule.encode(revised),
                    updatedAt = clock.nowMillis()
                ))
                reminderScheduler.rescheduleAll()
            }.onFailure { error ->
                _actionError.value = error.message ?: "Could not update this instalment."
            }
        }
    }

    fun deletePayment(id: Long) {
        viewModelScope.launch {
            paymentRepository.delete(id)
            reminderScheduler.rescheduleAll()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            reminderRules.clearForLoan(id)
            reminderScheduler.cancelLoanAlarms(id)
            reminderScheduler.rescheduleAll()
        }
    }

    fun updateReminderSettings(
        loan: LoanEntity, mode: ReminderMode, daysBefore: Set<Int>, minuteOfDay: Int
    ) {
        viewModelScope.launch {
            if (mode == ReminderMode.CUSTOM) reminderRules.replaceForLoan(loan.id, daysBefore, minuteOfDay)
            repository.save(loan.copy(reminderMode = mode, updatedAt = clock.nowMillis()))
            reminderScheduler.rescheduleAll()
        }
    }

    fun saveThemeMode(mode: String) {
        viewModelScope.launch { securitySettings.updateThemeMode(mode) }
    }

    fun saveShowNetPosition(enabled: Boolean) {
        viewModelScope.launch { securitySettings.updateShowNetPosition(enabled) }
    }

    fun saveSecuritySettings(appLock: Boolean, hideAmounts: Boolean, secureRecents: Boolean) {
        viewModelScope.launch {
            securitySettings.updateAppLock(appLock)
            securitySettings.updateHideDashboardAmounts(hideAmounts)
            securitySettings.updateSecureRecents(secureRecents)
        }
    }

    fun saveAppLockTimeout(seconds: Int) {
        viewModelScope.launch {
            securitySettings.updateAppLockTimeout(seconds)
        }
    }

    fun saveGlobalReminderSettings(
        daysBefore: Set<Int>, minuteOfDay: Int,
        overdueEveryDays: Int?, hideSensitiveOnLockScreen: Boolean
    ) {
        viewModelScope.launch {
            reminderRules.replaceGlobal(daysBefore, minuteOfDay)
            reminderSettings.update(overdueEveryDays, hideSensitiveOnLockScreen)
            reminderScheduler.rescheduleAll()
        }
    }
}
