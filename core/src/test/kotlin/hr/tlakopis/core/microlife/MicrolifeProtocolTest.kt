package hr.tlakopis.core.microlife

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MicrolifeProtocolTest {

    /** Gradi zapis od 32 znaka kako ga šalje uređaj (izmišljene vrijednosti). */
    private fun record(dt: String, sys: Int, dia: Int, pulse: Int): String {
        val word = sys.toLong() or (dia.toLong() shl 10) or (pulse.toLong() shl 20)
        return dt + "000000" + "%08X".format(word) + "00000000"
    }

    private fun header(count: Int, id: String): String {
        val idHex = id.map { "%02X".format(it.code) }.joinToString("")
        return ("%04X".format(count) + "0000" + idHex).padEnd(32, '9')
    }

    private fun withChecksum(body: String): ByteArray {
        val sum = body.sumOf { it.code } % 256
        return byteArrayOf(0x06) + (body + "%02X".format(sum)).toByteArray(Charsets.US_ASCII)
    }

    private val body = header(2, "FILIP") + record("2601101230", 128, 84, 66) + record("2601111805", 141, 92, 72)

    @Test fun parsesRecords() {
        val d = MicrolifeProtocol.parseCycles(body.toByteArray())
        assertEquals("FILIP", d.userId)
        assertEquals(
            listOf(
                DeviceReading(LocalDateTime.of(2026, 1, 10, 12, 30), 128, 84, 66),
                DeviceReading(LocalDateTime.of(2026, 1, 11, 18, 5), 141, 92, 72),
            ),
            d.readings.map { it.copy(raw = "") },
        )
    }

    @Test fun rawRecordKept() {
        val d = MicrolifeProtocol.parseCycles(body.toByteArray())
        assertEquals(32, d.readings[0].raw.length)
        assertEquals("000000", d.readings[0].flags)
    }

    @Test fun info() {
        val idHex = "FILIP".map { "%02X".format(it.code) }.joinToString("").padEnd(22, '9')
        val i = MicrolifeProtocol.parseInfo("$idHex,05.00\r\n".toByteArray())
        assertEquals(DeviceInfo("FILIP", "05.00"), i)
    }

    @Test fun dateTimeArgumentMatchesReference() {
        // Referenca izračunata Python kodom iz joergmlpts/bpm_usb.py za 27.12.2026. 20:35:09
        val a = String(MicrolifeProtocol.dateTimeArgument(LocalDateTime.of(2026, 12, 27, 20, 35, 9)))
        assertEquals("12272026203509" + "0".repeat(66), a.dropLast(2))
        val sum = a.dropLast(2).sumOf { it.code } % 256
        assertEquals("%02x".format(sum), a.takeLast(2))
    }

    @Test fun invalidDateSkipped() = assertNull(MicrolifeProtocol.parseRecord(record("9999999999", 120, 80, 60)))

    @Test fun checksum() {
        val ok = withChecksum("ABC123")
        assertEquals("ABC123", String(MicrolifeProtocol.verify(ok)!!))
        val bad = ok.copyOf().also { it[it.size - 1] = '0'.code.toByte() }
        assertNull(MicrolifeProtocol.verify(bad))
    }

    @Test fun framing() {
        val f = MicrolifeProtocol.frame(byteArrayOf(0x12, 0x16, 0x18, 0x22))
        assertEquals(listOf<Byte>(4, 0x12, 0x16, 0x18, 0x22, 0, 0, 0), f.toList())
    }

    /** Lažni uređaj: na naredbu 0x22 vraća odgovor razlomljen u izvještaje od 8 bajtova. */
    private class FakeDevice(private val response: ByteArray, private var garbageFirst: Int = 0) : HidTransport {
        val written = mutableListOf<ByteArray>()
        private val queue = ArrayDeque<ByteArray>()
        override fun write(report: ByteArray) {
            written += report
            val payload = if (garbageFirst-- > 0) byteArrayOf(0x15, 0x30) else response
            payload.toList().chunked(7).forEach { chunk ->
                queue += byteArrayOf(chunk.size.toByte()) + chunk.toByteArray() + ByteArray(7 - chunk.size)
            }
        }
        override fun read(timeoutMs: Int): ByteArray? = queue.removeFirstOrNull()
    }

    @Test fun clientDownloadsWithRetry() {
        val dev = FakeDevice(withChecksum(body), garbageFirst = 2)
        val d = MicrolifeClient(dev).download()
        assertEquals(2, d.readings.size)
        assertEquals(3, dev.written.size)
    }

    @Test fun setDateTimeSendsAckedArgument() {
        val dev = object : HidTransport {
            val written = mutableListOf<ByteArray>()
            private val queue = ArrayDeque<ByteArray>()
            override fun write(report: ByteArray) {
                written += report
                if (written.size == 1) queue += byteArrayOf(1, 0x06, 0, 0, 0, 0, 0, 0)
            }
            override fun read(timeoutMs: Int): ByteArray? = queue.removeFirstOrNull()
        }
        MicrolifeClient(dev).setDateTime(LocalDateTime.of(2026, 12, 27, 20, 35, 9))
        val sent = MicrolifeProtocol.unframe(dev.written.drop(1))
        assertEquals(String(MicrolifeProtocol.dateTimeArgument(LocalDateTime.of(2026, 12, 27, 20, 35, 9))), String(sent))
        assertEquals(1 + 12, dev.written.size) // naredba + 82 znaka u komadima po 7
    }

    @Test fun clientGivesUp() {
        val dev = FakeDevice(byteArrayOf(0x15), garbageFirst = 100)
        assertFailsWith<MicrolifeException> { MicrolifeClient(dev, maxRetries = 3).download() }
    }
}
