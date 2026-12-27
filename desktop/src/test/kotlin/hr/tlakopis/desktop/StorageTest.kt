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
}
