package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentTotal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class ScheduledLoan(
    val loan: LoanEntity,
    val outstandingMinor: Long,
    val dueDate: LocalDate
)

enum class TimelineGroup(val title: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    THIS_WEEK("This week"),
    LATER("Later")
}

object CalendarSchedule {
    fun activeEntries(loans: List<LoanEntity>, paymentTotals: List<PaymentTotal>): List<ScheduledLoan> {
        val paidByLoan = paymentTotals.associate { it.loanId to it.paidMinor }
        return loans.flatMap { loan ->
            val paid = paidByLoan[loan.id] ?: 0L
            require(loan.totalDueMinor > 0L && paid in 0L..loan.totalDueMinor) {
                "Payment totals must be within the loan's total due."
            }
            RepaymentSchedule.installments(loan, paid)
                .filter { it.remainingMinor > 0L }
                .map { installment -> ScheduledLoan(loan, installment.remainingMinor, installment.dueDate) }
        }
    }

    fun monthCells(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val leadingDays = first.dayOfWeek.value - DayOfWeek.MONDAY.value
        val totalCells = ((leadingDays + month.lengthOfMonth() + 6) / 7) * 7
        return List(totalCells) { index ->
            val day = index - leadingDays + 1
            if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
        }
    }

    fun entriesForDate(entries: List<ScheduledLoan>, date: LocalDate): List<ScheduledLoan> =
        entries.filter { it.dueDate == date }
            .sortedWith(compareBy<ScheduledLoan> { it.loan.type }.thenBy { it.loan.counterpartyName.lowercase() })

    fun timelineGroups(entries: List<ScheduledLoan>, today: LocalDate): Map<TimelineGroup, List<ScheduledLoan>> {
        val grouped = TimelineGroup.entries.associateWith { mutableListOf<ScheduledLoan>() }
        entries.forEach { entry ->
            val due = entry.dueDate
            val group = when {
                due.isBefore(today) -> TimelineGroup.OVERDUE
                due == today -> TimelineGroup.TODAY
                !due.isAfter(today.plusDays(7)) -> TimelineGroup.THIS_WEEK
                else -> TimelineGroup.LATER
            }
            grouped.getValue(group).add(entry)
        }
        return grouped.mapValues { (_, items) ->
            items.sortedWith(compareBy<ScheduledLoan> { it.dueDate }.thenBy { it.loan.counterpartyName.lowercase() })
        }
    }

    fun hasTypeOnDate(entries: List<ScheduledLoan>, date: LocalDate, type: LoanType): Boolean =
        entries.any { it.dueDate == date && it.loan.type == type }
}
