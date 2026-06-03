package com.yusufpolat.target.ui.zen.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.ui.theme.ZenColors

/**
 * Analiz sekmesi boş durumu — veritabanında görev yokken grafik/heatmap çizilmez;
 * LazyColumn iç içe kaydırma ve sıfır verili hesaplamalar tetiklenmez.
 */
@Composable
fun AnalyticsEmptyState(
    onCreateTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ZenColors.AccentOrange.copy(alpha = 0.2f),
                            Color(0xFFE8EEF5),
                        ),
                    ),
                )
                .border(1.dp, ZenColors.AccentOrange.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.PieChart,
                contentDescription = null,
                tint = ZenColors.AccentOrange,
                modifier = Modifier.size(52.dp),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "Henüz hiç görev eklemedin",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = ZenColors.PrimaryDark,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Analiz için önce planına görev ekle veya içe aktar. Veriler biriktikçe haftalık grafikler, ısı haritası ve zincirleme etkiler burada görünecek.",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF4B5563),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onCreateTask,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ZenColors.PrimaryDark,
                contentColor = Color.White,
            ),
        ) {
            Icon(Icons.Outlined.AddTask, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("İlk görevi oluştur", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
