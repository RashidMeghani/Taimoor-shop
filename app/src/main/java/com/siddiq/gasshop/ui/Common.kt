package com.siddiq.gasshop.ui

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Navy = Color(0xFF1B2631)
val Orange = Color(0xFFFF8F00)
val InShopBg = Color(0xFFFFF3E0)
val InShopBar = Color(0xFFEF6C00)
val OutBg = Color(0xFFE3F4E5)
val OutBar = Color(0xFF2E7D32)

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))

fun formatFileDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
