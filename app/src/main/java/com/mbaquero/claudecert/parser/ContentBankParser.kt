package com.mbaquero.claudecert.parser

import kotlin.math.floor

/** Turns the bundled [ContentBank] into topics, theory blocks and checked questions. */
class ContentBankParser(private val bank: ContentBank) {

    fun parse(): ParsedDocument {
        val warnings = ArrayList<String>()
        val topics = bank.topics.map { t ->
            val blocks = t.notes.mapNotNull { parseBlock(it) }
            ParsedTopic(
                key = t.key, number = null, code = t.code, title = t.title,
                subtopics = blocks.filter { it.type == BlockType.HEADING }.map { it.text.text },
                blocks = blocks, module = t.module,
            )
        }
        val topicKeys = topics.map { it.key }.toSet()
        val matcher = RelatedTheoryMatcher(topics)
        val counters = HashMap<String, Int>()
        var questions = bank.questions.map { bq ->
            val issues = HashSet<QuestionIssue>()
            val text = bq.question.trim()
            if (text.isEmpty()) issues += QuestionIssue.EMPTY_TEXT
            val options = bq.options.mapIndexed { i, o -> ParsedOption(LABELS.getOrElse(i) { "${i + 1}" }, o.trim()) }
            if (options.size < MIN_OPTIONS || options.any { it.text.isEmpty() }) issues += QuestionIssue.TOO_FEW_OPTIONS
            val correctAll = (bq.answers.ifEmpty { listOf(bq.answer) }).distinct().sorted()
            val validAnswers = correctAll.all { it in options.indices } && correctAll.size < options.size
            val correct = correctAll.first().takeIf { validAnswers }
            if (correct == null) issues += QuestionIssue.NO_CORRECT_ANSWER
            val topicKey = bq.topic.takeIf { it in topicKeys } ?: UNKNOWN_TOPIC_KEY
            if (topicKey == UNKNOWN_TOPIC_KEY) issues += QuestionIssue.UNKNOWN_TOPIC
            val n = (counters[topicKey] ?: 0) + 1
            counters[topicKey] = n
            val parsed = ParsedQuestion(
                topicKey = topicKey, numberInTopic = n, text = text, options = options, correctIndex = correct,
                issues = issues, page = 0, sourceId = bq.id, explanation = bq.explanation.trim().ifEmpty { null },
                correctIndices = if (correct == null) emptyList() else correctAll,
            )
            parsed.copy(relatedBlocks = matcher.related(parsed))
        }
        questions = markDuplicatesAndKeys(questions)
        questions.filter { q -> q.issues.any { it.blocking } }.forEach {
            warnings += "Question ${it.sourceId} is not usable: ${it.issues.joinToString()}"
        }
        topics.filter { t -> questions.none { it.topicKey == t.key } }.forEach {
            warnings += "Topic \"${it.title}\" has no questions."
        }
        return ParsedDocument(topics, questions, examPreset(), warnings, pageCount = 0)
    }

    /** The real exam format, with questions spread over the skills by their blueprint weight. */
    private fun examPreset(): ExamPreset? {
        val exam = bank.exam ?: return null
        val n = exam.questionCount
        val weighted = bank.topics.filter { it.weight > 0 }
        val total = weighted.sumOf { it.weight }
        val perTopic = LinkedHashMap<String, Int>()
        if (total > 0) {
            val raw = weighted.map { it.key to it.weight / total * n }
            raw.forEach { (k, v) -> perTopic[k] = floor(v).toInt() }
            var missing = n - perTopic.values.sum()
            for ((k, _) in raw.sortedByDescending { (_, v) -> v - floor(v) }) {
                if (missing <= 0) break
                perTopic[k] = perTopic.getValue(k) + 1
                missing--
            }
        }
        val passMark = exam.passPercent?.let { p -> (0..n).first { it * 100 >= p * n } }
        return ExamPreset(n, passMark, exam.timeLimitMinutes, perTopic.filterValues { it > 0 })
    }

    private fun markDuplicatesAndKeys(questions: List<ParsedQuestion>): List<ParsedQuestion> {
        val seen = HashMap<String, Int>()
        return questions.map { q ->
            val stem = TextNormalizer.comparable(q.text)
            val opts = q.options.map { TextNormalizer.comparable(it.text) }
            val dupKey = stem + "|" + opts.sorted().joinToString("|")
            val occurrence = seen.getOrDefault(dupKey, 0)
            seen[dupKey] = occurrence + 1
            val base = TextNormalizer.sha256(stem + "|" + opts.joinToString("|")).take(24)
            val key = if (occurrence == 0) base else "$base-$occurrence"
            if (occurrence > 0) q.copy(issues = q.issues + QuestionIssue.DUPLICATE, stableKey = key) else q.copy(stableKey = key)
        }
    }

    companion object {
        const val UNKNOWN_TOPIC_KEY = "T0"
        private const val MIN_OPTIONS = 3
        private val LABELS = listOf("A", "B", "C", "D", "E", "F")

        /** Parses one line of study notes (see [BankTopic.notes]). */
        fun parseBlock(line: String): ContentBlock? {
            if (line.isBlank()) return null
            return when {
                line.startsWith("## ") -> ContentBlock(BlockType.HEADING, styled(line.removePrefix("## ").trim()), 0)
                line.startsWith("  - ") -> ContentBlock(BlockType.BULLET, styled(line.removePrefix("  - ").trim()), 0, level = 1)
                line.startsWith("- ") -> ContentBlock(BlockType.BULLET, styled(line.removePrefix("- ").trim()), 0)
                else -> ContentBlock(BlockType.PARAGRAPH, styled(line.trim()), 0)
            }
        }

        /** `**bold**` markup to [StyledText]. */
        fun styled(markup: String): StyledText {
            val sb = StringBuilder()
            val mask = ArrayList<Boolean>()
            var bold = false
            var i = 0
            while (i < markup.length) {
                if (markup.startsWith("**", i)) {
                    bold = !bold; i += 2; continue
                }
                sb.append(markup[i]); mask.add(bold); i++
            }
            return StyledText(sb.toString(), mask.toBooleanArray())
        }
    }
}
