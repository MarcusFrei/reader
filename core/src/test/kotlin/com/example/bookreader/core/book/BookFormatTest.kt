package com.example.bookreader.core.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFormatTest {
    @Test fun `detects by extension case-insensitively`() {
        assertEquals(BookFormat.EPUB, BookFormat.detect("Book.EPUB"))
        assertEquals(BookFormat.FB2, BookFormat.detect("a.b.fb2"))
        assertEquals(BookFormat.TXT, BookFormat.detect("note.txt"))
        assertNull(BookFormat.detect("archive.zip"))
        assertNull(BookFormat.detect("noextension"))
    }

    @Test fun `falls back to mime type when there is no extension`() {
        assertEquals(BookFormat.EPUB, BookFormat.detect("download", "application/epub+zip"))
        assertEquals(BookFormat.FB2, BookFormat.detect("download", "application/x-fictionbook+xml"))
        assertEquals(BookFormat.TXT, BookFormat.detect("download", "text/plain"))
    }

    @Test fun `pdf is recognised separately`() {
        assertTrue(BookFormat.isPdf("x.pdf"))
        assertTrue(BookFormat.isPdf("x", "application/pdf"))
        assertFalse(BookFormat.isPdf("x.epub"))
    }

    @Test fun `format ids round trip`() {
        for (f in BookFormat.entries) assertEquals(f, BookFormat.fromId(f.id))
        assertNull(BookFormat.fromId("pdf"))
    }

    @Test fun `status only moves forward automatically`() {
        val s = ReadingStatus
        assertEquals(ReadingStatus.NEW, s.afterReading(ReadingStatus.NEW, 0f, hasMoved = false))
        assertEquals(ReadingStatus.READING, s.afterReading(ReadingStatus.NEW, 0.1f, hasMoved = true))
        assertEquals(ReadingStatus.FINISHED, s.afterReading(ReadingStatus.READING, 0.99f, hasMoved = true))
        assertEquals(ReadingStatus.FINISHED, s.afterReading(ReadingStatus.FINISHED, 0.2f, hasMoved = true))
        assertEquals(ReadingStatus.NEW, ReadingStatus.fromId("garbage"))
    }
}
