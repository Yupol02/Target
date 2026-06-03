package com.yusufpolat.target.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Room görev kaydı. Tarih ISO string olarak saklanır (bkz. [Converters]).
 * - [weight] 0.01..1.0 arasında, günlük ilerleme ağırlıklı toplamla hesaplanır.
 * - [sortOrder] aynı gün içinde kullanıcı / seed sıralaması.
 * - [sourceTag] görevin nereden geldiğini belirtir: "seed", "manual", "csv", "pdf".
 */
@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["dayDate"]),
        Index(value = ["category"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dayDate: LocalDate,
    val category: String,
    val text: String,
    val time: String? = null,
    @ColumnInfo(defaultValue = "0.05")
    val weight: Float = 0.05f,
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val sourceTag: String = "manual",
)
