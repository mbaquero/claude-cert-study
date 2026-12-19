package com.mbaquero.claudecert.parser

/** Text with bold spans; used to keep highlighted key concepts from the source. */
class StyledText(val text: String, val boldMask: BooleanArray) {
    init {
        require(text.length == boldMask.size)
    }

    fun boldRanges(): List<IntRange> {
        val out = ArrayList<IntRange>()
        var start = -1
        for (i in boldMask.indices) {
            if (boldMask[i] && start < 0) start = i
            if (!boldMask[i] && start >= 0) {
                out += start until i; start = -1
            }
        }
        if (start >= 0) out += start until boldMask.size
        return out
    }

    /** Serialized as "start-end,start-end" (end exclusive). */
    fun encodeBold(): String = boldRanges().joinToString(",") { "${it.first}-${it.last + 1}" }

    operator fun plus(other: StyledText): StyledText =
        StyledText(text + other.text, boldMask + other.boldMask)

    fun joinWith(other: StyledText, separator: String = " "): StyledText {
        if (text.isEmpty()) return other
        if (other.text.isEmpty()) return this
        val needsSep = !text.endsWith(" ") && !text.endsWith("-") && !other.text.startsWith(" ")
        val sep = if (needsSep) separator else ""
        // A separator inherits bold only if both sides are bold.
        val sepBold = BooleanArray(sep.length) { boldMask.lastOrNull() == true && other.boldMask.firstOrNull() == true }
        return StyledText(text + sep + other.text, boldMask + sepBold + other.boldMask)
    }

    companion object {
        fun plain(text: String) = StyledText(text, BooleanArray(text.length))

        fun decodeBold(text: String, encoded: String?): List<IntRange> {
            if (encoded.isNullOrBlank()) return emptyList()
            return encoded.split(',').mapNotNull { part ->
                val (a, b) = part.split('-').map { it.toIntOrNull() ?: return@mapNotNull null }
                val s = a.coerceIn(0, text.length)
                val e = b.coerceIn(s, text.length)
                if (e > s) s until e else null
            }
        }
    }
}
