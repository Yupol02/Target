package com.yusufpolat.target.ui.gamification

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.gamification.AchievementCategory
import com.yusufpolat.target.gamification.TieredAchievement

/**
 * Procedural Gamification Engine'in vitrin ekranı — mevcut "Rozetler" sekmesinin
 * üstüne bir alternatif olarak kullanılabilir. Tek dosya, plug-and-play.
 *
 *  - **Hero**: rolling-XP, tier dağılımı, koleksiyon yüzdesi.
 *  - **Filtreler**: kategori filtresi.
 *  - **Grid**: TieredBadgeGridCard.
 *  - **Detay**: ModalBottomSheet içinde GlassmorphismTierCard.
 *
 * Bu ekran sadece görsel — veri akışı için ViewModel tarafında
 * `RefreshAchievementsUseCase` çağırılır ve `tieredAchievements` StateFlow
 * collect edilerek aşağıdaki API beslenir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamificationShowcaseScreen(
    totalXp: Int,
    level: Int,
    levelTitle: String,
    collectionPercent: Int,
    achievements: List<TieredAchievement>,
    pendingCelebrationKeys: Set<String>,
    onConsumeCelebration: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var categoryFilter by rememberSaveable { mutableStateOf<AchievementCategory?>(null) }
    var selected by remember { mutableStateOf<TieredAchievement?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filtered = remember(achievements, categoryFilter) {
        achievements.filter { a ->
            categoryFilter == null || a.category == categoryFilter
        }
    }
    val unlockedCount = remember(achievements) { achievements.count { it.isUnlocked } }
    val maxedCount = remember(achievements) { achievements.count { it.isMaxed } }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ShowcaseHero(
                    totalXp = totalXp,
                    level = level,
                    levelTitle = levelTitle,
                    collectionPercent = collectionPercent,
                    unlockedCount = unlockedCount,
                    maxedCount = maxedCount,
                    totalCount = achievements.size,
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                FilterRow(
                    categoryFilter = categoryFilter,
                    onCategoryFilterChange = { categoryFilter = it },
                    filteredCount = filtered.size,
                )
            }

            items(filtered, key = { it.key }) { ach ->
                TieredBadgeGridCard(
                    achievement = ach,
                    playBurst = ach.key in pendingCelebrationKeys,
                    onBurstConsumed = { onConsumeCelebration(ach.key) },
                    onClick = { selected = ach },
                )
            }

            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyFilterResult(onReset = { categoryFilter = null })
                }
            }
        }

        selected?.let { detail ->
            ModalBottomSheet(
                onDismissRequest = { selected = null },
                sheetState = sheetState,
                containerColor = Color.Transparent,
                contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.35f)),
                    )
                },
            ) {
                GlassmorphismTierCard(
                    achievement = detail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ShowcaseHero(
    totalXp: Int,
    level: Int,
    levelTitle: String,
    collectionPercent: Int,
    unlockedCount: Int,
    maxedCount: Int,
    totalCount: Int,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1D3557),
                        Color(0xFF2D4F7E),
                        Color(0xFF1B2945),
                    ),
                ),
            )
            .padding(22.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                "PROCEDURAL GAMIFICATION ENGINE",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
                color = Color.White.copy(alpha = 0.55f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text("Seviye $level", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text(
                        levelTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "$collectionPercent%",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF34D399),
                    )
                    Text(
                        "koleksiyon",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.18f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "TOPLAM XP",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    RollingNumber(
                        targetValue = totalXp,
                        fontSize = 26.sp,
                        color = Color.White,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroStat(label = "Açıldı", value = unlockedCount, total = totalCount)
                    Spacer(modifier = Modifier.width(14.dp))
                    HeroStat(label = "MAX", value = maxedCount, total = totalCount, accent = Color(0xFFA78BFA))
                }
            }
        }
    }
}

@Composable
private fun HeroStat(
    label: String,
    value: Int,
    total: Int,
    accent: Color = Color(0xFF34D399),
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp, color = Color.White.copy(alpha = 0.55f))
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$value", fontSize = 22.sp, fontWeight = FontWeight.Black, color = accent)
            Text(
                " / $total",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.55f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    categoryFilter: AchievementCategory?,
    onCategoryFilterChange: (AchievementCategory?) -> Unit,
    filteredCount: Int,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text("Filtre", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFF1D3557))
            Text(
                "$filteredCount rozet",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFA3A3A3),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = categoryFilter == null,
                onClick = { onCategoryFilterChange(null) },
                label = { Text("Tüm kategoriler", fontSize = 11.sp) },
            )
            AchievementCategory.entries.forEach { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { onCategoryFilterChange(if (categoryFilter == cat) null else cat) },
                    label = { Text(categoryDisplayLabel(cat), fontSize = 11.sp) },
                )
            }
        }
    }
}

@Composable
private fun EmptyFilterResult(onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Bu filtreye uyan rozet yok",
            fontWeight = FontWeight.Black,
            color = Color(0xFF1D3557),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Filtreleri sıfırlamak için dokun",
            fontSize = 12.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE0F2FE))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        androidx.compose.material3.TextButton(onClick = onReset) {
            Text("Sıfırla")
        }
    }
}
