package com.yusufpolat.target.data

/**
 * Tam ekran kutlama: yalnızca kullanıcı eylemiyle (görev tamamlama, günlük, odak vb.)
 * rozet kilidi **yeni** açıldığında gösterilir — tıklama ile değil.
 */
sealed class EpicCelebrationEvent {
    /**
     * Bu oturumda yeni açılan rozet kimlikleri (tek veya aynı anda birden fazla).
     */
    data class BadgesUnlocked(val badgeIds: Set<Int>) : EpicCelebrationEvent()
}
