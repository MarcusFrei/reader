package com.example.bookreader.core.book.parser

import com.example.bookreader.core.book.Block
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.book.BookMeta
import com.example.bookreader.core.book.ChapterRef
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/** Простой текст: кодировка определяется эвристикой, главы — по словам «Глава», «Часть», «Chapter». */
object TxtParser : FormatParser {

    private val chapterTitle = Regex(
        "^(глава|часть|chapter|part|пролог|эпилог|prologue|epilogue)(\\s|\\.|:|$).*",
        RegexOption.IGNORE_CASE
    )
    private const val MAX_HEADING_LENGTH = 80

    override fun readMeta(file: File, fallbackTitle: String) = BookMeta(fallbackTitle, null, null)

    override fun readContent(file: File, fallbackTitle: String): BookContent {
        val text = TxtDecoder.decode(file.readBytes()).replace("\r\n", "\n").replace('\r', '\n')
        val blocks = ArrayList<Block>()
        val chapters = ArrayList<ChapterRef>()
        for (paragraph in splitParagraphs(text)) {
            val isHeading = paragraph.length <= MAX_HEADING_LENGTH && chapterTitle.matches(paragraph)
            if (isHeading) chapters += ChapterRef(paragraph, blocks.size)
            blocks += Block(paragraph, isHeading)
        }
        if (chapters.firstOrNull()?.blockIndex != 0) chapters.add(0, ChapterRef(fallbackTitle, 0))
        return BookContent(blocks, chapters)
    }

    /**
     * Если в тексте много пустых строк — абзацы разделены пустой строкой (строки внутри склеиваются),
     * иначе каждая непустая строка — отдельный абзац.
     */
    internal fun splitParagraphs(text: String): List<String> {
        val lines = text.split('\n')
        val blank = lines.count { it.isBlank() }
        val separatedByBlankLines = blank > (lines.size - blank) * 0.3
        val raw = if (separatedByBlankLines) {
            text.split(Regex("\n\\s*\n")).map { p -> p.lines().joinToString(" ") { it.trim() }.trim() }
        } else {
            lines.map { it.trim() }
        }
        return raw.filter { it.isNotEmpty() }
    }
}

/** UTF-8 / UTF-16 по BOM, иначе строгий UTF-8, иначе windows-1251 (частый случай для русских txt). */
object TxtDecoder {
    fun decode(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: CharacterCodingException) {
            String(bytes, charset("windows-1251"))
        }
    }
}
