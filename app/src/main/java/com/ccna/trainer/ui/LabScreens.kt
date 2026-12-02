package com.ccna.trainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ccna.trainer.data.CommandMatcher
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.Lab
import com.ccna.trainer.data.ProgressStore
import com.ccna.trainer.data.PromptSim

private val TermBg = Color(0xFF0D1117)
private val TermBar = Color(0xFF161B22)
private val TermText = Color(0xFFD7E3EA)
private val TermOk = Color(0xFF3FB950)
private val TermErr = Color(0xFFFF7B72)
private val TermInfo = Color(0xFF79C0FF)
private val TermDim = Color(0xFF8B949E)

@Composable
fun LabsScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val done = progress.completedLabs()
    val doneCount = repo.labs.count { it.id in done }
    ScreenScaffold(
        "Εργαστήρια",
        LabBrush,
        subtitle = "Γράψε εντολές Cisco IOS σε τερματικό. Δέχεται συντομογραφίες (conf t, int g0/0).",
        headerExtra = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftProgressBar(doneCount.toFloat() / repo.labs.size.coerceAtLeast(1), Color(0xFF5EEAD4), Modifier.weight(1f), height = 10.dp, track = Color.White.copy(alpha = 0.2f))
                Spacer(Modifier.width(12.dp))
                Text("$doneCount / ${repo.labs.size} ολοκληρώθηκαν", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (LocalWidthClass.current.isWide) 280.dp else 320.dp),
            modifier = Modifier.padding(pad),
            contentPadding = PaddingValues(screenPadding()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            repo.categories.forEach { c ->
                val labs = repo.labs.filter { it.categoryId == c.id }
                if (labs.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            IconBadge(categoryIcon(c.icon), categoryBrush(c.id), size = 32.dp, iconSize = 18.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(c.title, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    items(labs) { lab -> LabCard(repo, lab, lab.id in done) { nav.navigate("lab/${lab.id}") } }
                }
            }
        }
    }
}

@Composable
private fun LabCard(repo: ContentRepository, lab: Lab, completed: Boolean, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth().background(TermBg).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                lab.steps.first().prompt + " " + lab.steps.first().commands.first(),
                color = TermOk, fontFamily = FontFamily.Monospace, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f),
            )
            if (completed) Icon(Icons.Filled.CheckCircle, null, tint = TermOk, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.padding(14.dp)) {
            Text(lab.title, style = MaterialTheme.typography.titleMedium)
            Text(lab.objective, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DifficultyPill(lab.difficulty)
                if (lab.trouble) TagPill("Βρες τη βλάβη", Danger)
                VersionOnlyPill(repo, lab.ver)
                Text("${lab.steps.size} βήματα", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

private data class TermLine(val text: String, val color: Color)

@Composable
fun LabScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController, labId: String) {
    val lab = repo.lab(labId)
    val wide = LocalWidthClass.current.isWide
    var showBrief by remember { mutableStateOf(!wide) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var lineIndex by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var showSolution by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var mistakes by remember { mutableIntStateOf(0) }
    val sim = remember { PromptSim(lab.steps.first().prompt) }
    var prompt by remember { mutableStateOf(sim.prompt) }
    val log = remember { mutableStateListOf<TermLine>() }
    val finished = stepIndex >= lab.steps.size

    fun startStep(i: Int) {
        stepIndex = i; lineIndex = 0; showSolution = false; showHint = false
        if (i < lab.steps.size) {
            val step = lab.steps[i]
            if (step.prompt != sim.prompt) {
                val oldHost = sim.host
                sim.reset(step.prompt)
                if (sim.host != oldHost) log += TermLine("── συσκευή: ${sim.host} ──", TermInfo)
            }
            prompt = sim.prompt
        } else {
            log += TermLine("✔ Το εργαστήριο ολοκληρώθηκε!", TermOk)
            progress.setLabCompleted(lab.id, true)
        }
    }

    fun accept(cmd: String, typed: String) {
        log += TermLine("$prompt $typed", TermText)
        sim.apply(cmd)
        prompt = sim.prompt
        lineIndex++
        input = ""
        if (lineIndex >= lab.steps[stepIndex].commands.size) {
            lab.steps[stepIndex].output?.lines()?.forEach { log += TermLine(it, TermInfo) }
            log += TermLine("✔ Βήμα ${stepIndex + 1} ολοκληρώθηκε", TermOk)
            startStep(stepIndex + 1)
        }
    }

    fun submit() {
        if (finished) return
        val typed = input.trim()
        if (typed.isEmpty()) return
        val expected = lab.steps[stepIndex].commands[lineIndex]
        if (CommandMatcher.matches(typed, expected)) accept(expected, typed)
        else {
            mistakes++
            log += TermLine("$prompt $typed", TermText)
            log += TermLine("% Δεν είναι η αναμενόμενη εντολή. Δοκίμασε ξανά ή δες υπόδειξη.", TermErr)
            input = ""
        }
    }

    fun restart() { log.clear(); mistakes = 0; sim.reset(lab.steps.first().prompt); prompt = sim.prompt; startStep(0) }

    val taskPanel: @Composable (Modifier) -> Unit = { m ->
        TaskPanel(
            lab, stepIndex, lineIndex, finished, showHint, showSolution, mistakes, m,
            onHint = { showHint = !showHint },
            onSolution = { showSolution = !showSolution },
            onFill = { val cmd = lab.steps[stepIndex].commands[lineIndex]; accept(cmd, cmd) },
            onRestart = { restart() },
            onDone = { nav.popBackStack() },
        )
    }
    val terminal: @Composable (Modifier) -> Unit = { m ->
        Terminal(lab, log, prompt, input, finished, m, onInput = { input = it }, onSubmit = { submit() })
    }

    ScreenScaffold(
        lab.title, LabBrush, nav,
        subtitle = (if (lab.trouble) "Troubleshooting · " else "") + "${lab.difficulty} · ${lab.steps.size} βήματα",
        actions = { if (!wide) IconButton(onClick = { showBrief = !showBrief }) { Icon(if (showBrief) Icons.Filled.ExpandLess else Icons.Filled.Info, "Περιγραφή") } },
    ) { pad ->
        if (wide) {
            // Fold inner screen: brief + steps on the left, terminal on the right.
            Row(Modifier.padding(pad).fillMaxSize().imePadding().padding(screenPadding()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BriefCard(lab)
                    taskPanel(Modifier.fillMaxWidth())
                    StepsOverview(lab, stepIndex)
                }
                terminal(Modifier.weight(0.58f).fillMaxHeight())
            }
        } else {
            Column(Modifier.padding(pad).fillMaxSize().imePadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showBrief) Box(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) { BriefCard(lab) }
                taskPanel(Modifier.fillMaxWidth())
                terminal(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun BriefCard(lab: Lab) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Flag, null, tint = Teal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Στόχος", style = MaterialTheme.typography.titleSmall, color = Teal)
            }
            Text(lab.objective, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Hub, null, tint = Teal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Τοπολογία", style = MaterialTheme.typography.titleSmall, color = Teal)
            }
            Text(
                lab.topology, fontFamily = FontFamily.Monospace, fontSize = 12.sp, softWrap = false, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                    .horizontalScroll(rememberScrollState()).padding(12.dp),
            )
            if (lab.verify.isNotEmpty()) {
                Text("Επαλήθευση σε Packet Tracer / εξοπλισμό", style = MaterialTheme.typography.titleSmall, color = Teal)
                lab.verify.forEach { Text("› $it", fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun TaskPanel(
    lab: Lab, stepIndex: Int, lineIndex: Int, finished: Boolean, showHint: Boolean, showSolution: Boolean, mistakes: Int,
    modifier: Modifier,
    onHint: () -> Unit, onSolution: () -> Unit, onFill: () -> Unit, onRestart: () -> Unit, onDone: () -> Unit,
) {
    AppCard(modifier) {
        if (!finished) {
            val step = lab.steps[stepIndex]
            Column(Modifier.background(Brush.horizontalGradient(listOf(Teal.copy(alpha = 0.12f), Color.Transparent))).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "ΒΗΜΑ ${stepIndex + 1}/${lab.steps.size}",
                        color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).background(LabBrush).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("εντολή ${lineIndex + 1} από ${step.commands.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(step.task, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
                if (showHint && step.hint != null) Text(
                    "💡 ${step.hint}", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Amber.copy(alpha = 0.15f)).padding(10.dp),
                )
                if (showSolution) Column(
                    Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(TermBg).padding(10.dp),
                ) {
                    step.commands.forEachIndexed { i, c ->
                        Text(
                            (if (i < lineIndex) "✔ " else if (i == lineIndex) "➜ " else "   ") + c,
                            fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                            color = if (i < lineIndex) TermOk else if (i == lineIndex) Color.White else TermDim,
                        )
                    }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step.hint != null) AssistChip(onClick = onHint, label = { Text("Υπόδειξη") }, leadingIcon = { Icon(Icons.Filled.Lightbulb, null, Modifier.size(18.dp)) })
                    AssistChip(onClick = onSolution, label = { Text(if (showSolution) "Κρύψε λύση" else "Λύση") }, leadingIcon = { Icon(Icons.Filled.Visibility, null, Modifier.size(18.dp)) })
                    AssistChip(onClick = onFill, label = { Text("Συμπλήρωση") }, leadingIcon = { Icon(Icons.Filled.AutoFixHigh, null, Modifier.size(18.dp)) })
                }
            }
        } else {
            Column(
                Modifier.fillMaxWidth().background(LabBrush).networkPattern(0.12f).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Filled.EmojiEvents, null, tint = Color(0xFFFDE68A), modifier = Modifier.size(48.dp))
                Text("Μπράβο! Ολοκλήρωσες το εργαστήριο.", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(if (mistakes == 0) "Χωρίς κανένα λάθος!" else "Λάθη: $mistakes", color = Color.White.copy(alpha = 0.9f))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onRestart, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("Ξανά") }
                    Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Teal)) { Text("Τέλος") }
                }
            }
        }
    }
}

@Composable
private fun StepsOverview(lab: Lab, stepIndex: Int) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Βήματα", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
            lab.steps.forEachIndexed { i, s ->
                val state = when { i < stepIndex -> 2; i == stepIndex -> 1; else -> 0 }
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(
                            when (state) { 2 -> Success; 1 -> Teal; else -> MaterialTheme.colorScheme.surfaceVariant },
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state == 2) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        else Text("${i + 1}", style = MaterialTheme.typography.labelSmall, color = if (state == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        s.task, style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (state == 1) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (state == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun Terminal(
    lab: Lab, log: List<TermLine>, prompt: String, input: String, finished: Boolean, modifier: Modifier,
    onInput: (String) -> Unit, onSubmit: () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(log.size) { if (log.isNotEmpty()) listState.animateScrollToItem(log.lastIndex) }
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(TermBg)) {
        Row(Modifier.fillMaxWidth().background(TermBar).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Color(0xFFFF5F56), Color(0xFFFFBD2E), Color(0xFF27C93F)).forEach {
                Box(Modifier.padding(end = 7.dp).size(11.dp).clip(CircleShape).background(it))
            }
            Spacer(Modifier.width(8.dp))
            Text("${prompt.takeWhile { it != '>' && it != '#' && it != '(' && it != '$' }} — ${if (prompt.endsWith("$")) "ssh" else "console"}", color = TermDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            item {
                Text("${if (lab.steps.first().prompt.endsWith("$")) "Linux shell" else "Cisco IOS Software"} · ${lab.title}", color = TermDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                if (log.isEmpty()) Text("Πληκτρολόγησε την πρώτη εντολή παρακάτω…", color = TermDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
            items(log.size) { i -> Text(log[i].text, color = log[i].color, fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp) }
        }
        if (!finished) Row(
            Modifier.fillMaxWidth().background(TermBar).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(prompt, color = TermOk, fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                singleLine = true,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = TermText),
                cursorBrush = SolidColor(TermOk),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                decorationBox = { inner ->
                    Box {
                        if (input.isEmpty()) Text("εντολή…", color = TermDim.copy(alpha = 0.6f), fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                        inner()
                    }
                },
            )
            IconButton(onClick = onSubmit) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, "Enter", tint = TermOk) }
        }
    }
}
