package com.bootscreen.debtnote.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanDao {
    @Query("SELECT * FROM loan ORDER BY dueDate ASC, counterpartyName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loan WHERE type = :type ORDER BY dueDate ASC, counterpartyName COLLATE NOCASE ASC")
    fun observeByType(type: LoanType): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loan WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): LoanEntity?

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM payment WHERE loanId = :loanId")
    suspend fun totalPaid(loanId: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(loan: LoanEntity): Long

    @Update
    suspend fun update(loan: LoanEntity)

    @Delete
    suspend fun delete(loan: LoanEntity)
}
