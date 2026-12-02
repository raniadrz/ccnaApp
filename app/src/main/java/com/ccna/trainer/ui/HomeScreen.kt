package com.ccna.trainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ExamVersion
import com.ccna.trainer.data.ProgressStore

const val PASS_MARK = 82

@Composable
fun HomeScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    var confirmReset by remember { mutableStateOf(false) }
    val wide = LocalWidthClass.current.isWide

    val totalTopics = repo.categories.sumOf { it.topics.size }
    val learned = repo.learnedCount(progress::isLearned)
    var chooseVersion by remember { mutableStateOf(false) }
    val examVersion = progress.examVersion.value
    val labsDone = progress.completedLabs().count { id -> repo.labs.any { it.id == id } }
    val seen = progress.seenQuestions().count { id -> repo.questions.any { it.id == id } }
    val overall = listOf(
        learned.toFloat() / totalTopics.coerceAtLeast(1),
        labsDone.toFloat() / repo.labs.size.coerceAtLeast(1),
        seen.toFloat() / repo.questions.size.coerceAtLeast(1),
    ).average().toFloat()
    val bestExam = progress.bestScore("exam")

    ScreenScaffold(
        title = "CCNA Trainer",
        brush = BrandBrush,
        subtitle = "Η προετοιμασία σου για το Cisco CCNA 200-301 ${examVersion.label}",
        actions = {
            Row(
                Modifier.padding(end = 4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f))
                    .clickableRow { chooseVersion = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Tune, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(examVersion.label, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            }
            IconButton(onClick = { confirmReset = true }) { Icon(Icons.Filled.RestartAlt, "Επαναφορά") }
        },
        headerExtra = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(overall, size = if (wide) 112.dp else 92.dp, stroke = 10.dp, brush = Brush.sweepGradient(listOf(Cyan, Success, Cyan))) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(overall * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 26.sp else 22.sp)
                        Text("συνολικά", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.width(16.dp))
                val chips: @Composable (Modifier) -> Unit = { m ->
                    GlassChip(Icons.AutoMirrored.Filled.MenuBook, "$learned/$totalTopics", "θέματα", m)
                    GlassChip(Icons.Filled.Terminal, "$labsDone/${repo.labs.size}", "εργαστήρια", m)
                    GlassChip(Icons.Filled.EmojiEvents, if (bestExam >= 0) "$bestExam%" else "—", "καλύτερη εξέταση", m)
                }
                if (wide) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) { chips(Modifier.weight(1f)) }
                else Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { chips(Modifier.fillMaxWidth()) }
            }
        },
    ) { pad ->
        CenteredContent(modifier = Modifier.padding(pad)) {
            val p = screenPadding()
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = p, vertical = 18.dp)) {
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            QuickActions(repo, nav, columns = 2)
                            Domains(repo, progress, nav)
                        }
                        Column(Modifier.weight(0.85f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ExamCard(progress, nav)
                            Mistakes(repo, progress, nav)
                            History(progress)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        QuickActions(repo, nav, columns = 2)
                        ExamCard(progress, nav)
                        Mistakes(repo, progress, nav)
                        Domains(repo, progress, nav)
                        History(progress)
                    }
                }
                Text(
                    "Βασισμένο στα θέματα της εξέτασης CCNA 200-301 v1.1. Δεν είναι επίσημο υλικό της Cisco.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Επαναφορά προόδου;") },
        text = { Text("Θα διαγραφούν όλη η πρόοδος, οι βαθμολογίες και το ιστορικό.") },
        confirmButton = { TextButton(onClick = { progress.resetAll(); confirmReset = false }) { Text("Διαγραφή") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Άκυρο") } },
    )

    if (chooseVersion) VersionDialog(examVersion, onDismiss = { chooseVersion = false }) {
        chooseVersion = false
        progress.setExamVersion(it)
    }
}

@Composable
private fun VersionDialog(current: ExamVersion, onDismiss: () -> Unit, onSelect: (ExamVersion) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Έκδοση εξέτασης") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Η θεωρία, τα τεστ, τα εργαστήρια και η προσομοίωση ακολουθούν την ύλη και τα βάρη της έκδοσης που επιλέγεις.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                listOf(
                    ExamVersion.V1 to "Εξετάσεις έως 2 Φεβρουαρίου 2027 · 6 ενότητες",
                    ExamVersion.V2 to "Εξετάσεις από 3 Φεβρουαρίου 2027 · 5 ενότητες, με έμφαση σε troubleshooting, OSPFv3, Layer 2 ασφάλεια και AI",
                ).forEach { (v, desc) ->
                    val sel = v == current
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickableRow { onSelect(v) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = sel, onClick = { onSelect(v) })
                        Column(Modifier.weight(1f)) {
                            Text("CCNA 200-301 ${v.label}", fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Κλείσιμο") } },
    )
}

@Composable
private fun QuickActions(repo: ContentRepository, nav: NavHostController, columns: Int) {
    val items = listOf(
        Triple(Icons.AutoMirrored.Filled.MenuBook, "Θεωρία", "${repo.categories.size} ενότητες · ${repo.categories.sumOf { c -> c.topics.sumOf { it.cards.size } }} κάρτες") to (TheoryBrush to { nav.switchTab("theory") }),
        Triple(Icons.Filled.Quiz, "Τεστ", "${repo.questions.size} ερωτήσεις") to (QuizBrush to { nav.switchTab("quiz") }),
        Triple(Icons.Filled.Terminal, "Εργαστήρια", "${repo.labs.size} ασκήσεις CLI") to (LabBrush to { nav.switchTab("labs") }),
        Triple(Icons.Filled.Shuffle, "Γρήγορο τεστ", "20 τυχαίες ερωτήσεις") to (Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF334155))) to { nav.navigate("quizrun/random/all") }),
    )
    SectionTitle("Ξεκίνα")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (t, b) ->
                    GradientTile(t.first, t.second, t.third, b.first, Modifier.weight(1f), b.second)
                }
            }
        }
    }
}

@Composable
private fun GradientTile(icon: ImageVector, title: String, subtitle: String, brush: Brush, modifier: Modifier, onClick: () -> Unit) {
    AppCard(modifier.height(132.dp), onClick = onClick) {
        Box(Modifier.fillMaxSize().background(brush).networkPattern(0.10f).padding(16.dp)) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White)
            }
            Column(Modifier.align(Alignment.BottomStart)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun ExamCard(progress: ProgressStore, nav: NavHostController) {
    val best = progress.bestScore("exam")
    AppCard(Modifier.fillMaxWidth(), onClick = { nav.navigate("quizrun/exam/all") }) {
        Row(Modifier.fillMaxWidth().background(ExamBrush).networkPattern(0.1f).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ΠΡΟΣΟΜΟΙΩΣΗ ΕΞΕΤΑΣΗΣ", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp)
                Text("60 ερωτήσεις · 75′", color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                Text(
                    if (best >= 0) "Καλύτερο σκορ: $best%" else "Δοκίμασε τις γνώσεις σου σε συνθήκες εξέτασης",
                    color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall,
                )
            }
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
private fun Mistakes(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    val wrong = repo.countQuestions(progress.wrongQuestions())
    if (wrong == 0) return
    AppCard(Modifier.fillMaxWidth(), onClick = { nav.navigate("quizrun/wrong/all") }) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Filled.ErrorOutline, Brush.linearGradient(listOf(Danger, Color(0xFFFB7185))), size = 44.dp, iconSize = 24.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Επανάληψη λαθών", style = MaterialTheme.typography.titleMedium)
                Text("$wrong ερωτήσεις περιμένουν να τις ξαναδείς", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Domains(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    SectionTitle("Ενότητες εξέτασης")
    AppCard(Modifier.fillMaxWidth()) {
        repo.categories.forEachIndexed { i, c ->
            val done = c.topics.count { progress.isLearned(c.id, it.id) }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .clickableRow { nav.navigate("category/${c.id}") }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(categoryIcon(c.icon), categoryBrush(c.id), size = 42.dp, iconSize = 22.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("$done/${c.topics.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SoftProgressBar(done.toFloat() / c.topics.size.coerceAtLeast(1), categoryColor(c.id), Modifier.fillMaxWidth().padding(top = 8.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text("${c.weight}%", fontWeight = FontWeight.ExtraBold, color = categoryColor(c.id), style = MaterialTheme.typography.titleMedium)
            }
            if (i < repo.categories.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun History(progress: ProgressStore) {
    val history = progress.examHistory()
    if (history.isEmpty()) return
    SectionTitle("Ιστορικό προσομοιώσεων")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.fillMaxWidth().height(130.dp)) {
                // Pass-mark guide line
                Box(Modifier.fillMaxWidth().padding(bottom = (PASS_MARK * 1.0f).dp).height(1.dp).align(Alignment.BottomStart).background(Amber.copy(alpha = 0.6f)))
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    history.forEach { p ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$p", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Box(
                                Modifier.fillMaxWidth().height((p * 1.0f).coerceAtLeast(4f).dp)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(
                                        if (p >= PASS_MARK) Brush.verticalGradient(listOf(Color(0xFF4ADE80), Success))
                                        else Brush.verticalGradient(listOf(Color(0xFFFCA5A5), Danger)),
                                    ),
                            )
                        }
                    }
                }
            }
            Text("Η κίτρινη γραμμή είναι ο στόχος ≥ $PASS_MARK%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit) = this.then(androidx.compose.ui.Modifier.clickable(onClick = onClick))
