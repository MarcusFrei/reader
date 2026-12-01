package com.example.bookreader.core.book.parser

import java.io.ByteArrayOutputStream

private val WHITESPACE = Regex("\\s+")

/** Схлопывает пробелы (включая неразрывные) и обрезает края. */
fun String.cleanText(): String = replace('\u00a0', ' ').replace(WHITESPACE, " ").trim()

/** Декодер процентного кодирования URL (UTF-8). Знак «+» остаётся плюсом. */
object PercentDecoder {
    fun decode(s: String): String {
        if (s.indexOf('%') < 0) return s
        val out = ByteArrayOutputStream(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length && hex(s[i + 1]) >= 0 && hex(s[i + 2]) >= 0) {
                out.write(hex(s[i + 1]) * 16 + hex(s[i + 2]))
                i += 3
            } else {
                val cp = s.codePointAt(i)
                out.write(String(Character.toChars(cp)).toByteArray(Charsets.UTF_8))
                i += Character.charCount(cp)
            }
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    private fun hex(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }
}

/**
 * Терпимый к переводам строк и мусору Base64-декодер.
 * Свой, потому что java.util.Base64 появился только в Android 8, а minSdk приложения — 24.
 */
object Base64Decoder {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun decode(input: CharSequence): ByteArray {
        val out = ByteArrayOutputStream(input.length * 3 / 4)
        var buffer = 0
        var bits = 0
        for (c in input) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) continue // пробелы, переводы строк, «=»
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        return out.toByteArray()
    }
}
