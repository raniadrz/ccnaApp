package com.ccna.trainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore
import com.ccna.trainer.data.TheoryCard
import kotlinx.coroutines.launch

@Composable
fun TheoryScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    ScreenScaffold("Θεωρία") { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            modifier = Modifier.padding(pad),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(repo.categories) { c ->
                val color = categoryColor(c.id)
                val done = c.topics.count { progress.isLearned(c.id, it.id) }
                ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate("category/${c.id}") }) {
                    Box(Modifier.fillMaxWidth().height(6.dp).background(color))
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                Icon(categoryIcon(c.icon), null, tint = color)
                            }
                            Spacer(Modifier.weight(1f))
                            AssistChip(onClick = {}, label = { Text("${c.weight}%") })
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(c.title, fontWeight = FontWeight.Bold, minLines = 2, maxLines = 2)
                        Text(
                            "${c.topics.size} θέματα · ${c.topics.sumOf { it.cards.size }} κάρτες",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { if (c.topics.isEmpty()) 0f else done.toFloat() / c.topics.size },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = color,
                        )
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
    val color = categoryColor(catId)
    ScreenScaffold(cat.title, nav) { pad ->
        LazyColumn(
            Modifier.padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))) {
                    Column(Modifier.padding(16.dp)) {
                        Text(cat.description, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { nav.navigate("quizrun/cat/$catId") }) {
                                Icon(Icons.Filled.Quiz, null); Spacer(Modifier.width(6.dp)); Text("Τεστ ενότητας")
                            }
                        }
                    }
                }
            }
            itemsIndexed(cat.topics) { i, t ->
                val learned = progress.isLearned(catId, t.id)
                OutlinedCard(Modifier.fillMaxWidth().clickable { nav.navigate("topic/$catId/${t.id}") }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(if (learned) Color(0xFF43A047) else color.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (learned) Icon(Icons.Filled.Check, null, tint = Color.White)
                            else Text("${i + 1}", color = color, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.title, fontWeight = FontWeight.SemiBold)
                            Text("${t.cards.size} κάρτες", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }
        }
    }
}

@Composable
fun TopicCardsScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController, catId: String, topicId: String) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val topic = repo.topic(catId, topicId)
    val color = categoryColor(catId)
    val pager = rememberPagerState { topic.cards.size }
    val scope = rememberCoroutineScope()
    val learned = progress.isLearned(catId, topicId)
    val isLast = pager.currentPage == topic.cards.lastIndex

    ScreenScaffold(topic.title, nav) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LinearProgressIndicator(
                progress = { (pager.currentPage + 1f) / topic.cards.size },
                modifier = Modifier.fillMaxWidth(),
                color = color,
            )
            Text(
                "Κάρτα ${pager.currentPage + 1} από ${topic.cards.size} · σύρε για την επόμενη",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
            ) { page ->
                StudyCard(topic.cards[page], color)
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    enabled = pager.currentPage > 0,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Προηγούμενη") }
                Spacer(Modifier.weight(1f))
                if (isLast) {
                    Button(
                        onClick = {
                            progress.setLearned(catId, topicId, !learned)
                            if (!learned) nav.popBackStack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (learned) MaterialTheme.colorScheme.outline else Color(0xFF43A047)),
                    ) {
                        Icon(if (learned) Icons.AutoMirrored.Filled.Undo else Icons.Filled.DoneAll, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (learned) "Αναίρεση" else "Το έμαθα!")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(topic.cards.size) { i ->
                            Box(
                                Modifier.size(if (i == pager.currentPage) 10.dp else 7.dp).clip(CircleShape)
                                    .background(if (i == pager.currentPage) color else color.copy(alpha = 0.3f)),
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    enabled = !isLast,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Επόμενη") }
            }
        }
    }
}

@Composable
private fun StudyCard(card: TheoryCard, color: Color) {
    ElevatedCard(
        Modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().background(color).padding(18.dp)) {
                Text(card.title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                card.points.forEach { p ->
                    Row {
                        Box(Modifier.padding(top = 8.dp).size(7.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(10.dp))
                        Text(p, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                card.code?.let { code ->
                    Surface(color = Color(0xFF1E1E1E), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            code,
                            color = Color(0xFFB5F5B5),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            softWrap = false,
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
                        )
                    }
                }
                card.tip?.let { tip ->
                    Surface(color = Color(0xFFFFF3E0), shape = RoundedCornerShape(10.dp)) {
                        Row(Modifier.padding(12.dp)) {
                            Icon(Icons.Filled.Lightbulb, null, tint = Color(0xFFF57C00))
                            Spacer(Modifier.width(8.dp))
                            Text(tip, color = Color(0xFF5D4037), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
