package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import java.time.LocalDate

data class ScheduledInstallment(
    val number: Int,
    val amountMinor: Long,
    val dueDate: LocalDate,
    val paidMinor: Long,
    val remainingMinor: Long
)

object RepaymentSchedule {
    fun installments(loan: LoanEntity, totalPaidMinor: Long): List<ScheduledInstallment> {
        require(loan.installmentCount in 1..60) { "Installment count must be between 1 and 60." }
        require(totalPaidMinor in 0L..loan.totalDueMinor) { "Paid amount must be within the total repayment." }
        val count = loan.installmentCount
        val firstDate = loan.firstInstallmentDate ?: loan.dueDate
        val base = loan.totalDueMinor / count
        val remainder = loan.totalDueMinor % count
        var remainingPaid = totalPaidMinor
        return List(count) { index ->
            val amount = base + if (index.toLong() < remainder) 1L else 0L
            val paid = minOf(amount, remainingPaid)
            remainingPaid -= paid
            ScheduledInstallment(
                number = index + 1,
                amountMinor = amount,
                dueDate = firstDate.plusMonths(index.toLong()),
                paidMinor = paid,
                remainingMinor = amount - paid
            )
        }
    }

    fun nextDueDate(loan: LoanEntity, totalPaidMinor: Long): LocalDate =
        installments(loan, totalPaidMinor).firstOrNull { it.remainingMinor > 0L }?.dueDate ?: loan.dueDate

    fun nextInstallment(loan: LoanEntity, totalPaidMinor: Long): ScheduledInstallment? =
        installments(loan, totalPaidMinor).firstOrNull { it.remainingMinor > 0L }
}
