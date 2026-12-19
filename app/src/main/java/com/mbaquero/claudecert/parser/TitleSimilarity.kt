package com.mbaquero.claudecert.parser

/** Similarity between two titles, tolerant to plural/singular and small wording changes. */
object TitleSimilarity {
    private val stop = setOf("the", "a", "an", "of", "and", "or", "to", "in", "on", "for", "with", "by", "vs")

    fun stems(s: String): Set<String> =
        TextNormalizer.words(s).filter { it !in stop && it.length > 1 }.map { if (it.length > 6) it.take(6) else it.trimEnd('s') }.toSet()

    /** Dice coefficient over word stems, in [0, 1]. */
    fun score(a: String, b: String): Double {
        val x = stems(a)
        val y = stems(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        return 2.0 * x.count { it in y } / (x.size + y.size)
    }
}
