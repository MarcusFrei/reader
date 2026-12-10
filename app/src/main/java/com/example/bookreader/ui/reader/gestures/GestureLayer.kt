package com.example.bookreader.ui.reader.gestures

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import com.example.bookreader.core.gestures.EDGE_FRACTION
import com.example.bookreader.core.gestures.Gesture
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import com.example.bookreader.core.gestures.zoneOf
import com.example.bookreader.core.settings.ReaderSettings

/**
 * Касания по зонам экрана: тап, двойной тап и долгое нажатие выполняют действия из таблицы жестов.
 * Двойной тап включается, только если он где-то назначен, иначе обычные тапы срабатывали бы с задержкой.
 */
@Composable
fun Modifier.tapZones(settings: ReaderSettings, onAction: (ReaderAction) -> Unit): Modifier {
    val currentSettings by rememberUpdatedState(settings)
    val currentOnAction by rememberUpdatedState(onAction)
    val hasDoubleTap = settings.gestures.any { it.key.endsWith("|${Gesture.DOUBLE_TAP.name}") && it.value != ReaderAction.NONE.name }

    return pointerInput(hasDoubleTap) {
        val width = size.width.toFloat()
        fun run(at: Offset, gesture: Gesture) =
            currentOnAction(currentSettings.resolvedAction(zoneOf(at.x, width), gesture))

        detectTapGestures(
            onTap = { run(it, Gesture.TAP) },
            onDoubleTap = if (hasDoubleTap) ({ at: Offset -> run(at, Gesture.DOUBLE_TAP) }) else null,
            onLongPress = { run(it, Gesture.LONG_PRESS) }
        )
    }
}

/** Узкие полосы у левого и правого краёв для непрерывных свайпов (яркость, шрифт), если они назначены. */
@Composable
fun BoxScope.EdgeStrips(
    settings: ReaderSettings,
    onDelta: (ReaderAction, Float) -> Unit,
    onEnd: (ReaderAction) -> Unit
) {
    EdgeStrip(Alignment.CenterStart, settings.actionFor(Zone.LEFT_EDGE, Gesture.VERTICAL_DRAG), onDelta, onEnd)
    EdgeStrip(Alignment.CenterEnd, settings.actionFor(Zone.RIGHT_EDGE, Gesture.VERTICAL_DRAG), onDelta, onEnd)
}

@Composable
private fun BoxScope.EdgeStrip(
    alignment: Alignment,
    action: ReaderAction,
    onDelta: (ReaderAction, Float) -> Unit,
    onEnd: (ReaderAction) -> Unit
) {
    if (action == ReaderAction.NONE) return // без полосы обычная прокрутка у края не блокируется
    Box(
        Modifier.align(alignment).fillMaxHeight().fillMaxWidth(EDGE_FRACTION)
            .pointerInput(action) {
                detectVerticalDragGestures(
                    onDragEnd = { onEnd(action) },
                    onDragCancel = { onEnd(action) }
                ) { change, dy ->
                    change.consume()
                    onDelta(action, -dy / size.height)
                }
            }
    )
}
