package com.yusufpolat.target.data.repository

import com.yusufpolat.target.data.db.PomodoroDailyEntity
import com.yusufpolat.target.data.db.PomodoroDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class PomodoroSnapshot(
    val today: Int,
    /** Bugünkü gerçek geçen dakika (durationSeconds / 60). */
    val todayMinutes: Int,
    /** [0] = bugün-6 … [6] = bugün — oturum sayısı. */
    val last7: List<Int>,
    /** [0] = bugün-6 … [6] = bugün — gerçek odak dakikası (durationSeconds tabanlı). */
    val last7Minutes: List<Int>,
    val totalCompletedSessions: Int,
)

interface PomodoroRepository {
    companion object {
        /** Bu eşiğin altındaki oturumlar DB'ye yazılmaz. */
        const val MIN_RECORDABLE_SECONDS = 60L
    }

    val snapshot: Flow<PomodoroSnapshot>

    /**
     * Bir pomodoro oturumu kaydeder.
     *
     * @param elapsedSeconds Sayaçta gerçekten geçen saniye (duraklatmada durur).
     * @param countAsSession `true` ise oturum sayısı +1.
     */
    suspend fun recordSession(elapsedSeconds: Long, countAsSession: Boolean = true)

    suspend fun seedFromLegacy(dailyCountsByDate: Map<LocalDate, Int>)
}

@Singleton
class PomodoroRepositoryImpl @Inject constructor(
    private val dao: PomodoroDao,
) : PomodoroRepository {

    override val snapshot: Flow<PomodoroSnapshot> =
        dao.observeAll().map { rows ->
            val today = LocalDate.now()
            val byDate = rows.associateBy { it.date }
            PomodoroSnapshot(
                today = byDate[today]?.count ?: 0,
                todayMinutes = byDate[today]?.displayMinutes() ?: 0,
                last7 = List(7) { i ->
                    val d = today.minusDays((6 - i).toLong())
                    byDate[d]?.count ?: 0
                },
                last7Minutes = List(7) { i ->
                    val d = today.minusDays((6 - i).toLong())
                    byDate[d]?.displayMinutes() ?: 0
                },
                totalCompletedSessions = rows.sumOf { it.count },
            )
        }.flowOn(Dispatchers.IO)

    override suspend fun recordSession(elapsedSeconds: Long, countAsSession: Boolean) {
        if (elapsedSeconds < PomodoroRepository.MIN_RECORDABLE_SECONDS) return
        withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val current = dao.getByDate(today)
            val nextDurationSeconds = (current?.durationSeconds ?: 0) + elapsedSeconds.toInt()
            val nextCount = (current?.count ?: 0) + if (countAsSession) 1 else 0
            dao.upsert(
                PomodoroDailyEntity(
                    date = today,
                    count = nextCount,
                    minutes = nextDurationSeconds / 60,
                    durationSeconds = nextDurationSeconds,
                ),
            )
            dao.pruneBefore(today.minusDays(120))
        }
    }

    override suspend fun seedFromLegacy(dailyCountsByDate: Map<LocalDate, Int>) {
        withContext(Dispatchers.IO) {
            val cutoff = LocalDate.now().minusDays(120)
            dailyCountsByDate.forEach { (date, count) ->
                if (count > 0 && !date.isBefore(cutoff)) {
                    dao.upsert(PomodoroDailyEntity(date, count, minutes = 0, durationSeconds = 0))
                }
            }
        }
    }
}

/** Analitik grafikler için dakika — her zaman `durationSeconds` kaynağından. */
internal fun PomodoroDailyEntity.displayMinutes(): Int =
    if (durationSeconds > 0) durationSeconds / 60 else minutes
