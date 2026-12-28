package com.mbaquero.claudecert.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mbaquero.claudecert.data.db.AppDatabase
import com.mbaquero.claudecert.domain.ExamConfig
import com.mbaquero.claudecert.domain.PracticeConfig
import com.mbaquero.claudecert.domain.PracticeMode
import com.mbaquero.claudecert.parser.BankQuestion
import com.mbaquero.claudecert.parser.BankTopic
import com.mbaquero.claudecert.parser.ContentBank
import com.mbaquero.claudecert.parser.ContentBankParser
import com.mbaquero.claudecert.parser.QuestionIssue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Multiple-response ("select two") questions: parsing, storage, practice and exam scoring. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class MultiResponseTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val dbName = "test-multi.db"
    private lateinit var db: AppDatabase
    private lateinit var content: ContentRepository
    private lateinit var study: StudyRepository

    private fun open() {
        db = Room.databaseBuilder(context, AppDatabase::class.java, dbName).allowMainThreadQueries().build()
        content = ContentRepository(context, db, json)
        study = StudyRepository(db, content, json, random = Random(7))
    }

    @Before fun setUp() { context.deleteDatabase(dbName); open() }
    @After fun tearDown() { db.close(); context.deleteDatabase(dbName) }

    private val bank = ContentBank(
        topics = listOf(BankTopic(key = "T1", code = "1.1", module = "M", title = "Topic", notes = listOf("Some notes."))),
        questions = listOf(
            BankQuestion("t1-1", "T1", "Which two are right?", listOf("a", "b", "c", "d", "e"), answer = 1, answers = listOf(3, 1), explanation = "x"),
            BankQuestion("t1-2", "T1", "Which one is right?", listOf("a", "b", "c", "d"), answer = 2, explanation = "y"),
        ),
    )

    private suspend fun importBank(b: ContentBank = bank) {
        val doc = ContentBankParser(b).parse()
        content.commit(ImportPreview("c.json", "h", doc), doc.questions.map { ReviewedQuestion(it) })
    }

    @Test
    fun parserReadsAnswerSetsAndRejectsInvalidOnes() {
        val doc = ContentBankParser(bank).parse()
        assertEquals(listOf(1, 3), doc.questions[0].correctIndices)
        assertEquals(1, doc.questions[0].correctIndex)
        assertEquals(listOf(2), doc.questions[1].correctIndices)
        val bad = bank.copy(questions = listOf(bank.questions[0].copy(answers = listOf(1, 9))))
        val q = ContentBankParser(bad).parse().questions.single()
        assertTrue(QuestionIssue.NO_CORRECT_ANSWER in q.issues)
    }

    @Test
    fun storedQuestionKeepsAllCorrectOptions() = runTest {
        importBank()
        val qs = content.usableQuestions().associateBy { it.text }
        val multi = qs.getValue("Which two are right?")
        assertTrue(multi.multi)
        assertEquals(listOf(1, 3), multi.correctIndices)
        assertFalse(qs.getValue("Which one is right?").multi)
    }

    @Test
    fun practiceRequiresTheExactSet() = runTest {
        importBank()
        val id = study.startPractice(PracticeConfig(PracticeMode.RANDOM, count = 0, shuffleQuestions = false, prioritizeWeak = false))
        val keys = study.practiceSession(id)!!.questionKeys.split(',')
        val byKey = content.questionsByKeys(keys)
        val questions = keys.map { byKey.getValue(it) }
        val pos = questions.indexOfFirst { it.multi }
        val other = questions.indices.first { it != pos }
        assertFalse(study.answerPractice(id, pos, questions[pos], "Topic", setOf(1)))
        val r = study.practiceResponses(id).single()
        assertEquals("1", r.selectedIndices)
        assertEquals("1,3", r.correctIndices)
        assertTrue(study.answerPractice(id, other, questions[other], "Topic", setOf(2)))
        assertEquals("", study.practiceResponses(id).first { it.position == other }.selectedIndices)
    }

    @Test
    fun examScoresMultiResponseAllOrNothing() = runTest {
        importBank()
        val id = study.startExam(ExamConfig(questionCount = 2, shuffleQuestions = false, shuffleOptions = true), mapOf("T1" to "Topic"))
        val responses = study.examResponses(id)
        val multi = responses.first { study.correctDisplaySet(it).size == 2 }
        val single = responses.first { it !== multi }
        val correct = study.correctDisplaySet(multi)
        // Partial selection first, then the full set: only the final selection counts.
        study.setExamAnswers(id, multi.position, setOf(correct.first()))
        study.setExamAnswers(id, multi.position, correct)
        study.setExamAnswer(id, single.position, (single.correctDisplayIndex + 1) % 4)
        val result = study.submitExam(id, 60)!!
        assertEquals(1, result.correct)
        assertEquals(1, result.incorrect)
        val after = study.examResponses(id).associateBy { it.position }
        assertEquals(true, after.getValue(multi.position).isCorrect)
        assertEquals(correct, study.selectedDisplaySet(after.getValue(multi.position)))
        assertEquals(false, after.getValue(single.position).isCorrect)
    }

    @Test
    fun clearingAllSelectionsLeavesTheQuestionUnanswered() = runTest {
        importBank()
        val id = study.startExam(ExamConfig(questionCount = 2, shuffleQuestions = false), mapOf("T1" to "Topic"))
        val multi = study.examResponses(id).first { study.correctDisplaySet(it).size == 2 }
        study.setExamAnswers(id, multi.position, setOf(0, 1))
        study.setExamAnswers(id, multi.position, emptySet())
        val result = study.submitExam(id, 10)!!
        assertEquals(2, result.unanswered)
        assertNull(study.examResponses(id).first { it.position == multi.position }.isCorrect)
    }
}
