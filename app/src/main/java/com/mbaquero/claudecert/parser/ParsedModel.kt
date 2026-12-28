package com.mbaquero.claudecert.parser

enum class BlockType { HEADING, PARAGRAPH, BULLET, IMAGE }

data class ContentBlock(
    val type: BlockType,
    val text: StyledText,
    val page: Int,
    val level: Int = 0,
    val imageId: String? = null,
    val imageAspect: Float = 0f,
)

data class ParsedTopic(
    /** Stable identifier across content updates (e.g. "D2.3"). */
    val key: String,
    val number: Int?,
    /** Exam blueprint skill code (e.g. "2.3"). */
    val code: String?,
    val title: String,
    val subtopics: List<String>,
    val blocks: List<ContentBlock>,
    /** Exam domain the topic belongs to (e.g. "Domain 2 · Applications and Integration"). */
    val module: String? = null,
    val pages: IntRange = IntRange.EMPTY,
)

enum class QuestionIssue {
    NO_CORRECT_ANSWER,
    TOO_FEW_OPTIONS,
    DUPLICATE,
    EMPTY_TEXT,
    UNKNOWN_TOPIC,
    SOURCE_NOT_FOUND;

    /** Issues that make a question unusable. */
    val blocking: Boolean
        get() = this != DUPLICATE
}

data class ParsedOption(val label: String, val text: String)

data class ParsedQuestion(
    val topicKey: String,
    val numberInTopic: Int,
    val text: String,
    val options: List<ParsedOption>,
    val correctIndex: Int?,
    val issues: Set<QuestionIssue>,
    val page: Int,
    /** Indices into the topic's [ParsedTopic.blocks] with the most related theory. */
    val relatedBlocks: List<Int> = emptyList(),
    val stableKey: String = "",
    /** Why the correct answer is correct (and the others are not). */
    val explanation: String? = null,
    /** Identifier of the question in the bundled question bank. */
    val sourceId: String? = null,
    /** All correct options, sorted. More than one for a multiple-response question. */
    val correctIndices: List<Int> = listOfNotNull(correctIndex),
)

data class ExamPreset(
    val questionCount: Int,
    val passMark: Int?,
    val timeLimitMinutes: Int?,
    /** Questions per topic key (e.g. T1 -> 4). Empty if the source does not define it. */
    val perTopic: Map<String, Int>,
)

data class ParsedDocument(
    val topics: List<ParsedTopic>,
    val questions: List<ParsedQuestion>,
    val examPreset: ExamPreset?,
    val warnings: List<String>,
    val pageCount: Int,
) {
    val validQuestions: List<ParsedQuestion> get() = questions.filter { q -> q.issues.none { it.blocking } }
    val flaggedQuestions: List<ParsedQuestion> get() = questions.filter { it.issues.isNotEmpty() }
}
