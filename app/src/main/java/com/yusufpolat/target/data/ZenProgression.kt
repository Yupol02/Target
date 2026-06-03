package com.yusufpolat.target.data

/**
 * Seviye 0'dan başlar. Her seviye için bir sonrakine çıkmak gereken XP,
 * doğrusal + kare bileşenle artar (ileri seviyeler “bedava” hissettirmez).
 */
object ZenProgression {

    fun xpToAdvanceFromLevel(level: Int): Int {
        val l = level.coerceAtLeast(0)
        return (300 + l * 130 + l * l * 40).coerceIn(200, 50_000)
    }

    /**
     * [level], o seviye içinde biriken XP, bir sonraki seviyeye kalan oran (0f..1f).
     */
    fun levelProgress(totalXp: Int): LevelProgress {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 0
        while (level < 99_999) {
            val need = xpToAdvanceFromLevel(level)
            if (remaining < need) {
                return LevelProgress(
                    level = level,
                    xpIntoLevel = remaining,
                    xpForNextLevel = need,
                    ringProgress = remaining.toFloat() / need.toFloat(),
                )
            }
            remaining -= need
            level++
        }
        return LevelProgress(level, 0, xpToAdvanceFromLevel(level), 1f)
    }

    fun rankTitle(level: Int): String {
        val l = level.coerceAtLeast(0)
        return when {
            l <= titles.size - 1 -> titles[l]
            l < 25 -> "Ustalık Yolu · Seviye $l"
            else -> "Efsanevi Bilinç Mimarı"
        }
    }

    private val titles = listOf(
        "Çırak Zihin",
        "Odak Öğrencisi",
        "Disiplin Arayışçısı",
        "Rutin Mimarı",
        "Konsantrasyon Savaşçısı",
        "Derin İş Uygulayıcısı",
        "Zihin Terbiyecisi",
        "Flow Mimarı",
        "Bilişsel Strateji Uzmanı",
        "İrade Şövalyesi",
        "Odak Komutanı",
        "Zihin Mühendisi",
        "Derin Düşünür",
        "Bilinç Kalibratörü",
        "Zen Yolcusu",
        "Usta Odakçı",
        "Zihin Stratejisti",
        "Üstün Disiplin Mimarı",
        "Bilinç Bilgesi",
        "Zihin Ustası",
        "Mutlak Odak Efendisi",
    )
}

data class LevelProgress(
    val level: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
    /** Dairesel XP halkası için 0..1 */
    val ringProgress: Float,
)
