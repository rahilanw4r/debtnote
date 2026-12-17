package com.bootscreen.debtnote.data.repo
import com.bootscreen.debtnote.data.db.LoanDao
import com.bootscreen.debtnote.data.db.PaymentDao
import com.bootscreen.debtnote.data.db.PaymentEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
@Singleton
class RoomPaymentRepository @Inject constructor(private val paymentDao: PaymentDao, private val loanDao: LoanDao) : PaymentRepository {
 override fun observeForLoan(loanId: Long): Flow<List<PaymentEntity>> = paymentDao.observeForLoan(loanId)
 override fun observeTotals() = paymentDao.observeTotals()
 override suspend fun save(payment: PaymentEntity, excludingPaymentId: Long?): Long {
  require(payment.amountMinor > 0L) { "Payment must be greater than zero." }
  val loan = loanDao.findById(payment.loanId) ?: throw IllegalArgumentException("The loan no longer exists.")
  val paid = if (excludingPaymentId == null) paymentDao.totalPaid(payment.loanId) else paymentDao.totalPaidExcluding(payment.loanId, excludingPaymentId)
  require(payment.amountMinor <= loan.totalDueMinor - paid) { "Payment exceeds the outstanding balance." }
  return if (payment.id == 0L) paymentDao.insert(payment) else { paymentDao.update(payment); payment.id }
 }
 override suspend fun delete(id: Long) { paymentDao.findById(id)?.let { paymentDao.delete(it) } }
}
