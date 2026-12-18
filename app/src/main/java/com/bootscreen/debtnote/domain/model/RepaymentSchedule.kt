package com.bootscreen.debtnote.domain.model

import com.bootscreen.debtnote.data.db.LoanEntity
import com.bootscreen.debtnote.data.db.PaymentEntity
import java.time.LocalDate

data class ScheduledInstallment(
    val number: Int,
    val amountMinor: Long,
    val dueDate: LocalDate,
    val paidMinor: Long,
    val remainingMinor: Long
)

object RepaymentSchedule {
    fun installments(loan: LoanEntity, totalPaidMinor: Long, payments: List<PaymentEntity> = emptyList()): List<ScheduledInstallment> {
        require(loan.installmentCount in 1..60)
        require(totalPaidMinor in 0L..loan.totalDueMinor)
        val firstDate = loan.firstInstallmentDate ?: loan.dueDate
        val custom = loan.installmentPlan?.split(";")?.filter(String::isNotBlank)?.map { part ->
            val pieces = part.split("@", limit = 2)
            require(pieces.size == 2)
            pieces[0].toLong() to LocalDate.parse(pieces[1])
        }
        val base = loan.totalDueMinor / loan.installmentCount
        val remainder = loan.totalDueMinor % loan.installmentCount
        val plan = List(loan.installmentCount) { index ->
            custom?.getOrNull(index) ?: ((base + if (index.toLong() < remainder) 1L else 0L) to firstDate.plusMonths(index.toLong()))
        }
        require(plan.all { it.first > 0L } && plan.sumOf { it.first } == loan.totalDueMinor)
        val explicitPaid = LongArray(loan.installmentCount)
        payments.filter { it.installmentNumber != null }.forEach { payment ->
            val index = payment.installmentNumber!! - 1
            require(index in explicitPaid.indices)
            explicitPaid[index] = Math.addExact(explicitPaid[index], payment.amountMinor)
        }
        var unassignedPaid = if (payments.isEmpty()) totalPaidMinor else payments.filter { it.installmentNumber == null }.sumOf { it.amountMinor }
        return plan.mapIndexed { index, (amount, date) ->
            val fixed = explicitPaid[index].coerceAtMost(amount)
            val legacy = minOf(amount - fixed, unassignedPaid).also { unassignedPaid -= it }
            val paid = fixed + legacy
            ScheduledInstallment(index + 1, amount, date, paid, amount - paid)
        }
    }

    fun encode(items: List<ScheduledInstallment>): String =
        items.joinToString(";") { "${it.amountMinor}@${it.dueDate}" }

    fun nextDueDate(loan: LoanEntity, totalPaidMinor: Long): LocalDate =
        installments(loan, totalPaidMinor).firstOrNull { it.remainingMinor > 0L }?.dueDate ?: loan.dueDate

    fun nextInstallment(loan: LoanEntity, totalPaidMinor: Long): ScheduledInstallment? =
        installments(loan, totalPaidMinor).firstOrNull { it.remainingMinor > 0L }
}
