package com.bootscreen.debtnote.domain.model

import java.time.LocalDate

enum class LoanStatus {
    UPCOMING, DUE_TODAY, OVERDUE, PARTIALLY_PAID, PAID
}

data class LoanStatusSnapshot(
    val status: LoanStatus,
    val paidMinor: Long,
    val outstandingMinor: Long,
    val progress: Float
)

object ComputeLoanStatus {
    fun calculate(totalDueMinor: Long, paidMinor: Long, dueDate: LocalDate, today: LocalDate): LoanStatusSnapshot {
        require(totalDueMinor > 0) { "Total due must be positive." }
        require(paidMinor >= 0) { "Paid amount cannot be negative." }
        require(paidMinor <= totalDueMinor) { "Payments cannot exceed total due." }
        val outstanding = totalDueMinor - paidMinor
        val status = when {
            outstanding == 0L -> LoanStatus.PAID
            dueDate.isBefore(today) -> LoanStatus.OVERDUE
            dueDate.isEqual(today) -> LoanStatus.DUE_TODAY
            paidMinor > 0L -> LoanStatus.PARTIALLY_PAID
            else -> LoanStatus.UPCOMING
        }
        return LoanStatusSnapshot(
            status = status,
            paidMinor = paidMinor,
            outstandingMinor = outstanding,
            progress = (paidMinor.toDouble() / totalDueMinor.toDouble()).toFloat().coerceIn(0f, 1f)
        )
    }
}
