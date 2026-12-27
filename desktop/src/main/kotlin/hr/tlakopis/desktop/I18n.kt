package hr.tlakopis.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hr.tlakopis.core.BpCategory
import hr.tlakopis.core.DayPeriod
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Lang(val label: String, val locale: Locale) {
    HR("Hrvatski", Locale.forLanguageTag("hr-HR")),
    EN("English", Locale.ENGLISH),
    ;

    companion object {
        /** Zadani jezik: hrvatski ako je Windows na hrvatskom (ili srodnom jeziku), inače engleski. */
        fun system(): Lang = if (Locale.getDefault().language in setOf("hr", "bs", "sr", "sh")) HR else EN
    }
}

/**
 * Jezik sučelja. Stanje je Compose state pa promjena jezika odmah osvježi cijeli prozor.
 * Tekstovi su uz mjesto upotrebe kao par [tr] ("hrvatski", "English").
 */
object I18n {
    var lang by mutableStateOf(Lang.system())
}

fun tr(hr: String, en: String): String = if (I18n.lang == Lang.EN) en else hr

val BpCategory.label: String get() = tr(labelHr, labelEn)
val DayPeriod.label: String get() = tr(labelHr, labelEn)

/** Datum za prikaz i unos: 24.12.2026. (HR) ili 24/12/2026 (EN). */
val DATE_FMT: DateTimeFormatter get() = if (I18n.lang == Lang.EN) DATE_EN else DATE_HR
val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_HR = DateTimeFormatter.ofPattern("dd.MM.yyyy.")
private val DATE_EN = DateTimeFormatter.ofPattern("dd/MM/yyyy")
val DATE_HINT: String get() = tr("dd.mm.gggg.", "dd/mm/yyyy")
