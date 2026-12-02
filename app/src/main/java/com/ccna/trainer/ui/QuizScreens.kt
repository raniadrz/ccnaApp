package com.ccna.trainer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

@Composable
fun QuizMenuScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val wrong = repo.countQuestions(progress.wrongQuestions())
    ScreenScaffold("Τεστ αξιολόγησης", QuizBrush, subtitle = "${repo.questions.size} ερωτήσεις με εξηγήσεις · ύλη ${repo.examVersion?.label ?: ""}") { pad ->
        val p = screenPadding()
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (LocalWidthClass.current.isWide) 300.dp else 320.dp),
            modifier = Modifier.padding(pad),
            contentPadding = PaddingValues(p),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AppCard(Modifier.fillMaxWidth(), onClick = { nav.navigate("quizrun/exam/all") }) {
                    Row(Modifier.fillMaxWidth().background(ExamBrush).networkPattern(0.12f).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Timer, null, tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Προσομοίωση εξέτασης", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "$EXAM_QUESTIONS ερωτήσεις · $EXAM_MINUTES λεπτά · κατανομή όπως στη ${repo.examVersion?.label ?: ""}",
                                color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium,
                            )
                            ScoreLine(progress.bestScore("exam"), progress.lastScore("exam"), Color.White)
                        }
                        Icon(Icons.Filled.PlayCircle, null, tint = Color.White, modifier = Modifier.size(44.dp))
                    }
                }
            }
            item {
                ModeCard(Icons.Filled.Shuffle, "Γρήγορο τεστ", "20 τυχαίες ερωτήσεις από όλη την ύλη", Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFFA78BFA)))) {
                    nav.navigate("quizrun/random/all")
                }
            }
            item {
                ModeCard(
                    Icons.Filled.ErrorOutline, "Τα λάθη μου",
                    if (wrong > 0) "$wrong ερωτήσεις για επανάληψη" else "Κανένα λάθος ακόμη 🎉",
                    Brush.linearGradient(listOf(Danger, Color(0xFFFB7185))), enabled = wrong > 0,
                ) { nav.navigate("quizrun/wrong/all") }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Τεστ ανά ενότητα") }
            items(repo.categories) { c ->
                val count = repo.questionsFor(c.id).size
                val best = progress.bestScore("cat:${c.id}")
                AppCard(Modifier.fillMaxWidth(), onClick = { nav.navigate("quizrun/cat/${c.id}") }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(categoryIcon(c.icon), categoryBrush(c.id))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("$count ερωτήσεις · ${minOf(count, PRACTICE_QUESTIONS)} ανά τεστ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ProgressRing(
                            if (best >= 0) best / 100f else 0f, 52.dp, stroke = 6.dp,
                            color = if (best >= PASS_MARK) Success else categoryColor(c.id),
                            track = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(if (best >= 0) "$best" else "—", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, brush: Brush, enabled: Boolean = true, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = if (enabled) onClick else null) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, brush)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ScoreLine(best: Int, last: Int, color: Color) {
    if (best >= 0) Text("🏆 Καλύτερο $best% · Τελευταίο $last%", color = color, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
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
    val brush = when (mode) { "cat" -> categoryBrush(arg); "exam" -> ExamBrush; else -> QuizBrush }
    var index by remember { mutableIntStateOf(0) }
    val selections = remember { mutableStateMapOf<Int, Set<Int>>() }
    val checked = remember { mutableStateMapOf<Int, Boolean>() }
    var finished by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(EXAM_MINUTES * 60) }
    var confirmExit by remember { mutableStateOf(false) }
    val wide = LocalWidthClass.current.isWide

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
        ScreenScaffold(title, brush, nav) { pad ->
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { Text("Δεν υπάρχουν ερωτήσεις εδώ.") }
        }
        return
    }
    if (finished) {
        QuizResults(repo, items, selections, title, brush, nav)
        return
    }

    ScreenScaffold(
        title, brush, nav,
        actions = {
            if (isExam) {
                val low = secondsLeft < 300
                Row(
                    Modifier.padding(end = 12.dp).clip(CircleShape).background(if (low) Danger else Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Timer, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("%02d:%02d".format(secondsLeft / 60, secondsLeft % 60), fontWeight = FontWeight.Bold)
                }
            }
        },
        headerExtra = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftProgressBar((index + 1f) / items.size, Color.White, Modifier.weight(1f), track = Color.White.copy(alpha = 0.25f))
                Spacer(Modifier.width(12.dp))
                Text("${index + 1} / ${items.size}", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir / 3 } + fadeOut())
                },
                modifier = Modifier.weight(1f),
                label = "question",
            ) { qi ->
                QuestionView(
                    repo, items[qi], selections[qi] ?: emptySet(), !isExam && checked[qi] == true, wide,
                ) { newSel -> selections[qi] = newSel }
            }
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                CenteredContent(1100.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = screenPadding(), vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val item = items[index]
                        val sel = selections[index] ?: emptySet()
                        val isChecked = !isExam && checked[index] == true
                        if (isExam) {
                            OutlinedButton(onClick = { index-- }, enabled = index > 0, shape = RoundedCornerShape(14.dp)) { Text("Πίσω") }
                            Spacer(Modifier.weight(1f))
                            Text("Απαντήθηκαν ${selections.count { it.value.isNotEmpty() }}/${items.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.weight(1f))
                            if (index < items.lastIndex) Button(onClick = { index++ }, shape = RoundedCornerShape(14.dp)) { Text("Επόμενη") }
                            else Button(onClick = { finish() }, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Success)) { Text("Υποβολή") }
                        } else {
                            Spacer(Modifier.weight(1f))
                            when {
                                !isChecked -> Button(onClick = { checked[index] = true }, enabled = sel.size == item.answers.size, shape = RoundedCornerShape(14.dp)) { Text("Έλεγχος") }
                                index < items.lastIndex -> Button(onClick = { index++ }, shape = RoundedCornerShape(14.dp)) { Text("Επόμενη") }
                                else -> Button(onClick = { finish() }, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Success)) { Text("Αποτελέσματα") }
                            }
                        }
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
private fun QuestionView(
    repo: ContentRepository,
    item: QuizItem,
    sel: Set<Int>,
    isChecked: Boolean,
    wide: Boolean,
    onSelect: (Set<Int>) -> Unit,
) {
    val cat = repo.categories.firstOrNull { it.id == item.q.categoryId }
    val questionPart: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            if (cat != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(categoryIcon(cat.icon), null, tint = categoryColor(cat.id), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(cat.title, style = MaterialTheme.typography.labelLarge, color = categoryColor(cat.id))
            }
            Spacer(Modifier.height(10.dp))
            Text(item.q.text, style = if (wide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge, lineHeight = if (wide) 34.sp else 28.sp)
            if (item.q.isMultiple) Text(
                "Επίλεξε ${item.answers.size} απαντήσεις",
                style = MaterialTheme.typography.labelLarge, color = Violet,
                modifier = Modifier.padding(top = 10.dp).clip(CircleShape).background(Violet.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 5.dp),
            )
            AnimatedVisibility(isChecked, enter = fadeIn() + expandVertically()) {
                val ok = sel == item.answers
                Row(
                    Modifier.padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background((if (ok) Success else Danger).copy(alpha = 0.10f))
                        .border(1.dp, (if (ok) Success else Danger).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                ) {
                    Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Cancel, null, tint = if (ok) Success else Danger)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(if (ok) "Σωστό!" else "Λάθος", fontWeight = FontWeight.Bold, color = if (ok) Success else Danger)
                        Text(item.q.explanation, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
    val optionsPart: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item.options.forEachIndexed { i, opt ->
                val selected = i in sel
                val correct = i in item.answers
                val accent = when {
                    isChecked && correct -> Success
                    isChecked && selected -> Danger
                    selected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val bg = when {
                    isChecked && correct -> Success.copy(alpha = 0.10f)
                    isChecked && selected -> Danger.copy(alpha = 0.10f)
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg)
                        .border(if (selected || (isChecked && correct)) 2.dp else 1.dp, accent, RoundedCornerShape(18.dp))
                        .clickable(enabled = !isChecked) {
                            onSelect(
                                if (item.q.isMultiple) {
                                    if (selected) sel - i else if (sel.size < item.answers.size) sel + i else sel
                                } else setOf(i),
                            )
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(34.dp).clip(if (item.q.isMultiple) RoundedCornerShape(10.dp) else CircleShape)
                            .background(if (selected || (isChecked && correct)) accent else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isChecked && correct -> Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            isChecked && selected -> Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            else -> Text(
                                ('A' + i).toString(), fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
        }
    }
    CenteredContent(1200.dp) {
        val p = screenPadding()
        if (wide) {
            Row(Modifier.fillMaxSize().padding(horizontal = p, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                questionPart(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                optionsPart(Modifier.weight(1f).verticalScroll(rememberScrollState()))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = p, vertical = 18.dp)) {
                questionPart(Modifier)
                Spacer(Modifier.height(18.dp))
                optionsPart(Modifier)
            }
        }
    }
}

@Composable
private fun QuizResults(
    repo: ContentRepository,
    quiz: List<QuizItem>,
    selections: Map<Int, Set<Int>>,
    title: String,
    brush: Brush,
    nav: NavHostController,
) {
    val correct = quiz.indices.count { selections[it] == quiz[it].answers }
    val pct = correct * 100 / quiz.size
    val passed = pct >= PASS_MARK
    val wide = LocalWidthClass.current.isWide

    val summary: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().background(if (passed) Brush.linearGradient(listOf(Color(0xFF065F46), Success)) else Brush.linearGradient(listOf(Color(0xFF7F1D1D), Danger)))
                        .networkPattern(0.12f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    ProgressRing(pct / 100f, 150.dp, stroke = 14.dp, color = Color.White, track = Color.White.copy(alpha = 0.25f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$pct%", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                            Text("$correct/${quiz.size}", color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (passed) "🎉 Μπράβο! Είσαι πάνω από τον στόχο του $PASS_MARK%." else "Συνέχισε τη μελέτη: στόχος είναι ≥ $PASS_MARK%.",
                        color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ανά ενότητα", style = MaterialTheme.typography.titleMedium)
                    repo.categories.forEach { c ->
                        val idx = quiz.indices.filter { quiz[it].q.categoryId == c.id }
                        if (idx.isNotEmpty()) {
                            val ok = idx.count { selections[it] == quiz[it].answers }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(categoryIcon(c.icon), null, tint = categoryColor(c.id), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(c.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text("$ok/${idx.size}", color = categoryColor(c.id), fontWeight = FontWeight.Bold)
                                }
                                SoftProgressBar(ok.toFloat() / idx.size, categoryColor(c.id), Modifier.fillMaxWidth().padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
            Button(onClick = { nav.popBackStack() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Τέλος") }
        }
    }

    ScreenScaffold("Αποτελέσματα", brush, nav) { pad ->
        val p = screenPadding()
        if (wide) {
            Row(Modifier.padding(pad).fillMaxSize().padding(p), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                summary(Modifier.weight(0.42f).verticalScroll(rememberScrollState()))
                LazyColumn(Modifier.weight(0.58f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { SectionTitle("Ανασκόπηση ερωτήσεων") }
                    items(quiz.indices.toList()) { i -> ReviewItem(quiz[i], selections[i] ?: emptySet(), i) }
                }
            }
        } else {
            LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(p), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { summary(Modifier) }
                item { SectionTitle("Ανασκόπηση ερωτήσεων") }
                items(quiz.indices.toList()) { i -> ReviewItem(quiz[i], selections[i] ?: emptySet(), i) }
            }
        }
    }
}

@Composable
private fun ReviewItem(qi: QuizItem, sel: Set<Int>, i: Int) {
    val ok = sel == qi.answers
    var open by remember { mutableStateOf(!ok) }
    AppCard(Modifier.fillMaxWidth(), onClick = { open = !open }) {
        Column(Modifier.padding(14.dp)) {
            Row {
                Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Cancel, null, tint = if (ok) Success else Danger)
                Spacer(Modifier.width(10.dp))
                Text("${i + 1}. ${qi.q.text}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(start = 34.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    qi.options.forEachIndexed { oi, o ->
                        val mine = oi in sel
                        val right = oi in qi.answers
                        Text(
                            (if (right) "✔ " else if (mine) "✘ " else "• ") + o,
                            color = when { right -> Success; mine -> Danger; else -> MaterialTheme.colorScheme.onSurfaceVariant },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (right || mine) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                    Text(
                        qi.q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp),
                    )
                }
            }
        }
    }
}
