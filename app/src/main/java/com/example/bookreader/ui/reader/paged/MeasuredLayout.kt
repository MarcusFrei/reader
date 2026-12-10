package com.example.bookreader.ui.reader.paged

import com.example.bookreader.core.pagination.ParagraphLayout

/**
 * Лёгкий «слепок» раскладки абзаца: только числа, нужные для разбиения на страницы.
 * Тяжёлый StaticLayout после замера можно выбросить — для 25 тысяч абзацев это сотни мегабайт.
 */
class MeasuredLayout private constructor(
    private val tops: IntArray,    // tops[i] — верх строки i; tops[lineCount] — полная высота
    private val offsets: IntArray  // offsets[i] — смещение первого символа строки i
) : ParagraphLayout {
    override val lineCount: Int get() = offsets.size
    override val height: Int get() = tops[offsets.size]
    override fun lineTop(line: Int): Int = tops[line]
    override fun lineBottom(line: Int): Int = tops[line + 1]
    override fun charOffset(line: Int): Int = offsets[line]

    companion object {
        fun of(built: BuiltLayout): MeasuredLayout {
            val lines = built.lineCount
            return MeasuredLayout(
                tops = IntArray(lines + 1) { built.lineTop(it) },
                offsets = IntArray(lines) { built.charOffset(it) }
            )
        }
    }
}
