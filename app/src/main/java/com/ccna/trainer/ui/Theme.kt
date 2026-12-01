package com.ccna.trainer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

private val Light = lightColorScheme(
    primary = Color(0xFF0B5C8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE5F7),
    onPrimaryContainer = Color(0xFF002B44),
    secondary = Color(0xFF00897B),
    secondaryContainer = Color(0xFFC8EDE7),
    tertiary = Color(0xFFF57C00),
    background = Color(0xFFF4F7FA),
    surface = Color(0xFFFFFFFF),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8CCBF5),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF004B70),
    onPrimaryContainer = Color(0xFFCDE5F7),
    secondary = Color(0xFF80CBC4),
    tertiary = Color(0xFFFFB74D),
)

@Composable
fun CcnaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

/** Accent colour per exam domain. */
fun categoryColor(id: String): Color = when (id) {
    "fundamentals" -> Color(0xFF1E88E5)
    "access" -> Color(0xFF43A047)
    "connectivity" -> Color(0xFF8E24AA)
    "services" -> Color(0xFFF4511E)
    "security" -> Color(0xFFE53935)
    "automation" -> Color(0xFF00897B)
    else -> Color(0xFF546E7A)
}

fun categoryIcon(name: String): ImageVector = when (name) {
    "hub" -> Icons.Filled.Hub
    "lan" -> Icons.Filled.Lan
    "route" -> Icons.Filled.Route
    "dns" -> Icons.Filled.Dns
    "security" -> Icons.Filled.Security
    "code" -> Icons.Filled.Code
    else -> Icons.Filled.School
}
