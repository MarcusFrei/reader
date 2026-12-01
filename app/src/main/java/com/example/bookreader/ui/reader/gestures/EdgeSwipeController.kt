package com.example.bookreader.ui.reader.gestures

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.device.BrightnessController
import kotlin.math.roundToInt

/**
 * Непрерывные свайпы у краёв: яркость и размер шрифта. Пока палец на экране, значение «живое»
 * (применяется сразу к окну/подсказке), а в настройки записывается один раз — когда палец отпущен.
 */
@Stable
class EdgeSwipeController(
    private val brightness: BrightnessController?,
    private val currentSettings: () -> ReaderSettings,
    private val save: ((ReaderSettings) -> ReaderSettings) -> Unit,
    private val showHint: (String) -> Unit
) {
    var liveFontSize by mutableStateOf<Float?>(null)
        private set
    private var liveBrightness: Float? = null

    fun onDelta(action: ReaderAction, fraction: Float) {
        when (action) {
            ReaderAction.BRIGHTNESS -> changeBrightness(fraction)
            ReaderAction.FONT_SIZE -> changeFontSize(fraction)
            else -> Unit
        }
    }

    fun onEnd(action: ReaderAction) {
        when (action) {
            ReaderAction.BRIGHTNESS -> liveBrightness?.let { value -> save { it.copy(brightness = value) } }
            ReaderAction.FONT_SIZE -> liveFontSize?.let { value -> save { it.copy(fontSize = value) } }
            else -> Unit
        }
    }

    /** Настройки догнали «живое» значение — оно больше не нужно. */
    fun onFontSizeSaved() {
        liveFontSize = null
    }

    fun onBrightnessSaved() {
        liveBrightness = null
    }

    private fun changeBrightness(fraction: Float) {
        val settings = currentSettings()
        val base = liveBrightness
            ?: if (settings.usesSystemBrightness) brightness?.current() ?: DEFAULT_BRIGHTNESS else settings.brightness
        val value = (base + fraction).coerceIn(MIN_BRIGHTNESS, 1f)
        liveBrightness = value
        brightness?.set(value)
        showHint("Яркость ${(value * 100).roundToInt()}%")
    }

    private fun changeFontSize(fraction: Float) {
        val base = liveFontSize ?: currentSettings().fontSize
        val value = (base + fraction * FONT_RANGE).coerceIn(MIN_FONT, MAX_FONT)
        liveFontSize = value
        showHint("Шрифт ${value.roundToInt()}")
    }

    private companion object {
        const val DEFAULT_BRIGHTNESS = 0.5f
        const val MIN_BRIGHTNESS = 0.02f
        const val MIN_FONT = 10f
        const val MAX_FONT = 40f
        const val FONT_RANGE = 20f // полный проход пальцем по высоте экрана меняет шрифт на 20
    }
}
