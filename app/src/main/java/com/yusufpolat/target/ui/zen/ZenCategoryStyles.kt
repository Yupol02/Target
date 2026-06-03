package com.yusufpolat.target.ui.zen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.Color
import com.yusufpolat.target.data.CategoryConfig
import com.yusufpolat.target.data.Task

/** Gün içi kronolojik sıra: bilinen program kategorileri (sıralama ipucu; bölüm listesi değil). */
val categoryDisplayOrder = listOf(
    "Sabah Rutini",
    "Sabah Odak",
    "Öğle Uygulama",
    "Fiziksel Disiplin",
    "Akşam Üstü",
    "Mental Temizlik",
    "Kültürel Kapanış",
)

/**
 * Plan ekranı bölümleri — yalnızca [tasks] içinde gerçekten bulunan kategorilerden üretilir.
 * Bilinen program kategorileri [categoryDisplayOrder] sırasını korur; "Genel" ve diğer
 * özel kategoriler alfabetik olarak sona eklenir.
 */
fun buildPlanCategorySections(tasks: List<Task>): List<Pair<String, List<Task>>> {
    if (tasks.isEmpty()) return emptyList()
    val grouped = tasks.groupBy { it.category }
    val orderedKeys = grouped.keys.sortedWith(
        compareBy<String> { cat ->
            val idx = categoryDisplayOrder.indexOf(cat)
            if (idx >= 0) idx else Int.MAX_VALUE
        }.thenBy { it },
    )
    return orderedKeys.map { cat -> cat to grouped.getValue(cat) }
}

data class CategorySectionPresentation(
    val title: String,
    /** Kısa açıklama + örnek veya kesin saat aralığı */
    val subtitle: String,
)

fun categorySectionPresentation(category: String): CategorySectionPresentation =
    when (category) {
        "Sabah Rutini" -> CategorySectionPresentation(
            title = "sabah rutini",
            subtitle = "Uyanış ve hazırlık · örn. 05:00 – 07:00",
        )
        "Sabah Odak" -> CategorySectionPresentation(
            title = "Sabah odak",
            subtitle = "Derin çalışma · 06:00 – 08:00",
        )
        "Öğle Uygulama" -> CategorySectionPresentation(
            title = "Öğle Uygulama",
            subtitle = "Öğrenme bloğu · 09:15 – 12:15",
        )
        "Fiziksel Disiplin" -> CategorySectionPresentation(
            title = "fiziksel disiplin",
            subtitle = "Hareket ve beslenme · örn. 12:30 – 17:00",
        )
        "Akşam Üstü" -> CategorySectionPresentation(
            title = "Akşam üstü",
            subtitle = "Öğleden sonra odağı · 15:30 – 17:00",
        )
        "Mental Temizlik" -> CategorySectionPresentation(
            title = "mental temizlik",
            subtitle = "Zihin bakımı · örn. 18:00 – 21:00",
        )
        "Kültürel Kapanış" -> CategorySectionPresentation(
            title = "kültürel kapanış",
            subtitle = "Okuma ve gece rutini · örn. 21:00 – 23:00",
        )
        "Genel" -> CategorySectionPresentation(
            title = "Genel",
            subtitle = "Kişisel ve özel görevler",
        )
        else -> CategorySectionPresentation(title = category, subtitle = "")
    }

val categoryConfigMap = mapOf(
    "Sabah Rutini" to CategoryConfig(
        Icons.Outlined.WbSunny,
        Color(0xFFF59E0B),
        Color(0x1AF59E0B),
        Color(0xFFFDE68A),
    ),
    "Fiziksel Disiplin" to CategoryConfig(
        Icons.Outlined.FitnessCenter,
        Color(0xFFF97316),
        Color(0x1AF97316),
        Color(0xFFFED7AA),
    ),
    "Sabah Odak" to CategoryConfig(
        Icons.Outlined.TrackChanges,
        Color(0xFF2563EB),
        Color(0x1A2563EB),
        Color(0xFFBFDBFE),
    ),
    "Öğle Uygulama" to CategoryConfig(
        Icons.Outlined.Psychology,
        Color(0xFF6366F1),
        Color(0x1A6366F1),
        Color(0xFFC7D2FE),
    ),
    "Akşam Üstü" to CategoryConfig(
        Icons.Outlined.LocalCafe,
        Color(0xFFA855F7),
        Color(0x1AA855F7),
        Color(0xFFE9D5FF),
    ),
    "Mental Temizlik" to CategoryConfig(
        Icons.Outlined.Eco,
        Color(0xFF10B981),
        Color(0x1A10B981),
        Color(0xFFA7F3D0),
    ),
    "Kültürel Kapanış" to CategoryConfig(
        Icons.AutoMirrored.Outlined.MenuBook,
        Color(0xFF475569),
        Color(0x1A475569),
        Color(0xFFE2E8F0),
    ),
    "Genel" to CategoryConfig(
        Icons.Outlined.AutoAwesome,
        Color(0xFF64748B),
        Color(0x1A64748B),
        Color(0xFFE2E8F0),
    ),
)

fun categoryConfigOrDefault(category: String): CategoryConfig =
    categoryConfigMap[category]
        ?: CategoryConfig(Icons.Outlined.CheckCircle, Color.Gray, Color.LightGray, Color.Gray)
