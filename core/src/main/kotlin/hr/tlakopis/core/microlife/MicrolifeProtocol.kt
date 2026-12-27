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
 * Na uređaju se mijenja samo sat (CMD 0x27), i to samo kad korisnik to zatraži.
 */

/** Prijenos HID izvještaja (implementira ga platforma: Windows/hid4java, Android/UsbManager...). */
interface HidTransport {
    /** Šalje izvještaj od 8 bajtova (bez report ID-a). */
    fun write(report: ByteArray)

    /** Čita jedan izvještaj (bez report ID-a) ili vraća null/prazno kad nema više podataka u [timeoutMs]. */
    fun read(timeoutMs: Int): ByteArray?
}

/**
 * Jedno mjerenje s tlakomjera. [raw] je cijeli zapis od 32 znaka – sadrži i polja čije značenje još nije
 * poznato (vjerojatno oznake za AFIB / nepravilan otkucaj i MAM), pa ga čuvamo za kasnije dekodiranje.
 */
data class DeviceReading(
    val measuredAt: LocalDateTime,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int,
    val raw: String = "",
) {
    /** Znakovi 10–15 zapisa (prema phako/bpm moguće vezani uz detekciju aritmije). */
    val flags: String get() = if (raw.length >= 16) raw.substring(10, 16) else ""
}

data class DeviceDownload(val userId: String, val readings: List<DeviceReading>, val rawResponse: String = "")

data class DeviceInfo(val userId: String, val version: String)

class MicrolifeException(message: String) : Exception(message)

object MicrolifeProtocol {
    const val VENDOR_ID = 0x04B4
    const val PRODUCT_ID = 0x5500

    const val CMD_CYCLES = 0x22
    const val CMD_GET_ID = 0x24
    const val CMD_SET_DATETIME = 0x27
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
        return DeviceDownload(user, readings, text)
    }

    /** Odgovor na CMD_GET_ID: 22 hex znaka ID-a korisnika, zarez, verzija (npr. "05.00"). */
    fun parseInfo(body: ByteArray): DeviceInfo {
        val text = String(body, Charsets.US_ASCII)
        val id = decodeId(text.take(22))
        val version = text.substringAfter(',', "").takeWhile { it != '\r' && it != '\n' }.trim()
        return DeviceInfo(id, version)
    }

    private fun bcd(v: Int): Int = 16 * (v / 10) + v % 10

    /**
     * Argument naredbe za postavljanje sata: 40 bajtova (mjesec, dan, stoljeće, godina, sat, minuta, sekunda u BCD-u,
     * ostalo nule), kodirano kao mali hex ASCII + 2 znaka kontrolnog zbroja – kao u joergmlpts/bpm_usb.py.
     */
    fun dateTimeArgument(dt: LocalDateTime): ByteArray {
        val arg = IntArray(40)
        arg[0] = bcd(dt.monthValue)
        arg[1] = bcd(dt.dayOfMonth)
        arg[2] = bcd(dt.year / 100)
        arg[3] = bcd(dt.year % 100)
        arg[4] = bcd(dt.hour)
        arg[5] = bcd(dt.minute)
        arg[6] = bcd(dt.second)
        val hex = arg.joinToString("") { "%02x".format(it) }
        val sum = hex.sumOf { it.code } % 256
        return (hex + "%02x".format(sum)).toByteArray(Charsets.US_ASCII)
    }

    fun parseRecord(record: String): DeviceReading? {
        if (record.length < RECORD_LENGTH) return null
        val dt = runCatching { LocalDateTime.parse(record.substring(0, 10), RECORD_DATE) }.getOrNull() ?: return null
        val word = record.substring(16, 24).toLongOrNull(16) ?: return null
        val sys = (word and 1023).toInt()
        val dia = ((word shr 10) and 1023).toInt()
        val pulse = ((word shr 20) and 1023).toInt()
        if (sys == 0 || dia == 0) return null
        return DeviceReading(dt, sys, dia, pulse, record)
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

    fun info(): DeviceInfo = MicrolifeProtocol.parseInfo(command(MicrolifeProtocol.CMD_GET_ID))

    /** Postavlja sat tlakomjera. Ovo je jedina naredba koja nešto mijenja na uređaju. */
    fun setDateTime(dt: LocalDateTime) {
        val cmd = MicrolifeProtocol.frame(byteArrayOf(0x12, 0x16, 0x18, MicrolifeProtocol.CMD_SET_DATETIME.toByte()))
        repeat(maxRetries) {
            transport.write(cmd)
            val ack = readAll()
            if (ack.size == 1 && ack[0] == ACK_BYTE) {
                MicrolifeProtocol.dateTimeArgument(dt).toList().chunked(7).forEach {
                    transport.write(MicrolifeProtocol.frame(it.toByteArray()))
                }
                readAll()
                return
            }
        }
        throw MicrolifeException("Tlakomjer nije prihvatio postavljanje sata.")
    }

    private companion object {
        const val ACK_BYTE: Byte = 0x06
    }
}
