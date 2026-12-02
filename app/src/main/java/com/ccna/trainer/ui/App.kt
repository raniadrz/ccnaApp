package com.ccna.trainer.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Αρχική", Icons.Filled.Home),
    Tab("theory", "Θεωρία", Icons.AutoMirrored.Filled.MenuBook),
    Tab("quiz", "Τεστ", Icons.Filled.Quiz),
    Tab("labs", "Εργαστήρια", Icons.Filled.Terminal),
)

/** Maps any route to the tab it belongs to. */
private fun tabOf(route: String?): String? = when {
    route == null -> null
    route.startsWith("category") || route.startsWith("topic") -> "theory"
    route.startsWith("quizrun") -> "quiz"
    route.startsWith("lab/") -> "labs"
    else -> route
}

@Composable
fun CcnaApp(allContent: ContentRepository, progress: ProgressStore) {
    val examVersion = progress.examVersion.value
    val repo = remember(allContent, examVersion) { allContent.filtered(examVersion) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthClass = widthClassFor(maxWidth.value.toInt())
        // Changing the exam version restarts navigation so no screen points at content of the other version.
        CompositionLocalProvider(LocalWidthClass provides widthClass) { key(examVersion) {
            val nav = rememberNavController()
            val entry by nav.currentBackStackEntryAsState()
            val route = entry?.destination?.route
            val currentTab = tabOf(route)

            if (widthClass.isWide) {
                Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    SideRail(currentTab) { nav.switchTab(it) }
                    Box(Modifier.weight(1f).fillMaxHeight().navigationBarsPadding()) {
                        AppNavHost(nav, repo, progress, Modifier.fillMaxSize())
                    }
                }
            } else {
                val showBar = route in tabs.map { it.route }
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (showBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab.route,
                                    onClick = { nav.switchTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = null) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { padding ->
                    Box(Modifier.padding(padding).then(if (showBar) Modifier else Modifier.navigationBarsPadding())) {
                        AppNavHost(nav, repo, progress, Modifier.fillMaxSize())
                    }
                }
            }
        } }
    }
}

@Composable
private fun SideRail(current: String?, onSelect: (String) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(96.dp).background(Brush.verticalGradient(listOf(Navy, DeepBlue)))
            .statusBarsPadding().navigationBarsPadding().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconBadge(Icons.Filled.Hub, Brush.linearGradient(listOf(Teal, Cyan)), size = 52.dp)
        Text("CCNA", color = Color.White, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(28.dp))
        tabs.forEach { tab ->
            val selected = current == tab.route
            Column(
                Modifier.padding(vertical = 6.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                    .railClick { onSelect(tab.route) }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .width(64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(tab.icon, null, tint = if (selected) Cyan else Color.White.copy(alpha = 0.75f))
                Text(
                    tab.label,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

private fun Modifier.railClick(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))

@Composable
private fun AppNavHost(nav: NavHostController, repo: ContentRepository, progress: ProgressStore, modifier: Modifier) {
    NavHost(
        nav,
        startDestination = "home",
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(180)) },
    ) {
        composable("home") { HomeScreen(repo, progress, nav) }
        composable("theory") { TheoryScreen(repo, progress, nav) }
        composable("category/{cat}") { e ->
            CategoryScreen(repo, progress, nav, e.arguments!!.getString("cat")!!)
        }
        composable("topic/{cat}/{topic}") { e ->
            TopicCardsScreen(repo, progress, nav, e.arguments!!.getString("cat")!!, e.arguments!!.getString("topic")!!)
        }
        composable("quiz") { QuizMenuScreen(repo, progress, nav) }
        composable("quizrun/{mode}/{arg}") { e ->
            QuizRunScreen(repo, progress, nav, e.arguments!!.getString("mode")!!, e.arguments!!.getString("arg")!!)
        }
        composable("labs") { LabsScreen(repo, progress, nav) }
        composable("lab/{id}") { e -> LabScreen(repo, progress, nav, e.arguments!!.getString("id")!!) }
    }
}

fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Screen with a gradient header. Content receives padding below the header. */
@Composable
fun ScreenScaffold(
    title: String,
    brush: Brush,
    nav: NavHostController? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    headerExtra: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = { GradientHeader(title, brush, nav, subtitle, actions, headerExtra) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        content = content,
    )
}
