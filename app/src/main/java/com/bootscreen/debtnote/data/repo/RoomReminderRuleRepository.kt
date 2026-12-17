package com.bootscreen.debtnote.data.repo

import androidx.room.withTransaction
import com.bootscreen.debtnote.data.db.DebtNoteDatabase
import com.bootscreen.debtnote.data.db.ReminderRuleEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class RoomReminderRuleRepository @Inject constructor(
    private val database: DebtNoteDatabase
) : ReminderRuleRepository {
    private val dao get() = database.reminderRuleDao()

    override fun observeAll(): Flow<List<ReminderRuleEntity>> = dao.observeAll()
    override suspend fun globalRules(): List<ReminderRuleEntity> = dao.globalRules()
    override suspend fun rulesForLoan(loanId: Long): List<ReminderRuleEntity> = dao.rulesForLoan(loanId)

    override suspend fun replaceGlobal(daysBefore: Set<Int>, minuteOfDay: Int) {
        validate(daysBefore, minuteOfDay)
        database.withTransaction {
            dao.clearGlobal()
            dao.insertAll(daysBefore.sortedDescending().map {
                ReminderRuleEntity(loanId = null, daysBefore = it, minuteOfDay = minuteOfDay)
            })
        }
    }

    override suspend fun replaceForLoan(loanId: Long, daysBefore: Set<Int>, minuteOfDay: Int) {
        validate(daysBefore, minuteOfDay)
        database.withTransaction {
            dao.clearForLoan(loanId)
            dao.insertAll(daysBefore.sortedDescending().map {
                ReminderRuleEntity(loanId = loanId, daysBefore = it, minuteOfDay = minuteOfDay)
            })
        }
    }

    override suspend fun clearForLoan(loanId: Long) {
        dao.clearForLoan(loanId)
    }

    private fun validate(days: Set<Int>, minute: Int) {
        require(days.all { it in 0..30 }) { "Reminder days must be between 0 and 30." }
        require(minute in 0..1439) { "Reminder time is invalid." }
    }
}
