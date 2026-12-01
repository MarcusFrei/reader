package com.example.bookreader.core.book

import com.example.bookreader.core.book.parser.Fb2Parser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.Base64

class Fb2ParserTest {
    @get:Rule val tmp = TemporaryFolder()

    private val coverBytes = byteArrayOf(10, 20, 30, 40, 50, 60, 70)

    private fun fb2(encoding: String = "utf-8", cover: Boolean = true): String {
        val b64 = Base64.getMimeEncoder(8, "\n".toByteArray()).encodeToString(coverBytes)
        return """<?xml version="1.0" encoding="$encoding"?>
<FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0" xmlns:l="http://www.w3.org/1999/xlink">
 <description><title-info>
   <author><first-name>Лев</first-name><middle-name>Николаевич</middle-name><last-name>Толстой</last-name></author>
   <author><first-name>Соавтор</first-name></author>
   <book-title>Война и мир</book-title>
   ${if (cover) "<coverpage><image l:href=\"#cover.jpg\"/></coverpage>" else ""}
 </title-info></description>
 <body>
  <title><p>Война и мир</p></title>
  <section><title><p>Том 1</p></title>
    <epigraph><p>Эпиграф</p></epigraph>
    <p>Первый абзац.</p><empty-line/><p>Второй   абзац.</p>
    <section><title><p>Глава I</p></title><p>Текст главы.</p></section>
  </section>
 </body>
 <body name="notes"><section><p>Сноска, её в тексте быть не должно</p></section></body>
 <binary id="cover.jpg" content-type="image/jpeg">$b64</binary>
</FictionBook>"""
    }

    private fun file(text: String, charset: String = "utf-8") =
        tmp.newFile().apply { writeBytes(text.toByteArray(charset(charset))) }

    @Test fun `reads title, authors and cover`() {
        val meta = Fb2Parser.readMeta(file(fb2()), "fallback")
        assertEquals("Война и мир", meta.title)
        assertEquals("Лев Николаевич Толстой, Соавтор", meta.author)
        assertArrayEquals(coverBytes, meta.cover)
    }

    @Test fun `missing cover gives null and missing title uses the fallback`() {
        val meta = Fb2Parser.readMeta(file(fb2(cover = false)), "fallback")
        assertNull(meta.cover)
        val bare = file("""<?xml version="1.0"?><FictionBook><description><title-info/></description><body><p>x</p></body></FictionBook>""")
        assertEquals("fallback", Fb2Parser.readMeta(bare, "fallback").title)
    }

    @Test fun `content has sections, titles, paragraphs and skips notes`() {
        val c = Fb2Parser.readContent(file(fb2()), "fallback")
        assertEquals(
            listOf("Война и мир", "Том 1", "Эпиграф", "Первый абзац.", "Второй абзац.", "Глава I", "Текст главы."),
            c.blocks.map { it.text }
        )
        assertEquals(listOf(true, true, false, false, false, true, false), c.blocks.map { it.heading })
        // оглавление: синтетическая глава в начале + две секции с заголовками
        assertEquals(listOf("fallback", "Том 1", "Глава I"), c.chapters.map { it.title })
        assertEquals(0, c.chapters.first().blockIndex)
    }

    @Test fun `windows-1251 encoded file is read through the xml declaration`() {
        val f = file(fb2(encoding = "windows-1251"), charset = "windows-1251")
        val meta = Fb2Parser.readMeta(f, "x")
        assertEquals("Война и мир", meta.title)
        assertEquals("Первый абзац.", Fb2Parser.readContent(f, "x").blocks.first { it.text.startsWith("Первый") }.text)
    }
}
