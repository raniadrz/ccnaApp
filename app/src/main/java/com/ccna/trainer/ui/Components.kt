package com.ccna.trainer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController

/** Decorative "network" dots/lines drawn on gradient headers. */
fun Modifier.networkPattern(alpha: Float = 0.12f): Modifier = drawBehind {
    val c = Color.White.copy(alpha = alpha)
    val pts = listOf(
        Offset(size.width * 0.70f, size.height * 0.20f),
        Offset(size.width * 0.88f, size.height * 0.45f),
        Offset(size.width * 0.78f, size.height * 0.85f),
        Offset(size.width * 0.95f, size.height * 0.10f),
        Offset(size.width * 0.58f, size.height * 0.62f),
    )
    val links = listOf(0 to 1, 1 to 2, 0 to 3, 0 to 4, 4 to 2, 3 to 1)
    links.forEach { (a, b) -> drawLine(c, pts[a], pts[b], strokeWidth = 2f) }
    pts.forEach { drawCircle(c, radius = 9f, center = it) }
    drawCircle(Color.White.copy(alpha = alpha * 0.5f), radius = size.height * 0.9f, center = Offset(size.width * 1.02f, -size.height * 0.2f))
}

/** Gradient header that replaces the plain top app bar. */
@Composable
fun GradientHeader(
    title: String,
    brush: Brush,
    nav: NavHostController? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(brush)
            .networkPattern()
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                if (nav != null) IconButton(onClick = { nav.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Πίσω", tint = Color.White)
                } else Spacer(Modifier.width(12.dp))
                Text(
                    title,
                    style = if (nav == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                CompositionLocalProvider(LocalContentColor provides Color.White) { actions() }
            }
            if (subtitle != null) Text(
                subtitle,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = if (nav != null) 52.dp else 16.dp, end = 16.dp),
            )
            if (extra != null) Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) { extra() }
        }
    }
}

/** Animated circular progress with content in the middle. */
@Composable
fun ProgressRing(
    progress: Float,
    size: Dp,
    stroke: Dp = 10.dp,
    color: Color = Cyan,
    track: Color = Color.White.copy(alpha = 0.2f),
    brush: Brush? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    val value = if (LocalInspectionMode.current) progress.coerceIn(0f, 1f) else anim.value
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = Stroke(width = stroke.toPx(), cap = StrokeCap.Round)
            val inset = stroke.toPx() / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - 2 * inset, this.size.height - 2 * inset)
            drawArc(track, 0f, 360f, false, topLeft = Offset(inset, inset), size = arcSize, style = s)
            if (brush != null) drawArc(brush, -90f, 360f * value, false, topLeft = Offset(inset, inset), size = arcSize, style = s)
            else drawArc(color, -90f, 360f * value, false, topLeft = Offset(inset, inset), size = arcSize, style = s)
        }
        content()
    }
}

/** Animated horizontal progress bar with rounded ends. */
@Composable
fun SoftProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp, track: Color = color.copy(alpha = 0.15f)) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1f), tween(800, easing = FastOutSlowInEasing)) }
    val value = if (LocalInspectionMode.current) progress.coerceIn(0f, 1f) else anim.value
    Box(modifier.height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value).clip(CircleShape).background(color))
    }
}

/** Gradient rounded-square icon badge. */
@Composable
fun IconBadge(icon: ImageVector, brush: Brush, size: Dp = 48.dp, iconSize: Dp = 26.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(brush), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

/** Translucent chip shown on top of gradients. */
@Composable
fun GlassChip(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

/** Large rounded surface card used across the app. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = color,
        shadowElevation = 3.dp,
        tonalElevation = 0.dp,
    ) { Column(content = content) }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 20.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(Cyan, Violet))))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Centers content and caps its width on very wide screens. */
@Composable
fun CenteredContent(maxWidth: Dp = 1200.dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxWidth(), content = content)
    }
}

/** Horizontal padding that grows on wide screens. */
@Composable
fun screenPadding(): Dp = when (LocalWidthClass.current) {
    WidthClass.Compact -> 16.dp
    WidthClass.Medium -> 24.dp
    WidthClass.Expanded -> 32.dp
}

/** Small colored label, e.g. "Νέο στη v2.0" or "Troubleshooting". */
@Composable
fun TagPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun VersionOnlyPill(repo: com.ccna.trainer.data.ContentRepository, ver: String?, modifier: Modifier = Modifier) {
    if (repo.isVersionOnly(ver)) TagPill(if (ver == "v2") "Νέο στη v2.0" else "Μόνο v1.1", if (ver == "v2") Violet else Amber, modifier)
}

@Composable
fun DifficultyPill(text: String) {
    val c = when (text) {
        "Εύκολο" -> Success
        "Μέτριο" -> Amber
        else -> Danger
    }
    Text(
        text,
        color = c,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(CircleShape).background(c.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
