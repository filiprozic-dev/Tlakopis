package hr.tlakopis.core

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DayPeriodTest {
    private val b = PeriodBoundaries()

    @Test fun defaultBoundaries() {
        assertEquals(DayPeriod.NIGHT, b.periodFor(LocalTime.of(0, 0)))
        assertEquals(DayPeriod.NIGHT, b.periodFor(LocalTime.of(5, 59)))
        assertEquals(DayPeriod.MORNING, b.periodFor(LocalTime.of(6, 0)))
        assertEquals(DayPeriod.MORNING, b.periodFor(LocalTime.of(11, 59)))
        assertEquals(DayPeriod.AFTERNOON, b.periodFor(LocalTime.of(12, 0)))
        assertEquals(DayPeriod.AFTERNOON, b.periodFor(LocalTime.of(17, 59)))
        assertEquals(DayPeriod.EVENING, b.periodFor(LocalTime.of(18, 0)))
        assertEquals(DayPeriod.EVENING, b.periodFor(LocalTime.of(23, 59)))
    }

    @Test fun customBoundaries() {
        val c = PeriodBoundaries(morningStart = 5, afternoonStart = 13, eveningStart = 19)
        assertEquals(DayPeriod.MORNING, c.periodFor(LocalTime.of(5, 30)))
        assertEquals(DayPeriod.MORNING, c.periodFor(LocalTime.of(12, 30)))
        assertEquals(DayPeriod.AFTERNOON, c.periodFor(LocalTime.of(18, 30)))
    }

    @Test fun invalidBoundariesRejected() {
        assertFailsWith<IllegalArgumentException> { PeriodBoundaries(12, 6, 18) }
    }
}
