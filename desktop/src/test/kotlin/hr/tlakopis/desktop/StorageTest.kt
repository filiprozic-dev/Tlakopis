package hr.tlakopis.desktop

import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.Reading
import java.io.File
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StorageTest {
    private fun tmp() = File.createTempFile("tlakopis", ".db").also { it.delete(); it.deleteOnExit() }
    private val r = Reading(measuredAt = LocalDateTime.of(2026, 1, 10, 7, 30), systolic = 128, diastolic = 84, pulse = 66, period = DayPeriod.MORNING)

    @Test fun repeatedDownloadIsDeduplicated() {
        val s = Storage(tmp())
        assertEquals(2, s.insertAll(listOf(r, r.copy(systolic = 130)), "microlife"))
        assertEquals(0, s.insertAll(listOf(r, r.copy(systolic = 130)), "microlife"))
        assertEquals(2, s.all().size)
    }

    @Test fun settingsPersist() {
        val f = tmp()
        Storage(f).guideline = Guideline.AHA
        assertEquals(Guideline.AHA, Storage(f).guideline)
    }

    @Test fun csvHasHeaderAndSemicolons() {
        val csv = CsvExport.toCsv(listOf(r.copy(note = "nakon kave; umoran")), Guideline.ESC_ESH)
        val lines = csv.trimStart('\uFEFF').split("\r\n")
        assertEquals("Datum;Vrijeme;Doba dana;Sistolički;Dijastolički;Puls;Status;Napomena", lines[0])
        assertEquals("10.01.2026.;07:30;Jutro;128;84;66;Normalan;\"nakon kave; umoran\"", lines[1])
        assertTrue(csv.startsWith("\uFEFF"))
    }

    @Test fun englishCsvUsesCommasAndIsoDates() {
        val csv = CsvExport.toCsv(listOf(r.copy(note = "after coffee, tired")), Guideline.ESC_ESH, Lang.EN)
        val lines = csv.trimStart('\uFEFF').split("\r\n")
        assertEquals("Date,Time,Time of day,Systolic,Diastolic,Pulse,Status,Note", lines[0])
        assertEquals("2026-01-10,07:30,Morning,128,84,66,Normal,\"after coffee, tired\"", lines[1])
    }

    @Test fun sheetSyncFileCanBeReadBack() {
        val f = File.createTempFile("tlakopis-sync", ".csv").also { it.deleteOnExit() }
        val list = listOf(r.copy(note = "nakon kave, \"umoran\""), r.copy(measuredAt = r.measuredAt.plusHours(12), systolic = 135, pulse = null))
        SheetSync.write(f, list)
        val back = SheetSync.read(f, hr.tlakopis.core.PeriodBoundaries())
        assertEquals(2, back.size)
        assertEquals("nakon kave, \"umoran\"", back[0].note)
        assertEquals(null, back[1].pulse)
        val s = Storage(tmp())
        assertEquals(2, s.insertAll(back, source = "sync"))
        assertEquals(0, s.insertAll(SheetSync.read(f, hr.tlakopis.core.PeriodBoundaries()), source = "sync"))
    }

    @Test fun xlsxHasSummaryAndSheetPerYear() {
        val f = File.createTempFile("tlakopis", ".xlsx").also { it.deleteOnExit() }
        XlsxExport.write(f, listOf(r, r.copy(measuredAt = r.measuredAt.minusYears(1), systolic = 141)), Guideline.ESC_ESH)
        java.util.zip.ZipFile(f).use { z ->
            val names = z.entries().toList().map { it.name }
            assertEquals(3, names.count { it.startsWith("xl/worksheets/sheet") }, names.toString())
            val wb = z.getInputStream(z.getEntry("xl/workbook.xml")).readBytes().decodeToString()
            assertTrue(wb.indexOf("Sažetak") < wb.indexOf("2026") && wb.indexOf("2026") < wb.indexOf("2025"), wb)
        }
    }

    @Test fun readingsGroupedByYearMonthDay() {
        val list = listOf(r, r.copy(id = 2, measuredAt = r.measuredAt.plusHours(10)), r.copy(id = 3, measuredAt = r.measuredAt.minusYears(1)))
        val g = groupByYear(list)
        assertEquals(listOf(2026, 2025), g.map { it.year })
        val day = g[0].months[0].days[0]
        assertEquals(2, day.readings.size)
        assertTrue(day.readings[0].measuredAt < day.readings[1].measuredAt)
    }

    @Test fun languageSettingPersists() {
        val f = tmp()
        Storage(f).language = Lang.EN
        assertEquals(Lang.EN, Storage(f).language)
    }

    @Test fun yearFixCorrectsExistingAndFutureImports() {
        val s = Storage(tmp())
        val wrong = r.copy(measuredAt = LocalDateTime.of(2049, 12, 24, 19, 12))
        s.insertAll(listOf(wrong), "microlife", raws = listOf("RAW-A"))
        assertEquals(1, s.addYearFix(2049, 2026))
        assertEquals(LocalDateTime.of(2026, 12, 24, 19, 12), s.all().single().measuredAt)
        // Isti zapis ponovno s tlakomjera: ne smije se dodati, ni s krivom ni s ispravljenom godinom
        assertEquals(0, s.insertAll(listOf(applyYearFix(wrong.measuredAt, s.yearFixes()).let { wrong.copy(measuredAt = it) }), "microlife", raws = listOf("RAW-A")))
        assertEquals(1, s.all().size)
    }

    @Test fun editedOrDeletedDeviceReadingsNotReimported() {
        val s = Storage(tmp())
        s.insertAll(listOf(r, r.copy(systolic = 150)), "microlife", raws = listOf("RAW-1", "RAW-2"))
        val first = s.all().first { it.systolic == 128 }
        s.updateDateTime(first.id, first.measuredAt.plusDays(1), first.period)
        s.delete(s.all().first { it.systolic == 150 }.id)
        assertEquals(0, s.insertAll(listOf(r, r.copy(systolic = 150)), "microlife", raws = listOf("RAW-1", "RAW-2")))
        assertEquals(1, s.all().size)
    }

    @Test fun leapDayYearFix() =
        assertEquals(LocalDateTime.of(2027, 2, 28, 8, 0), applyYearFix(LocalDateTime.of(2048, 2, 29, 8, 0), mapOf(2048 to 2027)))

    @Test fun sheetSyncCsv() {
        val csv = SheetSync.toCsv(listOf(r.copy(note = "a, b")))
        assertEquals(SheetSync.HEADER + "\n2026-01-10,07:30,Jutro,128,84,66,\"a, b\"\n", csv)
    }
}
