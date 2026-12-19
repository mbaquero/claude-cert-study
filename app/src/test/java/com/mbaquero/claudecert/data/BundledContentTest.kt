package com.mbaquero.claudecert.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mbaquero.claudecert.ExamApp
import com.mbaquero.claudecert.domain.ExamConfig
import com.mbaquero.claudecert.parser.ContentBank
import com.mbaquero.claudecert.parser.ContentBankParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The study material bundled in the APK is prepared on first launch and only once. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BundledContentTest {

    private fun bank(app: ExamApp) =
        app.assets.open(BundledContentLoader.CONTENT_ASSET).use { ContentBank.decode(it.readBytes().decodeToString()) }

    @Test
    fun bundledContentIsValid() {
        val app = ApplicationProvider.getApplicationContext<ExamApp>()
        val bank = bank(app)
        val doc = ContentBankParser(bank).parse()
        assertEquals(emptyList<String>(), doc.warnings)
        assertEquals(bank.questions.size, doc.validQuestions.size)
        // Every question has an explanation and 4 options, and the correct answer is spread over A–D.
        assertTrue(doc.questions.all { !it.explanation.isNullOrBlank() && it.options.size == 4 })
        val byLetter = doc.questions.groupingBy { it.correctIndex }.eachCount()
        assertTrue(byLetter.toString(), (0..3).all { (byLetter[it] ?: 0) >= bank.questions.size / 8 })
        // The real exam preset covers every blueprint skill weight and adds up to the exam length.
        assertNotNull(doc.examPreset)
        val preset = doc.examPreset!!
        assertEquals(53, preset.questionCount)
        assertEquals(53, preset.perTopic.values.sum())
        assertEquals(39, preset.passMark)
        preset.perTopic.forEach { (k, v) -> assertTrue("$k needs $v", doc.validQuestions.count { it.topicKey == k } >= v) }
        assertTrue(bank.topics.sumOf { it.weight } in 99.0..101.0)
    }

    @Test
    fun bundledContentIsLoadedOnceAndKeepsHistory() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<ExamApp>()
        val c = app.container
        val bank = bank(app)
        c.bundledContent.ensureLoaded()
        assertEquals(ContentState.Ready, c.bundledContent.state.value)
        assertEquals(bank.questions.size, c.content.usableQuestions().size)
        assertEquals(bank.topics.size, c.content.topicsOnce().size)
        assertEquals(53, c.content.preset()!!.questionCount)

        val examId = c.study.startExam(ExamConfig(questionCount = 5), emptyMap())
        c.study.submitExam(examId, 10)
        val docId = c.content.activeDocument.first()!!.id

        // A later launch with the same bundled content does not reprocess or touch history.
        c.bundledContent.ensureLoaded()
        assertEquals(docId, c.content.activeDocument.first()!!.id)
        assertEquals(1, c.study.submittedExams.first().size)
        assertEquals(bank.questions.size, c.content.usableQuestions().size)
    }
}
