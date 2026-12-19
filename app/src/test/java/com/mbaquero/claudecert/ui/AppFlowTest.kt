package com.mbaquero.claudecert.ui

import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mbaquero.claudecert.ExamApp
import com.mbaquero.claudecert.TestContent
import com.mbaquero.claudecert.data.ReviewedQuestion
import com.mbaquero.claudecert.data.StudyRepository
import com.mbaquero.claudecert.ui.navigation.AppNavigation
import com.mbaquero.claudecert.ui.theme.ExamTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Drives the real UI, ViewModels and database through the three learning modes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppFlowTest {

    @get:Rule val compose = createComposeRule()
    private val app: ExamApp = ApplicationProvider.getApplicationContext()

    @Before
    fun seed() = runBlocking {
        val p = TestContent.preview(app)
        app.container.content.commit(p, p.document.questions.map { ReviewedQuestion(it) })
        compose.setContent { ExamTheme { AppNavigation() } }
    }

    private fun waitForText(text: String, substring: Boolean = true) =
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

    private fun SemanticsNodeInteractionsProvider.scrollTo(text: String) =
        onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text, substring = true))

    @Test
    fun studyTopicsReadAndComplete() {
        waitForText("Study notes")
        compose.onNodeWithText("Study notes").performClick()
        waitForText("Test module")
        waitForText("Prompt caching basics")
        compose.onAllNodesWithText("Prompt caching basics").onFirst().performClick()
        waitForText("reuses a cached prefix")
        compose.scrollTo("End of topic")
        compose.onAllNodesWithText("Mark as completed").onFirst().performClick()
        compose.waitUntil(5_000) { runBlocking { app.container.user.reading("T1")?.completed == true } }
    }

    @Test
    fun liveQuestionsGiveImmediateFeedback() {
        waitForText("Practice")
        compose.onAllNodesWithText("Practice").onFirst().performClick()
        waitForText("Random mix")
        // Questions are presented as practice material, not as official exam questions.
        waitForText("not real exam items")
        compose.scrollTo("Start (")
        compose.onNodeWithText("Start (", substring = true).performClick()
        waitForText("Question 1 of")
        // The correct answer is never revealed before answering.
        assertEquals(0, compose.onAllNodesWithText("Correct answer", substring = true).fetchSemanticsNodes().size)
        compose.onAllNodesWithText("Answer two", substring = true).onFirst().performClick()
        compose.onNodeWithText("Check").performClick()
        waitForText("Correct!")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Explanation"))
        // "Random mix" may start with a question from either topic, so accept either explanation.
        compose.waitUntil(10_000) {
            listOf(TestContent.EXPLANATION_T1, TestContent.EXPLANATION_T2).any {
                compose.onAllNodesWithText(it.take(20), substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Related study notes"))
        compose.onNodeWithText("Next question").performClick()
        waitForText("Question 2 of")
        // The list scrolls back to the top for the new question; let it settle before answering.
        compose.waitForIdle()
        compose.scrollTo("Answer one")
        compose.onAllNodesWithText("Answer one", substring = true).onFirst().performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(isSelected()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Check").performClick()
        waitForText("Incorrect")
        waitForText("Correct answer: B)")
        val session = runBlocking { app.container.study.practiceInProgress.first()!! }
        assertEquals(1, session.correct)
        assertEquals(1, session.incorrect)
    }

    @Test
    fun examHidesAnswersUntilSubmissionThenShowsResultAndReview() {
        waitForText("Exam")
        compose.onAllNodesWithText("Exam").onFirst().performClick()
        waitForText("Custom exam")
        // The test material defines no exam format, so no "real exam" preset is offered.
        assertEquals(0, compose.onAllNodesWithText("Real exam format").fetchSemanticsNodes().size)
        compose.scrollTo("Start exam")
        compose.onNodeWithText("Start exam", substring = true).performClick()
        waitForText("Question 1 of 12")
        compose.onAllNodesWithText("Answer two", substring = true).onFirst().performClick()
        assertEquals(0, compose.onAllNodesWithText("Correct answer", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Related study notes").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Explanation").fetchSemanticsNodes().size)
        repeat(11) {
            compose.onNodeWithText("Next").performClick()
            compose.waitForIdle()
        }
        compose.onNodeWithText("Review and submit").performClick()
        waitForText("Exam overview")
        compose.onNodeWithText("Submit exam").performClick()
        waitForText("Submit the exam?")
        waitForText("11 unanswered questions")
        compose.onNodeWithText("Submit").performClick()
        waitForText("Exam result")
        waitForText("FAIL")
        val exam = runBlocking { app.container.study.submittedExams.first().single() }
        assertEquals(StudyRepository.STATUS_SUBMITTED, exam.status)
        assertEquals(1, exam.correct)
        assertEquals(11, exam.unanswered)
        compose.scrollTo("Review all questions")
        compose.onNodeWithText("Review all questions").performClick()
        waitForText("Exam review")
        waitForText("Unanswered (11)")
        waitForText("Related study notes")
    }
}
