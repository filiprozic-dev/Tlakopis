package hr.tlakopis.desktop

import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.Reading
import java.io.File
import java.time.format.DateTimeFormatter

/**
 * CSV za Excel, UTF-8 s BOM-om. Hrvatski: točka-zarez i datum 24.12.2026. (Excel s hrvatskim postavkama);
 * engleski: zarez i ISO datum 2026-12-24.
 */
object CsvExport {
    private val TIME = DateTimeFormatter.ofPattern("HH:mm")

    fun toCsv(readings: List<Reading>, guideline: Guideline, lang: Lang = Lang.HR): String = buildString {
        val en = lang == Lang.EN
        val sep = if (en) "," else ";"
        val date = DateTimeFormatter.ofPattern(if (en) "yyyy-MM-dd" else "dd.MM.yyyy.")
        append('\uFEFF')
        append(
            if (en) "Date,Time,Time of day,Systolic,Diastolic,Pulse,Status,Note\r\n"
            else "Datum;Vrijeme;Doba dana;Sistolički;Dijastolički;Puls;Status;Napomena\r\n",
        )
        for (r in readings.sortedBy { it.measuredAt }) {
            val cat = Classifier.classify(r.systolic, r.diastolic, guideline)
            listOf(
                r.measuredAt.format(date),
                r.measuredAt.format(TIME),
                if (en) r.period.labelEn else r.period.labelHr,
                r.systolic.toString(),
                r.diastolic.toString(),
                r.pulse?.toString() ?: "",
                if (en) cat.labelEn else cat.labelHr,
                r.note ?: "",
            ).joinTo(this, sep) { escape(it, sep) }
            append("\r\n")
        }
    }

    private fun escape(v: String, sep: String) = if (v.contains(sep) || v.any { it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v

    fun write(file: File, readings: List<Reading>, guideline: Guideline, lang: Lang = Lang.HR) =
        file.writeText(toCsv(readings, guideline, lang), Charsets.UTF_8)
}
