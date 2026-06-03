package com.yusufpolat.target.ui.zen.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yusufpolat.target.data.Task
import com.yusufpolat.target.domain.analytics.AdvancedAnalyticsState
import java.time.LocalDate
import com.yusufpolat.target.ui.theme.ZenColors
import com.yusufpolat.target.ui.zen.ZenHabitViewModel
import com.yusufpolat.target.ui.zen.classicAnalyzeItems

/**
 * Tek scroll altında üç gelişmiş kart + dört klasik kart.
 *
 * Sıralama gerekçesi (yukarıdan aşağıya bilişsel akış):
 * 1. **Momentum / Burnout banner** — duygu / enerji okuması (varsa). Önce göz buraya çağrılır.
 * 2. **Zaman / Direnç ısı haritası** — Apple Health "When you're most active" mantığı.
 * 3. **Zincirleme etki kartı** — kategoriler arası kondisyonel uplift.
 * 4. **Bölüm başlığı**: "Haftalık Performans" — eski tanıdık panelin başına dur.
 * 6. Klasik haftalık özet, hafta-üstü kıyaslama, pomodoro trendi, kategori dengesi.
 *
 * Tüm hesaplama ViewModel `Default` dispatcher'ında — UI thread her zaman 60 fps sınırında.
 */
@Composable
fun AdvancedAnalyticsScreen(
    tasks: List<Task>,
    selectedDate: LocalDate,
    pomodoroLast7Days: List<Int>,
    pomodoroLast7Minutes: List<Int>,
    focusWorkMinutes: Int = 25,
    onCreateTask: () -> Unit,
    viewModel: ZenHabitViewModel = hiltViewModel(),
) {
    if (tasks.isEmpty()) {
        AnalyticsEmptyState(
            onCreateTask = onCreateTask,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    val analytics: AdvancedAnalyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    var weekOffset by rememberSaveable(selectedDate.toString()) { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item("momentum-banner") {
            MomentumBanner(state = analytics.momentum)
        }

        item("resistance-heatmap") {
            ResistanceHeatmapCard(heatmap = analytics.heatmap)
        }

        item("correlation-graph") {
            CorrelationGraphCard(correlations = analytics.correlations)
        }

        item("section-classic") {
            SectionHeader(
                eyebrow = "HAFTALIK PERFORMANS",
                title = "Klasik panel",
                subtitle = "Hafta kıyaslamaları, kategori dengesi, pomodoro trendi",
            )
        }

        classicAnalyzeItems(
            tasks = tasks,
            selectedDate = selectedDate,
            pomodoroLast7Days = pomodoroLast7Days,
            pomodoroLast7Minutes = pomodoroLast7Minutes,
            focusWorkMinutes = focusWorkMinutes,
            weekOffset = weekOffset,
            onWeekOffsetChange = { weekOffset = it },
        )

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

/**
 * Mini başlık şeridi — bölümleri ayırır ve sayfanın okunabilirliğini taze tutar.
 * Saf görsel; semantic node'u Text'lere bırakıyoruz (TalkBack'te sadeleşsin).
 */
@Composable
private fun SectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ZenColors.AnalyzeInset)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            Text(
                eyebrow,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                color = ZenColors.AccentOrange,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ZenColors.PrimaryDark,
            )
            Text(
                subtitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = ZenColors.TextGray,
            )
        }
    }
}
