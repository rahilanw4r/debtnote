package com.bootscreen.debtnote.core.money
import org.junit.Assert.*
import org.junit.Test
class MoneyFormatterTest {
 @Test fun formatsIndianGroupingAndPaise() {
  assertEquals("₹1,25,000.50",MoneyFormatter.format(Money(12_500_050)))
 }
 @Test fun parsesIndianGroupedAmountExactly() {
  assertEquals(Money(12_500_050),MoneyFormatter.parse("1,25,000.50"))
 }
 @Test fun parsesWholeRupees() { assertEquals(Money(12_500_000),MoneyFormatter.parse("1,25,000")) }
 @Test fun rejectsMoreThanTwoDecimalPlaces() { assertNull(MoneyFormatter.parse("10.999")) }
 @Test fun rejectsInvalidInput() {
  assertNull(MoneyFormatter.parse("₹1,000")); assertNull(MoneyFormatter.parse("abc"))
 }
 @Test fun rejectsMalformedIndianGrouping() {
  assertNull(MoneyFormatter.parse("1,,000"))
  assertNull(MoneyFormatter.parse("123,45,678"))
  assertNull(MoneyFormatter.parse("1,2,345"))
  assertNull(MoneyFormatter.parse("12,3456"))
 }
 @Test fun acceptsMultipleIndianGroupingLevels() {
  assertEquals(Money(123_456_700), MoneyFormatter.parse("12,34,567"))
  assertEquals(Money(123_456_789), MoneyFormatter.parse("12,34,567.89"))
 }
 @Test fun detectsOverflow() { assertNull(MoneyFormatter.parse("999999999999999999999999999999.00")) }
}
