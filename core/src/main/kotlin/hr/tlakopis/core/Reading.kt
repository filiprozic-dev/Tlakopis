package hr.tlakopis.core

import java.time.LocalDateTime

/** Jedno mjerenje, neovisno o bazi podataka. */
data class Reading(
    val id: Long = 0,
    val measuredAt: LocalDateTime,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int? = null,
    val period: DayPeriod,
    val note: String? = null,
)
