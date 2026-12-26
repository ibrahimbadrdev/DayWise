package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Teal Accent Palette (Light)
val TealPrimary = Color(0xFF0F766E)
val TealPrimaryDeep = Color(0xFF0B5A54)
val TealPrimaryBright = Color(0xFF14B8A6)
val TealOnPrimary = Color(0xFFFFFFFF)
val TealPrimaryContainer = Color(0xFFCCFBF1)
val TealOnPrimaryContainer = Color(0xFF064E48)

// Neutral Surfaces (Light)
val LightBackground = Color(0xFFF6F8F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEDF2F1)
val LightSurfaceContainerLow = Color(0xFFF1F5F4)
val LightSurfaceContainerHigh = Color(0xFFE5ECEA)
val LightOutline = Color(0xFFC9D6D3)
val LightOutlineVariant = Color(0xFFE0E8E6)
val LightOnBackground = Color(0xFF10201E)
val LightOnSurface = Color(0xFF10201E)
val LightOnSurfaceVariant = Color(0xFF4B635F)

// Core Teal Accent Palette (Dark)
val DarkTealPrimary = Color(0xFF2DD4BF)
val DarkTealOnPrimary = Color(0xFF042F2E)
val DarkTealPrimaryContainer = Color(0xFF115E59)
val DarkTealOnPrimaryContainer = Color(0xFFCCFBF1)

// Neutral Surfaces (Dark)
val DarkBackground = Color(0xFF0B1212)
val DarkSurface = Color(0xFF121C1C)
val DarkSurfaceVariant = Color(0xFF1B2828)
val DarkSurfaceContainerLow = Color(0xFF162222)
val DarkSurfaceContainerHigh = Color(0xFF213131)
val DarkOutline = Color(0xFF334949)
val DarkOutlineVariant = Color(0xFF223333)
val DarkOnBackground = Color(0xFFE6F0EE)
val DarkOnSurface = Color(0xFFE6F0EE)
val DarkOnSurfaceVariant = Color(0xFF93ABA7)

// Semantic Colors (reserved strictly for budget warnings, delete confirmations, and feedback)
val WarningLight = Color(0xFFB45309)
val WarningContainerLight = Color(0xFFFEF3C7)
val OnWarningContainerLight = Color(0xFF78350F)

val WarningDark = Color(0xFFFBBF24)
val WarningContainerDark = Color(0xFF452A06)
val OnWarningContainerDark = Color(0xFFFDE68A)

val ErrorLight = Color(0xFFDC2626)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF7F1D1D)

val ErrorDark = Color(0xFFF87171)
val ErrorContainerDark = Color(0xFF450F0F)
val OnErrorContainerDark = Color(0xFFFECACA)

// Monochromatic Teal & Cool Slate Chart Ramp (respecting one accent color)
val ChartPaletteLight = listOf(
    Color(0xFF0F766E),
    Color(0xFF14B8A6),
    Color(0xFF0E7490),
    Color(0xFF5EEAD4),
    Color(0xFF334155),
    Color(0xFF64748B),
    Color(0xFF0D9488),
    Color(0xFF94A3B8)
)

val ChartPaletteDark = listOf(
    Color(0xFF2DD4BF),
    Color(0xFF14B8A6),
    Color(0xFF38BDF8),
    Color(0xFF99F6E4),
    Color(0xFFCBD5E1),
    Color(0xFF64748B),
    Color(0xFF0D9488),
    Color(0xFF475569)
)
