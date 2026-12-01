package com.ccna.trainer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Brand palette
val Navy = Color(0xFF0B1E3F)
val DeepBlue = Color(0xFF123C69)
val Ocean = Color(0xFF0E5E8C)
val Teal = Color(0xFF0E9AA7)
val Cyan = Color(0xFF22D3EE)
val Violet = Color(0xFF7C3AED)
val Success = Color(0xFF22C55E)
val Danger = Color(0xFFEF4444)
val Amber = Color(0xFFF59E0B)

private val Light = lightColorScheme(
    primary = Ocean,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECFA),
    onPrimaryContainer = Navy,
    secondary = Teal,
    secondaryContainer = Color(0xFFCDF3F5),
    tertiary = Violet,
    background = Color(0xFFF1F5F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = Color(0xFF4B5B6E),
    outlineVariant = Color(0xFFD5DEE8),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF7CC8F8),
    onPrimary = Navy,
    primaryContainer = Color(0xFF16375A),
    onPrimaryContainer = Color(0xFFD6ECFA),
    secondary = Cyan,
    tertiary = Color(0xFFA78BFA),
    background = Color(0xFF0A1020),
    surface = Color(0xFF111A2E),
    surfaceVariant = Color(0xFF1A2540),
    onSurfaceVariant = Color(0xFFA9B6CA),
    outlineVariant = Color(0xFF26324D),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.2.sp),
    )
}

@Composable
fun CcnaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        content = content,
    )
}

/** Width classes used to adapt layouts (Fold inner screen = Medium/Expanded). */
enum class WidthClass { Compact, Medium, Expanded }

val LocalWidthClass = compositionLocalOf { WidthClass.Compact }

fun widthClassFor(widthDp: Int) = when {
    widthDp >= 840 -> WidthClass.Expanded
    widthDp >= 600 -> WidthClass.Medium
    else -> WidthClass.Compact
}

val WidthClass.isWide get() = this != WidthClass.Compact

/** Accent colour per exam domain. */
fun categoryColor(id: String): Color = when (id) {
    "fundamentals" -> Color(0xFF3B82F6)
    "access" -> Color(0xFF10B981)
    "connectivity" -> Color(0xFF8B5CF6)
    "services" -> Color(0xFFF97316)
    "security" -> Color(0xFFEF4444)
    "automation" -> Color(0xFF06B6D4)
    else -> Color(0xFF64748B)
}

/** Two-stop gradient per domain for headers and badges. */
fun categoryBrush(id: String): Brush = Brush.linearGradient(
    when (id) {
        "fundamentals" -> listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
        "access" -> listOf(Color(0xFF059669), Color(0xFF34D399))
        "connectivity" -> listOf(Color(0xFF6D28D9), Color(0xFFA78BFA))
        "services" -> listOf(Color(0xFFEA580C), Color(0xFFFBBF24))
        "security" -> listOf(Color(0xFFDC2626), Color(0xFFFB7185))
        "automation" -> listOf(Color(0xFF0891B2), Color(0xFF67E8F9))
        else -> listOf(Color(0xFF475569), Color(0xFF94A3B8))
    },
)

val BrandBrush = Brush.linearGradient(listOf(Navy, DeepBlue, Ocean, Teal))
val TheoryBrush = Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF0EA5E9)))
val QuizBrush = Brush.linearGradient(listOf(Color(0xFF3B0764), Color(0xFF6D28D9), Color(0xFFDB2777)))
val LabBrush = Brush.linearGradient(listOf(Color(0xFF042F2E), Color(0xFF0F766E), Color(0xFF14B8A6)))
val ExamBrush = Brush.linearGradient(listOf(Color(0xFF7C2D12), Color(0xFFEA580C), Color(0xFFF59E0B)))

fun categoryIcon(name: String): ImageVector = when (name) {
    "hub" -> Icons.Filled.Hub
    "lan" -> Icons.Filled.Lan
    "route" -> Icons.Filled.Route
    "dns" -> Icons.Filled.Dns
    "security" -> Icons.Filled.Security
    "code" -> Icons.Filled.Code
    else -> Icons.Filled.School
}
