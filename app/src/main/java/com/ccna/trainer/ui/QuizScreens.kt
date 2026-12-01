package com.ccna.trainer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore
import com.ccna.trainer.data.Question
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val EXAM_QUESTIONS = 60
private const val EXAM_MINUTES = 75
private const val PRACTICE_QUESTIONS = 15

private val Green = Color(0xFF43A047)
private val Red = Color(0xFFE53935)

@Composable
fun QuizMenuScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    ScreenScaffold("Τεστ αξιολόγησης") { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ElevatedCard(
                    Modifier.fillMaxWidth().clickable { nav.navigate("quizrun/exam/all") },
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Timer, null, tint = Color.White, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Προσομοίωση εξέτασης", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(
                                "$EXAM_QUESTIONS ερωτήσεις · $EXAM_MINUTES λεπτά · κατανομή όπως στην εξέταση",
                                color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                            )
                            ScoreText(progress.bestScore("exam"), progress.lastScore("exam"), Color.White)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedCard(Modifier.weight(1f).clickable { nav.navigate("quizrun/random/all") }) {
                        Column(Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.Shuffle, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Γρήγορο τεστ", fontWeight = FontWeight.SemiBold)
                            Text("20 τυχαίες ερωτήσεις", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    val wrong = progress.wrongQuestions().size
                    OutlinedCard(Modifier.weight(1f).clickable(enabled = wrong > 0) { nav.navigate("quizrun/wrong/all") }) {
                        Column(Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                            Text("Τα λάθη μου", fontWeight = FontWeight.SemiBold)
                            Text(if (wrong > 0) "$wrong ερωτήσεις" else "Κανένα λάθος ακόμη", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item { Text("Τεστ ανά ενότητα", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(repo.categories) { c ->
                val count = repo.questionsFor(c.id).size
                Card(Modifier.fillMaxWidth().clickable(enabled = count > 0) { nav.navigate("quizrun/cat/${c.id}") }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(categoryIcon(c.icon), null, tint = categoryColor(c.id))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.title, fontWeight = FontWeight.Medium)
                            Text("$count ερωτήσεις", style = MaterialTheme.typography.bodySmall)
                            ScoreText(progress.bestScore("cat:${c.id}"), progress.lastScore("cat:${c.id}"), MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.PlayArrow, null)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreText(best: Int, last: Int, color: Color) {
    if (best >= 0) Text("Καλύτερο: $best% · Τελευταίο: $last%", color = color, style = MaterialTheme.typography.labelMedium)
}

/** A question with its options shuffled; [answers] refer to the shuffled order. */
private data class QuizItem(val q: Question, val options: List<String>, val answers: Set<Int>)

private fun shuffled(q: Question): QuizItem {
    val order = q.options.indices.shuffled()
    return QuizItem(q, order.map { q.options[it] }, order.withIndex().filter { it.value in q.answers }.map { it.index }.toSet())
}

private fun buildQuiz(repo: ContentRepository, progress: ProgressStore, mode: String, arg: String): List<QuizItem> {
    val qs = when (mode) {
        "cat" -> repo.questionsFor(arg).shuffled().take(PRACTICE_QUESTIONS)
        "wrong" -> repo.questions.filter { it.id in progress.wrongQuestions() }.shuffled()
        "exam" -> {
            // Pick questions per domain proportionally to the exam weights.
            val picked = repo.categories.flatMap { c ->
                val n = (EXAM_QUESTIONS * c.weight / 100.0).roundToInt()
                repo.questionsFor(c.id).shuffled().take(n)
            }
            val rest = (repo.questions - picked.toSet()).shuffled()
            (picked + rest).take(EXAM_QUESTIONS).shuffled()
        }
        else -> repo.questions.shuffled().take(20)
    }
    return qs.map(::shuffled)
}

@Composable
fun QuizRunScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController, mode: String, arg: String) {
    val items = remember(mode, arg) { buildQuiz(repo, progress, mode, arg) }
    val isExam = mode == "exam"
    val title = when (mode) {
        "cat" -> repo.category(arg).title
        "exam" -> "Προσομοίωση εξέτασης"
        "wrong" -> "Τα λάθη μου"
        else -> "Γρήγορο τεστ"
    }
    var index by remember { mutableIntStateOf(0) }
    val selections = remember { mutableStateMapOf<Int, Set<Int>>() }
    val checked = remember { mutableStateMapOf<Int, Boolean>() }
    var finished by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(EXAM_MINUTES * 60) }
    var confirmExit by remember { mutableStateOf(false) }

    fun finish() {
        if (finished) return
        finished = true
        val correct = items.indices.filter { selections[it] == items[it].answers }
        val wrong = items.indices - correct.toSet()
        progress.recordAnswers(correct.map { items[it].q.id }, wrong.map { items[it].q.id })
        val pct = if (items.isEmpty()) 0 else correct.size * 100 / items.size
        val key = when (mode) { "cat" -> "cat:$arg"; "exam" -> "exam"; "wrong" -> "wrong"; else -> "random" }
        progress.recordScore(key, pct)
    }

    if (isExam && !finished) {
        LaunchedEffect(Unit) {
            while (secondsLeft > 0 && !finished) { delay(1000); secondsLeft-- }
            if (!finished) finish()
        }
    }
    BackHandler(enabled = !finished && items.isNotEmpty()) { confirmExit = true }

    if (items.isEmpty()) {
        ScreenScaffold(title, nav) { pad ->
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { Text("Δεν υπάρχουν ερωτήσεις εδώ.") }
        }
        return
    }

    if (finished) {
        QuizResults(repo, items, selections, title, nav)
        return
    }

    val item = items[index]
    val sel = selections[index] ?: emptySet()
    val isChecked = !isExam && checked[index] == true

    ScreenScaffold(title, nav, actions = {
        if (isExam) {
            val m = secondsLeft / 60; val s = secondsLeft % 60
            Text("%02d:%02d".format(m, s), fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 16.dp))
        }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LinearProgressIndicator(progress = { (index + 1f) / items.size }, modifier = Modifier.fillMaxWidth())
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ερώτηση ${index + 1}/${items.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    val cat = repo.categories.firstOrNull { it.id == item.q.categoryId }
                    if (cat != null) Text("· ${cat.title}", style = MaterialTheme.typography.labelMedium, color = categoryColor(cat.id), maxLines = 1)
                }
                Spacer(Modifier.height(8.dp))
                Text(item.q.text, style = MaterialTheme.typography.titleMedium)
                if (item.q.isMultiple) Text(
                    "Επίλεξε ${item.answers.size} απαντήσεις",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(14.dp))
                item.options.forEachIndexed { i, opt ->
                    val selected = i in sel
                    val border = when {
                        isChecked && i in item.answers -> Green
                        isChecked && selected -> Red
                        selected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(enabled = !isChecked) {
                            selections[index] = if (item.q.isMultiple) {
                                if (selected) sel - i else if (sel.size < item.answers.size) sel + i else sel
                            } else setOf(i)
                        },
                        border = BorderStroke(if (selected || (isChecked && i in item.answers)) 2.dp else 1.dp, border),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (item.q.isMultiple) Checkbox(checked = selected, onCheckedChange = null)
                            else RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text(opt, Modifier.weight(1f))
                            if (isChecked && i in item.answers) Icon(Icons.Filled.CheckCircle, null, tint = Green)
                            else if (isChecked && selected) Icon(Icons.Filled.Cancel, null, tint = Red)
                        }
                    }
                }
                if (isChecked) {
                    val ok = sel == item.answers
                    Spacer(Modifier.height(10.dp))
                    Surface(color = (if (ok) Green else Red).copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(if (ok) "Σωστό!" else "Λάθος", fontWeight = FontWeight.Bold, color = if (ok) Green else Red)
                            Text(item.q.explanation, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isExam) {
                    OutlinedButton(onClick = { index-- }, enabled = index > 0) { Text("Πίσω") }
                    Spacer(Modifier.weight(1f))
                    if (index < items.lastIndex) Button(onClick = { index++ }) { Text("Επόμενη") }
                    else Button(onClick = { finish() }) { Text("Υποβολή") }
                } else {
                    Spacer(Modifier.weight(1f))
                    when {
                        !isChecked -> Button(onClick = { checked[index] = true }, enabled = sel.size == item.answers.size) { Text("Έλεγχος") }
                        index < items.lastIndex -> Button(onClick = { index++ }) { Text("Επόμενη") }
                        else -> Button(onClick = { finish() }) { Text("Αποτελέσματα") }
                    }
                }
            }
        }
    }

    if (confirmExit) AlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text("Έξοδος από το τεστ;") },
        text = { Text("Μπορείς να βγεις χωρίς αποθήκευση ή να υποβάλεις τώρα τις απαντήσεις σου.") },
        confirmButton = { TextButton(onClick = { confirmExit = false; finish() }) { Text("Υποβολή") } },
        dismissButton = {
            Row {
                TextButton(onClick = { confirmExit = false; nav.popBackStack() }) { Text("Έξοδος") }
                TextButton(onClick = { confirmExit = false }) { Text("Συνέχεια") }
            }
        },
    )
}

@Composable
private fun QuizResults(
    repo: ContentRepository,
    quiz: List<QuizItem>,
    selections: Map<Int, Set<Int>>,
    title: String,
    nav: NavHostController,
) {
    val correct = quiz.indices.count { selections[it] == quiz[it].answers }
    val pct = correct * 100 / quiz.size
    val passed = pct >= PASS_MARK
    ScreenScaffold("Αποτελέσματα", nav) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                            CircularProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.size(120.dp),
                                strokeWidth = 10.dp,
                                color = if (passed) Green else Red,
                            )
                            Text("$pct%", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("$correct από ${quiz.size} σωστές", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (passed) "Μπράβο! Είσαι πάνω από τον στόχο του $PASS_MARK%." else "Συνέχισε τη μελέτη: στόχος είναι ≥ $PASS_MARK%.",
                            textAlign = TextAlign.Center, color = if (passed) Green else Red,
                        )
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Ανά ενότητα", fontWeight = FontWeight.SemiBold)
                        repo.categories.forEach { c ->
                            val idx = quiz.indices.filter { quiz[it].q.categoryId == c.id }
                            if (idx.isNotEmpty()) {
                                val ok = idx.count { selections[it] == quiz[it].answers }
                                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text("$ok/${idx.size}", color = categoryColor(c.id), fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { ok.toFloat() / idx.size },
                                    modifier = Modifier.fillMaxWidth(), color = categoryColor(c.id),
                                )
                            }
                        }
                    }
                }
            }
            item { Text("Ανασκόπηση", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(quiz.indices.toList()) { i ->
                val qi = quiz[i]
                val ok = selections[i] == qi.answers
                var open by remember { mutableStateOf(!ok) }
                OutlinedCard(Modifier.fillMaxWidth().clickable { open = !open }) {
                    Column(Modifier.padding(12.dp)) {
                        Row {
                            Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Cancel, null, tint = if (ok) Green else Red)
                            Spacer(Modifier.width(8.dp))
                            Text("${i + 1}. ${qi.q.text}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        if (open) {
                            Spacer(Modifier.height(6.dp))
                            qi.options.forEachIndexed { oi, o ->
                                val mine = oi in (selections[i] ?: emptySet())
                                val right = oi in qi.answers
                                Text(
                                    (if (right) "✔ " else if (mine) "✘ " else "• ") + o,
                                    color = when { right -> Green; mine -> Red; else -> MaterialTheme.colorScheme.onSurfaceVariant },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(qi.q.explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Button(onClick = { nav.popBackStack() }, modifier = Modifier.fillMaxWidth()) { Text("Τέλος") }
            }
        }
    }
}
