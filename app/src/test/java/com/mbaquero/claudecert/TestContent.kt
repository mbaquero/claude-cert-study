package com.mbaquero.claudecert

import android.content.Context
import com.mbaquero.claudecert.data.ImportPreview
import com.mbaquero.claudecert.parser.BankQuestion
import com.mbaquero.claudecert.parser.BankTopic
import com.mbaquero.claudecert.parser.ContentBank
import com.mbaquero.claudecert.parser.ContentBankParser

/** Synthetic study material for tests only; never shipped with the app. */
object TestContent {
    const val MODULE = "Test module"
    const val EXPLANATION_T1 = "Prompt caching reuses a cached prefix of the prompt."
    const val EXPLANATION_T2 = "The Batches API trades latency for a lower price."

    fun bank(perTopic: Int = 6, variant: String = ""): ContentBank = ContentBank(
        topics = listOf(
            BankTopic(
                key = "T1", code = "1.1", module = MODULE, title = "Prompt caching basics",
                notes = listOf("## Caching the prefix", "**Prompt caching** reuses a cached prefix of the prompt.", "- Cache reads are cheap"),
            ),
            BankTopic(
                key = "T2", code = "1.2", module = MODULE, title = "Batch processing",
                notes = listOf("The **Batches API** trades latency for a lower price."),
            ),
        ),
        questions = (1..2).flatMap { t ->
            (1..perTopic).map { n ->
                BankQuestion(
                    id = "t$t-$n", topic = "T$t",
                    question = "Question $n of topic $t $variant about caching and batches",
                    options = listOf("Answer one $t$n", "Answer two $t$n", "Answer three $t$n"), answer = 1,
                    explanation = if (t == 1) EXPLANATION_T1 else EXPLANATION_T2,
                )
            }
        },
    )

    @Suppress("UNUSED_PARAMETER")
    fun preview(context: Context, perTopic: Int = 6, variant: String = "", hash: String = "hash-$variant"): ImportPreview {
        val doc = ContentBankParser(bank(perTopic, variant)).parse()
        return ImportPreview("content$variant.json", hash, doc)
    }
}
