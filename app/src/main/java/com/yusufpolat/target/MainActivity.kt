package com.yusufpolat.target

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yusufpolat.target.data.migration.InitialSeedMigrator
import com.yusufpolat.target.ui.theme.TargetTheme
import com.yusufpolat.target.ui.theme.ZenColors
import com.yusufpolat.target.ui.zen.ZenHabitApp
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Legacy veri taşıma durumunu izleyen küçük ViewModel.
 * Migration bitince [SeedState.Ready] yayınlanır; o sırada [ZenHabitApp] çizilir.
 */
@HiltViewModel
class SeedViewModel @Inject constructor(
    private val migrator: InitialSeedMigrator,
) : ViewModel() {

    enum class SeedState { Loading, Ready }

    private val _state = MutableStateFlow(SeedState.Loading)
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { migrator.runIfNeeded() }
            _state.value = SeedState.Ready
        }
    }
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TargetTheme(dynamicColor = false) {
                val seedViewModel: SeedViewModel = hiltViewModel()
                val state by seedViewModel.state.collectAsState()
                when (state) {
                    SeedViewModel.SeedState.Loading -> SeedLoadingScreen()
                    SeedViewModel.SeedState.Ready -> ZenHabitApp()
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SeedLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZenColors.BgColor)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(36.dp),
            color = ZenColors.AccentOrange,
            trackColor = Color.Transparent,
        )
    }
}
