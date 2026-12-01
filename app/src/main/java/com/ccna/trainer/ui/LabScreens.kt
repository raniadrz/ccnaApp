package com.ccna.trainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.ccna.trainer.data.ProgressStore
import com.ccna.trainer.data.PromptSim

private val TermBg = Color(0xFF101418)
private val TermText = Color(0xFFD7E3EA)
private val TermOk = Color(0xFF7CE38B)
private val TermErr = Color(0xFFFF7B72)
private val TermInfo = Color(0xFF79C0FF)

private fun difficultyColor(d: String) = when (d) {
    "Εύκολο" -> Color(0xFF43A047)
    "Μέτριο" -> Color(0xFFF57C00)
    else -> Color(0xFFE53935)
}

@Composable
fun LabsScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val done = progress.completedLabs()
    ScreenScaffold("Εργαστηριακές ασκήσεις") { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Πληκτρολόγησε τις εντολές Cisco IOS σε προσομοιωμένο τερματικό. Γίνονται δεκτές συντομογραφίες (π.χ. conf t, int g0/0). " +
                        "Για πλήρη εξάσκηση, στήσε την ίδια τοπολογία και στο Cisco Packet Tracer.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            repo.categories.forEach { c ->
                val labs = repo.labs.filter { it.categoryId == c.id }
                if (labs.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                            Icon(categoryIcon(c.icon), null, tint = categoryColor(c.id))
                            Spacer(Modifier.width(8.dp))
                            Text(c.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    items(labs) { lab ->
                        val completed = lab.id in done
                        ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate("lab/${lab.id}") }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (completed) Icons.Filled.CheckCircle else Icons.Filled.Terminal, null,
                                    tint = if (completed) Color(0xFF43A047) else categoryColor(c.id),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(lab.title, fontWeight = FontWeight.SemiBold)
                                    Text("${lab.steps.size} βήματα", style = MaterialTheme.typography.bodySmall)
                                }
                                Surface(color = difficultyColor(lab.difficulty).copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)) {
                                    Text(lab.difficulty, color = difficultyColor(lab.difficulty), style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TermLine(val text: String, val color: Color)

@Composable
fun LabScreen(repo: ContentRepository, progress: ProgressStore, nav: NavHostController, labId: String) {
    @Suppress("UNUSED_VARIABLE") val v = progress.version.intValue
    val lab = repo.lab(labId)
    var showBrief by remember { mutableStateOf(true) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var lineIndex by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var showSolution by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var mistakes by remember { mutableIntStateOf(0) }
    val sim = remember { PromptSim(lab.steps.first().prompt) }
    var prompt by remember { mutableStateOf(sim.prompt) }
    val log = remember { mutableStateListOf<TermLine>() }
    val listState = rememberLazyListState()
    val finished = stepIndex >= lab.steps.size

    LaunchedEffect(log.size) { if (log.isNotEmpty()) listState.animateScrollToItem(log.lastIndex) }

    fun startStep(i: Int) {
        stepIndex = i; lineIndex = 0; showSolution = false; showHint = false
        if (i < lab.steps.size) {
            val step = lab.steps[i]
            if (step.prompt != sim.prompt) {
                val oldHost = sim.host
                sim.reset(step.prompt)
                if (sim.host != oldHost) log += TermLine("--- συσκευή: ${sim.host} ---", TermInfo)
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

    ScreenScaffold(lab.title, nav, actions = {
        IconButton(onClick = { showBrief = !showBrief }) { Icon(Icons.Filled.Info, "Περιγραφή") }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            if (showBrief) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 280.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp),
                ) {
                    LazyColumn {
                        item {
                            Text("Στόχος", fontWeight = FontWeight.Bold)
                            Text(lab.objective, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            Text("Τοπολογία", fontWeight = FontWeight.Bold)
                            Text(
                                lab.topology, fontFamily = FontFamily.Monospace, fontSize = 12.sp, softWrap = false,
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            )
                            if (lab.verify.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Επαλήθευση (σε πραγματικό εξοπλισμό / Packet Tracer)", fontWeight = FontWeight.Bold)
                                lab.verify.forEach { Text(it, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }

            // Current task
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (!finished) {
                        val step = lab.steps[stepIndex]
                        Text(
                            "Βήμα ${stepIndex + 1}/${lab.steps.size} · εντολή ${lineIndex + 1}/${step.commands.size}",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                        )
                        Text(step.task, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (showHint && step.hint != null) Text("💡 ${step.hint}", style = MaterialTheme.typography.bodySmall)
                        if (showSolution) {
                            step.commands.forEachIndexed { i, c ->
                                Text(
                                    (if (i < lineIndex) "✔ " else if (i == lineIndex) "➜ " else "   ") + c,
                                    fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (step.hint != null) TextButton(onClick = { showHint = !showHint }) { Text("Υπόδειξη") }
                            TextButton(onClick = { showSolution = !showSolution }) { Text(if (showSolution) "Απόκρυψη λύσης" else "Λύση") }
                            TextButton(onClick = {
                                val cmd = step.commands[lineIndex]
                                accept(cmd, cmd)
                            }) { Text("Συμπλήρωση") }
                        }
                    } else {
                        Text("Μπράβο! Ολοκλήρωσες το εργαστήριο.", fontWeight = FontWeight.Bold)
                        Text("Λάθη: $mistakes", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                log.clear(); mistakes = 0; sim.reset(lab.steps.first().prompt); startStep(0)
                            }) { Text("Ξανά") }
                            Button(onClick = { nav.popBackStack() }) { Text("Τέλος") }
                        }
                    }
                }
            }

            // Terminal output
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().background(TermBg).padding(horizontal = 10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                if (log.isEmpty()) item {
                    Text("Πληκτρολόγησε την πρώτη εντολή παρακάτω…", color = TermText.copy(alpha = 0.5f), fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
                items(log.size) { i ->
                    Text(log[i].text, color = log[i].color, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
            }

            // Input line
            if (!finished) Row(
                Modifier.fillMaxWidth().background(TermBg).padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(prompt, color = TermOk, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = TermText),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = TermBg, unfocusedContainerColor = TermBg,
                        cursorColor = TermOk, focusedIndicatorColor = TermOk, unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                IconButton(onClick = { submit() }) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, "Enter", tint = TermOk) }
            }
        }
    }
}
