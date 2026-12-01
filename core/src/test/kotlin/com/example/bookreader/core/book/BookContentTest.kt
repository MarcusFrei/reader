package com.example.bookreader.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookContentTest {
    private val content = BookContent(
        blocks = listOf(Block("Глава 1", true), Block("one two three"), Block("four five"), Block("six")),
        chapters = listOf(ChapterRef("Глава 1", 0), ChapterRef("Глава 2", 3))
    )

    @Test fun `remaining words counts from the given block`() {
        assertEquals(2 + 3 + 2 + 1, content.remainingWords(0)) // «Глава 1» — два слова
        assertEquals(2 + 1, content.remainingWords(2))
        assertEquals(0, content.remainingWords(4))
        assertEquals(0, content.remainingWords(100))
        assertEquals(content.remainingWords(0), content.remainingWords(-5))
    }

    @Test fun `chapterAt returns the chapter containing the block`() {
        assertEquals("Глава 1", content.chapterAt(0)?.title)
        assertEquals("Глава 1", content.chapterAt(2)?.title)
        assertEquals("Глава 2", content.chapterAt(3)?.title)
        assertNull(BookContent(emptyList(), emptyList()).chapterAt(0))
    }
}
