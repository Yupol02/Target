package com.yusufpolat.target.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Tek günde tek kayıt: tarih primary key. Mood enum sırasıyla [moodOrdinal]
 * olarak saklanır (UI tarafında JournalMood.entries[moodOrdinal]).
 */
@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey
    val date: LocalDate,
    val moodOrdinal: Int,
    val energy: Int,
    val text: String,
)

/**
 * Belirli bir günde tamamlanan pomodoro sayısı ve gerçekten oturulan dakika.
 *
 * - [count] başlatılan/sayılan oturum sayısı.
 * - [minutes] o gün GERÇEKTEN geçen toplam odak dakikası. Eskiden trend grafiği
 *   `count × focusWorkMinutes` ile yalancı şekilde hesaplanıyordu; yeni mantık
 *   yalnızca kullanıcının kronometresinin ilerlediği saniyeleri toplar.
 *   `defaultValue = 0`: v2 → v3 migration'ı eski satırlara 0 dk yazar.
 */
@Entity(tableName = "pomodoro_daily")
data class PomodoroDailyEntity(
    @PrimaryKey
    val date: LocalDate,
    val count: Int,
    @androidx.room.ColumnInfo(defaultValue = "0")
    val minutes: Int = 0,
    /** O gün oturulan toplam odak süresi (saniye). Analitik bu kolondan türetilir. */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val durationSeconds: Int = 0,
)
