package com.example.bookreader.core.archive

import com.example.bookreader.core.book.BookFormat
import com.example.bookreader.core.book.parser.BookParsers
import com.example.bookreader.core.testing.TestSupport
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ArchivesTest {
    @get:Rule val tmp = TemporaryFolder()

    private val out get() = tmp.newFolder()

    private fun extract(kind: ArchiveKind, f: File, policy: ExtractionPolicy = ExtractionPolicy()) =
        Archives.extractBooks(kind, f, out, policy)

    private fun resource(name: String) = TestSupport.resource("archives/$name", tmp.newFolder())

    // ───────── определение типа ─────────

    @Test fun `detect recognises archives by signature`() {
        val zip = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0, 0, 0, 0)
        assertEquals(ArchiveKind.ZIP, Archives.detect(zip, 8, "zip"))
        assertEquals(ArchiveKind.ZIP, Archives.detect(zip, 8, "", "application/zip"))
        assertEquals(ArchiveKind.SEVEN_Z, Archives.detect(byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C, 0, 0), 8, "7z"))
        assertEquals(ArchiveKind.RAR, Archives.detect("Rar!\u001a\u0007\u0000x".toByteArray(Charsets.ISO_8859_1), 8, "rar"))
    }

    @Test fun `epub and fb2 are not mistaken for zip archives`() {
        val pk = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0, 0, 0, 0)
        assertNull(Archives.detect(pk, 8, "epub", "application/zip"))
        assertNull(Archives.detect(pk, 8, "fb2"))
        assertNull(Archives.detect("plain text".toByteArray(), 10, "txt"))
        assertNull(Archives.detect(ByteArray(0), 0, "zip"))
    }

    @Test fun `looksLikeEpub finds container xml`() {
        val epub = TestSupport.epub(tmp.newFile("a.zip"))
        assertTrue(Archives.looksLikeEpub(epub))
        val plain = TestSupport.zip(tmp.newFile("b.zip"), mapOf("x.txt" to TestSupport.text("x")))
        assertFalse(Archives.looksLikeEpub(plain))
    }

    // ───────── ZIP ─────────

    @Test fun `zip - extracts only books and skips junk`() {
        val book = TestSupport.text("epub-bytes")
        val zip = TestSupport.zip(
            tmp.newFile("lib.zip"),
            linkedMapOf(
                "shelf/" to ByteArray(0),
                "shelf/Роман.epub" to book,
                "__MACOSX/shelf/._Роман.epub" to TestSupport.text("junk"),
                ".hidden.fb2" to TestSupport.text("hidden"),
                "README.txt" to TestSupport.text("readme"),
                "notes.txt" to TestSupport.text("real notes"),
                "cover.png" to TestSupport.text("png")
            )
        )
        val result = extract(ArchiveKind.ZIP, zip)
        assertEquals(listOf("Роман.epub", "notes.txt"), result.map { it.name })
        assertArrayEquals(book, result[0].file.readBytes())
        assertEquals("real notes", result[1].file.readText())
    }

    @Test fun `zip - path traversal in entry names cannot write outside the target folder`() {
        val target = tmp.newFolder()
        val zip = TestSupport.zip(tmp.newFile("evil.zip"), mapOf("../../evil.txt" to TestSupport.text("pwned")))
        val result = Archives.extractBooks(ArchiveKind.ZIP, zip, target)
        assertEquals(1, result.size)
        assertEquals(target.canonicalPath, result[0].file.parentFile.canonicalPath)
        assertFalse(File(target.parentFile.parentFile, "evil.txt").exists())
    }

    @Test fun `zip - names in cp866 still extract`() {
        val zip = TestSupport.zip(
            tmp.newFile("old.zip"),
            mapOf("книга.txt" to TestSupport.text("текст")),
            charset = charset("IBM866")
        )
        val result = extract(ArchiveKind.ZIP, zip)
        assertEquals(1, result.size)
        assertTrue(result[0].name.endsWith(".txt"))
        assertEquals("текст", result[0].file.readText())
    }

    @Test fun `zip - several books keep distinct files even with equal names`() {
        val zip = TestSupport.zip(
            tmp.newFile("dup.zip"),
            linkedMapOf("a/b.txt" to TestSupport.text("one"), "c/b.txt" to TestSupport.text("two"))
        )
        val result = extract(ArchiveKind.ZIP, zip)
        assertEquals(listOf("one", "two"), result.map { it.file.readText() })
        assertEquals(2, result.map { it.file.absolutePath }.toSet().size)
    }

    @Test fun `zip - limits are enforced and partial files are removed`() {
        val zip = TestSupport.zip(tmp.newFile("big.zip"), mapOf("big.txt" to ByteArray(5000) { 'a'.code.toByte() }))
        val target = tmp.newFolder()
        assertThrows(ArchiveException.LimitExceeded::class.java) {
            Archives.extractBooks(ArchiveKind.ZIP, zip, target, ExtractionPolicy(maxEntryBytes = 1000))
        }
        assertEquals(0, target.listFiles()!!.size)

        val many = TestSupport.zip(tmp.newFile("many.zip"), (1..5).associate { "b$it.txt" to TestSupport.text("x$it") })
        assertEquals(2, extract(ArchiveKind.ZIP, many, ExtractionPolicy(maxBooks = 2)).size)
        assertThrows(ArchiveException.LimitExceeded::class.java) {
            extract(ArchiveKind.ZIP, many, ExtractionPolicy(maxTotalBytes = 3))
        }
    }

    @Test fun `zip - a corrupted archive gives a typed error`() {
        val bad = tmp.newFile("bad.zip").apply { writeBytes(ByteArray(100) { it.toByte() }) }
        assertThrows(ArchiveException.Unreadable::class.java) { extract(ArchiveKind.ZIP, bad) }
    }

    @Test fun `zip - archive without books gives an empty list`() {
        val zip = TestSupport.zip(tmp.newFile("pics.zip"), mapOf("a.png" to TestSupport.text("x")))
        assertTrue(extract(ArchiveKind.ZIP, zip).isEmpty())
    }

    // ───────── 7z ─────────

    @Test fun `7z - extracts books from a real archive`() {
        val result = extract(ArchiveKind.SEVEN_Z, resource("books.7z"))
        assertEquals(setOf("novel.txt", "story.fb2"), result.map { it.name }.toSet())
        assertTrue(result.first { it.name == "novel.txt" }.file.readText().contains("Это тестовый роман"))
    }

    @Test fun `7z - password protected archive is reported`() {
        assertThrows(ArchiveException.PasswordProtected::class.java) {
            extract(ArchiveKind.SEVEN_Z, resource("locked.7z"))
        }
    }

    @Test fun `7z - garbage is reported as unreadable`() {
        val bad = tmp.newFile("bad.7z").apply { writeBytes(byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C) + ByteArray(60)) }
        assertThrows(ArchiveException.Unreadable::class.java) { extract(ArchiveKind.SEVEN_Z, bad) }
    }

    // ───────── RAR ─────────

    @Test fun `rar4 - extracts books from a real archive`() {
        val result = extract(ArchiveKind.RAR, resource("books_rar4.rar"))
        assertEquals(setOf("novel.txt", "story.fb2"), result.map { it.name }.toSet())
        assertTrue(result.first { it.name == "novel.txt" }.file.readText().contains("Вторая глава"))
    }

    @Test fun `rar5 - is reported as not supported`() {
        assertThrows(ArchiveException.Rar5NotSupported::class.java) {
            extract(ArchiveKind.RAR, resource("books_rar5.rar"))
        }
    }

    @Test fun `rar4 - password protected archive is reported`() {
        assertThrows(ArchiveException.PasswordProtected::class.java) {
            extract(ArchiveKind.RAR, resource("locked_rar4.rar"))
        }
    }

    @Test fun `rar - extraction limits apply to junrar writes too`() {
        assertThrows(ArchiveException.LimitExceeded::class.java) {
            extract(ArchiveKind.RAR, resource("books_rar4.rar"), ExtractionPolicy(maxEntryBytes = 10))
        }
    }

    // ───────── интеграция с парсерами ─────────

    @Test fun `books extracted from an archive can be parsed`() {
        val story = extract(ArchiveKind.SEVEN_Z, resource("books.7z")).first { it.name == "story.fb2" }
        val meta = BookParsers.readMeta(story.file, BookFormat.FB2, "x")
        assertEquals("Рассказ из архива", meta.title)
        assertEquals("Иван Тестов", meta.author)
        val novel = extract(ArchiveKind.RAR, resource("books_rar4.rar")).first { it.name == "novel.txt" }
        assertEquals(listOf("Глава 1", "Глава 2"), BookParsers.readContent(novel.file, BookFormat.TXT, "x").chapters.map { it.title })
    }
}
