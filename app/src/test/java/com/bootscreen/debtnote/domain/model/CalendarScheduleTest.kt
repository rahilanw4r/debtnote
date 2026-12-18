package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentTotal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarScheduleTest {
    private val today = LocalDate.of(2026, 12, 14)

    @Test fun monthCellsStartMondayAndContainWholeWeeks() {
        val cells = CalendarSchedule.monthCells(YearMonth.of(2026, 12))
        assertEquals(35, cells.size)
        assertEquals(null, cells.first())
        assertEquals(LocalDate.of(2026, 12, 1), cells[1])
        assertEquals(LocalDate.of(2026, 12, 31), cells.filterNotNull().last())
    }

    @Test fun activeEntriesExcludePaidLoansAndCalculateOutstanding() {
        val loans = listOf(
            loan(1, LoanType.BORROWED, 10_000, today),
            loan(2, LoanType.LENT, 8_000, today.plusDays(1))
        )
        val entries = CalendarSchedule.activeEntries(loans, listOf(PaymentTotal(1, 2_500), PaymentTotal(2, 8_000)))
        assertEquals(1, entries.size)
        assertEquals(7_500L, entries.single().outstandingMinor)
    }

    @Test fun calendarIncludesEachUnpaidMonthlyInstalment() {
        val firstDue = today.plusDays(2)
        val monthly = loan(9, LoanType.BORROWED, 6_000, firstDue.plusMonths(5)).copy(
            installmentCount = 6,
            firstInstallmentDate = firstDue
        )
        val entries = CalendarSchedule.activeEntries(listOf(monthly), emptyList())

        assertEquals(6, entries.size)
        assertEquals(firstDue, entries.first().dueDate)
        assertEquals(firstDue.plusMonths(5), entries.last().dueDate)
        assertEquals(1_000L, entries.first().outstandingMinor)
    }

    @Test fun timelineGroupsOverdueTodayThisWeekAndLater() {
        val entries = listOf(
            scheduled(loan(1, LoanType.BORROWED, 1_000, today.minusDays(1))),
            scheduled(loan(2, LoanType.LENT, 1_000, today)),
            scheduled(loan(3, LoanType.BORROWED, 1_000, today.plusDays(7))),
            scheduled(loan(4, LoanType.LENT, 1_000, today.plusDays(8)))
        )
        val groups = CalendarSchedule.timelineGroups(entries, today)
        assertEquals(1, groups.getValue(TimelineGroup.OVERDUE).size)
        assertEquals(2L, groups.getValue(TimelineGroup.TODAY).single().loan.id)
        assertEquals(3L, groups.getValue(TimelineGroup.THIS_WEEK).single().loan.id)
        assertEquals(4L, groups.getValue(TimelineGroup.LATER).single().loan.id)
    }

    @Test fun dateMarkersDistinguishBorrowedAndLent() {
        val date = today.plusDays(2)
        val entries = listOf(scheduled(loan(1, LoanType.BORROWED, 1_000, date)))
        assertTrue(CalendarSchedule.hasTypeOnDate(entries, date, LoanType.BORROWED))
        assertFalse(CalendarSchedule.hasTypeOnDate(entries, date, LoanType.LENT))
    }

    private fun scheduled(loan: LoanEntity) = ScheduledLoan(loan, loan.totalDueMinor, loan.dueDate)

    private fun loan(id: Long, type: LoanType, total: Long, due: LocalDate) = LoanEntity(
        id = id, type = type, counterpartyName = "Person $id",
        principalMinor = total, totalDueMinor = total, startDate = today.minusDays(10),
        dueDate = due, createdAt = 1L, updatedAt = 1L
    )
}
