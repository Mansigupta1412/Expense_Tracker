package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Fintech Dark Glassmorphic Modern Palette
val DarkBg = Color(0xFF0E1117)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceGlass = Color(0xB31E293B) // rgba(30, 41, 59, 0.7)
val DarkSurfaceVariant = Color(0xFF263347)
val DarkSurfaceVariantGlass = Color(0xCC263347)
val DarkBorder = Color(0xFF334155)
val GlassBorder = Color(0x20FFFFFF) // 1px solid rgba(255, 255, 255, 0.12)
val GlassBorderSubtle = Color(0x14FFFFFF) // 1px solid rgba(255, 255, 255, 0.08)

// Primary Accent (Income/Success)
val EmeraldGreen = Color(0xFF10B981)
val EmeraldGreenDark = Color(0xFF059669)
val EmeraldGreenContainer = Color(0xFF064E3B)
val EmeraldGreenLight = Color(0xFF34D399)

// Secondary Accent (Expenses/Alerts)
val CoralRed = Color(0xFFFF4B4B)
val CoralRedContainer = Color(0xFF4C0F0F)
val CoralRedLight = Color(0xFFF87171)

// Warning Color (Budget Limit/High-Value)
val WarningAmber = Color(0xFFF59E0B)
val WarningAmberContainer = Color(0xFF78350F)
val WarningAmberLight = Color(0xFFFBBF24)
val AmberWarning = WarningAmber
val AmberWarningContainer = WarningAmberContainer
val AmberWarningLight = WarningAmberLight

// Purple Accent (UPI / Transfer)
val ElectricPurple = Color(0xFF8B5CF6)
val ElectricPurpleContainer = Color(0xFF4C1D95)
val ElectricPurpleLight = Color(0xFFA78BFA)

// Tertiary Accent (Highlights/Metrics) - Vivid Neon Cyan
val NeonCyan = Color(0xFF00E5FF)
val NeonCyanContainer = Color(0xFF004D5A)
val NeonCyanLight = Color(0xFF80F2FF)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val CardBackground = Color(0xFF1E293B)
val CardBackgroundElevated = Color(0xFF243044)
val BadgeBackground = Color(0xFF0F172A)

// Gradients
val EmeraldGradient = Brush.linearGradient(
    listOf(EmeraldGreen, EmeraldGreenDark)
)
val CyanGradient = Brush.linearGradient(
    listOf(NeonCyan, Color(0xFF0284C7))
)
val AmberGradient = Brush.linearGradient(
    listOf(WarningAmber, Color(0xFFD97706))
)
val CoralGradient = Brush.linearGradient(
    listOf(CoralRed, Color(0xFFDC2626))
)
val GlassCardGradient = Brush.linearGradient(
    listOf(Color(0xD91E293B), Color(0x991E293B))
)

