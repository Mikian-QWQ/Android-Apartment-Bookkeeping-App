package com.aptledger.app.domain.util

import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

interface ClockProvider {
    fun today(): LocalDate
    fun currentMonth(): YearMonth
    fun nowMillis(): Long
    fun zoneId(): ZoneId
}

class SystemClockProvider(
    private val clock: Clock = Clock.systemDefaultZone()
) : ClockProvider {
    override fun today(): LocalDate = LocalDate.now(clock)

    override fun currentMonth(): YearMonth = YearMonth.now(clock)

    override fun nowMillis(): Long = clock.millis()

    override fun zoneId(): ZoneId = clock.zone
}
