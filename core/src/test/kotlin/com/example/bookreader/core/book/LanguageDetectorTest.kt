package com.example.bookreader.core.book

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {
    private fun content(vararg texts: String) = BookContent(texts.map { Block(it) }, emptyList())

    @Test fun `cyrillic majority gives ru`() = assertEquals("ru", LanguageDetector.detect(content("Это русский текст с одним word")))
    @Test fun `latin majority gives en`() = assertEquals("en", LanguageDetector.detect(content("This is English text и слово")))
    @Test fun `empty book defaults to en`() = assertEquals("en", LanguageDetector.detect(content()))
    @Test fun `only the beginning of the book is sampled`() {
        val ru = Array(40) { "Русский текст" }
        assertEquals("ru", LanguageDetector.detect(content(*ru, *Array(500) { "English English English English" })))
    }
}
