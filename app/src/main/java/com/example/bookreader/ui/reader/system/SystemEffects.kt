package com.example.bookreader.ui.reader.system

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Rect
import android.os.Build
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.bookreader.core.gestures.EDGE_FRACTION
import com.example.bookreader.core.settings.OrientationOpt
import com.example.bookreader.device.BrightnessController
import com.example.bookreader.device.PhoneBrightnessController
import com.example.bookreader.ui.common.currentMinuteOfDay
import kotlinx.coroutines.delay

/*
 * Эффекты, которые меняют состояние окна на время чтения и обязательно возвращают его обратно:
 * яркость, ориентация, «не гасить экран», системные панели, исключение жестов у краёв.
 * Каждый эффект сам убирает за собой (onDispose), иначе настройки «протекали» бы в библиотеку.
 */

/** Контроллер яркости окна; при выходе из читалки возвращает системную яркость. */
@Composable
fun rememberBrightnessController(activity: Activity?): BrightnessController? {
    val controller = remember(activity) { activity?.let { PhoneBrightnessController(it) } }
    DisposableEffect(controller) { onDispose { controller?.reset() } }
    return controller
}

/** Применяет сохранённую яркость; [SYSTEM] (отрицательное значение) — системная. */
@Composable
fun ApplyBrightness(controller: BrightnessController?, brightness: Float) {
    LaunchedEffect(controller, brightness) {
        if (brightness >= 0f) controller?.set(brightness) else controller?.reset()
    }
}

@Composable
fun ApplyOrientation(activity: Activity?, orientation: OrientationOpt) {
    LaunchedEffect(activity, orientation) {
        activity?.requestedOrientation = when (orientation) {
            OrientationOpt.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            OrientationOpt.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OrientationOpt.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }
    DisposableEffect(activity) {
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
}

@Composable
fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

/** Показывает или скрывает строку состояния и навигацию; при выходе всегда показывает обратно. */
@Composable
fun SystemBarsVisibility(activity: Activity?, visible: Boolean) {
    val view = LocalView.current
    LaunchedEffect(activity, visible) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars()) }
        }
    }
}

/**
 * Свайпы от краёв экрана (яркость, шрифт) не должны конфликтовать с системным жестом «назад».
 * Исключение снимается при выходе из читалки, иначе жест «назад» перестал бы работать в библиотеке.
 */
@Composable
fun Modifier.edgeGestureExclusion(): Modifier {
    val view = LocalView.current
    DisposableEffect(view) {
        onDispose { view.setExclusionRects(emptyList()) }
    }
    return onSizeChanged { size ->
        val edge = (size.width * EDGE_FRACTION).toInt()
        view.setExclusionRects(
            listOf(Rect(0, 0, edge, size.height), Rect(size.width - edge, 0, size.width, size.height))
        )
    }
}

private fun View.setExclusionRects(rects: List<Rect>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) systemGestureExclusionRects = rects
}

/** Текущее время суток (минуты от полуночи); обновляется раз в минуту — для ночной темы по расписанию. */
@Composable
fun rememberMinuteOfDay(): State<Int> {
    val minute = remember { mutableIntStateOf(currentMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            minute.intValue = currentMinuteOfDay()
        }
    }
    return minute
}
