package com.bootscreen.debtnote.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.bootscreen.debtnote.core.time.Clock
import com.bootscreen.debtnote.data.db.PaymentEntity
import com.bootscreen.debtnote.data.repo.LoanRepository
import com.bootscreen.debtnote.data.repo.PaymentRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {
    @Inject lateinit var loans: LoanRepository
    @Inject lateinit var payments: PaymentRepository
    @Inject lateinit var clock: Clock
    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val loanId = intent.getLongExtra(ReminderScheduler.EXTRA_LOAN_ID, -1L)
        if (loanId <= 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_PAID -> {
                        val loan = loans.get(loanId) ?: return@launch
                        val paid = payments.observeTotals().first().firstOrNull { it.loanId == loanId }?.paidMinor ?: 0L
                        val outstanding = (loan.totalDueMinor - paid).coerceAtLeast(0L)
                        if (outstanding > 0L) payments.save(PaymentEntity(
                            loanId = loanId, amountMinor = outstanding, paidOn = clock.today(),
                            note = "Marked as fully paid from reminder", createdAt = clock.nowMillis()
                        ))
                        NotificationManagerCompat.from(context).cancel(loanId.toInt())
                        scheduler.rescheduleAll()
                    }
                    ACTION_SNOOZE -> {
                        scheduler.scheduleSnooze(loanId)
                        NotificationManagerCompat.from(context).cancel(loanId.toInt())
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_PAID = "com.bootscreen.debtnote.action.MARK_PAID"
        const val ACTION_SNOOZE = "com.bootscreen.debtnote.action.SNOOZE"
    }
}
