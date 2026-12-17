package com.bootscreen.debtnote.core.time

import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Injectable source of local date/time so date-dependent domain logic is deterministic in tests. */
interface Clock {
    fun today(): LocalDate
    fun nowMillis(): Long
    fun zoneId(): ZoneId
}

class SystemClock @Inject constructor() : Clock {
    override fun today(): LocalDate = LocalDate.now(zoneId())
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}

class FixedClock(
    private val date: LocalDate,
    private val instantMillis: Long = 0L,
    private val zone: ZoneId = ZoneId.of("UTC")
) : Clock {
    override fun today(): LocalDate = date
    override fun nowMillis(): Long = instantMillis
    override fun zoneId(): ZoneId = zone
}
