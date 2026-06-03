package com.yusufpolat.target.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface JournalDao {

    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    suspend fun getAll(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE date = :date")
    suspend fun deleteByDate(date: LocalDate)
}

@Dao
interface PomodoroDao {

    @Query("SELECT * FROM pomodoro_daily ORDER BY date DESC")
    fun observeAll(): Flow<List<PomodoroDailyEntity>>

    @Query("SELECT * FROM pomodoro_daily WHERE date = :date")
    suspend fun getByDate(date: LocalDate): PomodoroDailyEntity?

    @Query("SELECT count FROM pomodoro_daily WHERE date = :date")
    suspend fun getCount(date: LocalDate): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PomodoroDailyEntity)

    @Query("DELETE FROM pomodoro_daily WHERE date < :cutoff")
    suspend fun pruneBefore(cutoff: LocalDate)
}
