package hr.tlakopis.desktop

import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.Reading
import hr.tlakopis.core.Statistics
import org.dhatim.fastexcel.Workbook
import org.dhatim.fastexcel.Worksheet
import java.io.File
import java.io.OutputStream
import java.time.YearMonth

/**
 * Excel izvoz: list "Sažetak" (prosjek po godini i mjesecu) i po jedan list za svaku godinu,
 * mjerenja od najstarijeg prema najnovijem. Datumi i brojevi su pravi Excel datumi/brojevi.
 */
object XlsxExport {
    fun write(file: File, readings: List<Reading>, guideline: Guideline, lang: Lang = Lang.HR) =
        file.outputStream().use { write(it, readings, guideline, lang) }

    fun write(out: OutputStream, readings: List<Reading>, guideline: Guideline, lang: Lang = Lang.HR) {
        val en = lang == Lang.EN
        fun t(hr: String, e: String) = if (en) e else hr
        val dateFmt = if (en) "dd/mm/yyyy" else "dd.mm.yyyy."
        val wb = Workbook(out, "Tlakopis", "1.0")
        val byYear = readings.groupBy { it.measuredAt.year }.toSortedMap(compareByDescending { it })

        val sum = wb.newWorksheet(t("Sažetak", "Summary"))
        header(sum, listOf(t("Razdoblje", "Period"), t("Mjerenja", "Readings"), t("Dana", "Days"), "SYS", "DIA", t("Puls", "Pulse"), "Status"))
        var row = 1
        for ((year, inYear) in byYear) {
            row = summaryRow(sum, row, year.toString(), inYear, guideline, en, bold = true)
            inYear.groupBy { YearMonth.from(it.measuredAt) }.toSortedMap(compareByDescending { it }).forEach { (m, inMonth) ->
                val label = "  " + m.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, lang.locale).replaceFirstChar { it.uppercase() } + " ${m.year}"
                row = summaryRow(sum, row, label, inMonth, guideline, en, bold = false)
            }
        }
        widths(sum, listOf(24.0, 11.0, 8.0, 8.0, 8.0, 8.0, 24.0))

        for ((year, inYear) in byYear) {
            val ws = wb.newWorksheet(year.toString())
            header(ws, listOf(t("Datum", "Date"), t("Vrijeme", "Time"), t("Doba dana", "Time of day"), "SYS", "DIA", t("Puls", "Pulse"), "Status", t("Napomena", "Note")))
            inYear.sortedBy { it.measuredAt }.forEachIndexed { i, r ->
                val n = i + 1
                ws.value(n, 0, r.measuredAt.toLocalDate()); ws.style(n, 0).format(dateFmt).set()
                ws.value(n, 1, r.measuredAt.toLocalTime().let { (it.hour * 60 + it.minute) / 1440.0 }); ws.style(n, 1).format("hh:mm").set()
                ws.value(n, 2, if (en) r.period.labelEn else r.period.labelHr)
                ws.value(n, 3, r.systolic)
                ws.value(n, 4, r.diastolic)
                r.pulse?.let { ws.value(n, 5, it) }
                val c = Classifier.classify(r.systolic, r.diastolic, guideline)
                ws.value(n, 6, if (en) c.labelEn else c.labelHr)
                r.note?.let { ws.value(n, 7, it) }
            }
            ws.freezePane(0, 1)
            widths(ws, listOf(13.0, 9.0, 12.0, 7.0, 7.0, 7.0, 24.0, 40.0))
        }
        wb.finish()
    }

    private fun summaryRow(ws: Worksheet, row: Int, label: String, list: List<Reading>, g: Guideline, en: Boolean, bold: Boolean): Int {
        val a = Statistics.average(list) ?: return row
        val c = Classifier.classify(a.systolic, a.diastolic, g)
        ws.value(row, 0, label)
        ws.value(row, 1, a.count)
        ws.value(row, 2, list.map { it.measuredAt.toLocalDate() }.distinct().size)
        ws.value(row, 3, a.systolic)
        ws.value(row, 4, a.diastolic)
        a.pulse?.let { ws.value(row, 5, it) }
        ws.value(row, 6, if (en) c.labelEn else c.labelHr)
        if (bold) ws.range(row, 0, row, 6).style().bold().set()
        return row + 1
    }

    private fun header(ws: Worksheet, titles: List<String>) {
        titles.forEachIndexed { i, s -> ws.value(0, i, s) }
        ws.range(0, 0, 0, titles.size - 1).style().bold().fillColor("E3F0F3").set()
    }

    private fun widths(ws: Worksheet, w: List<Double>) = w.forEachIndexed { i, x -> ws.width(i, x) }
}
