package com.bootscreen.debtnote.core.time
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
class ClockTest {
 @Test fun fixedClockReturnsStableDateAndInstant() {
  val date=LocalDate.of(2026,12,14)
  val clock=FixedClock(date,1234L,ZoneId.of("Asia/Kolkata"))
  assertEquals(date,clock.today())
  assertEquals(1234L,clock.nowMillis())
  assertEquals(ZoneId.of("Asia/Kolkata"),clock.zoneId())
 }
}
