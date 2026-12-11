package hr.tlakopis.ui.components

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val HR: Locale = Locale.forLanguageTag("hr-HR")
val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy.", HR)
val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", HR)

fun LocalDateTime.dayAndTime(): String = "${toLocalDate().shortDay()} ${format(TIME)}"

fun LocalDate.shortDay(): String {
    val today = LocalDate.now()
    return when (this) {
        today -> "Danas"
        today.minusDays(1) -> "Jučer"
        else -> "${dayOfWeek.getDisplayName(TextStyle.SHORT, HR).replaceFirstChar { it.uppercase() }} ${format(DateTimeFormatter.ofPattern("dd.MM.", HR))}"
    }
}

fun YearMonth.label(): String =
    "${month.getDisplayName(TextStyle.FULL_STANDALONE, HR).replaceFirstChar { it.uppercase() }} $year."
