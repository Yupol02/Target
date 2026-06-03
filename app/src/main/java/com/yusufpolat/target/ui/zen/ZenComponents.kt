package com.yusufpolat.target.ui.zen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.data.CategoryConfig
import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.TimelineDay
import com.yusufpolat.target.ui.theme.ZenColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun GlobalHeader(
    activeTab: String,
    level: Int,
    levelTitle: String,
    xpProgress: Float,
    showXpAnim: Boolean,
    streak: Int,
    pomodorosToday: Int = 0,
    /**
     * Seri ateşinin aktif olup olmadığı — günün görevlerinin >= %30'u tamamlanmışsa.
     * `null` geçilirse eski sönük/aktif belirsizliği korunur (legacy).
     */
    streakFlameActive: Boolean = false,
    streakCompletionRatio: Float = 0f,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when (activeTab) {
                        "plan" -> "Odak Planı"
                        "analiz" -> "Veri Analizi"
                        "gunluk" -> "İçsel Yansıma"
                        else -> "Başarılar"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZenColors.PrimaryDark,
                )
                if (activeTab == "plan") {
                    Spacer(modifier = Modifier.width(8.dp))
                    // Duolingo-style animasyonlu seri ateşi. %30 eşiğinin altında
                    // sönük (gri) görünür; üstündeyse pulse + halo ile yanar.
                    StreakFlame(
                        streakCount = streak,
                        active = streakFlameActive,
                        completionRatio = streakCompletionRatio,
                    )
                    if (pomodorosToday > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            modifier = Modifier
                                .background(Color(0xFFE0F2FE), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFBAE6FD), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "$pomodorosToday",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0369A1),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Seviye $level · $levelTitle",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZenColors.TextGray,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
            CircularProgressCanvas(
                progress = xpProgress,
                color = ZenColors.AccentGreen,
                trackColor = Color(0xFFF3F4F6),
                strokeWidth = 8f,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Lvl", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ZenColors.TextGray)
                Text("$level", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = ZenColors.PrimaryDark)
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showXpAnim,
                enter = slideInVertically(initialOffsetY = { 50 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -50 }) + fadeOut(),
                modifier = Modifier.offset(y = (-30).dp),
            ) {
                Text("+25", color = ZenColors.AccentGreen, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
    }
}

/**
 * Plan ekranının üstünde gezinen, glassmorphism dokunuşlu, Material 3 dinamik
 * tarih şeridi.
 *
 * Tasarım özellikleri:
 *  - Ay tabanlı dinamik [TimelineDay] listesi (bugünün ayı ±12 tam ay).
 *  - Açılışta `scrollToItem` ile bugünün chip'i görünür alana alınır; layout
 *    hazır olana kadar `snapshotFlow` ile beklenir.
 *  - Aktif chip: gradient + cam halka + ince gölge; bugün rozeti turuncu nokta.
 *  - Tipografi: kısa gün adı (üst, monospace ağırlığında SemiBold) + tarih
 *    (alt, ExtraBold).
 */
@Composable
fun TimelineRow(
    timeline: List<TimelineDay>,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val today = remember { LocalDate.now() }
    val todayIndex = remember(timeline) {
        timeline.indexOfFirst { it.isToday }.coerceAtLeast(0)
    }
    var initialScrollDone by rememberSaveable { mutableStateOf(false) }

    // İlk açılış: bugün görünür olana kadar bekle, sonra anında kaydır.
    LaunchedEffect(timeline) {
        if (initialScrollDone) return@LaunchedEffect
        val targetIndex = timeline.indexOfFirst { it.isToday }
            .takeIf { it >= 0 }
            ?: todayIndex
        snapshotFlow { listState.layoutInfo.totalItemsCount }
            .filter { it > targetIndex }
            .first()
        val scrollTarget = (targetIndex - 1).coerceAtLeast(0)
        listState.scrollToItem(scrollTarget)
        initialScrollDone = true
    }

    // Kullanıcı başka bir gün seçtiğinde chip'i görünür alana getir.
    LaunchedEffect(selectedDate) {
        if (!initialScrollDone) return@LaunchedEffect
        val idx = timeline.indexOfFirst { it.date == selectedDate }
        if (idx >= 0) {
            listState.animateScrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(timeline, key = { it.date.toEpochDay() }) { d ->
            TimelineDayChip(
                day = d,
                isActive = d.date == selectedDate,
                isToday = d.date == today,
                onClick = { onDateSelected(d.date) },
            )
        }
    }
}

@Composable
private fun TimelineDayChip(
    day: TimelineDay,
    isActive: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val accent = ZenColors.AccentOrange
    val gradient = if (isActive) {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(
                ZenColors.PrimaryDark,
                ZenColors.PrimaryDark.copy(alpha = 0.86f),
            ),
        )
    } else {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.86f),
                Color.White.copy(alpha = 0.62f),
            ),
        )
    }
    Column(
        modifier = Modifier
            .shadow(
                elevation = if (isActive) 10.dp else 2.dp,
                shape = RoundedCornerShape(22.dp),
                spotColor = if (isActive) ZenColors.PrimaryDark.copy(alpha = 0.28f) else Color.Transparent,
            )
            .clip(RoundedCornerShape(22.dp))
            .background(gradient)
            .border(
                width = 1.dp,
                color = when {
                    isActive -> ZenColors.AccentOrange.copy(alpha = 0.65f)
                    isToday -> ZenColors.AccentOrange.copy(alpha = 0.42f)
                    else -> ZenColors.StrokeSubtle
                },
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .width(56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            day.shortLabel.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = if (isActive) Color.White.copy(alpha = 0.88f) else ZenColors.TextGray,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            day.date.dayOfMonth.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = if (isActive) Color.White else ZenColors.PrimaryDark,
        )
        Text(
            day.dateLabel.substringAfter(' '),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isActive) Color.White.copy(alpha = 0.7f) else ZenColors.TextGray.copy(alpha = 0.85f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(width = 18.dp, height = 3.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isActive -> accent
                        isToday -> accent.copy(alpha = 0.7f)
                        else -> Color.Transparent
                    },
                ),
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TaskItemCard(
    task: Task,
    config: CategoryConfig,
    isFocusTarget: Boolean,
    onToggle: (Int, Boolean) -> Unit,
    onFocusStart: (Task) -> Unit,
    onEdit: (Task) -> Unit = {},
    onDelete: (Task) -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    var isCelebrating by remember(task.id) { mutableStateOf(false) }
    var menuExpanded by remember(task.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(task.id) { mutableStateOf(false) }

    val xpAward = remember(task.weight) {
        com.yusufpolat.target.domain.WeightedProgressCalculator.xpAwardFor(task.weight)
    }

    val scale by animateFloatAsState(if (isFocusTarget && !task.completed) 1.02f else 1f)
    val opacity by animateFloatAsState(
        if (task.completed) 0.58f else 0.74f,
    )

    // Tek tap = toggle, long-press = düzenleyici. İç içe clickable yok; pointer event'leri
    // sadece kart seviyesinde dinleniyor, böylece long-press güvenilir biçimde tetiklenir.
    val toggleAction = {
        val completing = !task.completed
        if (completing) {
            isCelebrating = true
            coroutineScope.launch {
                delay(1200)
                isCelebrating = false
            }
        }
        onToggle(task.id, completing)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .scale(scale)
            .alpha(opacity)
            .shadow(
                elevation = if (isFocusTarget && !task.completed) 8.dp else 2.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = ZenColors.PrimaryDark.copy(alpha = 0.1f),
            )
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .combinedClickable(
                onClick = { toggleAction() },
                onLongClick = { onEdit(task) },
            )
            .padding(18.dp),
    ) {
        if (isCelebrating) {
            Text(
                "+$xpAward XP",
                color = ZenColors.AccentGreen,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 40.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(if (task.completed) ZenColors.AccentGreen else Color.White, CircleShape)
                        .border(
                            width = 2.5.dp,
                            color = when {
                                task.completed -> ZenColors.AccentGreen
                                isFocusTarget -> ZenColors.PrimaryDark
                                else -> Color(0xFFD1D5DB)
                            },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (task.completed) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    } else if (isFocusTarget) {
                        Box(modifier = Modifier.size(10.dp).background(ZenColors.PrimaryDark, CircleShape))
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            task.completed -> ZenColors.TextGray
                            else -> ZenColors.PrimaryDark.copy(alpha = 0.82f)
                        },
                        textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    )
                    if (task.time != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = if (isFocusTarget && !task.completed) ZenColors.AccentOrange else ZenColors.TextGray,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                task.time,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFocusTarget && !task.completed) ZenColors.AccentOrange else ZenColors.TextGray,
                            )
                        }
                    }
                }
            }

            if (isFocusTarget && !task.completed) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(ZenColors.PrimaryDark, CircleShape)
                        .clickable { onFocusStart(task) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            // Keşfedilebilir CRUD giriş noktası — overflow menü, long-press shortcut'ın yanı sıra.
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "Görev menüsü",
                        tint = ZenColors.TextGray,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Düzenle", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = ZenColors.PrimaryDark)
                        },
                        onClick = {
                            menuExpanded = false
                            onEdit(task)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Sil", fontWeight = FontWeight.SemiBold, color = Color(0xFFDC2626)) },
                        leadingIcon = {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Color(0xFFDC2626))
                        },
                        onClick = {
                            menuExpanded = false
                            showDeleteConfirm = true
                        },
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Görevi sil") },
            text = { Text("\"${task.text}\" silinsin mi? Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(task)
                }) {
                    Text("Sil", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Vazgeç") }
            },
        )
    }
}

private val NavInactiveLabel = Color(0xFF94A3B8)

@Composable
fun BottomNavBar(activeTab: String, onTabSelect: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(84.dp),
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(18.dp, RoundedCornerShape(26.dp), spotColor = ZenColors.PrimaryDark.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(26.dp),
            color = ZenColors.PrimaryDark,
            tonalElevation = 4.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    NavBarIcon(Icons.Outlined.Dashboard, "Plan", activeTab == ZenRoutes.PLAN) {
                        onTabSelect(ZenRoutes.PLAN)
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    NavBarIcon(Icons.Outlined.PieChart, "Analiz", activeTab == ZenRoutes.ANALIZ) {
                        onTabSelect(ZenRoutes.ANALIZ)
                    }
                }
                Spacer(modifier = Modifier.width(52.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    NavBarIcon(Icons.Outlined.Edit, "Günlük", activeTab == ZenRoutes.GUNLUK) {
                        onTabSelect(ZenRoutes.GUNLUK)
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    NavBarIcon(Icons.Outlined.EmojiEvents, "Ödül", activeTab == ZenRoutes.ROZETLER) {
                        onTabSelect(ZenRoutes.ROZETLER)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 2.dp)
                .zIndex(1f)
                .size(56.dp)
                .shadow(12.dp, CircleShape, spotColor = ZenColors.AccentOrange.copy(alpha = 0.45f))
                .clip(CircleShape)
                .background(ZenColors.AccentOrange)
                .border(4.dp, ZenColors.BgColor, CircleShape)
                .clickable { onTabSelect(ZenRoutes.FOCUS) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.TrackChanges, contentDescription = "Derin odak", tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun NavBarIcon(icon: ImageVector, label: String, isActive: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .wrapContentWidth()
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (isActive) ZenColors.AccentGreen else NavInactiveLabel,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            label,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isActive) Color.White else NavInactiveLabel.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}

@Composable
fun CircularProgressCanvas(
    progress: Float,
    color: Color,
    trackColor: Color = Color(0xFFF3F4F6),
    strokeWidth: Float = 10f,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    Canvas(modifier = modifier) {
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * (progress / 100f).coerceIn(0f, 1f),
            useCenter = false,
            style = Stroke(strokeWidth, cap = StrokeCap.Round),
        )
    }
}
