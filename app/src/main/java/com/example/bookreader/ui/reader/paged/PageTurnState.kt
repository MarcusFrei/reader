package com.example.bookreader.ui.reader.paged

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.bookreader.core.settings.PageAnim
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Состояние листания: текущая страница и ход перелистывания (направление + прогресс 0..1).
 * Не знает про отрисовку — её делает PagedBody по этим значениям.
 */
@Stable
class PageTurnState(private val scope: CoroutineScope) {
    var current by mutableIntStateOf(0)
        private set
    var pageCount by mutableIntStateOf(0)
        private set

    /** +1 — листаем вперёд, −1 — назад, 0 — страница неподвижна. */
    var direction by mutableIntStateOf(0)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var isAnimating by mutableStateOf(false)
        private set

    /** Тип анимации; задаётся владельцем из настроек. */
    var animation: PageAnim = PageAnim.FLIP

    private var dragAccum = 0f

    /** Насколько «ушла» верхняя страница: 0 — на месте, 1 — полностью убрана. */
    val leaving: Float get() = if (direction > 0) progress else 1f - progress

    /** Страница, которая рисуется сверху во время листания (или -1). */
    val topIndex: Int
        get() = when {
            direction > 0 -> current
            direction < 0 -> current - 1
            else -> -1
        }

    /** Страница, которая видна под верхней. */
    val underIndex: Int get() = if (direction > 0) current + 1 else current

    /** Задаёт набор страниц и переходит на [startPage]. */
    fun setPages(count: Int, startPage: Int) {
        pageCount = count
        current = startPage.coerceIn(0, (count - 1).coerceAtLeast(0))
    }

    /**
     * Окно страниц выросло: [shift] страниц добавлено перед текущим окном (текущая страница сдвигается,
     * но остаётся той же), в конец могли добавиться ещё.
     */
    fun grow(newCount: Int, shift: Int) {
        pageCount = newCount
        current += shift
    }

    fun jumpTo(page: Int) {
        current = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    }

    private fun canTurn(delta: Int) = delta != 0 && (current + delta) in 0 until pageCount

    /** Листание по тапу или кнопке. */
    fun turn(delta: Int) {
        if (isAnimating || !canTurn(delta)) return
        if (animation == PageAnim.NONE) current += delta else scope.launch { runTurn(delta) }
    }

    private suspend fun runTurn(delta: Int) {
        isAnimating = true
        direction = delta
        progress = 0f
        try {
            animate(0f, 1f, animationSpec = tween(TURN_MS)) { value, _ -> progress = value }
            current += delta
        } finally {
            direction = 0
            progress = 0f
            isAnimating = false
        }
    }

    // ── листание пальцем ──

    fun onDragStart() {
        dragAccum = 0f
    }

    /** [deltaFraction] — смещение пальца в долях ширины экрана (вправо — положительное). */
    fun onDrag(deltaFraction: Float) {
        if (isAnimating) return
        dragAccum = (dragAccum - deltaFraction).coerceIn(-1f, 1f)
        if (animation == PageAnim.NONE) return
        val dir = when {
            dragAccum > 0f -> 1
            dragAccum < 0f -> -1
            else -> 0
        }
        if (canTurn(dir)) {
            direction = dir
            progress = abs(dragAccum)
        } else {
            direction = 0
            progress = 0f
        }
    }

    fun onDragEnd() {
        scope.launch { settle(dragAccum) }
    }

    fun onDragCancel() {
        scope.launch { settle(0f) }
    }

    private suspend fun settle(accum: Float) {
        if (direction == 0) {
            // Без анимации страницу меняем по длине свайпа
            val dir = if (accum > 0f) 1 else -1
            if (animation == PageAnim.NONE && abs(accum) > INSTANT_SWIPE_THRESHOLD && canTurn(dir)) current += dir
            return
        }
        val complete = abs(accum) > COMPLETE_THRESHOLD
        isAnimating = true
        try {
            animate(progress, if (complete) 1f else 0f, animationSpec = tween(SETTLE_MS)) { value, _ -> progress = value }
            if (complete) current += direction
        } finally {
            direction = 0
            progress = 0f
            isAnimating = false
        }
    }

    private companion object {
        const val TURN_MS = 320
        const val SETTLE_MS = 200
        const val COMPLETE_THRESHOLD = 0.22f
        const val INSTANT_SWIPE_THRESHOLD = 0.15f
    }
}
