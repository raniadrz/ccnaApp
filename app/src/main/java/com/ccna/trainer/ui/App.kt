package com.ccna.trainer.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CcnaApp(repo: ContentRepository, progress: ProgressStore) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBar) NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route,
                        onClick = { nav.switchTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(bottom = padding.calculateBottomPadding()).consumeWindowInsets(padding)) {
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
}

fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Shared top bar with optional back arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, nav: NavHostController? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1) },
        navigationIcon = {
            if (nav != null) IconButton(onClick = { nav.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Πίσω")
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

/** Screen scaffold with the app top bar; insets for the bottom are handled by the outer scaffold. */
@Composable
fun ScreenScaffold(
    title: String,
    nav: NavHostController? = null,
    actions: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = { AppTopBar(title, nav, actions) },
        bottomBar = bottomBar,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        content = content,
    )
}
