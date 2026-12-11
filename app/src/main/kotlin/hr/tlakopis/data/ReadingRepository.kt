package hr.tlakopis.data

import hr.tlakopis.core.Reading
import hr.tlakopis.core.ReadingValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.YearMonth

class ReadingRepository(private val dao: ReadingDao) {

    fun observeAll(): Flow<List<Reading>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMonth(month: YearMonth): Flow<List<Reading>> =
        dao.observeBetween(month.atDay(1).atStartOfDay().toString(), month.plusMonths(1).atDay(1).atStartOfDay().toString())
            .map { list -> list.map { it.toDomain() } }

    suspend fun get(id: Long): Reading? = dao.byId(id)?.toDomain()

    /** Vraća postojeće mjerenje koje izgleda kao duplikat novoga, ako postoji. */
    suspend fun findDuplicate(reading: Reading): Reading? {
        val w = ReadingValidator.DUPLICATE_WINDOW_MINUTES
        return dao.between(
            reading.measuredAt.minusMinutes(w).toString(),
            reading.measuredAt.plusMinutes(w).toString(),
        ).map { it.toDomain() }
            .firstOrNull { it.id != reading.id && ReadingValidator.isPossibleDuplicate(reading, it) }
    }

    suspend fun save(reading: Reading) {
        if (reading.id == 0L) {
            dao.insert(ReadingEntity.from(reading))
        } else {
            val createdAt = dao.byId(reading.id)?.createdAt ?: System.currentTimeMillis()
            dao.update(ReadingEntity.from(reading, createdAt))
        }
    }

    suspend fun delete(id: Long) = dao.delete(id)
}
