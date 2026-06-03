package com.yusufpolat.target.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY dayDate ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dayDate = :date ORDER BY sortOrder ASC, id ASC")
    fun observeByDate(date: LocalDate): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dayDate ASC, sortOrder ASC, id ASC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    /**
     * Bulk insert için REPLACE seçildi: entity id=0L (autoGenerate) olduğundan
     * çakışma olmaz; eski IGNORE davranışı bazı OEM Room build'lerinde -1 dönüp
     * "0 satır eklendi" yanılgısına yol açıyordu. REPLACE ile bütün satırların
     * gerçek rowId'si (positif Long) döner.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>): List<Long>

    @Transaction
    suspend fun bulkInsert(tasks: List<TaskEntity>): Int {
        if (tasks.isEmpty()) return 0
        val ids = insertAll(tasks)
        return ids.count { it > 0L }
    }

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE tasks SET completed = :done WHERE id = :id")
    suspend fun setCompleted(id: Long, done: Boolean)

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun count(): Int

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    @Query("DELETE FROM tasks WHERE sourceTag IN (:tags)")
    suspend fun deleteBySourceTags(tags: List<String>): Int

    @Query("SELECT COUNT(*) FROM tasks WHERE sourceTag IN (:tags)")
    suspend fun countBySourceTags(tags: List<String>): Int
}
