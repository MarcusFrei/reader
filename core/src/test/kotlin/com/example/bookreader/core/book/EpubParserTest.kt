package com.example.bookreader.core.book

import com.example.bookreader.core.book.parser.EpubParser
import com.example.bookreader.core.testing.TestSupport
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EpubParserTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun epub(withCover: Boolean = true) = TestSupport.epub(tmp.newFile("b.epub"), withCover)

    @Test fun `reads title, joined authors and cover`() {
        val meta = EpubParser.readMeta(epub(), "fallback")
        assertEquals("Тестовая книга", meta.title)
        assertEquals("Автор Один, Автор Два", meta.author)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5), meta.cover)
    }

    @Test fun `book without cover meta has no cover`() {
        assertNull(EpubParser.readMeta(epub(withCover = false), "x").cover)
    }

    @Test fun `content follows the spine, decodes url-encoded paths and skips empty chapters`() {
        val c = EpubParser.readContent(epub(), "x")
        assertEquals(
            listOf(
                "Первая глава", "Абзац один.", "Абзац два",
                "Вторая глава", "Текст прямо в div", "Абзац внутри div", "пункт списка"
            ),
            c.blocks.map { it.text }
        )
        assertEquals(listOf("Первая глава", "Вторая глава"), c.chapters.map { it.title })
        assertEquals(listOf(0, 3), c.chapters.map { it.blockIndex })
    }

    @Test fun `normalizePath resolves dots and cannot escape the archive root`() {
        assertEquals("a/c.xhtml", EpubParser.normalizePath("a/b/../c.xhtml"))
        assertEquals("a/b.xhtml", EpubParser.normalizePath("./a//b.xhtml"))
        assertEquals("etc/passwd", EpubParser.normalizePath("../../etc/passwd"))
    }

    @Test fun `broken epub gives a readable error`() {
        val notEpub = TestSupport.zip(tmp.newFile("x.epub"), mapOf("hello.txt" to TestSupport.text("hi")))
        assertThrows(IllegalStateException::class.java) { EpubParser.readContent(notEpub, "x") }
    }
}
