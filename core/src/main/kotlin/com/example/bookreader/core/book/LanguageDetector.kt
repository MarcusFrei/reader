package com.example.bookreader.core.book

/** Определяет язык книги (для правил переносов): кириллица → «ru», иначе «en». */
object LanguageDetector {
    private const val SAMPLE_BLOCKS = 40
    private const val SAMPLE_CHARS = 200

    fun detect(content: BookContent): String {
        var cyrillic = 0
        var latin = 0
        for (block in content.blocks.take(SAMPLE_BLOCKS)) {
            for (ch in block.text.take(SAMPLE_CHARS)) {
                if (ch in '\u0400'..'\u04FF') cyrillic++ else if (ch.isLetter()) latin++
            }
        }
        return if (cyrillic > latin) "ru" else "en"
    }
}
