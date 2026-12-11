package com.example.bookreader.ui.reader.paged

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.book.LanguageDetector
import com.example.bookreader.core.pagination.PageWindow
import com.example.bookreader.core.settings.AlignOpt
import com.example.bookreader.core.settings.PageAnim
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.ui.reader.BodyState
import com.example.bookreader.ui.reader.ReaderColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Страницы, сверстанные при конкретных размерах: окно готовых глав и геометрия, по которой оно построено. */
private class PagedLayout(val spec: PageSpec, val window: PageWindow)

/** Изменяемые ссылки сеанса вёрстки, которые не нужно наблюдать из Compose. */
private class LayoutSession {
    var paginator: ProgressivePaginator? = null
    var pendingJumpBlock: Int? = null
}

private const val RELAYOUT_DEBOUNCE_MS = 250L
private const val WINDOW_PUBLISH_INTERVAL_MS = 120L
private const val PROGRESS_PUBLISH_INTERVAL_MS = 150L
private const val HEADER_HEIGHT_DP = 30
private const val FOOTER_HEIGHT_DP = 34

/**
 * Книжное чтение: текст разбит на страницы, страницы листаются свайпом, тапом или кнопками.
 *
 * Вёрстка идёт в фоне и по частям (см. [ProgressivePaginator]): первая страница появляется, как только
 * сверстана текущая глава, остальное догружается, пока вы читаете. При смене шрифта или полей место чтения сохраняется.
 *
 * @param onLayoutFailed вызывается, если вёрстку страниц выполнить не удалось (оболочка переключит режим)
 */
@Composable
fun PagedBody(
    content: BookContent,
    s: ReaderSettings,
    colors: ReaderColors,
    fontSp: Float,
    fonts: FontSet,
    state: BodyState,
    onLayoutFailed: (Throwable) -> Unit
) {
    val localDensity = LocalDensity.current
    val scope = rememberCoroutineScope()
    val language = remember(content) { LanguageDetector.detect(content) }
    val turn = remember { PageTurnState(scope) }
    val session = remember { LayoutSession() }
    val currentOnFailed by rememberUpdatedState(onLayoutFailed)
    val totalBlocks = content.blocks.size

    var layout by remember { mutableStateOf<PagedLayout?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var busy by remember { mutableStateOf(true) }
    // «Якорь»: место чтения, которое надо сохранить при пересчёте страниц
    var anchorBlock by remember { mutableIntStateOf(state.block) }
    var anchorChar by remember { mutableIntStateOf(state.char) }

    SideEffect { turn.animation = s.pageAnim }

    // Переход в нужный блок: если он уже в готовых страницах — сразу, иначе его глава верстается в первую очередь
    val jumpToBlock: (Int) -> Unit = { block ->
        val window = layout?.window
        if (window != null && window.containsBlock(block)) {
            turn.jumpTo(window.findPage(block, 0))
        } else {
            session.pendingJumpBlock = block
            session.paginator?.refocus(block)
        }
    }

    // Команды оболочки (листание, оглавление, ползунок); при уходе с экрана снимаются
    DisposableEffect(state, turn) {
        state.turn = { turn.turn(it) }
        state.jumpBlock = jumpToBlock
        state.jumpFraction = { fraction -> jumpToBlock((fraction * (totalBlocks - 1)).roundToInt().coerceIn(0, totalBlocks - 1)) }
        onDispose { state.clearCommands() }
    }

    // Публикуем позицию чтения наружу и запоминаем якорь
    LaunchedEffect(turn.current, layout) {
        val window = layout?.window ?: return@LaunchedEffect
        val page = window.pages.getOrNull(turn.current) ?: return@LaunchedEffect
        anchorBlock = page.firstBlock
        anchorChar = page.firstChar
        state.block = page.firstBlock
        state.char = page.firstChar
        state.fraction = if (totalBlocks <= 1) 0f else page.firstBlock.toFloat() / (totalBlocks - 1)
        // Общее число страниц известно только когда сверстана вся книга
        state.pageText = if (window.isComplete) "${turn.current + 1} / ${window.size}" else ""
    }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(colors.bg)
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        val spec = computeSpec(localDensity, s, constraints.maxWidth, constraints.maxHeight, fontSp, language, s.highQualityBreaks)

        // Вёрстка в фоне при любом изменении геометрии (шрифт, поля, поворот экрана)
        LaunchedEffect(spec) {
            if (layout != null) delay(RELAYOUT_DEBOUNCE_MS)
            busy = true
            progress = 0f
            val startBlock = anchorBlock
            val startChar = anchorChar
            val paginator = ProgressivePaginator(content, spec.geometry, fonts)
            session.paginator = paginator
            var firstWindowOfSession = true

            fun showWindow(window: PageWindow) {
                val previous = layout?.window
                layout = PagedLayout(spec, window)
                when {
                    firstWindowOfSession -> {
                        firstWindowOfSession = false
                        turn.setPages(window.size, window.findPage(startBlock, startChar))
                    }
                    // Окно выросло в обе стороны: страница, которую читают, остаётся той же
                    previous != null && window.firstChapter <= previous.firstChapter && window.lastChapter >= previous.lastChapter ->
                        turn.grow(window.size, window.indexOfChapter(previous.firstChapter))
                    // Окно построено заново вокруг другой главы (переход по оглавлению или ползунку)
                    else -> turn.setPages(window.size, window.findPage(anchorBlock, anchorChar))
                }
                session.pendingJumpBlock?.let { target ->
                    if (window.containsBlock(target)) {
                        turn.jumpTo(window.findPage(target, 0))
                        session.pendingJumpBlock = null
                    }
                }
            }

            try {
                // Страницы показываем по мере готовности, но не чаще раза в ~120 мс, чтобы не перегружать интерфейс
                val windowCollector = launch {
                    paginator.windows.filterNotNull().conflate().collect { window ->
                        showWindow(window)
                        delay(WINDOW_PUBLISH_INTERVAL_MS)
                    }
                }
                val progressCollector = launch {
                    // StateFlow сам отдаёт только последнее значение, поэтому conflate() здесь не нужен (и запрещён)
                    paginator.progress.collect {
                        progress = it
                        delay(PROGRESS_PUBLISH_INTERVAL_MS)
                    }
                }
                paginator.run(startBlock)
                windowCollector.cancel()
                progressCollector.cancel()
                paginator.windows.value?.let { showWindow(it) }
                busy = false
            } catch (e: CancellationException) {
                throw e // пришла новая геометрия: этот расчёт не нужен, индикатор остаётся
            } catch (e: Exception) {
                busy = false
                currentOnFailed(e)
            }
        }

        val current = layout
        if (current != null && current.window.size > 0) {
            val textColor = colors.fg.toArgb()
            val accentColor = colors.accent.toArgb()
            // Кэш раскладок общий для всех окон одной вёрстки: рост окна не сбрасывает уже построенные страницы
            val cache = remember(current.spec, textColor, accentColor) {
                LayoutCache(TextLayoutFactory(content, current.spec.geometry, fonts, textColor, accentColor))
            }
            val env = remember(current, cache, colors.bg, colors.fg, colors.accent, s.pageFrame) {
                PageEnv(
                    pages = current.window.pages, spec = current.spec, cache = cache, content = content,
                    paper = colors.bg, ink = colors.fg, accent = colors.accent, accentArgb = accentColor,
                    showFrame = s.pageFrame
                )
            }

            // Заранее строим раскладки соседних страниц, чтобы листание не тормозило
            LaunchedEffect(turn.current, cache) {
                withContext(Dispatchers.Default) {
                    for (offset in -1..2) {
                        current.window.pages.getOrNull(turn.current + offset)?.items?.forEach { cache.get(it.block) }
                    }
                }
            }

            Box(
                Modifier.fillMaxSize().pointerInput(turn) {
                    detectHorizontalDragGestures(
                        onDragStart = { turn.onDragStart() },
                        onDragEnd = { turn.onDragEnd() },
                        onDragCancel = { turn.onDragCancel() }
                    ) { change, dragAmount ->
                        change.consume()
                        turn.onDrag(dragAmount / size.width)
                    }
                }
            ) {
                PageStack(turn, env)
            }
        } else if (current == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = colors.accent)
        }

        if (busy) {
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC000000)
            ) {
                Text(
                    "Вёрстка книги… ${(progress * 100).roundToInt()}%",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** Размеры текстового блока на экране: поля, колонтитулы и ширина колонки текста. */
private fun computeSpec(
    density: Density,
    s: ReaderSettings,
    widthPx: Int,
    heightPx: Int,
    fontSp: Float,
    language: String,
    highQuality: Boolean
): PageSpec = with(density) {
    val marginLeft = s.marginLeft.dp.toPx()
    val marginRight = s.marginRight.dp.toPx()
    val marginTop = s.marginTop.dp.toPx()
    val marginBottom = s.marginBottom.dp.toPx()
    val headerHeight = HEADER_HEIGHT_DP.dp.toPx()
    val footerHeight = FOOTER_HEIGHT_DP.dp.toPx()

    val areaWidth = (widthPx - marginLeft - marginRight).coerceAtLeast(120f)
    val textWidth = (areaWidth * s.width.fraction).toInt().coerceAtLeast(100)
    val textHeight = (heightPx - headerHeight - footerHeight - marginTop - marginBottom).toInt().coerceAtLeast(200)

    PageSpec(
        geometry = PageGeometry(
            widthPx = textWidth,
            heightPx = textHeight,
            textSizePx = fontSp.sp.toPx(),
            lineMult = s.lineSpacing,
            font = s.fontFamily,
            bold = s.bold,
            justify = s.align == AlignOpt.JUSTIFY,
            dropCap = s.dropCap,
            highQuality = highQuality,
            lang = language
        ),
        left = (marginLeft + (areaWidth - textWidth) / 2f).toInt(),
        top = (headerHeight + marginTop).toInt()
    )
}

/** Две страницы друг на друге: нижняя неподвижна, верхняя «уходит» (сдвигом или поворотом). */
@Composable
private fun PageStack(turn: PageTurnState, env: PageEnv) {
    val last = env.pages.lastIndex
    val top = turn.topIndex
    PageView(turn.underIndex.coerceIn(0, last), env)
    if (top in 0..last) {
        // Тень, ложащаяся на нижнюю страницу
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(Color.Black.copy(alpha = ((1f - turn.leaving) * UNDER_PAGE_SHADE).coerceIn(0f, 1f)))
        })
        Box(Modifier.fillMaxSize().graphicsLayer { applyTurnTransform(turn) }) {
            PageView(top, env)
            Box(Modifier.fillMaxSize().drawBehind { drawTurningPageShade(turn) })
        }
    }
}

private const val UNDER_PAGE_SHADE = 0.28f
private const val TURNING_PAGE_SHADE = 0.35f
private const val FLIP_CAMERA_DISTANCE = 14f
private const val FLIP_HIDDEN_THRESHOLD = 0.985f

private fun GraphicsLayerScope.applyTurnTransform(turn: PageTurnState) {
    val leave = turn.leaving
    if (turn.animation == PageAnim.FLIP) {
        // Страница поворачивается вокруг левого края (корешка), как в книге
        transformOrigin = TransformOrigin(0f, 0.5f)
        rotationY = -leave * 90f
        cameraDistance = FLIP_CAMERA_DISTANCE * density
        alpha = if (leave >= FLIP_HIDDEN_THRESHOLD) 0f else 1f
    } else {
        translationX = -leave * size.width
    }
}

private fun DrawScope.drawTurningPageShade(turn: PageTurnState) {
    val leave = turn.leaving
    if (turn.animation == PageAnim.FLIP) {
        drawRect(Color.Black.copy(alpha = (leave * TURNING_PAGE_SHADE).coerceIn(0f, 1f)))
    } else {
        val edge = 26.dp.toPx()
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0x55000000)),
                startX = size.width - edge,
                endX = size.width
            ),
            topLeft = Offset(size.width - edge, 0f),
            size = Size(edge, size.height)
        )
    }
}
