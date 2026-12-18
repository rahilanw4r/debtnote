package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.PaymentTotal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildDashboardTest {
    private val today = LocalDate.of(2026, 12, 14)

    @Test fun calculatesOutstandingNetAndOverdueTotals() {
        val loans = listOf(
            loan(1, LoanType.BORROWED, 10_000, today.minusDays(1)),
            loan(2, LoanType.LENT, 20_000, today.plusDays(2)),
            loan(3, LoanType.BORROWED, 5_000, today.plusDays(10))
        )
        val result = BuildDashboard.calculate(loans, listOf(PaymentTotal(1, 2_500)), today)
        assertEquals(12_500L, result.borrowedOutstandingMinor)
        assertEquals(20_000L, result.lentOutstandingMinor)
        assertEquals(7_500L, result.netPositionMinor)
        assertEquals(1, result.overdueCount)
        assertEquals(7_500L, result.overdueOutstandingMinor)
        assertEquals(1, result.upcoming.size)
        assertEquals(2L, result.upcoming.single().loan.id)
    }

    @Test fun monthlyLoanShowsNextInstalmentAmountAndDate() {
        val firstDue = today.plusDays(5)
        val monthly = loan(9, LoanType.BORROWED, 318_600, firstDue.plusMonths(5)).copy(
            principalMinor = 205_000,
            installmentCount = 6,
            firstInstallmentDate = firstDue
        )
        val result = BuildDashboard.calculate(
            listOf(monthly),
            listOf(PaymentTotal(9, 53_100)),
            today,
            upcomingDays = 40
        )

        assertEquals(firstDue.plusMonths(1), result.upcoming.single().nextDueDate)
        assertEquals(53_100L, result.upcoming.single().nextDueAmountMinor)
    }

    @Test fun excludesFullyPaidAndBeyondWindowFromUpcoming() {
        val loans = listOf(
            loan(1, LoanType.BORROWED, 10_000, today.plusDays(1)),
            loan(2, LoanType.LENT, 10_000, today.plusDays(8))
        )
        val result = BuildDashboard.calculate(loans, listOf(PaymentTotal(1, 10_000)), today)
        assertEquals(0, result.upcoming.size)
    }

    private fun loan(id: Long, type: LoanType, total: Long, due: LocalDate) = LoanEntity(
        id = id, type = type, counterpartyName = "Person $id",
        principalMinor = total, totalDueMinor = total, startDate = today.minusDays(5),
        dueDate = due, createdAt = 1L, updatedAt = 1L
    )
}
