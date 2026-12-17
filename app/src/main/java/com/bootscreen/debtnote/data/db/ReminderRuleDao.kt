package com.bootscreen.debtnote.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderRuleDao {
    @Query("SELECT * FROM reminder_rule ORDER BY loanId, daysBefore DESC")
    fun observeAll(): Flow<List<ReminderRuleEntity>>

    @Query("SELECT * FROM reminder_rule WHERE loanId IS NULL AND enabled = 1 ORDER BY daysBefore DESC")
    suspend fun globalRules(): List<ReminderRuleEntity>

    @Query("SELECT * FROM reminder_rule WHERE loanId = :loanId AND enabled = 1 ORDER BY daysBefore DESC")
    suspend fun rulesForLoan(loanId: Long): List<ReminderRuleEntity>

    @Query("DELETE FROM reminder_rule WHERE loanId IS NULL")
    suspend fun clearGlobal()

    @Query("DELETE FROM reminder_rule WHERE loanId = :loanId")
    suspend fun clearForLoan(loanId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<ReminderRuleEntity>)

    @Query("DELETE FROM reminder_rule")
    suspend fun clearAll()
}
