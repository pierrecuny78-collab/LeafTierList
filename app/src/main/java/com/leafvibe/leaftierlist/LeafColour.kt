package com.leafvibe.leaftierlist

import androidx.compose.ui.graphics.Color

// Shared LeafColour palette: deep navy interface with a clear red-to-green tier scale.
object LeafColour {
    val Background = Color(0xFF0F1B2B)
    val Surface = Color(0xFF192A3D)
    val SurfaceAlt = Color(0xFF22364B)
    val Text = Color(0xFFF4F7FA)
    val Muted = Color(0xFFB7C5D3)
    val Accent = Color(0xFF22C55E)
    val AccentBlue = Color(0xFF2196F3)
    val TierColours = listOf(
        Color(0xFFE53935), // red
        Color(0xFFF4511E), // red-orange
        Color(0xFFFB8C00), // orange
        Color(0xFFFBC02D), // yellow
        Color(0xFF9CCC65), // yellow-green
        Color(0xFF43A047), // green
        Color(0xFF16865A)  // deep green
    )
}
