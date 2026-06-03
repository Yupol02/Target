package com.yusufpolat.target.ui.zen

import com.yusufpolat.target.data.imports.ImportSummary

/** E-tablo içe aktarma akışı (tek adım: seç → ayrıştır → kaydet). */
sealed interface ImportUiState {
    data object Idle : ImportUiState
    data object Loading : ImportUiState
    data class Success(val summary: ImportSummary) : ImportUiState
    data class Error(val message: String) : ImportUiState
}
