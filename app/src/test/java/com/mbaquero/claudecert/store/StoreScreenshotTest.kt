package com.mbaquero.claudecert.store

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mbaquero.claudecert.ExamApp
import com.mbaquero.claudecert.domain.ExamConfig
import com.mbaquero.claudecert.domain.ScoringRules
import com.mbaquero.claudecert.ui.navigation.AppNavigation
import com.mbaquero.claudecert.ui.theme.ExamTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders Google Play phone screenshots (1080 x 1920) with the real bundled content.
 * Skipped unless run with `gradlew :app:testDebugUnitTest -PstoreScreenshots --tests "*StoreScreenshotTest*"`,
 * which writes the PNGs to store-listing/en-US/images/phoneScreenshots.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreScreenshotTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app: ExamApp = ApplicationProvider.getApplicationContext()
    private val outDir: File? = System.getProperty("storeScreenshotsDir")?.let { File(it) }

    @Before
    fun seed() = runBlocking {
        assumeTrue("Store screenshots are only rendered on request", outDir != null)
        val c = app.container
        c.bundledContent.ensureLoaded()
        val topics = c.content.topicsOnce()
        val titles = topics.associate { it.key to it.title }
        // Some realistic history: a few topics read and three mock exams with improving scores.
        topics.take(6).forEach { c.user.setCompleted(it.key, true, it.blockCount) }
        listOf(0.55, 0.68, 0.81).forEachIndexed { n, rate ->
            val id = c.study.startExam(ExamConfig(questionCount = 53, scoring = ScoringRules(passPercent = 72.0)), titles)
            c.study.examResponses(id).forEachIndexed { i, r ->
                val right = (i * 37 + n * 11) % 100 < rate * 100
                c.study.setExamAnswer(id, r.position, if (right) r.correctDisplayIndex else (r.correctDisplayIndex + 1) % 4)
            }
            c.study.submitExam(id, elapsedSec = 5400 - n * 600)
        }
        compose.setContent { ExamTheme { AppNavigation() } }
    }

    private fun waitForText(text: String) =
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun shot(name: String) {
        compose.waitForIdle()
        // captureToImage() waits for a real frame, which never comes under Robolectric: draw the window instead.
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        outDir!!.mkdirs()
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // Detail screens (topic notes, a practice session) hide the bottom bar: go back to it first.
    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun tab(label: String) = compose.onAllNodesWithText(label).onFirst().performClick()

    @Test
    fun renderStoreScreenshots() {
        waitForText("Study notes")
        shot("01_home")

        tab("Study")
        waitForText("Agent architecture")
        shot("02_topics")

        compose.onAllNodesWithText("Agent architecture").onFirst().performClick()
        waitForText("Workflows vs. agents")
        shot("03_notes")

        back()
        tab("Practice")
        waitForText("Random mix")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Start (", substring = true))
        compose.onNodeWithText("Start (", substring = true).performClick()
        waitForText("Question 1 of")
        shot("04_question")
        compose.onAllNodes(isSelectable()).onFirst().performClick()
        // "Check" sits in the fixed action bar, outside the scrolling question.
        compose.onNodeWithText("Check").performClick()
        // The explanation is a lazy item below the fold, so wait for the answer to be checked instead.
        waitForText("Next question")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Explanation"))
        shot("05_feedback")

        back()
        waitForText("Leave and resume later")
        compose.onNodeWithText("Leave and resume later").performClick()
        waitForText("Exam")
        tab("Exam")
        waitForText("Real exam format")
        shot("06_exam_setup")

        tab("Progress")
        // "Statistics" is the tab label, shown while the numbers are still loading: wait for the numbers.
        waitForText("Overall accuracy")
        shot("07_progress")
    }
}
