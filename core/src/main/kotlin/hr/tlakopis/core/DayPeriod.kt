package hr.tlakopis.core

import java.time.LocalTime

enum class DayPeriod(val labelHr: String, val labelEn: String) {
    NIGHT("Noć", "Night"),
    MORNING("Jutro", "Morning"),
    AFTERNOON("Popodne", "Afternoon"),
    EVENING("Večer", "Evening"),
}

/**
 * Granice perioda u satima (0–23). Zadano: Noć 00–06, Jutro 06–12, Popodne 12–18, Večer 18–24.
 * Mora vrijediti morningStart < afternoonStart < eveningStart.
 */
data class PeriodBoundaries(
    val morningStart: Int = 6,
    val afternoonStart: Int = 12,
    val eveningStart: Int = 18,
) {
    init {
        require(morningStart in 1..23 && afternoonStart in 1..23 && eveningStart in 1..23) { "Sati moraju biti 1–23" }
        require(morningStart < afternoonStart && afternoonStart < eveningStart) { "Granice moraju rasti" }
    }

    fun periodFor(time: LocalTime): DayPeriod {
        val h = time.hour
        return when {
            h < morningStart -> DayPeriod.NIGHT
            h < afternoonStart -> DayPeriod.MORNING
            h < eveningStart -> DayPeriod.AFTERNOON
            else -> DayPeriod.EVENING
        }
    }
}
