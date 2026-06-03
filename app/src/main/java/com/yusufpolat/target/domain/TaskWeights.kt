package com.yusufpolat.target.domain

/**
 * Görev ağırlık paleti — Apple Reminders / Things'in "priority"sine benzer 5 kademeli ızgara.
 * UI bu sabitleri chip / slider olarak göstersin, ama serbest float değer de kaydedilebilir.
 *
 * Kategoriye bağlı varsayılanlar [DefaultCategoryWeights] içinde.
 */
object TaskWeightPalette {
    const val CRITICAL: Float = 0.25f
    const val HIGH: Float = 0.15f
    const val MEDIUM: Float = 0.10f
    const val LOW: Float = 0.05f
    const val TRIVIAL: Float = 0.02f

    val all: List<Pair<String, Float>> = listOf(
        "Kritik" to CRITICAL,
        "Yüksek" to HIGH,
        "Orta" to MEDIUM,
        "Düşük" to LOW,
        "Önemsiz" to TRIVIAL,
    )

    /** Kullanıcıya gösterilecek etiketler — yaklaşık seçimden palet adına. */
    fun labelFor(weight: Float): String {
        val closest = all.minBy { kotlin.math.abs(it.second - weight) }
        return closest.first
    }
}

/**
 * Seed sırasında program kategorilerine atanan varsayılan ağırlıklar.
 *
 * Üç ana odak bloğu (Sabah Odak, Öğle Uygulama, Akşam Üstü) günlük ilerlemenin yaklaşık
 * %66'sını oluşturur — gerçek odak çalışmasının pomodoro/diğer rutinlerden çok daha fazla
 * sayılması gerektiği fikriyle uyumlu.
 */
object DefaultCategoryWeights {
    fun weightFor(category: String): Float = when (category) {
        "Sabah Odak", "Öğle Uygulama", "Akşam Üstü" -> 0.22f
        "Sabah Rutini" -> 0.035f
        "Fiziksel Disiplin" -> 0.05f
        "Mental Temizlik" -> 0.04f
        "Kültürel Kapanış" -> 0.025f
        else -> TaskWeightPalette.LOW
    }
}
