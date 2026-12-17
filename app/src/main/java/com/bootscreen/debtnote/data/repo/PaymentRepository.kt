package com.bootscreen.debtnote.data.repo
import com.bootscreen.debtnote.data.db.PaymentEntity
import com.bootscreen.debtnote.data.db.PaymentTotal
import kotlinx.coroutines.flow.Flow
interface PaymentRepository {
 fun observeForLoan(loanId: Long): Flow<List<PaymentEntity>>
 fun observeTotals(): Flow<List<PaymentTotal>>
 suspend fun save(payment: PaymentEntity, excludingPaymentId: Long? = null): Long
 suspend fun delete(id: Long)
}
