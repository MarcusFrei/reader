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
import com.example.bookreader.core.pagination.Page
import com.example.bookreader.core.pagination.findPage
import com.example.bookreader.core.settings.AlignOpt
import com.example.bookreader.core.settings.PageAnim
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.ui.reader.BodyState
import com.example.bookreader.ui.reader.ReaderColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private class PagedLayout(val spec: PageSpec, val pages: List<Page>)

private const val RELAYOUT_DEBOUNCE_MS = 250L
private const val HEADER_HEIGHT_DP = 30
private const val FOOTER_HEIGHT_DP = 34

/**
 * Книжное чтение: текст разбит на страницы, страницы листаются свайпом, тапом или кнопками.
 * Вёрстка идёт в фоне; при смене шрифта/полей место чтения сохраняется.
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
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val language = remember(content) { LanguageDetector.detect(content) }
    val turn = remember { PageTurnState(scope) }
    val currentOnFailed by rememberUpdatedState(onLayoutFailed)

    var layout by remember { mutableStateOf<PagedLayout?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var busy by remember { mutableStateOf(true) }
    // «Якорь»: место чтения, которое надо сохранить при пересчёте страниц
    var anchorBlock by remember { mutableIntStateOf(state.block) }
    var anchorChar by remember { mutableIntStateOf(state.char) }

    SideEffect { turn.animation = s.pageAnim }

    // Команды оболочки (листание, оглавление, ползунок); при уходе с экрана снимаются
    DisposableEffect(state, turn) {
        state.turn = { turn.turn(it) }
        state.jumpBlock = { block -> layout?.let { turn.jumpTo(findPage(it.pages, block, 0)) } }
        state.jumpFraction = { fraction ->
            val last = turn.pageCount - 1
            if (last >= 0) turn.jumpTo((fraction * last).roundToInt())
        }
        onDispose { state.clearCommands() }
    }

    // Публикуем позицию чтения наружу и запоминаем якорь
    LaunchedEffect(turn.current, layout) {
        val pages = layout?.pages ?: return@LaunchedEffect
        val page = pages.getOrNull(turn.current) ?: return@LaunchedEffect
        anchorBlock = page.firstBlock
        anchorChar = page.firstChar
        state.block = page.firstBlock
        state.char = page.firstChar
        state.fraction = if (pages.size <= 1) 0f else turn.current.toFloat() / (pages.size - 1)
        state.pageText = "${turn.current + 1} / ${pages.size}"
    }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(colors.bg)
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        val spec = computeSpec(density, s, constraints.maxWidth, constraints.maxHeight, fontSp, language)

        // Пересчёт страниц в фоне при любом изменении геометрии
        LaunchedEffect(spec) {
            if (layout != null) delay(RELAYOUT_DEBOUNCE_MS)
            busy = true
            val startBlock = anchorBlock
            val startChar = anchorChar
            try {
                val pages = paginateBook(content, spec.geometry, fonts) { progress = it }
                layout = PagedLayout(spec, pages)
                turn.setPages(pages.size, findPage(pages, startBlock, startChar))
                busy = false
            } catch (e: CancellationException) {
                throw e // пришла новая геометрия: этот расчёт не нужен, индикатор остаётся
            } catch (e: Exception) {
                busy = false
                currentOnFailed(e)
            }
        }

        val current = layout
        if (current != null && current.pages.isNotEmpty()) {
            val textColor = colors.fg.toArgb()
            val accentColor = colors.accent.toArgb()
            val cache = remember(current, textColor, accentColor) {
                LayoutCache(TextLayoutFactory(content, current.spec.geometry, fonts, textColor, accentColor))
            }
            val env = remember(current, cache, colors.bg, colors.fg, colors.accent, s.pageFrame) {
                PageEnv(
                    pages = current.pages, spec = current.spec, cache = cache, content = content,
                    paper = colors.bg, ink = colors.fg, accent = colors.accent, accentArgb = accentColor,
                    showFrame = s.pageFrame
                )
            }

            // Заранее строим раскладки соседних страниц, чтобы листание не тормозило
            LaunchedEffect(turn.current, cache) {
                withContext(Dispatchers.Default) {
                    for (offset in -1..2) {
                        current.pages.getOrNull(turn.current + offset)?.items?.forEach { cache.get(it.block) }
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
                    "Вёрстка страниц… ${(progress * 100).roundToInt()}%",
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
    language: String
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
