package com.bootscreen.debtnote.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import com.bootscreen.debtnote.data.repo.LoanRepository
import com.bootscreen.debtnote.data.repo.PaymentRepository
import com.bootscreen.debtnote.data.repo.ReminderRuleRepository
import com.bootscreen.debtnote.data.repo.ReminderSettingsRepository
import com.bootscreen.debtnote.domain.model.ReminderPlan
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val loanRepository: LoanRepository,
    private val paymentRepository: PaymentRepository,
    private val ruleRepository: ReminderRuleRepository,
    private val settingsRepository: ReminderSettingsRepository
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    suspend fun rescheduleAll() {
        val loans = loanRepository.observeLoans().first()
        val totals = paymentRepository.observeTotals().first().associate { it.loanId to it.paidMinor }
        val globalRules = ruleRepository.globalRules()
        val settings = settingsRepository.get()
        loans.forEach { loan ->
            cancelLoanAlarms(loan.id)
            val custom = if (loan.reminderMode.name == "CUSTOM") ruleRepository.rulesForLoan(loan.id) else emptyList()
            ReminderPlan.build(loan, totals[loan.id] ?: 0L, globalRules, custom,
                System.currentTimeMillis(), ZoneId.systemDefault(),
                overdueEveryDays = settings.overdueEveryDays,
                overdueLimit = settings.overdueLimit
            ).forEach { schedule(loan.id, it.daysBefore, it.triggerAtMillis, it.isOverdueNudge) }
        }
    }

    fun cancelLoanAlarms(loanId: Long) {
        for (days in -30..30) {
            val pending = alarmPendingIntent(loanId, days, false)
            alarmManager.cancel(pending)
            pending.cancel()
        }
        val snooze = alarmPendingIntent(loanId, SNOOZE_DAYS, false)
        alarmManager.cancel(snooze)
        snooze.cancel()
    }

    fun scheduleSnooze(loanId: Long) {
        schedule(loanId, SNOOZE_DAYS, System.currentTimeMillis() + 86_400_000L, false)
    }

    private fun schedule(loanId: Long, daysBefore: Int, triggerAtMillis: Long, overdue: Boolean) {
        val pending = alarmPendingIntent(loanId, daysBefore, overdue)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            AlarmManagerCompat.setExactAndAllowWhileIdle(alarmManager, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            AlarmManagerCompat.setAndAllowWhileIdle(alarmManager, AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun alarmPendingIntent(loanId: Long, daysBefore: Int, overdue: Boolean): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_REMINDER
            data = Uri.parse("debtnote://reminder/$loanId/$daysBefore")
            putExtra(EXTRA_LOAN_ID, loanId)
            putExtra(EXTRA_DAYS_BEFORE, daysBefore)
            putExtra(EXTRA_OVERDUE, overdue)
        }
        return PendingIntent.getBroadcast(context, requestCode(loanId, daysBefore), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val ACTION_REMINDER = "com.bootscreen.debtnote.action.REMINDER"
        const val EXTRA_LOAN_ID = "loan_id"
        const val EXTRA_DAYS_BEFORE = "days_before"
        const val EXTRA_OVERDUE = "is_overdue_nudge"
        const val SNOOZE_DAYS = -100
        fun requestCode(loanId: Long, daysBefore: Int): Int = (loanId * 37L + daysBefore + 10_000L).toInt()
    }
}
