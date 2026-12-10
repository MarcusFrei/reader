package com.example.bookreader.core.pagination

/**
 * «Окно» уже сверстанных страниц: подряд идущие главы [firstChapter]..[lastChapter].
 * Окно растёт в обе стороны по мере вёрстки глав в фоне; индексы страниц внутри окна идут подряд.
 * Неизменяемо: добавление главы возвращает новое окно.
 */
class PageWindow private constructor(
    private val ranges: ChapterRanges,
    val firstChapter: Int,
    val lastChapter: Int,
    val pages: List<Page>,
    private val chapterStartIndex: IntArray // индекс страницы, с которой начинается глава; в конце — pages.size
) {
    /** Окно покрывает всю книгу: номера страниц и их общее число теперь точные. */
    val isComplete: Boolean get() = firstChapter == 0 && lastChapter == ranges.count - 1

    val size: Int get() = pages.size

    fun containsChapter(chapter: Int): Boolean = chapter in firstChapter..lastChapter

    fun containsBlock(block: Int): Boolean = containsChapter(ranges.chapterOfBlock(block))

    /** Индекс первой страницы главы. Глава должна быть в окне. */
    fun indexOfChapter(chapter: Int): Int {
        require(containsChapter(chapter)) { "Глава $chapter вне окна $firstChapter..$lastChapter" }
        return chapterStartIndex[chapter - firstChapter]
    }

    /** Страница, на которой находится место (блок, символ). */
    fun findPage(block: Int, char: Int): Int = com.example.bookreader.core.pagination.findPage(pages, block, char)

    /** Добавляет в конец следующую по порядку главу. */
    fun appended(chapterPages: List<Page>): PageWindow {
        require(lastChapter + 1 < ranges.count) { "Следующей главы нет" }
        val starts = chapterStartIndex.copyOf(chapterStartIndex.size + 1)
        starts[starts.size - 1] = pages.size + chapterPages.size
        return PageWindow(ranges, firstChapter, lastChapter + 1, pages + chapterPages, starts)
    }

    /** Добавляет в начало предыдущую по порядку главу; индексы всех страниц окна сдвигаются на её длину. */
    fun prepended(chapterPages: List<Page>): PageWindow {
        require(firstChapter > 0) { "Предыдущей главы нет" }
        val shift = chapterPages.size
        val starts = IntArray(chapterStartIndex.size + 1)
        starts[0] = 0
        for (i in chapterStartIndex.indices) starts[i + 1] = chapterStartIndex[i] + shift
        return PageWindow(ranges, firstChapter - 1, lastChapter, chapterPages + pages, starts)
    }

    companion object {
        fun single(ranges: ChapterRanges, chapter: Int, chapterPages: List<Page>): PageWindow =
            PageWindow(ranges, chapter, chapter, chapterPages, intArrayOf(0, chapterPages.size))
    }
}
