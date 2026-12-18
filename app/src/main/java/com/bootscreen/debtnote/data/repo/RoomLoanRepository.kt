package com.bootscreen.debtnote.data.repo

import com.bootscreen.debtnote.data.db.LoanDao
import com.bootscreen.debtnote.data.db.LoanEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class RoomLoanRepository @Inject constructor(
    private val loanDao: LoanDao
) : LoanRepository {
    override fun observeLoans(): Flow<List<LoanEntity>> = loanDao.observeAll()

    override suspend fun save(loan: LoanEntity): Long {
        require(loan.counterpartyName.isNotBlank()) { "Enter a lender or person's name." }
        require(loan.principalMinor > 0L) { "Principal amount must be greater than zero." }
        require(loan.totalDueMinor >= loan.principalMinor) {
            "Total repayment cannot be lower than the principal amount."
        }
        require(loan.installmentCount in 1..60) { "Installment count must be between 1 and 60." }
        loan.installmentPlan?.let { encoded ->
            val values = encoded.split(";").filter(String::isNotBlank).map { part ->
                val pieces = part.split("@", limit = 2)
                require(pieces.size == 2)
                val amount = pieces[0].toLong().also { require(it > 0L) }
                java.time.LocalDate.parse(pieces[1])
                amount
            }
            require(values.size == loan.installmentCount && values.sum() == loan.totalDueMinor) {
                "Instalment amounts must add up to the total repayment."
            }
        }
        if (loan.installmentCount > 1) {
            val firstDue = requireNotNull(loan.firstInstallmentDate) { "Choose the first instalment date." }
            require(!firstDue.isBefore(loan.startDate)) { "First instalment cannot be before the borrowing or lending date." }
            if (loan.installmentPlan == null) {
                require(loan.dueDate == firstDue.plusMonths(loan.installmentCount - 1L)) {
                    "Final due date does not match the monthly repayment schedule."
                }
            }
        } else {
            require(!loan.dueDate.isBefore(loan.startDate)) {
                "Due date cannot be before the borrowing or lending date."
            }
        }
        return if (loan.id == 0L) loanDao.insert(loan) else {
            val paidMinor = loanDao.totalPaid(loan.id)
            require(loan.totalDueMinor >= paidMinor) {
                "Total repayment cannot be lower than payments already recorded."
            }
            loanDao.update(loan)
            loan.id
        }
    }

    override suspend fun delete(id: Long) {
        loanDao.findById(id)?.let { loanDao.delete(it) }
    }

    override suspend fun get(id: Long): LoanEntity? = loanDao.findById(id)
}
