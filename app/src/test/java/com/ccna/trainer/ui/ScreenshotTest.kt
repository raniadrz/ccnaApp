package com.ccna.trainer.ui

import android.content.SharedPreferences
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation.compose.rememberNavController
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File

/**
 * Renders the main screens for a phone and for the Galaxy Z Fold inner screen.
 * Run `./gradlew recordPaparazziDebug`; images land in app/src/test/snapshots/images.
 */
@RunWith(Parameterized::class)
class ScreenshotTest(private val deviceName: String, device: DeviceConfig) {

    companion object {
        private val FOLD_INNER = DeviceConfig.PIXEL_5.copy(
            // ~750 x 832 dp, like the Fold inner display (1968 x 2184 px @ 420 dpi)
            screenWidth = 2250, screenHeight = 2496, xdpi = 480, ydpi = 480, density = Density.XXHIGH,
        )
        private val FOLD_INNER_LAND = FOLD_INNER.copy(
            screenWidth = 2496, screenHeight = 2250, orientation = ScreenOrientation.LANDSCAPE,
        )

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun devices() = listOf(
            arrayOf("phone", DeviceConfig.PIXEL_5),
            arrayOf("fold", FOLD_INNER),
            arrayOf("foldland", FOLD_INNER_LAND),
        )
    }

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = device, maxPercentDifference = 1.0)

    private val repo by lazy {
        val dir = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.exists() }
        ContentRepository(
            File(dir, "theory.json").readText(),
            File(dir, "questions.json").readText(),
            File(dir, "labs.json").readText(),
        ).filtered(com.ccna.trainer.data.ExamVersion.V2)
    }

    private fun seededProgress(): ProgressStore {
        val p = ProgressStore(FakePrefs())
        p.setExamVersion(com.ccna.trainer.data.ExamVersion.V2)
        repo.categories.forEachIndexed { ci, c ->
            c.topics.take(c.topics.size * (ci + 2) / 8).forEach { p.setLearned(c.id, it.id, true) }
        }
        repo.labs.take(6).forEach { p.setLabCompleted(it.id, true) }
        p.recordAnswers(repo.questions.take(70).map { it.id }, repo.questions.drop(70).take(12).map { it.id })
        listOf(58, 66, 71, 79, 85, 88).forEach { p.recordScore("exam", it) }
        repo.categories.forEachIndexed { i, c -> p.recordScore("cat:${c.id}", 60 + i * 7) }
        return p
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        paparazzi.snapshot(name = "${deviceName}_$name") {
            CcnaTheme { content() }
        }
    }

    @Composable
    private fun Wrap(content: @Composable () -> Unit) {
        val wc = widthClassFor(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp)
        val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
        val backOwner = remember {
            object : OnBackPressedDispatcherOwner {
                override val onBackPressedDispatcher = OnBackPressedDispatcher()
                override val lifecycle: Lifecycle = lifecycle
            }
        }
        CompositionLocalProvider(
            LocalWidthClass provides wc,
            LocalOnBackPressedDispatcherOwner provides backOwner,
            androidx.compose.ui.platform.LocalInspectionMode provides true,
        ) { content() }
    }

    @Test fun home() { val p = seededProgress(); shot("1_home") { Wrap { HomeScreen(repo, p, rememberNavController()) } } }
    @Test fun theory() { val p = seededProgress(); shot("2_theory") { Wrap { TheoryScreen(repo, p, rememberNavController()) } } }
    @Test fun category() { val p = seededProgress(); shot("3_category") { Wrap { CategoryScreen(repo, p, rememberNavController(), "connectivity") } } }
    @Test fun topic() { val p = seededProgress(); shot("4_topic") { Wrap { TopicCardsScreen(repo, p, rememberNavController(), "connectivity", "ospf") } } }
    @Test fun quizMenu() { val p = seededProgress(); shot("5_quiz") { Wrap { QuizMenuScreen(repo, p, rememberNavController()) } } }
    @Test fun quizRun() { val p = seededProgress(); shot("6_quizrun") { Wrap { QuizRunScreen(repo, p, rememberNavController(), "cat", "fundamentals") } } }
    @Test fun labs() { val p = seededProgress(); shot("7_labs") { Wrap { LabsScreen(repo, p, rememberNavController()) } } }
    @Test fun troubleLab() { val p = seededProgress(); shot("9_tslab") { Wrap { LabScreen(repo, p, rememberNavController(), "ts-ospf") } } }
    @Test fun lab() { val p = seededProgress(); shot("8_lab") { Wrap { LabScreen(repo, p, rememberNavController(), "ospf") } } }
}

/** Minimal in-memory SharedPreferences for tests. */
class FakePrefs : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()
    override fun getAll(): MutableMap<String, *> = map
    override fun getString(key: String, defValue: String?) = map[key] as String? ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: MutableSet<String>?) = (map[key] as Set<String>?)?.toMutableSet() ?: defValues
    override fun getInt(key: String, defValue: Int) = map[key] as Int? ?: defValue
    override fun getLong(key: String, defValue: Long) = map[key] as Long? ?: defValue
    override fun getFloat(key: String, defValue: Float) = map[key] as Float? ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = map[key] as Boolean? ?: defValue
    override fun contains(key: String) = key in map
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clear = false
        override fun putString(key: String, value: String?) = apply { pending[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?) = apply { pending[key] = values?.toSet() }
        override fun putInt(key: String, value: Int) = apply { pending[key] = value }
        override fun putLong(key: String, value: Long) = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
        override fun remove(key: String) = apply { pending[key] = null }
        override fun clear() = apply { clear = true }
        override fun commit(): Boolean { apply(); return true }
        override fun apply() {
            if (clear) map.clear()
            pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
        }
    }
}
