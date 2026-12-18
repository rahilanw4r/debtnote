package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.LoanType
import com.bootscreen.debtnote.data.db.ReminderMode
import com.bootscreen.debtnote.data.db.ReminderRuleEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class PlannedReminder(
    val loanId: Long,
    val triggerAtMillis: Long,
    val daysBefore: Int,
    val isOverdueNudge: Boolean = false
)

object ReminderPlan {
    fun build(
        loan: LoanEntity,
        paidMinor: Long,
        globalRules: List<ReminderRuleEntity>,
        customRules: List<ReminderRuleEntity>,
        nowMillis: Long,
        zone: ZoneId,
        overdueEveryDays: Int? = null,
        overdueLimit: Int = 14
    ): List<PlannedReminder> {
        require(loan.totalDueMinor > 0L)
        require(paidMinor in 0L..loan.totalDueMinor)
        if (paidMinor == loan.totalDueMinor || loan.reminderMode == ReminderMode.OFF) return emptyList()

        val rules = when (loan.reminderMode) {
            ReminderMode.OFF -> emptyList()
            ReminderMode.DEFAULT -> globalRules
            ReminderMode.CUSTOM -> customRules
        }.filter { it.enabled && it.daysBefore in 0..30 && it.minuteOfDay in 0..1439 }

        val dueDate = RepaymentSchedule.nextDueDate(loan, paidMinor)
        val now = Instant.ofEpochMilli(nowMillis)
        val planned = rules.mapNotNull { rule ->
            val date = dueDate.minusDays(rule.daysBefore.toLong())
            val time = LocalDateTime.of(date, java.time.LocalTime.of(rule.minuteOfDay / 60, rule.minuteOfDay % 60))
            val trigger = time.atZone(zone).toInstant().toEpochMilli()
            if (trigger > nowMillis) PlannedReminder(loan.id, trigger, rule.daysBefore) else null
        }.toMutableList()

        if (overdueEveryDays != null && overdueEveryDays in setOf(1, 2, 7) && overdueLimit > 0) {
            val today = now.atZone(zone).toLocalDate()
            if (dueDate.isBefore(today)) {
                val interval = overdueEveryDays.toLong()
                val firstNudgeDate = dueDate.plusDays(1)
                val daysSinceFirstNudge = java.time.temporal.ChronoUnit.DAYS
                    .between(firstNudgeDate, today)
                    .coerceAtLeast(0L)
                val skippedIntervals = daysSinceFirstNudge / interval
                var date = firstNudgeDate.plusDays(skippedIntervals * interval)
                // Skip today's 9 AM slot if it has already passed; never return an all-past plan.
                while (date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli() <= nowMillis) {
                    date = date.plusDays(interval)
                }
                repeat(overdueLimit.coerceIn(1, 30)) { index ->
                    val trigger = date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                    planned += PlannedReminder(loan.id, trigger, -(index + 1), true)
                    date = date.plusDays(interval)
                }
            }
        }
        return planned.distinctBy { it.triggerAtMillis to it.isOverdueNudge }.sortedBy { it.triggerAtMillis }
    }
}
