package com.yusufpolat.target.ui.theme

import androidx.compose.ui.graphics.Color

object ZenColors {
    val BgColor = Color(0xFFF9F8F6)
    val PrimaryDark = Color(0xFF1D3557)
    val AccentGreen = Color(0xFF7C9A82)
    val AccentOrange = Color(0xFFE76F51)
    val AccentYellow = Color(0xFFF4A261)
    val TextGray = Color(0xFFA3A3A3)

    /** BgColor ile aynı sıcak nötr aile; kartlarda tek tip “kağıt” yüzey (soğuk beyaz yerine). */
    val SurfaceCard = Color(0xFFFCFAF7)
    /** Kart içi çipler, çubuk izleri, iç bölgeler */
    val SurfaceMuted = Color(0xFFF3F0EA)
    /** İnce çerçeve – gri yerine taş/krem tonu */
    val StrokeSubtle = Color(0xFFE6E1DA)
    /** İkincil metin (gövde açıklamaları) */
    val TextBodyMuted = Color(0xFF6B7480)

    /**
     * Veri analizi kartı içi bölgeler (çip, iz, çubuk gövdesi): soğuk gri (#F3F0EA) yerine
     * Primary üzerinden kapalı ton — arka planla aynı sıcaklıkta kalır.
     */
    val AnalyzeInset = PrimaryDark.copy(alpha = 0.068f)
}
