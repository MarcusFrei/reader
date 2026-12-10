package com.example.bookreader.core.pagination

import com.example.bookreader.core.book.Block
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Раскладка-заглушка: каждая строка высотой [lineHeight], на строку приходится 50 символов. */
private class FakeLayout(override val lineCount: Int, private val lineHeight: Int = 10) : ParagraphLayout {
    override val height get() = lineCount * lineHeight
    override fun lineTop(line: Int) = line * lineHeight
    override fun lineBottom(line: Int) = (line + 1) * lineHeight
    override fun charOffset(line: Int) = line * 50
}

class PageSplitterTest {
    private val config = PaginationConfig(pageHeight = 100f, headingTop = 10f, headingBottom = 10f, lineEstimate = 10f)

    private fun run(
        lines: List<Int>,
        headings: Set<Int> = emptySet(),
        chapterStarts: Set<Int> = headings,
        cfg: PaginationConfig = config
    ): List<Page> {
        val blocks = lines.mapIndexed { i, _ -> Block("block $i", heading = i in headings) }
        val ranges = ChapterRanges.from(chapterStarts, blocks.size)
        return paginateAll(blocks, ranges, cfg, LayoutProvider { FakeLayout(lines[it]) })
    }

    private fun Page.lineCounts() = items.map { it.endLine - it.startLine }

    private fun Page.usedHeight(lines: List<Int>) = items.sumOf { item ->
        if (item.heading) 10 else (item.endLine - item.startLine) * 10
    }

    // ───────── базовые инварианты ─────────

    @Test fun `short paragraphs fill pages without splitting`() {
        val pages = run(List(9) { 3 }) // 27 строк по 10 = 270 → 3 страницы: по 3 абзаца (90 ≤ 100)
        assertEquals(listOf(3, 3, 3), pages.map { it.items.size })
        pages.forEach { page -> page.items.forEach { assertEquals(0, it.startLine); assertEquals(3, it.endLine) } }
    }

    @Test fun `every line of the book appears exactly once, in order, and no page overflows`() {
        val lines = listOf(4, 25, 1, 13, 2, 40, 7, 11, 3, 10, 9, 1, 2, 5)
        val pages = run(lines)
        val placed = HashMap<Int, Int>()
        var lastBlock = -1
        var lastLine = -1
        for (page in pages) {
            assertTrue("page overflows", page.usedHeight(lines) <= 100)
            for (item in page.items) {
                placed[item.block] = (placed[item.block] ?: 0) + (item.endLine - item.startLine)
                assertTrue("order", item.block > lastBlock || (item.block == lastBlock && item.startLine == lastLine))
                lastBlock = item.block
                lastLine = item.endLine
            }
        }
        lines.forEachIndexed { i, n -> assertEquals("block $i", n, placed[i]) }
    }

    @Test fun `items on a page are stacked top to bottom`() {
        val pages = run(listOf(3, 4, 2))
        val items = pages.single().items
        assertEquals(listOf(0f, 30f, 70f), items.map { it.y })
    }

    @Test fun `charStart is the offset of the first line of the piece`() {
        val pages = run(listOf(25)) // 25 строк, 10 на страницу
        assertEquals(listOf(0, 500, 1000), pages.map { it.items[0].charStart }.map { it })
    }

    // ───────── сироты и вдовы ─────────

    @Test fun `an orphan line is never left at the bottom of a page`() {
        // 9 строк занято, потом абзац из 5 строк: помещается 1 → переносим абзац целиком
        val pages = run(listOf(9, 5))
        assertEquals(listOf(9), pages[0].lineCounts())
        assertEquals(listOf(5), pages[1].lineCounts())
    }

    @Test fun `a widow line is never left alone at the top of a page`() {
        // 11 строк на пустой странице: помещается 10, остаётся 1 → кладём 9, чтобы на следующей было 2
        val pages = run(listOf(11))
        assertEquals(listOf(9), pages[0].lineCounts())
        assertEquals(listOf(2), pages[1].lineCounts())
    }

    @Test fun `no piece of a split paragraph is a single line when it can be avoided`() {
        for (n in 4..60) {
            val pages = run(listOf(n))
            val pieces = pages.flatMap { it.lineCounts() }
            assertEquals("lines for n=$n", n, pieces.sum())
            if (pages.size > 1) assertTrue("single-line piece for n=$n: $pieces", pieces.none { it == 1 })
        }
    }

    @Test fun `linesToTake decisions`() {
        assertEquals(5, linesToTake(line = 0, total = 5, fit = 5, pageHasContent = true))   // всё помещается
        assertEquals(0, linesToTake(0, 5, 1, pageHasContent = true))                         // сирота → на новую страницу
        assertEquals(1, linesToTake(0, 5, 1, pageHasContent = false))                        // страница пуста → берём, что есть
        assertEquals(2, linesToTake(0, 12, 2, pageHasContent = false))
        assertEquals(9, linesToTake(0, 11, 10, pageHasContent = false))                      // вдова → 9
        assertEquals(0, linesToTake(0, 3, 2, pageHasContent = true))                         // не можем избежать вдовы → целиком дальше
        assertEquals(2, linesToTake(0, 3, 2, pageHasContent = false))                        // на пустой странице деваться некуда
        assertEquals(1, linesToTake(5, 10, 1, pageHasContent = true))                        // продолжение: одной строки достаточно
        assertEquals(1, linesToTake(0, 1, 0, pageHasContent = false))                        // защита от зацикливания
    }

    // ───────── заголовки и главы ─────────

    @Test fun `a chapter heading starts a new page`() {
        val pages = run(listOf(1, 3, 1, 3), headings = setOf(2))
        assertEquals(listOf(0, 1), pages[0].items.map { it.block })
        assertEquals(listOf(2, 3), pages[1].items.map { it.block })
        assertTrue(pages[1].items[0].heading)
        assertEquals(0f, pages[1].items[0].y)
    }

    @Test fun `a heading that is not a chapter start continues on the same page when it fits`() {
        val pages = run(listOf(2, 1, 2), headings = setOf(1), chapterStarts = emptySet())
        assertEquals(1, pages.size)
        // верхний отступ заголовка применяется: 20 (абзац) + 10 (отступ) = 30
        assertEquals(30f, pages[0].items[1].y)
    }

    @Test fun `a heading is not left alone at the bottom of a page`() {
        // 7 строк = 70, заголовок 1 строка + отступы + 2 строки следующего абзаца уже не помещаются
        val pages = run(listOf(7, 1, 5), headings = setOf(1), chapterStarts = emptySet())
        assertEquals(listOf(0), pages[0].items.map { it.block })
        assertEquals(listOf(1, 2), pages[1].items.map { it.block })
        assertEquals(0f, pages[1].items[0].y)
    }

    @Test fun `heading at the very beginning has no top margin`() {
        val pages = run(listOf(1, 2), headings = setOf(0))
        assertEquals(0f, pages[0].items[0].y)
    }

    // ───────── прочее ─────────

    @Test fun `empty book gives no pages`() {
        assertTrue(run(emptyList()).isEmpty())
    }

    @Test fun `a single line taller than the page is still placed and pagination terminates`() {
        val tiny = PaginationConfig(pageHeight = 5f, headingTop = 1f, headingBottom = 1f, lineEstimate = 1f)
        val pages = run(listOf(3, 2), cfg = tiny)
        assertEquals(5, pages.sumOf { it.lineCounts().sum() })
    }

    @Test fun `checkpoint is called with growing progress and can cancel the work`() {
        val blocks = List(200) { Block("b$it") }
        val seen = ArrayList<Float>()
        paginate(blocks, blocks.indices, config, LayoutProvider { FakeLayout(1) }) { seen += it }
        assertTrue(seen.size >= 3)
        assertEquals(seen.sorted(), seen)

        try {
            paginate(blocks, blocks.indices, config, LayoutProvider { FakeLayout(1) }) { throw IllegalStateException("cancelled") }
            fail("must propagate cancellation")
        } catch (e: IllegalStateException) {
            assertEquals("cancelled", e.message)
        }
    }

    @Test fun `pagination is deterministic`() {
        val lines = List(50) { (it * 7) % 13 + 1 }
        fun signature(p: List<Page>) = p.map { page -> page.items.map { "${it.block}:${it.startLine}-${it.endLine}@${it.y}" } }
        assertEquals(signature(run(lines)), signature(run(lines)))
    }

    // ───────── поиск страницы ─────────

    @Test fun `findPage locates the page for a position and handles boundaries`() {
        val pages = run(listOf(25, 3, 30)) // блок 0 → страницы 0..2, потом остальное
        // Начало блока 0 — страница 0
        assertEquals(0, findPage(pages, 0, 0))
        // Символ 500 блока 0 — начало второй страницы
        assertEquals(1, findPage(pages, 0, 500))
        // Символ 499 всё ещё на первой странице
        assertEquals(0, findPage(pages, 0, 499))
        // Позиция внутри блока, который начинается на странице
        val idx = pages.indexOfFirst { p -> p.items.any { it.block == 2 } }
        assertEquals(idx, findPage(pages, 2, 0))
        // За пределами — последняя страница; до начала — первая
        assertEquals(pages.lastIndex, findPage(pages, 99, 0))
        assertEquals(0, findPage(pages, -1, 0))
    }
}
