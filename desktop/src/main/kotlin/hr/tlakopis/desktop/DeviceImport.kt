package hr.tlakopis.desktop

import hr.tlakopis.core.PeriodBoundaries
import hr.tlakopis.core.Reading
import hr.tlakopis.core.microlife.DeviceDownload
import hr.tlakopis.core.microlife.HidTransport
import hr.tlakopis.core.microlife.MicrolifeClient
import hr.tlakopis.core.microlife.MicrolifeException
import hr.tlakopis.core.microlife.MicrolifeProtocol
import org.hid4java.HidDevice
import org.hid4java.HidManager
import org.hid4java.HidServicesSpecification
import java.time.LocalDateTime

/** HID prijenos preko hid4java (hidapi). */
private class Hid4JavaTransport(private val device: HidDevice) : HidTransport {
    override fun write(report: ByteArray) {
        val written = device.write(report, report.size, 0x00.toByte())
        if (written < 0) throw MicrolifeException(tr("Slanje na tlakomjer nije uspjelo", "Sending to the monitor failed") + ": ${device.lastErrorMessage}")
    }

    override fun read(timeoutMs: Int): ByteArray? {
        val buf = ByteArray(8)
        val n = device.read(buf, timeoutMs)
        return if (n <= 0) null else buf.copyOf(n)
    }
}

object DeviceImport {

    /** Spaja se na Microlife tlakomjer, preuzima mjerenja i zatvara vezu. */
    fun download(setClockFirst: Boolean = false): DeviceDownload = withClient { client ->
        if (setClockFirst) client.setDateTime(LocalDateTime.now())
        client.download()
    }

    fun setClock(): LocalDateTime = withClient { client ->
        val now = LocalDateTime.now()
        client.setDateTime(now)
        now
    }

    /** Sirovi podaci za analizu nepoznatih polja: informacije o uređaju i cijeli odgovor. */
    fun diagnostics(): String = withClient { client ->
        val info = runCatching { client.info() }
        val d = client.download()
        buildString {
            appendLine("Tlakopis – sirovi podaci s tlakomjera Microlife (USB ${"%04x:%04x".format(MicrolifeProtocol.VENDOR_ID, MicrolifeProtocol.PRODUCT_ID)})")
            appendLine("Vrijeme: ${LocalDateTime.now()}")
            appendLine("Korisnik/verzija: ${info.getOrNull() ?: info.exceptionOrNull()?.message}")
            appendLine("Broj zapisa: ${d.readings.size}")
            appendLine()
            appendLine("Zaglavlje: ${d.rawResponse.take(32)}")
            d.rawResponse.drop(32).chunked(32).forEach { appendLine(it) }
        }
    }

    private fun <T> withClient(block: (MicrolifeClient) -> T): T {
        val spec = HidServicesSpecification().apply { isAutoStart = false }
        val services = HidManager.getHidServices(spec)
        services.start()
        try {
            val device = services.getHidDevice(MicrolifeProtocol.VENDOR_ID, MicrolifeProtocol.PRODUCT_ID, null)
                ?: throw MicrolifeException(
                    tr("Tlakomjer nije pronađen. Spoji ga USB kabelom na računalo i pokušaj ponovno.", "Monitor not found. Connect it to the computer with a USB cable and try again."),
                )
            if (!device.isOpen && !device.open()) {
                throw MicrolifeException(tr("Tlakomjer se ne može otvoriti", "Cannot open the monitor") + ": ${device.lastErrorMessage ?: tr("nepoznata greška", "unknown error")}. " + tr("Je li stari Microlife program otvoren?", "Is the old Microlife software running?"))
            }
            try {
                return block(MicrolifeClient(Hid4JavaTransport(device)))
            } finally {
                device.close()
            }
        } finally {
            services.shutdown()
        }
    }

    fun toReadings(download: DeviceDownload, boundaries: PeriodBoundaries, yearFixes: Map<Int, Int> = emptyMap()): List<Reading> =
        download.readings.map {
            Reading(
                measuredAt = applyYearFix(it.measuredAt, yearFixes),
                systolic = it.systolic,
                diastolic = it.diastolic,
                pulse = it.pulse,
                period = boundaries.periodFor(it.measuredAt.toLocalTime()),
            )
        }
}
