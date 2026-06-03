package com.yusufpolat.target.ui.zen

/**
 * Tek seferlik Snackbar bildirimi — [id] değişince Compose LaunchedEffect tetiklenir.
 * SharedFlow kayıplarına karşı birincil geri bildirim kanalı.
 */
data class UserMessage(
  val text: String,
  val isError: Boolean = false,
  val id: Long = System.nanoTime(),
)
