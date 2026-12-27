package hr.tlakopis.core.microlife

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/*
 * Komunikacija s Microlife tlakomjerima preko USB-a (npr. BP A6 PC, USB HID 04b4:5500).
 *
 * Protokol je preuzet iz otvorenog koda (MIT licenca):
 *  - https://github.com/joergmlpts/blood-pressure-monitor (bpm_usb.py), Copyright (c) 2020 joergmlpts
 *  - https://github.com/phako/bpm (analyze.py), Copyright (c) 2019 Jens Georg
 *
 * Ukratko:
 *  - Uređaj šalje i prima HID izvještaje od 8 bajtova. Prvi bajt: donja 4 bita = broj korisnih bajtova (max 7).
 *  - Naredba: 0x12 0x16 0x18 <cmd>. Odgovor: 0x06 (ACK), ASCII sadržaj, 2 ASCII hex znaka kontrolnog zbroja
 *    (zbroj bajtova sadržaja mod 256).
 *  - CMD 0x22 vraća sva mjerenja: 4 hex znamenke broj zapisa, ID korisnika, zatim zapisi od 32 znaka
 *    (yyMMddHHmm na početku, na pozicijama 16–24 32-bitna riječ: sist | dija << 10 | puls << 20).
 *
 * Tlakomjer se ovdje samo čita – ništa se ne mijenja na uređaju.
 */

/** Prijenos HID izvještaja (implementira ga platforma: Windows/hid4java, Android/UsbManager...). */
interface HidTransport {
    /** Šalje izvještaj od 8 bajtova (bez report ID-a). */
    fun write(report: ByteArray)

    /** Čita jedan izvještaj (bez report ID-a) ili vraća null/prazno kad nema više podataka u [timeoutMs]. */
    fun read(timeoutMs: Int): ByteArray?
}

data class DeviceReading(val measuredAt: LocalDateTime, val systolic: Int, val diastolic: Int, val pulse: Int)

data class DeviceDownload(val userId: String, val readings: List<DeviceReading>)

class MicrolifeException(message: String) : Exception(message)

object MicrolifeProtocol {
    const val VENDOR_ID = 0x04B4
    const val PRODUCT_ID = 0x5500

    const val CMD_CYCLES = 0x22
    private val PREFIX = byteArrayOf(0x12, 0x16, 0x18)
    private const val ACK: Byte = 0x06
    private const val HEADER_LENGTH = 32
    private const val RECORD_LENGTH = 32
    private val RECORD_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyMMddHHmm")

    /** Pakira do 7 bajtova u HID izvještaj: [duljina, podaci..., nule]. */
    fun frame(payload: ByteArray): ByteArray {
        require(payload.size <= 7)
        return ByteArray(8).also {
            it[0] = payload.size.toByte()
            payload.copyInto(it, 1)
        }
    }

    /** Spaja korisne bajtove iz niza izvještaja. */
    fun unframe(reports: List<ByteArray>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        for (r in reports) {
            if (r.isEmpty()) continue
            val len = (r[0].toInt() and 0x0F).coerceAtMost(r.size - 1)
            out.write(r, 1, len)
        }
        return out.toByteArray()
    }

    /** Provjerava ACK i kontrolni zbroj; vraća sadržaj bez ACK-a i zbroja ili null ako odgovor nije valjan. */
    fun verify(response: ByteArray): ByteArray? {
        if (response.size <= 3 || response[0] != ACK) return null
        val body = response.copyOfRange(1, response.size - 2)
        val expected = String(response, response.size - 2, 2, Charsets.US_ASCII)
        val sum = body.sumOf { it.toInt() and 0xFF } % 256
        return if ("%02X".format(sum).equals(expected, ignoreCase = true)) body else null
    }

    /** Parsira odgovor na naredbu CMD_CYCLES (bez ACK-a i zbroja). */
    fun parseCycles(body: ByteArray): DeviceDownload {
        val text = String(body, Charsets.US_ASCII)
        if (text.length < HEADER_LENGTH) throw MicrolifeException("Prekratak odgovor tlakomjera (${text.length} znakova)")
        val count = text.substring(0, 4).toIntOrNull(16) ?: throw MicrolifeException("Neispravan broj zapisa")
        val user = decodeId(text.substring(8, HEADER_LENGTH))
        val readings = (0 until count).mapNotNull { i ->
            val start = HEADER_LENGTH + i * RECORD_LENGTH
            if (start + RECORD_LENGTH > text.length) return@mapNotNull null
            parseRecord(text.substring(start, start + RECORD_LENGTH))
        }
        return DeviceDownload(user, readings)
    }

    fun parseRecord(record: String): DeviceReading? {
        val dt = runCatching { LocalDateTime.parse(record.substring(0, 10), RECORD_DATE) }.getOrNull() ?: return null
        val word = record.substring(16, 24).toLongOrNull(16) ?: return null
        val sys = (word and 1023).toInt()
        val dia = ((word shr 10) and 1023).toInt()
        val pulse = ((word shr 20) and 1023).toInt()
        if (sys == 0 || dia == 0) return null
        return DeviceReading(dt, sys, dia, pulse)
    }

    /** ID korisnika je ASCII kodiran kao hex parovi, dopunjen ne-alfanumeričkim znakovima. */
    fun decodeId(hex: String): String = buildString {
        for (i in 0 until hex.length - 1 step 2) {
            val ch = hex.substring(i, i + 2).toIntOrNull(16) ?: break
            if (ch !in 0x20..0x7E || !ch.toChar().isLetterOrDigit()) break
            append(ch.toChar())
        }
    }
}

/** Klijent koji preko [HidTransport] preuzima mjerenja. */
class MicrolifeClient(private val transport: HidTransport, private val maxRetries: Int = 15) {

    private fun readAll(): ByteArray {
        val reports = mutableListOf<ByteArray>()
        while (true) {
            val r = transport.read(100) ?: break
            if (r.isEmpty()) break
            reports += r
        }
        return MicrolifeProtocol.unframe(reports)
    }

    private fun command(cmd: Int): ByteArray {
        repeat(maxRetries) {
            transport.write(MicrolifeProtocol.frame(byteArrayOf(0x12, 0x16, 0x18, cmd.toByte())))
            MicrolifeProtocol.verify(readAll())?.let { return it }
        }
        throw MicrolifeException("Tlakomjer ne odgovara ispravno. Provjeri kabel i pokušaj ponovno.")
    }

    fun download(): DeviceDownload = MicrolifeProtocol.parseCycles(command(MicrolifeProtocol.CMD_CYCLES))
}
