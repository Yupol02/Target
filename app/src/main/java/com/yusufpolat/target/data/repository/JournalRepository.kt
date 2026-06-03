package com.yusufpolat.target.data.repository

import com.yusufpolat.target.data.JournalEntry
import com.yusufpolat.target.data.JournalMood
import com.yusufpolat.target.data.db.JournalDao
import com.yusufpolat.target.data.db.JournalEntryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface JournalRepository {
    val entries: Flow<List<JournalEntry>>
    suspend fun upsert(entry: JournalEntry)
    suspend fun delete(date: LocalDate)
    suspend fun replaceAll(entries: List<JournalEntry>)
}

@Singleton
class JournalRepositoryImpl @Inject constructor(
    private val dao: JournalDao,
) : JournalRepository {

    override val entries: Flow<List<JournalEntry>> =
        dao.observeAll().map { list -> list.map { it.toUi() } }

    override suspend fun upsert(entry: JournalEntry) {
        dao.upsert(entry.toEntity())
    }

    override suspend fun delete(date: LocalDate) {
        dao.deleteByDate(date)
    }

    override suspend fun replaceAll(entries: List<JournalEntry>) {
        entries.forEach { dao.upsert(it.toEntity()) }
    }
}

private fun JournalEntryEntity.toUi(): JournalEntry = JournalEntry(
    date = date,
    mood = JournalMood.entries.getOrElse(moodOrdinal) { JournalMood.NEUTRAL },
    energy = energy.coerceIn(1, 5),
    text = text,
)

private fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    date = date,
    moodOrdinal = mood.ordinal,
    energy = energy.coerceIn(1, 5),
    text = text,
)
