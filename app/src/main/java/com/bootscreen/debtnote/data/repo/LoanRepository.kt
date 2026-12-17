package com.bootscreen.debtnote.data.repo

import com.bootscreen.debtnote.data.db.LoanEntity
import kotlinx.coroutines.flow.Flow

interface LoanRepository {
    fun observeLoans(): Flow<List<LoanEntity>>
    suspend fun save(loan: LoanEntity): Long
    suspend fun delete(id: Long)
    suspend fun get(id: Long): LoanEntity?
}
