package hr.tlakopis.core

import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatisticsTest {
    private fun r(day: Int, h: Int, s: Int, d: Int, p: Int?, note: String? = null) = Reading(
        measuredAt = LocalDateTime.of(2026, 1, day, h, 0),
        systolic = s, diastolic = d, pulse = p,
        period = PeriodBoundaries().periodFor(LocalDateTime.of(2026, 1, day, h, 0).toLocalTime()),
        note = note,
    )

    private val data = listOf(
        r(1, 7, 120, 80, 60),
        r(1, 19, 130, 90, 70, "nakon šetnje"),
        r(2, 7, 124, 82, null),
        r(2, 8, 126, 84, 64),
        LocalDateTime.of(2026, 2, 1, 7, 0).let { Reading(measuredAt = it, systolic = 200, diastolic = 120, period = DayPeriod.MORNING) },
    )

    @Test fun monthSummaryFiltersAndAverages() {
        val m = Statistics.monthSummary(YearMonth.of(2026, 1), data)
        assertEquals(BpAverage(125, 84, 65, 4), m.overall)
        assertEquals(BpAverage(123, 82, 62, 3), m.byPeriod[DayPeriod.MORNING])
        assertEquals(BpAverage(130, 90, 70, 1), m.byPeriod[DayPeriod.EVENING])
        assertEquals(130, m.max!!.systolic)
        assertEquals(120, m.min!!.systolic)
        assertEquals(2, m.days.size)
        assertEquals(listOf("nakon šetnje"), m.days[0].notes)
        assertEquals(BpAverage(125, 83, 64, 2), m.days[1].byPeriod[DayPeriod.MORNING])
    }

    @Test fun emptyMonth() {
        val m = Statistics.monthSummary(YearMonth.of(2025, 5), data)
        assertNull(m.overall)
        assertEquals(0, m.days.size)
    }
}
