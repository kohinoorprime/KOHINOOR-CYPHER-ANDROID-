package com.kohinoor.cypher.nativeui

import androidx.compose.ui.graphics.Color

object KCypherAppearance {
    var isLight: Boolean = false
    val background: Color get() = if (isLight) Color(0xFFF3F5F8) else Color(0xFF090B0F)
    val surface: Color get() = if (isLight) Color(0xFFFFFFFF) else Color(0xFF141820)
    val gold: Color get() = if (isLight) Color(0xFF9A6B12) else Color(0xFFD6AE55)
    val muted: Color get() = if (isLight) Color(0xFF5D6879) else Color(0xFF9299A6)
    val text: Color get() = if (isLight) Color(0xFF182235) else Color(0xFFF4F1E8)
    val chartBackground: Color get() = if (isLight) Color(0xFFE8EDF3) else Color(0xFF0D1118)
    val chartGrid: Color get() = if (isLight) Color(0xFFD1D9E3) else Color(0xFF29313D)
}
