package com.example.bookreader.core.book

import com.example.bookreader.core.book.parser.Base64Decoder
import com.example.bookreader.core.book.parser.PercentDecoder
import com.example.bookreader.core.book.parser.cleanText
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Base64

class TextCleaningTest {
    @Test fun `cleanText collapses whitespace and nbsp`() {
        assertEquals("a b c", "  a \u00a0 b\n\tc  ".cleanText())
        assertEquals("", " \u00a0 ".cleanText())
    }

    @Test fun `percent decoder handles utf8 plus and broken sequences`() {
        assertEquals("ch 1.xhtml", PercentDecoder.decode("ch%201.xhtml"))
        assertEquals("глава.xhtml", PercentDecoder.decode("%D0%B3%D0%BB%D0%B0%D0%B2%D0%B0.xhtml"))
        assertEquals("a+b", PercentDecoder.decode("a+b"))
        assertEquals("100%", PercentDecoder.decode("100%"))
        assertEquals("%zz", PercentDecoder.decode("%zz"))
        assertEquals("😀.txt", PercentDecoder.decode("😀.txt"))
    }

    @Test fun `base64 decoder matches the JDK and ignores whitespace`() {
        for (len in 0..40) {
            val bytes = ByteArray(len) { (it * 37 + len).toByte() }
            val encoded = Base64.getEncoder().encodeToString(bytes)
            assertArrayEquals("len=$len", bytes, Base64Decoder.decode(encoded))
            val wrapped = encoded.chunked(8).joinToString("\n  ")
            assertArrayEquals("wrapped len=$len", bytes, Base64Decoder.decode(wrapped))
        }
    }
}
