package com.bootscreen.debtnote.data.repo

import com.bootscreen.debtnote.data.db.ReminderRuleEntity
import kotlinx.coroutines.flow.Flow

interface ReminderRuleRepository {
    fun observeAll(): Flow<List<ReminderRuleEntity>>
    suspend fun globalRules(): List<ReminderRuleEntity>
    suspend fun rulesForLoan(loanId: Long): List<ReminderRuleEntity>
    suspend fun replaceGlobal(daysBefore: Set<Int>, minuteOfDay: Int)
    suspend fun replaceForLoan(loanId: Long, daysBefore: Set<Int>, minuteOfDay: Int)
    suspend fun clearForLoan(loanId: Long)
}
