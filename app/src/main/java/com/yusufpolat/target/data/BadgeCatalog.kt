package com.yusufpolat.target.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.Color

/**
 * Uygulama rozet kataloğu. İleride ViewModel / sunucu ile değiştirilebilir.
 * Renkler Zen paletiyle uyumlu tutuldu.
 */
fun defaultZenBadges(): List<Badge> = listOf(
    Badge(1, "Erken Kalkan", "5 gün üst üste «05:30 Kalkış & Oda Havalandırma» görevini tamamla.", Icons.Outlined.WbSunny, true, 100, Color(0xFFF59E0B), Color(0xFFFEF3C7), BadgeCategory.ROUTINE),
    Badge(2, "Demir İrade", "10 farklı günde şekersiz beslenme görevlerinden en az birini bitir.", Icons.Outlined.FitnessCenter, true, 100, Color(0xFF334155), Color(0xFFE2E8F0), BadgeCategory.HEALTH),
    Badge(3, "Odak Canavarı", "50 saat derin odak oturumu tamamla.", Icons.Outlined.Psychology, false, 65, Color(0xFF3B82F6), Color(0xFFDBEAFE), BadgeCategory.FOCUS),
    Badge(4, "Zen Ustası", "30 günlük zinciri kırma.", Icons.Outlined.AutoAwesome, false, 40, Color(0xFFA855F7), Color(0xFFF3E8FF), BadgeCategory.MILESTONE),
    Badge(5, "Ateş Serisi", "7 gün üst üste en az bir görev bitir.", Icons.Outlined.LocalFireDepartment, true, 100, Color(0xFFEA580C), Color(0xFFFFEDD5), BadgeCategory.MILESTONE),
    Badge(6, "Sabah Ritüeli", "14 gün üst üste tüm Sabah Rutini görevlerini eksiksiz tamamla.", Icons.Outlined.Coffee, true, 100, Color(0xFF92400E), Color(0xFFFEF3C7), BadgeCategory.ROUTINE),
    Badge(7, "Derin Su", "«Bol Su Tüketimi» görevini tamamladığın 20 farklı gün.", Icons.Outlined.WaterDrop, false, 72, Color(0xFF0EA5E9), Color(0xFFE0F2FE), BadgeCategory.HEALTH),
    Badge(8, "Gece Modu", "10 gün üst üste «23:00 Kesin Uyku» görevini tamamla.", Icons.Outlined.Bedtime, false, 55, Color(0xFF6366F1), Color(0xFFEEF2FF), BadgeCategory.ROUTINE),
    Badge(9, "Koşucu", "«10 Dk Yürüyüş» görevini 50 kez tamamla (mesafe takibi yoksa birim olarak sayılır).", Icons.AutoMirrored.Outlined.DirectionsRun, false, 38, Color(0xFF10B981), Color(0xFFD1FAE5), BadgeCategory.HEALTH),
    Badge(10, "Pomodoro Ustası", "Odak modunda 100 oturumu (25 dk) tamamla.", Icons.Outlined.Timer, false, 81, Color(0xFFEF4444), Color(0xFFFEE2E2), BadgeCategory.FOCUS),
    Badge(11, "Okuma Kulübü", "30 gün üst üste 20 dk okuma.", Icons.AutoMirrored.Outlined.MenuBook, false, 44, Color(0xFF8B5CF6), Color(0xFFEDE9FE), BadgeCategory.MIND),
    Badge(12, "Meditasyon", "40 seans nefes veya meditasyon.", Icons.Outlined.Spa, false, 60, Color(0xFF14B8A6), Color(0xFFCCFBF1), BadgeCategory.MIND),
    Badge(13, "Temiz Tabak", "21 gün ev yemeği hedefi.", Icons.Outlined.Restaurant, true, 100, Color(0xFFF97316), Color(0xFFFFEDD5), BadgeCategory.HEALTH),
    Badge(14, "Haftalık Plan", "4 hafta üst üste Pazar planı yap.", Icons.Outlined.CalendarMonth, false, 25, Color(0xFF64748B), Color(0xFFF1F5F9), BadgeCategory.ROUTINE),
    Badge(15, "Trend Yukarı", "Verimlilik skorunu 3 hafta üst üste artır.", Icons.AutoMirrored.Outlined.TrendingUp, false, 15, Color(0xFF22C55E), Color(0xFFDCFCE7), BadgeCategory.MILESTONE),
    Badge(16, "Dikkat Dağıtan Yok", "Bir odak seansında telefona bakma.", Icons.Outlined.Headphones, true, 100, Color(0xFF7C3AED), Color(0xFFF3E8FF), BadgeCategory.FOCUS),
    Badge(17, "Doğa Molası", "«10 Dk Yürüyüş» görevini 10 kez tamamla.", Icons.Outlined.Park, false, 50, Color(0xFF059669), Color(0xFFD1FAE5), BadgeCategory.HEALTH),
    Badge(18, "Günlük Yansıma", "60 günlük günlük kaydı oluştur.", Icons.Outlined.Book, false, 33, Color(0xFFEC4899), Color(0xFFFCE7F3), BadgeCategory.MIND),
    Badge(19, "Şimşek Başlat", "Bir günde 8 görevi bitir.", Icons.Outlined.Bolt, false, 0, Color(0xFFEAB308), Color(0xFFFEF9C3), BadgeCategory.MILESTONE),
    Badge(20, "İkinci Beyin", "Not ve görev sistemini 14 gün kullan.", Icons.Outlined.TrackChanges, true, 100, Color(0xFF2563EB), Color(0xFFDBEAFE), BadgeCategory.MIND),
    Badge(21, "Kupa Köşesi", "Tüm haftalık hedefleri bir ayda tamamla.", Icons.Outlined.EmojiEvents, false, 12, Color(0xFFC2410C), Color(0xFFFFEDD5), BadgeCategory.MILESTONE),
    Badge(22, "Gece Kuşu Düzeni", "7 gün üst üste gece rutinine uy.", Icons.Outlined.NightsStay, false, 66, Color(0xFF4F46E5), Color(0xFFE0E7FF), BadgeCategory.ROUTINE),
    Badge(23, "Kafe Çalışması", "25 kez dışarıda odak modu kullan.", Icons.Outlined.LocalCafe, false, 48, Color(0xFFB45309), Color(0xFFFEF3C7), BadgeCategory.FOCUS),
    Badge(24, "Roket Lansmanı", "İlk 100 görevini tamamla.", Icons.Outlined.RocketLaunch, false, 92, Color(0xFFDB2777), Color(0xFFFCE7F3), BadgeCategory.MILESTONE),
    Badge(25, "Tam İsabet", "Bir günde %100 tamamlama.", Icons.Outlined.CheckCircle, true, 100, Color(0xFF16A34A), Color(0xFFDCFCE7), BadgeCategory.MILESTONE),
    Badge(26, "Kendine Yıldız", "30 gün üst üste min. 1 övgü yaz.", Icons.Outlined.Star, false, 5, Color(0xFFEAB308), Color(0xFFFEF9C3), BadgeCategory.MIND),
    Badge(27, "Öz Gelişim", "5 farklı kategoride görev tamamla.", Icons.Outlined.SelfImprovement, false, 70, Color(0xFF0D9488), Color(0xFFCCFBF1), BadgeCategory.MIND),
)
