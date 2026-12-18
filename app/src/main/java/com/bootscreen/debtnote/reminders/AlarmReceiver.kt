package com.bootscreen.debtnote.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bootscreen.debtnote.MainActivity
import com.bootscreen.debtnote.R
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.repo.LoanRepository
import com.bootscreen.debtnote.data.repo.PaymentRepository
import com.bootscreen.debtnote.data.repo.ReminderSettingsRepository
import com.bootscreen.debtnote.core.money.Money
import com.bootscreen.debtnote.core.money.MoneyFormatter
import com.bootscreen.debtnote.domain.model.RepaymentSchedule
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var loans: LoanRepository
    @Inject lateinit var payments: PaymentRepository
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var reminderSettings: ReminderSettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val loanId = intent.getLongExtra(ReminderScheduler.EXTRA_LOAN_ID, -1L)
        if (loanId <= 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val loan = loans.get(loanId) ?: return@launch
                val paid = payments.observeTotals().first().firstOrNull { it.loanId == loanId }?.paidMinor ?: 0L
                if (paid >= loan.totalDueMinor) return@launch
                val days = intent.getIntExtra(ReminderScheduler.EXTRA_DAYS_BEFORE, 0)
                val overdue = intent.getBooleanExtra(ReminderScheduler.EXTRA_OVERDUE, false)
                val nextInstallment = RepaymentSchedule.nextInstallment(loan, paid)
                val installmentPrefix = if (loan.installmentCount > 1 && nextInstallment != null) {
                    "Instalment ${nextInstallment.number}/${loan.installmentCount} · ${MoneyFormatter.format(Money(nextInstallment.remainingMinor))} for "
                } else ""
                val text = if (overdue) {
                    if (loan.type == LoanType.BORROWED) "${installmentPrefix}repayment to ${loan.counterpartyName} is overdue."
                    else "${installmentPrefix}${loan.counterpartyName} has not returned the money yet."
                } else if (loan.type == LoanType.BORROWED) {
                    "${installmentPrefix}repayment to ${loan.counterpartyName} is due ${duePhrase(days)}."
                } else {
                    "${installmentPrefix}${loan.counterpartyName} is expected to return the money ${duePhrase(days)}."
                }
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openPending = PendingIntent.getActivity(context, loanId.toInt(), openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val markIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MARK_PAID
                    putExtra(ReminderScheduler.EXTRA_LOAN_ID, loanId)
                }
                val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_SNOOZE
                    putExtra(ReminderScheduler.EXTRA_LOAN_ID, loanId)
                }
                val markPending = PendingIntent.getBroadcast(context, ReminderScheduler.requestCode(loanId, -201),
                    markIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val snoozePending = PendingIntent.getBroadcast(context, ReminderScheduler.requestCode(loanId, -202),
                    snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val hideSensitive = reminderSettings.get().hideSensitiveOnLockScreen
                val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("DebtNote reminder")
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setContentIntent(openPending)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .addAction(0, "Mark paid", markPending)
                    .addAction(0, "Snooze 1 day", snoozePending)
                if (hideSensitive) {
                    notificationBuilder
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setPublicVersion(NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(R.drawable.ic_notification)
                            .setContentTitle("DebtNote reminder")
                            .setContentText("You have a repayment reminder.")
                            .build())
                } else {
                    notificationBuilder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                }
                val notification = notificationBuilder.build()
                if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                    NotificationManagerCompat.from(context).notify(loanId.toInt(), notification)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun duePhrase(days: Int): String = when {
        days == 0 -> "today"
        days == 1 -> "tomorrow"
        days > 1 -> "in $days days"
        else -> "today"
    }

    companion object {
        const val CHANNEL_ID = "repayment_reminders"
        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL_ID, "Repayment reminders", NotificationManager.IMPORTANCE_DEFAULT)
                channel.description = "Local reminders for upcoming repayments"
                context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            }
        }
    }
}
