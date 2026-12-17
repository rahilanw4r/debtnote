package com.bootscreen.debtnote

import android.app.Application
import com.bootscreen.debtnote.data.repo.ReminderRuleRepository
import com.bootscreen.debtnote.reminders.AlarmReceiver
import com.bootscreen.debtnote.reminders.DailyReminderSyncScheduler
import com.bootscreen.debtnote.reminders.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class DebtNoteApp : Application() {
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var reminderRules: ReminderRuleRepository

    override fun onCreate() {
        super.onCreate()
        AlarmReceiver.createChannel(this)
        DailyReminderSyncScheduler.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            if (reminderRules.globalRules().isEmpty()) reminderRules.replaceGlobal(setOf(3, 1, 0), 540)
            reminderScheduler.rescheduleAll()
        }
    }
}
