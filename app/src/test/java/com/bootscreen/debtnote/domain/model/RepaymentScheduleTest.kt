package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RepaymentScheduleTest {
    private val firstDue = LocalDate.of(2027, 1, 4)

    @Test fun splitsTotalAcrossSixMonthlyInstalmentsWithoutLosingPaise() {
        val loan = loan(total = 12_001, count = 6)
        val schedule = RepaymentSchedule.installments(loan, 0)

        assertEquals(6, schedule.size)
        assertEquals(2_001L, schedule.first().amountMinor)
        assertEquals(2_000L, schedule.last().amountMinor)
        assertEquals(12_001L, schedule.sumOf { it.amountMinor })
        assertEquals(firstDue.plusMonths(5), schedule.last().dueDate)
    }

    @Test fun allocatesPaymentsToOldestInstalmentFirst() {
        val loan = loan(total = 12_000, count = 6)
        val schedule = RepaymentSchedule.installments(loan, 2_500)

        assertEquals(2_000L, schedule[0].paidMinor)
        assertEquals(500L, schedule[1].paidMinor)
        assertEquals(1_500L, schedule[1].remainingMinor)
        assertEquals(firstDue.plusMonths(1), RepaymentSchedule.nextDueDate(loan, 2_500))
    }


    @Test fun customAmountsAndDatesArePreservedForEachMonth() {
        val loan = loan(total = 12_500, count = 3).copy(
            dueDate = firstDue.plusMonths(2),
            installmentPlan = "3500@2027-01-04;4000@2027-02-10;5000@2027-03-04"
        )
        val schedule = RepaymentSchedule.installments(loan, 0)
        assertEquals(listOf(3_500L, 4_000L, 5_000L), schedule.map { it.amountMinor })
        assertEquals(listOf(firstDue, LocalDate.of(2027, 2, 10), firstDue.plusMonths(2)), schedule.map { it.dueDate })
        assertEquals(12_500L, schedule.sumOf { it.amountMinor })
    }

    @Test fun customPlanRoundTripsThroughEncoder() {
        val loan = loan(total = 12_500, count = 3)
        val original = RepaymentSchedule.installments(loan, 0)
        val encoded = RepaymentSchedule.encode(original.mapIndexed { index, item ->
            item.copy(amountMinor = listOf(3_500L, 4_000L, 5_000L)[index])
        })
        val custom = loan.copy(installmentPlan = encoded)
        assertEquals(listOf(3_500L, 4_000L, 5_000L), RepaymentSchedule.installments(custom, 0).map { it.amountMinor })
    }

    @Test fun fullyPaidScheduleHasNoNextInstalment() {
        val loan = loan(total = 12_000, count = 6)
        assertNull(RepaymentSchedule.nextInstallment(loan, 12_000))
    }

    private fun loan(total: Long, count: Int) = LoanEntity(
        id = 1,
        type = LoanType.BORROWED,
        counterpartyName = "mPokket",
        principalMinor = 10_000,
        totalDueMinor = total,
        startDate = LocalDate.of(2026, 12, 4),
        dueDate = firstDue.plusMonths(count - 1L),
        createdAt = 1L,
        updatedAt = 1L,
        installmentCount = count,
        firstInstallmentDate = if (count > 1) firstDue else null
    )
}
