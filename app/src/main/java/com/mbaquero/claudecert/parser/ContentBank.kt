package com.mbaquero.claudecert.parser

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The study material bundled in assets/content.json: study notes organised by the skills of the
 * Claude Certified Developer – Foundations exam blueprint, and practice questions for each skill.
 */
@Serializable
data class ContentBank(
    val version: Int = 1,
    /** Describes where the material comes from. */
    val source: String = "",
    val exam: BankExam? = null,
    val topics: List<BankTopic>,
    val questions: List<BankQuestion>,
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun decode(text: String): ContentBank = json.decodeFromString(serializer(), text)
    }
}

/** Format of the real exam, used as the "official" exam preset. */
@Serializable
data class BankExam(
    val name: String = "",
    val questionCount: Int,
    val timeLimitMinutes: Int? = null,
    /** Pass mark as a percentage of correct answers. */
    val passPercent: Int? = null,
)

@Serializable
data class BankTopic(
    /** Stable key, e.g. "D2.3". Questions refer to topics by this key. */
    val key: String,
    /** Blueprint code shown in the app, e.g. "2.3". */
    val code: String,
    /** Domain title, e.g. "Domain 2 · Applications and Integration". */
    val module: String,
    val title: String,
    /** Share of the real exam, in percent (e.g. 6.8). Used to build the exam preset. */
    val weight: Double = 0.0,
    /** Courses of the Claude Developer learning path that cover this skill. */
    val courses: List<String> = emptyList(),
    /**
     * Study notes, one block per line. "## " starts a heading, "- " a bullet, "  - " a nested bullet,
     * and anything else is a paragraph. `**bold**` marks key terms.
     */
    val notes: List<String>,
)

@Serializable
data class BankQuestion(
    val id: String,
    val topic: String,
    val question: String,
    val options: List<String>,
    /** Index of the correct option (0-based). For a multiple-response question, the first of [answers]. */
    val answer: Int,
    /**
     * All correct options (0-based) of a multiple-response question ("select two"). Empty for a
     * single-answer question, whose only correct option is [answer].
     */
    val answers: List<Int> = emptyList(),
    /** Why the correct option is right, and why the distractors are wrong. */
    val explanation: String,
)
