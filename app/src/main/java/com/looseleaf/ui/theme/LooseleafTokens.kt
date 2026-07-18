package com.looseleaf.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object LooseleafTokens {
    val compactSpacing = 8.dp
    val contentSpacing = 20.dp
    val screenPadding = 24.dp
    val smallCorner = RoundedCornerShape(12.dp)
    val mediumCorner = RoundedCornerShape(18.dp)
    // Claude-like warm coral / sand palette
    val primary = Color(0xFFD97757)
    val secondary = Color(0xFFC4A882)
    val darkPrimary = Color(0xFFE8A088)
    val darkSecondary = Color(0xFFC4A882)
    const val shortMotionMillis = 180
    const val mediumMotionMillis = 260
}
