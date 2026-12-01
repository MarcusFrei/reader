package com.example.bookreader.core.book

import com.example.bookreader.core.book.parser.TxtDecoder
import com.example.bookreader.core.book.parser.TxtParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TxtParserTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun parse(bytes: ByteArray, title: String = "Книга"): BookContent {
        val f = tmp.newFile().apply { writeBytes(bytes) }
        return TxtParser.readContent(f, title)
    }

    @Test fun `decodes utf8, bom, utf16 and windows-1251`() {
        val text = "Привет, мир! Hello"
        assertEquals(text, TxtDecoder.decode(text.toByteArray(Charsets.UTF_8)))
        assertEquals(text, TxtDecoder.decode(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + text.toByteArray()))
        assertEquals(text, TxtDecoder.decode(byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + text.toByteArray(Charsets.UTF_16LE)))
        assertEquals(text, TxtDecoder.decode(byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + text.toByteArray(Charsets.UTF_16BE)))
        assertEquals(text, TxtDecoder.decode(text.toByteArray(charset("windows-1251"))))
    }

    @Test fun `each line is a paragraph when there are no blank lines`() {
        val c = parse("первая строка\nвторая строка\nтретья".toByteArray())
        assertEquals(listOf("первая строка", "вторая строка", "третья"), c.blocks.map { it.text })
    }

    @Test fun `blank lines separate paragraphs and inner lines are joined`() {
        val text = "строка один\nстрока два\n\nвторой абзац\nпродолжение\n\nтретий"
        val c = parse(text.toByteArray())
        assertEquals(listOf("строка один строка два", "второй абзац продолжение", "третий"), c.blocks.map { it.text })
    }

    @Test fun `chapter headings are detected and listed in the table of contents`() {
        val longLine = "Часть " + "очень ".repeat(20) + "длинная строка, а не заголовок"
        val text = "Глава 1\nтекст\nГлава 2. Продолжение\nещё текст\n$longLine"
        val c = parse(text.toByteArray())
        assertEquals(listOf("Глава 1", "Глава 2. Продолжение"), c.blocks.filter { it.heading }.map { it.text })
        assertEquals(listOf("Глава 1", "Глава 2. Продолжение"), c.chapters.map { it.title })
        assertEquals(0, c.chapters.first().blockIndex)
        assertFalse(c.blocks.last().heading)
    }

    @Test fun `a synthetic first chapter is added when text starts without heading`() {
        val c = parse("просто текст\nещё текст\nГлава 2\nконец".toByteArray(), title = "Моя книга")
        assertEquals("Моя книга", c.chapters.first().title)
        assertEquals(0, c.chapters.first().blockIndex)
        assertTrue(c.chapters.size == 2)
    }

    @Test fun `empty file gives empty content`() {
        val c = parse(ByteArray(0))
        assertTrue(c.isEmpty)
        assertFalse(c.blocks.any { it.text.isBlank() })
    }
}
