package com.example.bookreader.core.pagination

import com.example.bookreader.core.book.Block

/** Раскладка одного блока текста: сколько в нём строк и где они находятся по вертикали. */
interface ParagraphLayout {
    val lineCount: Int
    val height: Int
    fun lineTop(line: Int): Int
    fun lineBottom(line: Int): Int

    /** Смещение (в символах исходного текста блока) начала строки. */
    fun charOffset(line: Int): Int
}

/** Поставщик раскладок. На Android — StaticLayout, в тестах — заглушка. */
fun interface LayoutProvider {
    fun layoutFor(block: Int): ParagraphLayout
}

class PaginationConfig(
    val pageHeight: Float,
    val headingTop: Float,
    val headingBottom: Float,
    /** Грубая высота строки: нужна, чтобы заголовок не оставался один внизу страницы. */
    val lineEstimate: Float
)

/** Кусок блока на странице: строки [startLine, endLine) блока [block], сдвинутые на [y]. */
class PageItem(
    val block: Int,
    val startLine: Int,
    val endLine: Int,
    val y: Float,
    val charStart: Int,
    val heading: Boolean
)

class Page(val items: List<PageItem>) {
    val firstBlock: Int get() = items[0].block
    val firstChar: Int get() = items[0].charStart
}

/**
 * Разбивает на страницы блоки диапазона [range] (обычно — одна глава). Диапазон всегда начинается с новой страницы.
 * Правила вёрстки:
 *  - строки никогда не режутся пополам;
 *  - у абзаца не остаётся одиночных строк в начале/конце страницы (сироты и вдовы);
 *  - заголовок не остаётся один внизу страницы.
 *
 * Так как каждая глава начинается с новой страницы, главы верстаются независимо друг от друга —
 * это позволяет показать нужное место книги сразу и верстать остальное в фоне и параллельно.
 *
 * @param checkpoint вызывается периодически с долей выполненной работы; может бросить исключение для отмены.
 */
fun paginate(
    blocks: List<Block>,
    range: IntRange,
    config: PaginationConfig,
    layouts: LayoutProvider,
    checkpoint: (Float) -> Unit = {}
): List<Page> {
    val builder = PageBuilder(config)
    val size = (range.last - range.first + 1).coerceAtLeast(1)
    for (i in range) {
        if (((i - range.first) and CHECKPOINT_MASK) == 0) checkpoint((i - range.first).toFloat() / size)
        val layout = layouts.layoutFor(i)
        if (blocks[i].heading) builder.placeHeading(i, layout) else builder.placeParagraph(i, layout)
    }
    return builder.finish()
}

/** Вся книга подряд: главы верстаются по очереди (эталон для проверки независимой вёрстки глав). */
fun paginateAll(
    blocks: List<Block>,
    ranges: ChapterRanges,
    config: PaginationConfig,
    layouts: LayoutProvider,
    checkpoint: (Float) -> Unit = {}
): List<Page> = (0 until ranges.count).flatMap { chapter ->
    paginate(blocks, ranges.rangeOf(chapter), config, layouts, checkpoint)
}

private const val CHECKPOINT_MASK = 63

/**
 * Сколько строк абзаца положить на текущую страницу.
 * @param line с какой строки начинаем, @param total сколько всего строк, @param fit сколько строк помещается
 * @return 0 — перенести абзац на новую страницу
 */
internal fun linesToTake(line: Int, total: Int, fit: Int, pageHasContent: Boolean): Int {
    val remaining = total - line
    if (fit >= remaining) return remaining
    val minTake = if (line == 0) 2 else 1
    if (fit < minTake) return if (pageHasContent) 0 else maxOf(fit, 1)
    if (total - (line + fit) == 1) {
        // На следующую страницу уйдёт одна строка-«вдова»
        if (fit - 1 >= minTake) return fit - 1
        if (line == 0 && pageHasContent) return 0
    }
    return fit
}

private class PageBuilder(private val cfg: PaginationConfig) {
    private val pages = ArrayList<Page>()
    private var items = ArrayList<PageItem>()
    private var y = 0f

    private val isEmpty get() = items.isEmpty()

    fun finish(): List<Page> {
        newPage()
        return pages
    }

    private fun newPage() {
        if (items.isNotEmpty()) {
            pages.add(Page(items))
            items = ArrayList()
        }
        y = 0f
    }

    private fun add(item: PageItem, height: Float) {
        items.add(item)
        y += height
    }

    fun placeHeading(block: Int, layout: ParagraphLayout) {
        val height = layout.height.toFloat()
        var top = if (isEmpty) 0f else cfg.headingTop
        // Заголовок и хотя бы пара строк следующего абзаца должны поместиться вместе
        if (!isEmpty && y + top + height + cfg.headingBottom + cfg.lineEstimate * 2 > cfg.pageHeight) {
            newPage()
            top = 0f
        }
        add(PageItem(block, 0, layout.lineCount, y + top, 0, heading = true), top + height + cfg.headingBottom)
    }

    fun placeParagraph(block: Int, layout: ParagraphLayout) {
        val total = layout.lineCount
        var line = 0
        while (line < total) {
            val base = layout.lineTop(line)
            val remaining = total - line
            var fit = 0
            while (fit < remaining && y + (layout.lineBottom(line + fit) - base) <= cfg.pageHeight) fit++

            val take = linesToTake(line, total, fit, pageHasContent = !isEmpty)
            if (take == 0) {
                newPage()
                continue
            }
            val end = line + take
            add(
                PageItem(block, line, end, y, layout.charOffset(line), heading = false),
                (layout.lineBottom(end - 1) - base).toFloat()
            )
            line = end
            if (line < total) newPage()
        }
    }
}

/** Номер страницы, содержащей место (блок, символ); бинарный поиск по отсортированным страницам. */
fun findPage(pages: List<Page>, block: Int, char: Int): Int {
    var lo = 0
    var hi = pages.size - 1
    var answer = 0
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val p = pages[mid]
        val cmp = if (p.firstBlock != block) p.firstBlock.compareTo(block) else p.firstChar.compareTo(char)
        if (cmp <= 0) {
            answer = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return answer
}
