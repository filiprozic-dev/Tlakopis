package hr.tlakopis.desktop

import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.PeriodBoundaries
import hr.tlakopis.core.Reading
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.time.LocalDateTime

/** Lokalna SQLite baza, na Windowsima u %LOCALAPPDATA%\Tlakopis\tlakopis.db. */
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

    /** Sprema mjerenja; ona koja već postoje (isto vrijeme i vrijednosti) preskače. Vraća broj novih. */
    fun insertAll(readings: List<Reading>, source: String, deviceUser: String? = null): Int {
        conn.autoCommit = false
        try {
            var added = 0
            conn.prepareStatement(
                "INSERT OR IGNORE INTO reading (measured_at, systolic, diastolic, pulse, period, note, source, device_user) VALUES (?,?,?,?,?,?,?,?)",
            ).use { st ->
                for (r in readings) {
                    st.setString(1, r.measuredAt.withSecond(0).withNano(0).toString())
                    st.setInt(2, r.systolic)
                    st.setInt(3, r.diastolic)
                    if (r.pulse != null) st.setInt(4, r.pulse!!) else st.setNull(4, java.sql.Types.INTEGER)
                    st.setString(5, r.period.name)
                    st.setString(6, r.note)
                    st.setString(7, source)
                    st.setString(8, deviceUser)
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

    fun updateNote(id: Long, note: String?) = conn.prepareStatement("UPDATE reading SET note = ? WHERE id = ?").use {
        it.setString(1, note?.trim()?.ifEmpty { null })
        it.setLong(2, id)
        it.executeUpdate()
    }

    fun delete(id: Long) = conn.prepareStatement("DELETE FROM reading WHERE id = ?").use {
        it.setLong(1, id)
        it.executeUpdate()
    }

    var guideline: Guideline
        get() = get("guideline")?.let { runCatching { Guideline.valueOf(it) }.getOrNull() } ?: Guideline.ESC_ESH
        set(v) { put("guideline", v.name) }

    val boundaries: PeriodBoundaries get() = PeriodBoundaries()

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
            val base = System.getenv("LOCALAPPDATA")?.let(::File)
                ?: File(System.getProperty("user.home"), ".local/share")
            return File(base, "Tlakopis/tlakopis.db")
        }
    }
}
