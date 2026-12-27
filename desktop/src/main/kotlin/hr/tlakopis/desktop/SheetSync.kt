package hr.tlakopis.desktop

import hr.tlakopis.core.Reading
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Izvoz za Google Sheets skriptu (tools/google-sheets/TlakopisSync.gs): strojno čitljiv CSV
 * (zarez, ISO datum), jedan red po mjerenju. Piše se preko privremene datoteke da Drive nikad
 * ne podigne napola zapisanu datoteku.
 */
object SheetSync {
    const val HEADER = "datum,vrijeme,doba_dana,sistolicki,dijastolicki,puls,napomena"

    fun toCsv(readings: List<Reading>): String = buildString {
        append(HEADER).append('\n')
        for (r in readings.sortedBy { it.measuredAt }) {
            listOf(
                r.measuredAt.toLocalDate().toString(),
                "%02d:%02d".format(r.measuredAt.hour, r.measuredAt.minute),
                r.period.labelHr,
                r.systolic.toString(),
                r.diastolic.toString(),
                r.pulse?.toString() ?: "",
                r.note ?: "",
            ).joinTo(this, ",") { v -> if (v.any { it == ',' || it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v }
            append('\n')
        }
    }

    fun write(file: File, readings: List<Reading>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, ".${file.name}.tmp")
        tmp.writeText(toCsv(readings), Charsets.UTF_8)
        try {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: java.nio.file.AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
