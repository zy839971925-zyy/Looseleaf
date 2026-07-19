package com.looseleaf.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object LooseleafTokens {
    // Spacing
    val compactSpacing = 8.dp
    val contentSpacing = 16.dp
    val screenPadding = 20.dp
    val sectionSpacing = 24.dp

    // Shapes — subtle, quiet corners
    val smallCorner = RoundedCornerShape(6.dp)
    val mediumCorner = RoundedCornerShape(10.dp)
    val largeCorner = RoundedCornerShape(14.dp)

    // Elevation
    val cardElevation = 2.dp

    // Motion timing (kept for backward compatibility with ReducedMotionPreference)
    const val shortMotionMillis = 180
    const val mediumMotionMillis = 260
}
