package com.example.bookreader.core.gestures

/**
 * Решает, «съедать» ли нажатие физической кнопки. Если кнопку обработали при нажатии, то и автоповтор
 * при удержании, и отпускание тоже не должны уходить системе — иначе она покажет, например, ползунок громкости.
 */
class KeyPressTracker {
    private val consumedKeyCodes = HashSet<Int>()

    /** @param handle вызывается только для нового нажатия (не для автоповтора); true — действие выполнено */
    fun onDown(keyCode: Int, isRepeat: Boolean, handle: () -> Boolean): Boolean {
        if (isRepeat) return keyCode in consumedKeyCodes
        val handled = handle()
        if (handled) consumedKeyCodes += keyCode
        return handled
    }

    /** @return true, если нажатие обрабатывалось и отпускание тоже надо съесть */
    fun onUp(keyCode: Int): Boolean = consumedKeyCodes.remove(keyCode)
}
