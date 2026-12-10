package com.example.bookreader.ui.reader.paged

import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.pagination.ChapterRanges
import com.example.bookreader.core.pagination.LayoutProvider
import com.example.bookreader.core.pagination.Page
import com.example.bookreader.core.pagination.PageWindow
import com.example.bookreader.core.pagination.paginate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Верстает книгу в фоне и отдаёт готовое по частям.
 *
 * Идея: каждая глава начинается с новой страницы, поэтому главы верстаются независимо и в любом порядке.
 *  1. Сначала верстается глава, в которой место чтения, — первая страница появляется почти сразу.
 *  2. Остальные главы верстаются параллельно на нескольких потоках, ближайшие к читателю — первыми
 *     (вперёд охотнее, чем назад).
 *  3. По мере готовности «окно» страниц растёт в обе стороны ([windows]); читать можно, не дожидаясь конца.
 *  4. Огромная глава (например, TXT без глав) измеряется параллельными кусками.
 *
 * Класс одноразовый: при смене шрифта/полей создаётся новый.
 */
class ProgressivePaginator(
    private val content: BookContent,
    geometry: PageGeometry,
    fonts: FontSet,
    private val workerCount: Int = defaultWorkerCount()
) {
    private val ranges = ChapterRanges.from(content.chapters.map { it.blockIndex }, content.blocks.size)
    private val factory = TextLayoutFactory(content, geometry, fonts, textColor = 0, accentColor = 0)
    private val config = geometry.toPaginationConfig()

    // Всё ниже изменяется только под [lock]
    private val lock = Any()
    private val computed = HashMap<Int, List<Page>>()
    private val inProgress = HashSet<Int>()
    private var focusChapter = 0
    private var windowAnchor = 0
    private var window: PageWindow? = null
    private var computedBlocks = 0

    private val _windows = MutableStateFlow<PageWindow?>(null)

    /** Окно готовых страниц. Появляется, когда сверстана глава с местом чтения, и дальше только растёт. */
    val windows: StateFlow<PageWindow?> = _windows

    private val _progress = MutableStateFlow(0f)

    /** Доля книги (по блокам текста), которая уже сверстана. */
    val progress: StateFlow<Float> = _progress

    /** Верстает всю книгу, начиная с места [anchorBlock]. Возвращается, когда всё готово; отмена прерывает работу. */
    suspend fun run(anchorBlock: Int) {
        if (ranges.count == 0) return
        synchronized(lock) {
            val chapter = ranges.chapterOfBlock(anchorBlock)
            focusChapter = chapter
            windowAnchor = chapter
        }
        coroutineScope {
            repeat(workerCount) { launch(Dispatchers.Default) { worker() } }
        }
    }

    /**
     * Читатель перешёл в другое место (оглавление, ползунок): его глава верстается в первую очередь,
     * а окно строится вокруг неё. Когда глава готова, в [windows] появляется окно, содержащее [block].
     */
    fun refocus(block: Int) {
        synchronized(lock) {
            val chapter = ranges.chapterOfBlock(block)
            focusChapter = chapter
            windowAnchor = chapter
            updateWindowLocked()
        }
    }

    private suspend fun worker() {
        while (true) {
            currentCoroutineContext().ensureActive()
            val chapter = synchronized(lock) { pickNextLocked() } ?: return
            val pages = layoutChapter(chapter)
            synchronized(lock) {
                inProgress.remove(chapter)
                computed[chapter] = pages
                computedBlocks += ranges.rangeOf(chapter).let { it.last - it.first + 1 }
                _progress.value = computedBlocks.toFloat() / ranges.blockCount
                updateWindowLocked()
            }
        }
    }

    /** Ближайшая к читателю несверстанная глава; назад — с небольшим штрафом. */
    private fun pickNextLocked(): Int? {
        var best = -1
        var bestCost = Double.MAX_VALUE
        for (chapter in 0 until ranges.count) {
            if (chapter in computed || chapter in inProgress) continue
            val cost = if (chapter >= focusChapter) (chapter - focusChapter).toDouble()
            else (focusChapter - chapter) * BACKWARD_PENALTY
            if (cost < bestCost) {
                bestCost = cost
                best = chapter
                if (cost == 0.0) break
            }
        }
        if (best < 0) return null
        inProgress += best
        return best
    }

    /** Строит окно вокруг [windowAnchor] и расширяет его на все примыкающие готовые главы. */
    private fun updateWindowLocked() {
        var base = window
        if (base == null || !base.containsChapter(windowAnchor)) {
            val pages = computed[windowAnchor]
            if (pages != null) base = PageWindow.single(ranges, windowAnchor, pages)
            // иначе остаётся прежнее окно, пока глава назначения не будет готова
        }
        if (base != null) {
            var grown: PageWindow = base
            while (grown.lastChapter + 1 < ranges.count && computed.containsKey(grown.lastChapter + 1)) {
                grown = grown.appended(computed.getValue(grown.lastChapter + 1))
            }
            while (grown.firstChapter > 0 && computed.containsKey(grown.firstChapter - 1)) {
                grown = grown.prepended(computed.getValue(grown.firstChapter - 1))
            }
            base = grown
        }
        if (base !== window) {
            window = base
            _windows.value = base
        }
    }

    private suspend fun layoutChapter(chapter: Int): List<Page> {
        val range = ranges.rangeOf(chapter)
        val context = currentCoroutineContext()
        val measured = if (range.last - range.first + 1 > PARALLEL_CHAPTER_BLOCKS) measureInParallel(range) else null
        val provider = LayoutProvider { block ->
            measured?.get(block - range.first) ?: MeasuredLayout.of(factory.create(block))
        }
        return paginate(content.blocks, range, config, provider) { context.ensureActive() }
    }

    /** Замеряет абзацы большой главы кусками на нескольких потоках; разбиение на страницы потом идёт быстро и подряд. */
    private suspend fun measureInParallel(range: IntRange): Array<MeasuredLayout?> = coroutineScope {
        val out = arrayOfNulls<MeasuredLayout>(range.last - range.first + 1)
        val chunk = (out.size / workerCount.coerceAtLeast(1) + 1).coerceAtLeast(MIN_CHUNK_BLOCKS)
        (0 until out.size step chunk).map { from ->
            async(Dispatchers.Default) {
                for (i in from until minOf(from + chunk, out.size)) {
                    ensureActive()
                    out[i] = MeasuredLayout.of(factory.create(range.first + i))
                }
            }
        }.awaitAll()
        out
    }

    companion object {
        private const val BACKWARD_PENALTY = 1.5
        private const val PARALLEL_CHAPTER_BLOCKS = 300
        private const val MIN_CHUNK_BLOCKS = 100

        /** Оставляем одно ядро интерфейсу; больше четырёх потоков на слабых читалках только греют батарею. */
        fun defaultWorkerCount(): Int = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
    }
}
