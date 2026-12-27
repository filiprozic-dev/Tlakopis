package hr.tlakopis.desktop

import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.Reading
import java.io.File
import java.time.format.DateTimeFormatter

/** CSV za Excel u hrvatskim postavkama: točka-zarez, UTF-8 s BOM-om. */
object CsvExport {
    private val DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.")
    private val TIME = DateTimeFormatter.ofPattern("HH:mm")

    fun toCsv(readings: List<Reading>, guideline: Guideline): String = buildString {
        append('\uFEFF')
        append("Datum;Vrijeme;Doba dana;Sistolički;Dijastolički;Puls;Status;Napomena\r\n")
        for (r in readings.sortedBy { it.measuredAt }) {
            val status = Classifier.classify(r.systolic, r.diastolic, guideline).labelHr
            listOf(
                r.measuredAt.format(DATE),
                r.measuredAt.format(TIME),
                r.period.labelHr,
                r.systolic.toString(),
                r.diastolic.toString(),
                r.pulse?.toString() ?: "",
                status,
                r.note ?: "",
            ).joinTo(this, ";") { escape(it) }
            append("\r\n")
        }
    }

    private fun escape(v: String) = if (v.any { it == ';' || it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v

    fun write(file: File, readings: List<Reading>, guideline: Guideline) = file.writeText(toCsv(readings, guideline), Charsets.UTF_8)
}
