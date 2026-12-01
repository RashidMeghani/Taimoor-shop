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
val PartialBg = Color(0xFFE3F0FD)
val PartialBar = Color(0xFF1565C0)

fun statusBar(s: com.siddiq.gasshop.data.Status): Color = when (s) {
    com.siddiq.gasshop.data.Status.IN_SHOP -> InShopBar
    com.siddiq.gasshop.data.Status.PARTIAL -> PartialBar
    com.siddiq.gasshop.data.Status.OUT -> OutBar
}

fun statusBg(s: com.siddiq.gasshop.data.Status): Color = when (s) {
    com.siddiq.gasshop.data.Status.IN_SHOP -> InShopBg
    com.siddiq.gasshop.data.Status.PARTIAL -> PartialBg
    com.siddiq.gasshop.data.Status.OUT -> OutBg
}

fun statusLabel(s: com.siddiq.gasshop.data.Status): String = when (s) {
    com.siddiq.gasshop.data.Status.IN_SHOP -> "IN SHOP"
    com.siddiq.gasshop.data.Status.PARTIAL -> "PARTIAL OUT"
    com.siddiq.gasshop.data.Status.OUT -> "COMPLETED"
}

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))

fun formatFileDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
