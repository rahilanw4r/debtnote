package com.bootscreen.debtnote.data.db
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
@Dao
interface PaymentDao {
 @Query("SELECT * FROM payment WHERE loanId = :loanId ORDER BY paidOn DESC, id DESC")
 fun observeForLoan(loanId: Long): Flow<List<PaymentEntity>>
 @Query("SELECT loanId, SUM(amountMinor) AS paidMinor FROM payment GROUP BY loanId")
 fun observeTotals(): Flow<List<PaymentTotal>>
 @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM payment WHERE loanId = :loanId AND id != :excludingId")
 suspend fun totalPaidExcluding(loanId: Long, excludingId: Long): Long
 @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM payment WHERE loanId = :loanId")
 suspend fun totalPaid(loanId: Long): Long
 @Query("SELECT * FROM payment WHERE id = :id LIMIT 1")
 suspend fun findById(id: Long): PaymentEntity?
 @Insert(onConflict = OnConflictStrategy.ABORT)
 suspend fun insert(payment: PaymentEntity): Long
 @Update suspend fun update(payment: PaymentEntity)
 @Delete suspend fun delete(payment: PaymentEntity)
}
