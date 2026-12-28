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

    /** Čita datoteku koju je program ranije zapisao (npr. nakon ponovne instalacije, za vraćanje mjerenja). */
    fun read(file: File, boundaries: hr.tlakopis.core.PeriodBoundaries): List<Reading> {
        val lines = file.readText(Charsets.UTF_8).removePrefix("\uFEFF").lines().filter { it.isNotBlank() }
        require(lines.firstOrNull()?.trim() == HEADER) { "Datoteka nije Tlakopis sinkronizacija." }
        return lines.drop(1).mapNotNull { line ->
            val f = parseLine(line)
            if (f.size < 6) return@mapNotNull null
            runCatching {
                val dt = java.time.LocalDateTime.of(java.time.LocalDate.parse(f[0]), java.time.LocalTime.parse(f[1]))
                Reading(
                    measuredAt = dt,
                    systolic = f[3].toInt(),
                    diastolic = f[4].toInt(),
                    pulse = f[5].toIntOrNull(),
                    period = boundaries.periodFor(dt.toLocalTime()),
                    note = f.getOrNull(6)?.ifBlank { null },
                )
            }.getOrNull()
        }
    }

    private fun parseLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                quoted && c == '"' && line.getOrNull(i + 1) == '"' -> { cur.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString()
        return out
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
