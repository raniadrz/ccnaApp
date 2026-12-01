package com.ccna.trainer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore

@Composable
fun HomeScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    var confirmReset by remember { mutableStateOf(false) }

    val totalTopics = repo.categories.sumOf { it.topics.size }
    val learned = progress.learnedTopics().size
    val labsDone = progress.completedLabs().count { id -> repo.labs.any { it.id == id } }
    val seen = progress.seenQuestions().size
    val wrong = progress.wrongQuestions().size
    val history = progress.examHistory()

    ScreenScaffold("CCNA Trainer", actions = {
        IconButton(onClick = { confirmReset = true }) { Icon(Icons.Filled.RestartAlt, "Επαναφορά") }
    }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Cisco CCNA 200-301", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Θεωρία σε κάρτες, τεστ αξιολόγησης, προσομοίωση εξέτασης και εργαστήρια CLI.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(14.dp))
                    ProgressLine("Θεωρία", learned, totalTopics)
                    ProgressLine("Εργαστήρια", labsDone, repo.labs.size)
                    ProgressLine("Ερωτήσεις που απαντήθηκαν", seen, repo.questions.size)
                }
            }

            Text("Γρήγορη πρόσβαση", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(Icons.AutoMirrored.Filled.MenuBook, "Θεωρία", "${repo.categories.size} ενότητες", Color(0xFF1E88E5), Modifier.weight(1f)) {
                    nav.switchTab("theory")
                }
                ActionTile(Icons.Filled.Quiz, "Τεστ", "${repo.questions.size} ερωτήσεις", Color(0xFF8E24AA), Modifier.weight(1f)) {
                    nav.switchTab("quiz")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(Icons.Filled.Timer, "Προσομοίωση", "Εξέταση με χρόνο", Color(0xFFF4511E), Modifier.weight(1f)) {
                    nav.navigate("quizrun/exam/all")
                }
                ActionTile(Icons.Filled.Terminal, "Εργαστήρια", "${repo.labs.size} ασκήσεις", Color(0xFF00897B), Modifier.weight(1f)) {
                    nav.switchTab("labs")
                }
            }
            if (wrong > 0) {
                OutlinedCard(Modifier.fillMaxWidth().clickable { nav.navigate("quizrun/wrong/all") }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Επανάληψη λαθών", fontWeight = FontWeight.SemiBold)
                            Text("$wrong ερωτήσεις που απάντησες λάθος", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }

            Text("Βάρος ενοτήτων στην εξέταση", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            repo.categories.forEach { c ->
                val done = c.topics.count { progress.isLearned(c.id, it.id) }
                Card(Modifier.fillMaxWidth().clickable { nav.navigate("category/${c.id}") }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(categoryIcon(c.icon), null, tint = categoryColor(c.id))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.title, fontWeight = FontWeight.Medium)
                            LinearProgressIndicator(
                                progress = { if (c.topics.isEmpty()) 0f else done.toFloat() / c.topics.size },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                color = categoryColor(c.id),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("${c.weight}%", fontWeight = FontWeight.Bold, color = categoryColor(c.id))
                    }
                }
            }

            if (history.isNotEmpty()) {
                Text("Ιστορικό προσομοιώσεων", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth().height(90.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            history.forEach { p ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$p", style = MaterialTheme.typography.labelSmall)
                                    Surface(
                                        color = if (p >= PASS_MARK) Color(0xFF43A047) else Color(0xFFE53935),
                                        shape = MaterialTheme.shapes.extraSmall,
                                        modifier = Modifier.fillMaxWidth().height((p * 0.7f).coerceAtLeast(3f).dp),
                                    ) {}
                                }
                            }
                        }
                        Text("Στόχος: ≥ $PASS_MARK% (κατά προσέγγιση όριο επιτυχίας)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(
                "Το περιεχόμενο ακολουθεί τα θέματα της εξέτασης CCNA 200-301 v1.1. Δεν είναι επίσημο υλικό της Cisco.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Επαναφορά προόδου;") },
        text = { Text("Θα διαγραφούν όλη η πρόοδος, οι βαθμολογίες και το ιστορικό.") },
        confirmButton = { TextButton(onClick = { progress.resetAll(); confirmReset = false }) { Text("Διαγραφή") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Άκυρο") } },
    )
}

const val PASS_MARK = 82

@Composable
private fun ProgressLine(label: String, done: Int, total: Int) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text("$done / $total", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

@Composable
private fun ActionTile(icon: ImageVector, title: String, subtitle: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    ElevatedCard(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Surface(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.medium) {
                Icon(icon, null, tint = color, modifier = Modifier.padding(10.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
