package hr.tlakopis.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {
    @Query("SELECT * FROM reading ORDER BY measuredAt DESC")
    fun observeAll(): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM reading WHERE measuredAt >= :from AND measuredAt < :to ORDER BY measuredAt")
    fun observeBetween(from: String, to: String): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM reading WHERE measuredAt >= :from AND measuredAt <= :to")
    suspend fun between(from: String, to: String): List<ReadingEntity>

    @Query("SELECT * FROM reading WHERE id = :id")
    suspend fun byId(id: Long): ReadingEntity?

    @Insert
    suspend fun insert(entity: ReadingEntity): Long

    @Update
    suspend fun update(entity: ReadingEntity)

    @Query("DELETE FROM reading WHERE id = :id")
    suspend fun delete(id: Long)
}
