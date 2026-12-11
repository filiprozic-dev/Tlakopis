package hr.tlakopis.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.Reading
import java.time.LocalDateTime

@Entity(tableName = "reading", indices = [Index("measuredAt")])
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Lokalno vrijeme mjerenja, ISO-8601 (npr. 2026-01-10T07:30) – leksikografski sortirano. */
    val measuredAt: String,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int?,
    val period: String,
    val note: String?,
    val createdAt: Long,
) {
    fun toDomain() = Reading(
        id = id,
        measuredAt = LocalDateTime.parse(measuredAt),
        systolic = systolic,
        diastolic = diastolic,
        pulse = pulse,
        period = DayPeriod.valueOf(period),
        note = note,
    )

    companion object {
        fun from(r: Reading, createdAt: Long = System.currentTimeMillis()) = ReadingEntity(
            id = r.id,
            measuredAt = r.measuredAt.withSecond(0).withNano(0).toString(),
            systolic = r.systolic,
            diastolic = r.diastolic,
            pulse = r.pulse,
            period = r.period.name,
            note = r.note?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = createdAt,
        )
    }
}
