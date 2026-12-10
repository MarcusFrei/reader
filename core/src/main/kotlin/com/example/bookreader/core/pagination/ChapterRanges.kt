package com.example.bookreader.core.pagination

/**
 * Разбиение книги на главы по блокам: глава [i] занимает блоки [startOf(i), endOf(i)).
 * Начало каждой главы — начало новой страницы, поэтому главы верстаются независимо.
 */
class ChapterRanges private constructor(private val starts: IntArray, val blockCount: Int) {

    val count: Int get() = starts.size

    fun startOf(chapter: Int): Int = starts[chapter]

    fun endOf(chapter: Int): Int = if (chapter + 1 < starts.size) starts[chapter + 1] else blockCount

    fun rangeOf(chapter: Int): IntRange = startOf(chapter) until endOf(chapter)

    /** Номер главы, которой принадлежит блок (блоки вне книги прижимаются к ближайшей главе). */
    fun chapterOfBlock(block: Int): Int {
        if (starts.isEmpty()) return 0
        var lo = 0
        var hi = starts.size - 1
        var answer = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (starts[mid] <= block) {
                answer = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return answer
    }

    companion object {
        /** Начала глав приводятся к порядку, дубликаты и выходящие за книгу значения отбрасываются, блок 0 — всегда начало. */
        fun from(chapterStarts: Collection<Int>, blockCount: Int): ChapterRanges {
            if (blockCount <= 0) return ChapterRanges(IntArray(0), 0)
            val starts = (chapterStarts + 0).filter { it in 0 until blockCount }.toSortedSet().toIntArray()
            return ChapterRanges(starts, blockCount)
        }
    }
}
