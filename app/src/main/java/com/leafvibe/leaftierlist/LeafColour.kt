package com.leafvibe.leaftierlist

import androidx.compose.ui.graphics.Color

// LeafColour is the single interface palette source for LeafTierList.
object LeafColour {
    val Background = Color(0xFF0F1B2B)
    val Surface = Color(0xFF192A3D)
    val SurfaceAlt = Color(0xFF22364B)
    val Text = Color(0xFFF4F7FA)
    val Muted = Color(0xFFB7C5D3)
    val Accent = Color(0xFF22C55E)
    val TierColours = listOf(
        0xFFE53935, 0xFFF4511E, 0xFFFB8C00,
        0xFFFBC02D, 0xFF9CCC65, 0xFF43A047, 0xFF16865A
    ).map(::Color)
}
