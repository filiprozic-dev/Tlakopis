package hr.tlakopis.core

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

data class BpAverage(val systolic: Int, val diastolic: Int, val pulse: Int?, val count: Int)

/** Sažetak jednog dana: prosjek po periodu i ukupno (kao "Dnevni sažetak" u Sheetsu). */
data class DaySummary(
    val date: LocalDate,
    val byPeriod: Map<DayPeriod, BpAverage>,
    val overall: BpAverage,
    val notes: List<String>,
)

data class MonthSummary(
    val month: YearMonth,
    val byPeriod: Map<DayPeriod, BpAverage>,
    val overall: BpAverage?,
    val min: Reading?,
    val max: Reading?,
    val days: List<DaySummary>,
)

object Statistics {

    fun average(readings: List<Reading>): BpAverage? {
        if (readings.isEmpty()) return null
        val pulses = readings.mapNotNull { it.pulse }
        return BpAverage(
            systolic = readings.map { it.systolic }.average().roundToInt(),
            diastolic = readings.map { it.diastolic }.average().roundToInt(),
            pulse = if (pulses.isEmpty()) null else pulses.average().roundToInt(),
            count = readings.size,
        )
    }

    fun daySummaries(readings: List<Reading>): List<DaySummary> =
        readings.groupBy { it.measuredAt.toLocalDate() }
            .toSortedMap()
            .map { (date, dayReadings) ->
                DaySummary(
                    date = date,
                    byPeriod = byPeriod(dayReadings),
                    overall = average(dayReadings)!!,
                    notes = dayReadings.sortedBy { it.measuredAt }.mapNotNull { it.note?.takeIf(String::isNotBlank) },
                )
            }

    fun monthSummary(month: YearMonth, allReadings: List<Reading>): MonthSummary {
        val readings = allReadings.filter { YearMonth.from(it.measuredAt) == month }
        return MonthSummary(
            month = month,
            byPeriod = byPeriod(readings),
            overall = average(readings),
            // "najviši" i "najniži" po sistoličkom, pa dijastoličkom
            min = readings.minWithOrNull(compareBy<Reading>({ it.systolic }, { it.diastolic })),
            max = readings.maxWithOrNull(compareBy<Reading>({ it.systolic }, { it.diastolic })),
            days = daySummaries(readings),
        )
    }

    private fun byPeriod(readings: List<Reading>): Map<DayPeriod, BpAverage> =
        readings.groupBy { it.period }
            .mapValues { (_, r) -> average(r)!! }
            .toSortedMap()
}
