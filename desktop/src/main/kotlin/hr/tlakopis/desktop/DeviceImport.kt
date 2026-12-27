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

/** HID prijenos preko hid4java (hidapi). */
private class Hid4JavaTransport(private val device: HidDevice) : HidTransport {
    override fun write(report: ByteArray) {
        val written = device.write(report, report.size, 0x00.toByte())
        if (written < 0) throw MicrolifeException("Slanje na tlakomjer nije uspjelo: ${device.lastErrorMessage}")
    }

    override fun read(timeoutMs: Int): ByteArray? {
        val buf = ByteArray(8)
        val n = device.read(buf, timeoutMs)
        return if (n <= 0) null else buf.copyOf(n)
    }
}

object DeviceImport {

    /** Spaja se na Microlife tlakomjer, preuzima mjerenja i zatvara vezu. */
    fun download(): DeviceDownload {
        val spec = HidServicesSpecification().apply { isAutoStart = false }
        val services = HidManager.getHidServices(spec)
        services.start()
        try {
            val device = services.getHidDevice(MicrolifeProtocol.VENDOR_ID, MicrolifeProtocol.PRODUCT_ID, null)
                ?: throw MicrolifeException(
                    "Tlakomjer nije pronađen. Spoji ga USB kabelom na računalo i pokušaj ponovno.",
                )
            if (!device.isOpen && !device.open()) {
                throw MicrolifeException("Tlakomjer se ne može otvoriti: ${device.lastErrorMessage ?: "nepoznata greška"}. Je li stari Microlife program otvoren?")
            }
            try {
                return MicrolifeClient(Hid4JavaTransport(device)).download()
            } finally {
                device.close()
            }
        } finally {
            services.shutdown()
        }
    }

    fun toReadings(download: DeviceDownload, boundaries: PeriodBoundaries): List<Reading> =
        download.readings.map {
            Reading(
                measuredAt = it.measuredAt,
                systolic = it.systolic,
                diastolic = it.diastolic,
                pulse = it.pulse,
                period = boundaries.periodFor(it.measuredAt.toLocalTime()),
            )
        }
}
