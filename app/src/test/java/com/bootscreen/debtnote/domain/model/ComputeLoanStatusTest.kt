package com.bootscreen.debtnote.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ComputeLoanStatusTest {
    private val today = LocalDate.of(2026, 12, 14)

    @Test fun futureUnpaidLoanIsUpcoming() {
        assertEquals(LoanStatus.UPCOMING, ComputeLoanStatus.calculate(10_000, 0, today.plusDays(1), today).status)
    }

    @Test fun dueDateTodayIsDueToday() {
        assertEquals(LoanStatus.DUE_TODAY, ComputeLoanStatus.calculate(10_000, 0, today, today).status)
    }

    @Test fun pastDueDateIsOverdueEvenWhenPartiallyPaid() {
        val result = ComputeLoanStatus.calculate(10_000, 2_500, today.minusDays(1), today)
        assertEquals(LoanStatus.OVERDUE, result.status)
        assertEquals(7_500L, result.outstandingMinor)
        assertEquals(0.25f, result.progress, 0.0001f)
    }

    @Test fun futurePartiallyPaidLoanIsPartiallyPaid() {
        assertEquals(LoanStatus.PARTIALLY_PAID, ComputeLoanStatus.calculate(10_000, 2_500, today.plusDays(3), today).status)
    }

    @Test fun fullyPaidLoanIsPaidRegardlessOfDueDate() {
        assertEquals(LoanStatus.PAID, ComputeLoanStatus.calculate(10_000, 10_000, today.minusDays(4), today).status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOverpayment() {
        ComputeLoanStatus.calculate(10_000, 10_001, today, today)
    }
}
