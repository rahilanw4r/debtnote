package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.ReminderMode
import com.bootscreen.debtnote.data.db.ReminderRuleEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlanTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val loan = LoanEntity(
        id = 7, type = LoanType.BORROWED, counterpartyName = "Lender",
        principalMinor = 100_000, totalDueMinor = 100_000,
        startDate = LocalDate.parse("2026-12-01"),
        dueDate = LocalDate.parse("2026-12-20"),
        createdAt = 0, updatedAt = 0
    )

    @Test fun defaultPlanUsesThreeOneAndZeroDaysAtNine() {
        val rules = listOf(3, 1, 0).map {
            ReminderRuleEntity(id = it.toLong(), loanId = null, daysBefore = it, minuteOfDay = 540)
        }
        val now = LocalDate.parse("2026-12-10").atStartOfDay(zone).toInstant().toEpochMilli()
        val result = ReminderPlan.build(loan, 0, rules, emptyList(), now, zone)
        assertEquals(listOf(17, 19, 20), result.map { java.time.Instant.ofEpochMilli(it.triggerAtMillis).atZone(zone).dayOfMonth })
        assertTrue(result.all { java.time.Instant.ofEpochMilli(it.triggerAtMillis).atZone(zone).hour == 9 })
    }

    @Test fun paidAndOffLoansHaveNoReminders() {
        val rule = ReminderRuleEntity(loanId = null, daysBefore = 0, minuteOfDay = 540)
        val now = LocalDate.parse("2026-12-10").atStartOfDay(zone).toInstant().toEpochMilli()
        assertTrue(ReminderPlan.build(loan, 100_000, listOf(rule), emptyList(), now, zone).isEmpty())
        assertTrue(ReminderPlan.build(loan.copy(reminderMode = ReminderMode.OFF), 0, listOf(rule), emptyList(), now, zone).isEmpty())
    }

    @Test fun customModeUsesOnlyEntryRules() {
        val global = ReminderRuleEntity(loanId = null, daysBefore = 3, minuteOfDay = 540)
        val custom = ReminderRuleEntity(loanId = 7, daysBefore = 5, minuteOfDay = 600)
        val now = LocalDate.parse("2026-12-10").atStartOfDay(zone).toInstant().toEpochMilli()
        val result = ReminderPlan.build(loan.copy(reminderMode = ReminderMode.CUSTOM), 0, listOf(global), listOf(custom), now, zone)
        assertEquals(1, result.size)
        assertEquals(5, result.single().daysBefore)
        assertEquals(10, java.time.Instant.ofEpochMilli(result.single().triggerAtMillis).atZone(zone).hour)
    }

    @Test fun overdueNudgesUseTheInjectedCurrentTimeNotTheDeviceClock() {
        val notYetOverdue = loan.copy(dueDate = LocalDate.parse("2026-12-15"))
        val simulatedNow = LocalDate.parse("2026-12-14").atTime(8, 0).atZone(zone).toInstant().toEpochMilli()

        val result = ReminderPlan.build(
            notYetOverdue, 0, emptyList(), emptyList(), simulatedNow, zone,
            overdueEveryDays = 1, overdueLimit = 3
        )

        assertTrue(result.none { it.isOverdueNudge })
    }

    @Test fun overdueNudgesContinueAfterTheOriginalReminderWindowHasPassed() {
        val overdue = loan.copy(dueDate = LocalDate.parse("2026-12-10"))
        val now = LocalDate.parse("2026-12-15").atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

        val result = ReminderPlan.build(
            overdue, 0, emptyList(), emptyList(), now, zone,
            overdueEveryDays = 1, overdueLimit = 3
        )

        assertEquals(3, result.size)
        assertTrue(result.all { it.isOverdueNudge && it.triggerAtMillis > now })
        assertEquals(
            listOf(16, 17, 18),
            result.map { java.time.Instant.ofEpochMilli(it.triggerAtMillis).atZone(zone).dayOfMonth }
        )
    }

    @Test fun monthlyReminderMovesToNextUnpaidInstalmentAfterPayment() {
        val firstDue = LocalDate.parse("2027-01-20")
        val monthlyLoan = loan.copy(
            totalDueMinor = 600_000,
            dueDate = firstDue.plusMonths(5),
            installmentCount = 6,
            firstInstallmentDate = firstDue
        )
        val rule = ReminderRuleEntity(loanId = null, daysBefore = 0, minuteOfDay = 540)
        val now = LocalDate.parse("2027-01-01").atStartOfDay(zone).toInstant().toEpochMilli()

        val result = ReminderPlan.build(monthlyLoan, 100_000, listOf(rule), emptyList(), now, zone)

        assertEquals(1, result.size)
        assertEquals(20, java.time.Instant.ofEpochMilli(result.single().triggerAtMillis).atZone(zone).dayOfMonth)
        assertEquals(2, java.time.Instant.ofEpochMilli(result.single().triggerAtMillis).atZone(zone).monthValue)
    }

    @Test fun overdueNudgesAreCappedAndScheduledForFutureDays() {
        val overdue = loan.copy(dueDate = LocalDate.parse("2026-12-10"))
        val now = LocalDate.parse("2026-12-11").atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val result = ReminderPlan.build(overdue, 0, emptyList(), emptyList(), now, zone, overdueEveryDays = 1, overdueLimit = 3)
        assertEquals(3, result.size)
        assertTrue(result.all { it.isOverdueNudge })
        assertEquals(listOf(11, 12, 13), result.map { java.time.Instant.ofEpochMilli(it.triggerAtMillis).atZone(zone).dayOfMonth })
    }
}
