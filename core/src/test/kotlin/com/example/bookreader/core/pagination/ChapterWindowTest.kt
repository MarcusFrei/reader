package com.example.bookreader.core.pagination

import com.example.bookreader.core.book.Block
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

private class Lines(override val lineCount: Int) : ParagraphLayout {
    override val height get() = lineCount * 10
    override fun lineTop(line: Int) = line * 10
    override fun lineBottom(line: Int) = (line + 1) * 10
    override fun charOffset(line: Int) = line * 50
}

class ChapterRangesTest {
    @Test fun `starts are sorted, deduplicated and always include block zero`() {
        val r = ChapterRanges.from(listOf(30, 10, 10, 99, -5, 20), blockCount = 40)
        assertEquals(4, r.count) // 0, 10, 20, 30 (99 и -5 вне книги)
        assertEquals(listOf(0, 10, 20, 30), (0 until r.count).map { r.startOf(it) })
        assertEquals(0 until 10, r.rangeOf(0))
        assertEquals(30 until 40, r.rangeOf(3))
    }

    @Test fun `chapterOfBlock handles boundaries and out of range blocks`() {
        val r = ChapterRanges.from(listOf(10, 20), 30)
        assertEquals(0, r.chapterOfBlock(0))
        assertEquals(0, r.chapterOfBlock(9))
        assertEquals(1, r.chapterOfBlock(10))
        assertEquals(2, r.chapterOfBlock(29))
        assertEquals(2, r.chapterOfBlock(500))
        assertEquals(0, r.chapterOfBlock(-3))
    }

    @Test fun `no chapter list still gives one chapter and an empty book gives none`() {
        assertEquals(1, ChapterRanges.from(emptyList(), 5).count)
        assertEquals(0, ChapterRanges.from(listOf(0), 0).count)
    }

    @Test fun `ranges tile the book without gaps or overlaps`() {
        val r = ChapterRanges.from(listOf(3, 7, 8), 12)
        val covered = (0 until r.count).flatMap { r.rangeOf(it).toList() }
        assertEquals((0 until 12).toList(), covered)
    }
}

class PageWindowTest {
    private val config = PaginationConfig(pageHeight = 100f, headingTop = 10f, headingBottom = 10f, lineEstimate = 10f)

    private fun book(random: Random, blockCount: Int): Triple<List<Block>, List<Int>, ChapterRanges> {
        val lines = List(blockCount) { random.nextInt(14) + 1 }
        val headings = lines.indices.filter { random.nextInt(9) == 0 }.toSet()
        val blocks = lines.indices.map { Block("b$it", heading = it in headings) }
        val starts = lines.indices.filter { random.nextInt(12) == 0 }
        return Triple(blocks, lines, ChapterRanges.from(starts, blockCount))
    }

    private fun chapterPages(blocks: List<Block>, lines: List<Int>, ranges: ChapterRanges, chapter: Int) =
        paginate(blocks, ranges.rangeOf(chapter), config, LayoutProvider { Lines(lines[it]) })

    private fun signature(pages: List<Page>) =
        pages.map { p -> p.items.map { "${it.block}:${it.startLine}-${it.endLine}@${it.y}" } }

    @Test fun `chapters paginated independently equal the whole book paginated at once`() {
        val random = Random(42)
        repeat(30) {
            val (blocks, lines, ranges) = book(random, 80)
            val whole = paginateAll(blocks, ranges, config, LayoutProvider { Lines(lines[it]) })
            val perChapter = (0 until ranges.count).flatMap { chapterPages(blocks, lines, ranges, it) }
            assertEquals(signature(whole), signature(perChapter))
        }
    }

    @Test fun `a window built from chapters in any order equals the whole book`() {
        val random = Random(7)
        repeat(30) {
            val (blocks, lines, ranges) = book(random, 90)
            val expected = paginateAll(blocks, ranges, config, LayoutProvider { Lines(lines[it]) })
            val start = random.nextInt(ranges.count)
            var window = PageWindow.single(ranges, start, chapterPages(blocks, lines, ranges, start))
            // растим окно в случайную сторону, пока не покроем книгу
            while (!window.isComplete) {
                val canLeft = window.firstChapter > 0
                val canRight = window.lastChapter < ranges.count - 1
                window = if (canLeft && (!canRight || random.nextBoolean())) {
                    window.prepended(chapterPages(blocks, lines, ranges, window.firstChapter - 1))
                } else {
                    window.appended(chapterPages(blocks, lines, ranges, window.lastChapter + 1))
                }
            }
            assertEquals(signature(expected), signature(window.pages))
        }
    }

    @Test fun `chapter start indexes stay correct while the window grows in both directions`() {
        val random = Random(3)
        val (blocks, lines, ranges) = book(random, 70)
        val start = ranges.count / 2
        var window = PageWindow.single(ranges, start, chapterPages(blocks, lines, ranges, start))
        while (!window.isComplete) {
            window = if (window.firstChapter > 0) window.prepended(chapterPages(blocks, lines, ranges, window.firstChapter - 1))
            else window.appended(chapterPages(blocks, lines, ranges, window.lastChapter + 1))
            for (chapter in window.firstChapter..window.lastChapter) {
                val index = window.indexOfChapter(chapter)
                assertEquals(ranges.startOf(chapter), window.pages[index].firstBlock)
                assertEquals(0, window.pages[index].items[0].startLine)
            }
        }
    }

    @Test fun `prepending shifts existing pages by exactly the new chapter length`() {
        val random = Random(11)
        val (blocks, lines, ranges) = book(random, 60)
        val chapter = ranges.count - 1
        if (chapter == 0) return
        val first = PageWindow.single(ranges, chapter, chapterPages(blocks, lines, ranges, chapter))
        val previous = chapterPages(blocks, lines, ranges, chapter - 1)
        val grown = first.prepended(previous)
        assertEquals(previous.size, grown.indexOfChapter(chapter))
        assertEquals(first.size + previous.size, grown.size)
        // страница, которую читали, теперь на previous.size позиций дальше
        assertEquals(first.pages[0].firstBlock, grown.pages[previous.size].firstBlock)
    }

    @Test fun `no page of any chapter overflows and every chapter starts a page`() {
        val random = Random(99)
        repeat(20) {
            val (blocks, lines, ranges) = book(random, 100)
            val pages = paginateAll(blocks, ranges, config, LayoutProvider { Lines(lines[it]) })
            val chapterStarts = (0 until ranges.count).map { ranges.startOf(it) }.toSet()
            for (page in pages) {
                assertTrue(page.items.sumOf { if (it.heading) 10 else (it.endLine - it.startLine) * 10 } <= 100 + 10 * 14)
            }
            for (start in chapterStarts) {
                assertTrue("глава с блока $start должна начинать страницу",
                    pages.any { it.items[0].block == start && it.items[0].startLine == 0 })
            }
        }
    }

    @Test fun `containment and completeness`() {
        val ranges = ChapterRanges.from(listOf(5, 10), 15)
        val lines = List(15) { 2 }
        val blocks = lines.indices.map { Block("b$it") }
        fun pages(c: Int) = paginate(blocks, ranges.rangeOf(c), config, LayoutProvider { Lines(lines[it]) })
        var w = PageWindow.single(ranges, 1, pages(1))
        assertFalse(w.isComplete)
        assertTrue(w.containsBlock(7))
        assertFalse(w.containsBlock(2))
        assertFalse(w.containsBlock(12))
        w = w.prepended(pages(0)).appended(pages(2))
        assertTrue(w.isComplete)
        assertTrue(w.containsBlock(14))
    }

    @Test fun `findPage on a window returns the page holding the position`() {
        val ranges = ChapterRanges.from(listOf(2), 4)
        val blocks = listOf(Block("a"), Block("b"), Block("c"), Block("d"))
        val lines = listOf(25, 3, 12, 2)
        fun pages(c: Int) = paginate(blocks, ranges.rangeOf(c), config, LayoutProvider { Lines(lines[it]) })
        val w = PageWindow.single(ranges, 1, pages(1)).prepended(pages(0))
        val page = w.findPage(2, 0)
        assertEquals(2, w.pages[page].firstBlock)
        assertEquals(w.indexOfChapter(1), page)
        assertEquals(1, w.findPage(0, 500)) // середина длинного первого абзаца
    }

    @Test fun `window rejects chapters that are not adjacent`() {
        val ranges = ChapterRanges.from(listOf(2), 4)
        val blocks = List(4) { Block("x$it") }
        val p = paginate(blocks, ranges.rangeOf(0), config, LayoutProvider { Lines(2) })
        val w = PageWindow.single(ranges, 0, p)
        assertThrows(IllegalArgumentException::class.java) { w.prepended(p) } // перед первой главой ничего нет
        assertThrows(IllegalArgumentException::class.java) { w.indexOfChapter(1) } // глава вне окна
        val full = w.appended(paginate(blocks, ranges.rangeOf(1), config, LayoutProvider { Lines(2) }))
        assertThrows(IllegalArgumentException::class.java) { full.appended(p) } // после последней главы ничего нет
    }
}
