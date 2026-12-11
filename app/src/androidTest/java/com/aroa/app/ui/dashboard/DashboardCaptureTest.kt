package com.aroa.app.ui.dashboard

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.MainActivity
import com.aroa.app.R
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.onboarding.CompleteOnboardingUseCase
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class DashboardCaptureTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val output = File(context.filesDir, "home-captures")

    @Test
    fun captureHomeWithAndWithoutHistory() {
        val koin = GlobalContext.get()
        val database = koin.get<AroaDatabase>()
        val preferences = koin.get<UserPreferencesDataStore>()
        output.mkdirs()
        runBlocking {
            check(database.cycleDao().getAllCyclesOnce().isEmpty()) { "Use a fresh emulator" }
            preferences.setThemeMode("LIGHT")
        }

        withActivity(context.getString(R.string.onboarding_goal_title)) {
            snapshot().useBitmap { save(it, "welcome.png") }
        }

        runBlocking {
            CompleteOnboardingUseCase(database, preferences)(
                GoalType.TRACK_CYCLE, null, 28, 5, false
            ).getOrThrow()
        }
        withActivity(context.getString(R.string.dashboard_cycle_start_here)) {
            captureFullHome("fresh")
        }

        runBlocking {
            val today = LocalDate.now()
            val logPeriod = LogPeriodDayUseCase(database)
            for (daysAgo in listOf(70L, 42L, 14L)) {
                val start = today.minusDays(daysAgo)
                repeat(5) { offset ->
                    check(logPeriod(start.plusDays(offset.toLong()), FlowIntensity.MEDIUM) is LogPeriodResult.Success)
                }
            }
            repeat(7) { offset ->
                database.dailyLogDao().insertNew(
                    DailyLogEntity(
                        id = "sample-$offset",
                        date = today.minusDays(offset.toLong()),
                        sleepHours = 7f + (offset % 3) * 0.5f,
                        sleepQuality = SleepQuality.OKAY.name
                    )
                )
            }
        }
        withActivity(context.getString(R.string.label_cycle_day, 15)) {
            captureFullHome("recorded")
        }
    }

    private fun withActivity(expectedText: String, capture: () -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                // This process is a disposable emulator containing only the synthetic fixture.
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            compose.waitUntil(20_000) {
                compose.onAllNodesWithText(expectedText)
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
            compose.waitForIdle()
            instrumentation.uiAutomation.waitForIdle(300, 5_000)
            scenario.onActivity { check(it.hasWindowFocus()) { "The app window is obscured" } }
            capture()
        }
    }

    private fun captureFullHome(prefix: String) {
        val scroll = compose.onNode(
            hasScrollAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange),
            useUnmergedTree = true
        )
        for (page in 0..24) {
            val node = scroll.fetchSemanticsNode()
            val range = node.config[SemanticsProperties.VerticalScrollAxisRange]
            val offset = range.value().roundToInt()
            val bounds = node.boundsInWindow
            snapshot().useBitmap { screen ->
                if (page == 0) save(screen, "$prefix-home.png")
                val left = bounds.left.roundToInt().coerceIn(0, screen.width - 1)
                val top = bounds.top.roundToInt().coerceIn(0, screen.height - 1)
                val right = bounds.right.roundToInt().coerceIn(left + 1, screen.width)
                val bottom = bounds.bottom.roundToInt().coerceIn(top + 1, screen.height)
                Bitmap.createBitmap(screen, left, top, right - left, bottom - top).useBitmap {
                    save(it, "$prefix-strip-$offset.png")
                }
            }
            if (offset >= range.maxValue().roundToInt()) return
            scroll.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, bounds.height * 0.72f) }
            compose.waitUntil(8_000) { range.value().roundToInt() > offset }
            compose.waitForIdle()
            instrumentation.uiAutomation.waitForIdle(250, 5_000)
        }
        error("Dashboard did not reach its footer")
    }

    private fun snapshot(): Bitmap {
        // The semantics tree can advance before SurfaceFlinger presents that frame.
        SystemClock.sleep(1_500)
        return checkNotNull(instrumentation.uiAutomation.takeScreenshot())
    }

    private fun save(bitmap: Bitmap, name: String) {
        File(output, name).outputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
    }

    private inline fun Bitmap.useBitmap(block: (Bitmap) -> Unit) {
        try {
            block(this)
        } finally {
            recycle()
        }
    }
}
