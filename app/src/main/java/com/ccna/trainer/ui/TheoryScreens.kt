package com.ccna.trainer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.navigation.NavHostController
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore
import com.ccna.trainer.data.TheoryCard
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun TheoryScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val total = repo.categories.sumOf { it.topics.size }
    val learned = repo.learnedCount(progress::isLearned)
    ScreenScaffold(
        title = "Θεωρία",
        brush = TheoryBrush,
        subtitle = "Διάλεξε ενότητα και μελέτησε με κάρτες",
        headerExtra = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftProgressBar(learned.toFloat() / total.coerceAtLeast(1), Cyan, Modifier.weight(1f), height = 10.dp, track = Color.White.copy(alpha = 0.2f))
                Spacer(Modifier.width(12.dp))
                Text("$learned / $total θέματα", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
    ) { pad ->
        val p = screenPadding()
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (LocalWidthClass.current.isWide) 220.dp else 165.dp),
            modifier = Modifier.padding(pad),
            contentPadding = PaddingValues(p),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(repo.categories) { c ->
                val done = c.topics.count { progress.isLearned(c.id, it.id) }
                val frac = done.toFloat() / c.topics.size.coerceAtLeast(1)
                AppCard(Modifier.fillMaxWidth(), onClick = { nav.navigate("category/${c.id}") }) {
                    Box(Modifier.fillMaxWidth().height(96.dp).background(categoryBrush(c.id)).networkPattern(0.14f).padding(14.dp)) {
                        Icon(categoryIcon(c.icon), null, tint = Color.White, modifier = Modifier.size(34.dp))
                        Text(
                            "${c.weight}%",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            modifier = Modifier.align(Alignment.TopEnd),
                        )
                        Text("της εξέτασης", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.BottomEnd))
                    }
                    Column(Modifier.padding(14.dp)) {
                        Text(c.title, style = MaterialTheme.typography.titleMedium, minLines = 2, maxLines = 2)
                        Text(
                            "${c.topics.size} θέματα · ${c.topics.sumOf { it.cards.size }} κάρτες",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                            SoftProgressBar(frac, categoryColor(c.id), Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text("${(frac * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = categoryColor(c.id))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController, catId: String) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val cat = repo.category(catId)
    val wide = LocalWidthClass.current.isWide
    var selected by rememberSaveable { mutableStateOf(cat.topics.firstOrNull { !progress.isLearned(catId, it.id) }?.id ?: cat.topics.first().id) }
    val done = cat.topics.count { progress.isLearned(catId, it.id) }

    ScreenScaffold(
        title = cat.title,
        brush = categoryBrush(catId),
        nav = nav,
        subtitle = "$done από ${cat.topics.size} θέματα ολοκληρώθηκαν · ${cat.weight}% της εξέτασης",
        actions = {
            FilledTonalButton(
                onClick = { nav.navigate("quizrun/cat/$catId") },
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(alpha = 0.22f), contentColor = Color.White),
                modifier = Modifier.padding(end = 8.dp),
            ) { Icon(Icons.Filled.Quiz, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Τεστ") }
        },
    ) { pad ->
        if (wide) {
            Row(Modifier.padding(pad).fillMaxSize().padding(screenPadding()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TopicList(repo, cat, progress, Modifier.weight(0.36f).fillMaxHeight(), selected) { selected = it }
                Box(Modifier.weight(0.64f).fillMaxHeight()) {
                    AnimatedContent(selected, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "topic") { tid ->
                        TopicCardsPane(repo, progress, catId, tid, onLearned = {
                            val next = cat.topics.firstOrNull { !progress.isLearned(catId, it.id) }
                            if (next != null) selected = next.id
                        })
                    }
                }
            }
        } else {
            Column(Modifier.padding(pad)) {
                Text(
                    cat.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                )
                TopicList(repo, cat, progress, Modifier.fillMaxSize().padding(16.dp), null) { nav.navigate("topic/$catId/$it") }
            }
        }
    }
}

@Composable
private fun TopicList(repo: ContentRepository, cat: com.ccna.trainer.data.Category, progress: ProgressStore, modifier: Modifier, selected: String?, onClick: (String) -> Unit) {
    val color = categoryColor(cat.id)
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(cat.topics) { i, t ->
            val learned = progress.isLearned(cat.id, t.id)
            val isSel = t.id == selected
            AppCard(
                Modifier.fillMaxWidth().then(if (isSel) Modifier.border(2.dp, color, RoundedCornerShape(22.dp)) else Modifier),
                onClick = { onClick(t.id) },
                color = if (isSel) color.copy(alpha = 0.10f).compositeOverSurface() else MaterialTheme.colorScheme.surface,
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(if (learned) Brush.linearGradient(listOf(Success, Color(0xFF4ADE80))) else categoryBrush(cat.id)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (learned) Icon(Icons.Filled.Check, null, tint = Color.White)
                        else Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        VersionOnlyPill(repo, t.ver, Modifier.padding(vertical = 3.dp))
                        Text(
                            if (learned) "Ολοκληρώθηκε · ${t.cards.size} κάρτες" else "${t.cards.size} κάρτες",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (learned) Success else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Color.compositeOverSurface(): Color {
    val s = MaterialTheme.colorScheme.surface
    val a = alpha
    return Color(red * a + s.red * (1 - a), green * a + s.green * (1 - a), blue * a + s.blue * (1 - a), 1f)
}

@Composable
fun TopicCardsScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController, catId: String, topicId: String) {
    val topic = repo.topic(catId, topicId)
    ScreenScaffold(topic.title, categoryBrush(catId), nav, subtitle = repo.category(catId).title) { pad ->
        Box(Modifier.padding(pad).padding(top = 12.dp)) {
            TopicCardsPane(repo, progress, catId, topicId, onLearned = { nav.popBackStack() })
        }
    }
}

/** Swipeable study cards for one topic, with progress and "learned" action. */
@Composable
fun TopicCardsPane(repo: ContentRepository, progress: ProgressStore, catId: String, topicId: String, onLearned: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val topic = repo.topic(catId, topicId)
    val color = categoryColor(catId)
    val pager = rememberPagerState { topic.cards.size }
    val scope = rememberCoroutineScope()
    val learned = progress.isLearned(catId, topicId)
    val isLast = pager.currentPage == topic.cards.lastIndex
    val wide = LocalWidthClass.current.isWide

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = if (wide) 4.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(topic.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1)
            Text(
                "${pager.currentPage + 1}/${topic.cards.size}",
                style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.ExtraBold,
            )
        }
        SoftProgressBar(
            (pager.currentPage + 1f) / topic.cards.size, color,
            Modifier.fillMaxWidth().padding(horizontal = if (wide) 4.dp else 16.dp, vertical = 10.dp), height = 6.dp,
        )
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = if (wide) 4.dp else 24.dp),
            pageSpacing = 14.dp,
        ) { page ->
            Box(Modifier.pageEffect(pager, page)) { StudyCard(topic.cards[page], catId, page + 1) }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0,
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Προηγούμενη") }
            Spacer(Modifier.weight(1f))
            if (isLast) {
                Button(
                    onClick = {
                        progress.setLearned(catId, topicId, !learned)
                        if (!learned) onLearned()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (learned) MaterialTheme.colorScheme.outline else Success),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    Icon(if (learned) Icons.AutoMirrored.Filled.Undo else Icons.Filled.DoneAll, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (learned) "Αναίρεση" else "Το έμαθα!")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(topic.cards.size) { i ->
                        val sel = i == pager.currentPage
                        Box(
                            Modifier.height(8.dp).width(if (sel) 22.dp else 8.dp).clip(CircleShape)
                                .background(if (sel) color else color.copy(alpha = 0.25f)),
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            FilledIconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                enabled = !isLast,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = color),
            ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Επόμενη") }
        }
    }
}

/** Scale/fade neighbouring pages for a "deck of cards" effect. */
private fun Modifier.pageEffect(state: PagerState, page: Int) = graphicsLayer {
    val offset = ((state.currentPage - page) + state.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
    val scale = lerp(0.88f, 1f, 1f - offset)
    scaleX = scale
    scaleY = scale
    alpha = lerp(0.5f, 1f, 1f - offset)
    rotationY = ((state.currentPage - page) + state.currentPageOffsetFraction).coerceIn(-1f, 1f) * -8f
    cameraDistance = 12f * density
}

@Composable
private fun StudyCard(card: TheoryCard, catId: String, number: Int) {
    val color = categoryColor(catId)
    val wide = LocalWidthClass.current.isWide
    AppCard(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().background(categoryBrush(catId)).networkPattern(0.12f).padding(20.dp)) {
            Column {
                Text("ΚΑΡΤΑ $number", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.5.sp)
                Text(card.title, color = Color.White, style = if (wide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge)
            }
        }
        val body: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                card.points.forEach { p ->
                    Row {
                        Box(Modifier.padding(top = 7.dp).size(8.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(12.dp))
                        Text(p, style = MaterialTheme.typography.bodyLarge, lineHeight = 24.sp)
                    }
                }
            }
        }
        val extras: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                card.code?.let { CodeBlock(it) }
                card.tip?.let { TipBox(it) }
            }
        }
        val hasExtras = card.code != null || card.tip != null
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 600.dp && hasExtras) {
                // Wide card (Fold unfolded): text and code side by side.
                Row(Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    body(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                    extras(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    body(Modifier)
                    if (hasExtras) extras(Modifier)
                }
            }
        }
    }
}

@Composable
fun CodeBlock(code: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0D1117))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF161B22)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Color(0xFFFF5F56), Color(0xFFFFBD2E), Color(0xFF27C93F)).forEach {
                Box(Modifier.padding(end = 6.dp).size(10.dp).clip(CircleShape).background(it))
            }
            Spacer(Modifier.width(6.dp))
            Text("Cisco IOS", color = Color(0xFF8B949E), style = MaterialTheme.typography.labelSmall)
        }
        Text(
            code,
            color = Color(0xFF9EF0B5),
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(14.dp),
        )
    }
}

@Composable
private fun TipBox(tip: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFF7E6), Color(0xFFFFEDD5))))
            .padding(14.dp),
    ) {
        Icon(Icons.Filled.Lightbulb, null, tint = Amber)
        Spacer(Modifier.width(10.dp))
        Text(tip, color = Color(0xFF6B3E00), style = MaterialTheme.typography.bodyMedium)
    }
}
