package hr.tlakopis.desktop

import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.PeriodBoundaries
import hr.tlakopis.core.Reading
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.time.LocalDateTime

/**
 * Lokalna SQLite baza, na Windowsima u %APPDATA%\Tlakopis\tlakopis.db.
 * Ne smije biti u %LOCALAPPDATA%\Tlakopis – tamo se instalira program i MSI kod nadogradnje briše cijelu mapu (D-039).
 */
class Storage(file: File = defaultFile()) {
    private val conn: Connection

    init {
        file.parentFile?.mkdirs()
        conn = DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")
        conn.createStatement().use {
            it.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS reading (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    measured_at TEXT NOT NULL,
                    systolic INTEGER NOT NULL,
                    diastolic INTEGER NOT NULL,
                    pulse INTEGER,
                    period TEXT NOT NULL,
                    note TEXT,
                    source TEXT NOT NULL DEFAULT 'manual',
                    device_user TEXT,
                    UNIQUE (measured_at, systolic, diastolic, pulse)
                )
                """.trimIndent(),
            )
            it.executeUpdate("CREATE TABLE IF NOT EXISTS setting (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
            // Zapisi s tlakomjera koje je korisnik obrisao – da se ne vrate kod sljedećeg preuzimanja.
            it.executeUpdate("CREATE TABLE IF NOT EXISTS deleted_raw (raw TEXT PRIMARY KEY)")
            it.executeUpdate("CREATE TABLE IF NOT EXISTS year_fix (from_year INTEGER PRIMARY KEY, to_year INTEGER NOT NULL)")
        }
        migrate()
    }

    /** Dodaje stupce koji su uvedeni nakon prve verzije. */
    private fun migrate() {
        val columns = conn.createStatement().use { st ->
            st.executeQuery("PRAGMA table_info(reading)").use { rs -> buildSet { while (rs.next()) add(rs.getString("name")) } }
        }
        conn.createStatement().use {
            if ("raw" !in columns) it.executeUpdate("ALTER TABLE reading ADD COLUMN raw TEXT")
            it.executeUpdate("CREATE INDEX IF NOT EXISTS reading_raw ON reading(raw)")
        }
    }

    fun all(): List<Reading> = conn.prepareStatement(
        "SELECT id, measured_at, systolic, diastolic, pulse, period, note FROM reading ORDER BY measured_at DESC",
    ).use { st ->
        st.executeQuery().use { rs ->
            buildList {
                while (rs.next()) {
                    add(
                        Reading(
                            id = rs.getLong(1),
                            measuredAt = LocalDateTime.parse(rs.getString(2)),
                            systolic = rs.getInt(3),
                            diastolic = rs.getInt(4),
                            pulse = rs.getInt(5).takeUnless { rs.wasNull() },
                            period = DayPeriod.valueOf(rs.getString(6)),
                            note = rs.getString(7),
                        ),
                    )
                }
            }
        }
    }

    /**
     * Sprema mjerenja i vraća broj novih. Preskače ono što je već preneseno: isto vrijeme i vrijednosti, isti sirovi
     * zapis s tlakomjera (i ako je korisnik mjerenju u međuvremenu promijenio datum) ili zapis koji je korisnik obrisao.
     */
    fun insertAll(readings: List<Reading>, source: String, deviceUser: String? = null, raws: List<String?> = emptyList()): Int {
        conn.autoCommit = false
        try {
            var added = 0
            conn.prepareStatement(
                "INSERT OR IGNORE INTO reading (measured_at, systolic, diastolic, pulse, period, note, source, device_user, raw) VALUES (?,?,?,?,?,?,?,?,?)",
            ).use { st ->
                for ((i, r) in readings.withIndex()) {
                    val raw = raws.getOrNull(i)
                    if (raw != null && alreadyImported(raw)) continue
                    // UNIQUE ne hvata duplikate kad je puls prazan (NULL), zato provjera i ovdje.
                    if (r.pulse == null && exists(r)) continue
                    st.setString(1, r.measuredAt.withSecond(0).withNano(0).toString())
                    st.setInt(2, r.systolic)
                    st.setInt(3, r.diastolic)
                    if (r.pulse != null) st.setInt(4, r.pulse!!) else st.setNull(4, java.sql.Types.INTEGER)
                    st.setString(5, r.period.name)
                    st.setString(6, r.note)
                    st.setString(7, source)
                    st.setString(8, deviceUser)
                    st.setString(9, raws.getOrNull(i))
                    added += st.executeUpdate()
                }
            }
            conn.commit()
            return added
        } catch (e: Exception) {
            conn.rollback()
            throw e
        } finally {
            conn.autoCommit = true
        }
    }

    /** Pravila ispravka godine za tlakomjer s krivo podešenim satom (npr. 2049 → 2026). */
    fun yearFixes(): Map<Int, Int> = conn.prepareStatement("SELECT from_year, to_year FROM year_fix").use { st ->
        st.executeQuery().use { rs -> buildMap { while (rs.next()) put(rs.getInt(1), rs.getInt(2)) } }
    }

    /**
     * Sprema pravilo i ispravlja postojeća mjerenja iz godine [from]. Ako ispravljeno mjerenje već postoji,
     * stari zapis se briše. Vraća broj ispravljenih mjerenja.
     */
    fun addYearFix(from: Int, to: Int): Int {
        require(from != to)
        conn.autoCommit = false
        try {
            conn.prepareStatement("INSERT INTO year_fix(from_year, to_year) VALUES(?, ?) ON CONFLICT(from_year) DO UPDATE SET to_year = excluded.to_year").use {
                it.setInt(1, from); it.setInt(2, to); it.executeUpdate()
            }
            val rows = conn.prepareStatement("SELECT id, measured_at FROM reading WHERE measured_at LIKE ?").use { st ->
                st.setString(1, "%04d-%%".format(from))
                st.executeQuery().use { rs -> buildList { while (rs.next()) add(rs.getLong(1) to LocalDateTime.parse(rs.getString(2))) } }
            }
            var fixed = 0
            for ((id, dt) in rows) {
                val updated = conn.prepareStatement("UPDATE OR IGNORE reading SET measured_at = ? WHERE id = ?").use {
                    it.setString(1, applyYearFix(dt, mapOf(from to to)).toString()); it.setLong(2, id); it.executeUpdate()
                }
                if (updated == 0) delete(id) // isto mjerenje već postoji s ispravnom godinom
                fixed++
            }
            conn.commit()
            return fixed
        } catch (e: Exception) {
            conn.rollback()
            throw e
        } finally {
            conn.autoCommit = true
        }
    }

    fun updateDateTime(id: Long, dt: LocalDateTime, period: hr.tlakopis.core.DayPeriod): Boolean =
        conn.prepareStatement("UPDATE OR IGNORE reading SET measured_at = ?, period = ? WHERE id = ?").use {
            it.setString(1, dt.withSecond(0).withNano(0).toString())
            it.setString(2, period.name)
            it.setLong(3, id)
            it.executeUpdate() == 1
        }

    fun updateNote(id: Long, note: String?) = conn.prepareStatement("UPDATE reading SET note = ? WHERE id = ?").use {
        it.setString(1, note?.trim()?.ifEmpty { null })
        it.setLong(2, id)
        it.executeUpdate()
    }

    private fun exists(r: Reading): Boolean = conn.prepareStatement(
        "SELECT 1 FROM reading WHERE measured_at = ? AND systolic = ? AND diastolic = ? AND pulse IS NULL",
    ).use {
        it.setString(1, r.measuredAt.withSecond(0).withNano(0).toString())
        it.setInt(2, r.systolic)
        it.setInt(3, r.diastolic)
        it.executeQuery().use { rs -> rs.next() }
    }

    private fun alreadyImported(raw: String): Boolean =
        conn.prepareStatement("SELECT 1 FROM reading WHERE raw = ? UNION SELECT 1 FROM deleted_raw WHERE raw = ?").use {
            it.setString(1, raw); it.setString(2, raw)
            it.executeQuery().use { rs -> rs.next() }
        }

    fun delete(id: Long) {
        conn.prepareStatement("INSERT OR IGNORE INTO deleted_raw(raw) SELECT raw FROM reading WHERE id = ? AND raw IS NOT NULL").use {
            it.setLong(1, id); it.executeUpdate()
        }
        conn.prepareStatement("DELETE FROM reading WHERE id = ?").use { it.setLong(1, id); it.executeUpdate() }
    }

    var guideline: Guideline
        get() = get("guideline")?.let { runCatching { Guideline.valueOf(it) }.getOrNull() } ?: Guideline.ESC_ESH
        set(v) { put("guideline", v.name) }

    val boundaries: PeriodBoundaries get() = PeriodBoundaries()

    /** Datoteka u koju se mjerenja automatski izvoze (npr. u Google Drive mapi) ili null. */
    var syncFile: File?
        get() = get("sync_file")?.takeIf { it.isNotBlank() }?.let(::File)
        set(v) { put("sync_file", v?.absolutePath ?: "") }

    /** Jezik sučelja; null = prema jeziku Windowsa. */
    var language: Lang?
        get() = get("language")?.let { runCatching { Lang.valueOf(it) }.getOrNull() }
        set(v) { put("language", v?.name ?: "") }

    var lastDownload: LocalDateTime?
        get() = get("last_download")?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
        set(v) { put("last_download", v?.withNano(0)?.toString() ?: "") }

    /** Postavlja li se sat tlakomjera automatski kod svakog preuzimanja. */
    var autoSetClock: Boolean
        get() = get("auto_set_clock") == "1"
        set(v) { put("auto_set_clock", if (v) "1" else "0") }

    private fun get(key: String): String? = conn.prepareStatement("SELECT value FROM setting WHERE key = ?").use {
        it.setString(1, key)
        it.executeQuery().use { rs -> if (rs.next()) rs.getString(1) else null }
    }

    private fun put(key: String, value: String) =
        conn.prepareStatement("INSERT INTO setting(key, value) VALUES(?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value").use {
            it.setString(1, key)
            it.setString(2, value)
            it.executeUpdate()
        }

    companion object {
        fun defaultFile(): File {
            val base = System.getenv("APPDATA")?.let(::File)
                ?: System.getenv("LOCALAPPDATA")?.let { File(it, "TlakopisData") }
                ?: File(System.getProperty("user.home"), ".local/share")
            val file = File(base, "Tlakopis/tlakopis.db")
            // Stara lokacija (do v1.3) – preseli bazu ako je još tamo.
            val old = System.getenv("LOCALAPPDATA")?.let { File(it, "Tlakopis/tlakopis.db") }
            if (!file.exists() && old != null && old.exists() && old != file) {
                file.parentFile.mkdirs()
                old.copyTo(file)
            }
            return file
        }
    }
}

/** Primjenjuje pravila ispravka godine; 29.2. u godini koja nije prijestupna postaje 28.2. */
fun applyYearFix(dt: LocalDateTime, fixes: Map<Int, Int>): LocalDateTime = fixes[dt.year]?.let { dt.withYear(it) } ?: dt
