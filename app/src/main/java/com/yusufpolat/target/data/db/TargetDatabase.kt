package com.yusufpolat.target.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Tek kaynak: görevler + günlük + pomodoro + tier-tabanlı başarımlar.
 *
 * Sürüm geçmişi:
 *  - v1: tasks + journal_entries + pomodoro_daily
 *  - v2: + user_achievements + custom_milestones (Procedural Gamification Engine)
 *  - v3: pomodoro_daily.minutes (gerçek geçen dakika) — eski "count × work_min"
 *        hesabı yerine kronometre tabanlı gerçek değer.
 *  - v4: pomodoro_daily.durationSeconds — dakika yuvarlaması yerine gerçek saniye toplamı.
 */
@Database(
    entities = [
        TaskEntity::class,
        JournalEntryEntity::class,
        PomodoroDailyEntity::class,
        UserAchievementEntity::class,
        CustomMilestoneEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class TargetDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun journalDao(): JournalDao
    abstract fun pomodoroDao(): PomodoroDao
    abstract fun userAchievementDao(): UserAchievementDao
    abstract fun customMilestoneDao(): CustomMilestoneDao

    companion object {
        const val DATABASE_NAME = "target.db"

        /**
         * v1 → v2: Procedural Gamification Engine'in tier ve custom milestone
         * tablolarını ekler. Mevcut görev/journal/pomodoro verisi kayıpsız taşınır.
         *
         * Endeksler de oluşturulur — bunlar Room'un Entity tanımındaki
         * `indices`'leri birebir yansıtmalı (aksi halde RoomOpenHelper assertion atar).
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_achievements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `achievementKey` TEXT NOT NULL,
                        `currentTier` TEXT NOT NULL DEFAULT 'NONE',
                        `progressCount` INTEGER NOT NULL DEFAULT 0,
                        `nextTierThreshold` INTEGER NOT NULL DEFAULT 0,
                        `lastUpdatedTimestamp` INTEGER NOT NULL DEFAULT 0,
                        `pendingCelebration` INTEGER NOT NULL DEFAULT 0,
                        `customLabel` TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_user_achievements_achievementKey` " +
                        "ON `user_achievements` (`achievementKey`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "`index_user_achievements_currentTier` " +
                        "ON `user_achievements` (`currentTier`)",
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_milestones` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `taskSignature` TEXT NOT NULL,
                        `displayTitle` TEXT NOT NULL,
                        `firstDetectedAt` INTEGER NOT NULL,
                        `lastSeenAt` INTEGER NOT NULL,
                        `currentStreak` INTEGER NOT NULL,
                        `bestStreak` INTEGER NOT NULL,
                        `totalOccurrences` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_custom_milestones_taskSignature` " +
                        "ON `custom_milestones` (`taskSignature`)",
                )
            }
        }

        /**
         * v2 → v3: `pomodoro_daily` tablosuna `minutes` kolonu eklenir. Eski
         * kayıtlar `0` ile başlar — eski "count × focusWorkMinutes" türetilmiş
         * dakika değerleri grafikte yer almaz, kullanıcı yanıltılmaz.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `pomodoro_daily` " +
                        "ADD COLUMN `minutes` INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        /**
         * v3 → v4: Gerçek odak süresi saniye cinsinden toplanır. Eski `minutes`
         * değerleri saniyeye dönüştürülür (×60).
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `pomodoro_daily` " +
                        "ADD COLUMN `durationSeconds` INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "UPDATE `pomodoro_daily` " +
                        "SET `durationSeconds` = `minutes` * 60 " +
                        "WHERE `minutes` > 0",
                )
            }
        }
    }
}
