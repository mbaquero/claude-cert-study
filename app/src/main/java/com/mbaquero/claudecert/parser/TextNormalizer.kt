package com.mbaquero.claudecert.parser

import java.security.MessageDigest
import java.text.Normalizer

object TextNormalizer {
    /** Lowercase, accent-free, alphanumeric-only form used for comparisons and stable keys. */
    fun comparable(s: String): String {
        val decomposed = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (c in decomposed) {
            if (Character.getType(c) == Character.NON_SPACING_MARK.toInt()) continue
            if (c.isLetterOrDigit()) sb.append(c)
        }
        return sb.toString()
    }

    /** Accent-free lowercase words, used for search and related-theory matching. */
    fun words(s: String): List<String> {
        val decomposed = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (c in decomposed) {
            if (Character.getType(c) == Character.NON_SPACING_MARK.toInt()) continue
            sb.append(if (c.isLetterOrDigit()) c else ' ')
        }
        return sb.split(' ').filter { it.isNotEmpty() }
    }

    fun foldForSearch(s: String): String = words(s).joinToString(" ")

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun sha256(s: String): String = sha256(s.toByteArray())
}
