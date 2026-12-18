package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentTotal
import java.time.LocalDate

data class DashboardEntry(
    val loan: LoanEntity,
    val paidMinor: Long,
    val outstandingMinor: Long,
    val nextDueDate: LocalDate,
    val nextDueAmountMinor: Long
)

data class DashboardSummary(
    val borrowedOutstandingMinor: Long,
    val lentOutstandingMinor: Long,
    val netPositionMinor: Long,
    val borrowedPrincipalMinor: Long,
    val lentPrincipalMinor: Long,
    val overdueCount: Int,
    val overdueOutstandingMinor: Long,
    val upcoming: List<DashboardEntry>
)

object BuildDashboard {
    fun calculate(
        loans: List<LoanEntity>,
        paymentTotals: List<PaymentTotal>,
        today: LocalDate,
        upcomingDays: Long = 7,
        upcomingLimit: Int = 5
    ): DashboardSummary {
        require(upcomingDays >= 0) { "Upcoming window cannot be negative." }
        require(upcomingLimit >= 0) { "Upcoming limit cannot be negative." }
        val paidByLoan = paymentTotals.associate { it.loanId to it.paidMinor }
        val entries = loans.map { loan ->
            val paid = paidByLoan[loan.id] ?: 0L
            require(loan.totalDueMinor > 0L && paid in 0L..loan.totalDueMinor) {
                "Payment totals must be within the loan's total due."
            }
            val next = RepaymentSchedule.nextInstallment(loan, paid)
            DashboardEntry(
                loan, paid, loan.totalDueMinor - paid,
                next?.dueDate ?: loan.dueDate,
                next?.remainingMinor ?: 0L
            )
        }
        fun sum(values: Iterable<Long>): Long =
            values.fold(0L) { total, value -> Math.addExact(total, value) }

        val borrowed = entries.filter { it.loan.type == LoanType.BORROWED }
        val lent = entries.filter { it.loan.type == LoanType.LENT }
        val overdue = entries.filter { it.outstandingMinor > 0L && it.nextDueDate.isBefore(today) }
        val upcoming = entries
            .filter {
                it.outstandingMinor > 0L &&
                    !it.nextDueDate.isBefore(today) &&
                    !it.nextDueDate.isAfter(today.plusDays(upcomingDays))
            }
            .sortedWith(compareBy<DashboardEntry> { it.nextDueDate }.thenBy { it.loan.counterpartyName.lowercase() })
            .take(upcomingLimit)

        val borrowedOutstanding = sum(borrowed.map { it.outstandingMinor })
        val lentOutstanding = sum(lent.map { it.outstandingMinor })
        return DashboardSummary(
            borrowedOutstandingMinor = borrowedOutstanding,
            lentOutstandingMinor = lentOutstanding,
            netPositionMinor = Math.subtractExact(lentOutstanding, borrowedOutstanding),
            borrowedPrincipalMinor = sum(borrowed.map { it.loan.principalMinor }),
            lentPrincipalMinor = sum(lent.map { it.loan.principalMinor }),
            overdueCount = overdue.size,
            overdueOutstandingMinor = sum(overdue.map { it.outstandingMinor }),
            upcoming = upcoming
        )
    }
}
