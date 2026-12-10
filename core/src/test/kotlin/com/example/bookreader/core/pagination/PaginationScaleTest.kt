package com.example.bookreader.core.pagination

import com.example.bookreader.core.book.Block
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/** Большая книга (~5000 страниц): вёрстка по главам и рост окна должны оставаться быстрыми. */
class PaginationScaleTest {
    private class Lines(override val lineCount: Int) : ParagraphLayout {
        override val height get() = lineCount * 10
        override fun lineTop(line: Int) = line * 10
        override fun lineBottom(line: Int) = (line + 1) * 10
        override fun charOffset(line: Int) = line * 50
    }

    private val config = PaginationConfig(pageHeight = 250f, headingTop = 14f, headingBottom = 18f, lineEstimate = 12f)

    @Test fun `window growth over thousands of chapters stays fast and correct`() {
        val random = Random(1)
        val blockCount = 25_000
        val lines = IntArray(blockCount) { random.nextInt(9) + 2 }
        val blocks = List(blockCount) { Block("b$it", heading = it % 40 == 0) }
        val ranges = ChapterRanges.from((0 until blockCount step 12).toList(), blockCount) // ~2100 глав
        val layouts = LayoutProvider { Lines(lines[it]) }

        val started = System.nanoTime()
        val perChapter = Array(ranges.count) { paginate(blocks, ranges.rangeOf(it), config, layouts) }
        val paginated = System.nanoTime()

        // окно растёт от середины книги, вперёд охотнее, чем назад — как в приложении
        var window = PageWindow.single(ranges, ranges.count / 2, perChapter[ranges.count / 2])
        while (!window.isComplete) {
            window = if (window.lastChapter + 1 < ranges.count && (window.firstChapter == 0 || random.nextInt(3) != 0))
                window.appended(perChapter[window.lastChapter + 1])
            else window.prepended(perChapter[window.firstChapter - 1])
        }
        val merged = System.nanoTime()

        val expectedPages = perChapter.sumOf { it.size }
        assertEquals(expectedPages, window.size)
        assertTrue("должно быть порядка тысяч страниц, получилось ${window.size}", window.size > 3000)
        val paginateMs = (paginated - started) / 1_000_000
        val mergeMs = (merged - paginated) / 1_000_000
        println("pages=${window.size} chapters=${ranges.count} paginate=${paginateMs}ms merge=${mergeMs}ms")
        assertTrue("слияние окна слишком медленное: $mergeMs мс", mergeMs < 5_000)
        assertTrue("вёрстка слишком медленная: $paginateMs мс", paginateMs < 10_000)

        // поиск места в большом окне
        val probe = window.findPage(blockCount / 2, 0)
        assertTrue(window.pages[probe].firstBlock <= blockCount / 2)
    }
}
