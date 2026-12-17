package com.bootscreen.debtnote.domain.model
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
class PaymentBalanceTest {
 @Test fun outstandingBalanceDecreasesWithPartialPayments() {
  assertEquals(7_500L, outstanding(10_000L, listOf(1_500L, 1_000L)))
 }
 @Test fun fullPaymentLeavesZeroOutstanding() {
  assertEquals(0L, outstanding(10_000L, listOf(4_000L, 6_000L)))
 }
 @Test fun overpaymentIsRejected() {
  assertThrows(IllegalArgumentException::class.java) { outstanding(10_000L, listOf(10_001L)) }
 }
 private fun outstanding(total: Long, payments: List<Long>): Long {
  require(total > 0)
  require(payments.all { it > 0 })
  val paid = payments.fold(0L) { sum, amount -> Math.addExact(sum, amount) }
  require(paid <= total) { "Payments cannot exceed total due." }
  return total - paid
 }
}
