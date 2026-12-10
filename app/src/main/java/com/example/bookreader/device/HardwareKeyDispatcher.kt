package com.example.bookreader.device

import android.view.KeyEvent
import com.example.bookreader.core.gestures.HardwareKey
import com.example.bookreader.core.gestures.KeyPressTracker

/** Соответствие кодов клавиш Android кнопкам, которыми умеет управлять читалка. */
fun hardwareKeyOf(keyCode: Int): HardwareKey? = when (keyCode) {
    KeyEvent.KEYCODE_VOLUME_UP -> HardwareKey.VOLUME_UP
    KeyEvent.KEYCODE_VOLUME_DOWN -> HardwareKey.VOLUME_DOWN
    // Страничные кнопки читалок; многие модели отдают их как стрелки или «навигацию»
    KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_NAVIGATE_PREVIOUS -> HardwareKey.PAGE_UP
    KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_NAVIGATE_NEXT -> HardwareKey.PAGE_DOWN
    else -> null
}

/**
 * Раздаёт нажатия физических кнопок читалке. Пока читалка не открыта, обработчика нет,
 * и кнопки работают как обычно (громкость, навигация). Правила «съедания» нажатий — в [KeyPressTracker].
 */
class HardwareKeyDispatcher {
    private var handler: ((HardwareKey) -> Boolean)? = null
    private val tracker = KeyPressTracker()

    /** Регистрирует обработчик; возвращает функцию, которая его снимает. */
    fun register(newHandler: (HardwareKey) -> Boolean): () -> Unit {
        handler = newHandler
        return { if (handler === newHandler) handler = null }
    }

    /** @return true, если нажатие обработано и системе его отдавать не нужно */
    fun dispatch(event: KeyEvent): Boolean {
        val key = hardwareKeyOf(event.keyCode) ?: return false
        return when (event.action) {
            KeyEvent.ACTION_DOWN ->
                tracker.onDown(event.keyCode, isRepeat = event.repeatCount > 0) { handler?.invoke(key) ?: false }
            KeyEvent.ACTION_UP -> tracker.onUp(event.keyCode)
            else -> false
        }
    }
}
