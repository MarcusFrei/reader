package com.example.bookreader.device

import android.app.Activity
import android.provider.Settings
import android.view.WindowManager

/** Абстракция яркости: для Boox и других читалок позже добавятся свои реализации. */
interface BrightnessController {
    fun current(): Float
    fun set(value: Float)
    fun reset()
}

/** Телефон: яркость только окна читалки, без разрешений. */
class PhoneBrightnessController(private val activity: Activity) : BrightnessController {
    override fun current(): Float {
        val windowValue = activity.window.attributes.screenBrightness
        if (windowValue >= 0f) return windowValue
        return runCatching {
            Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / MAX_SYSTEM_VALUE
        }.getOrDefault(DEFAULT_BRIGHTNESS)
    }

    override fun set(value: Float) = apply(value.coerceIn(MIN_BRIGHTNESS, 1f))

    override fun reset() = apply(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)

    private fun apply(value: Float) {
        val params = activity.window.attributes
        params.screenBrightness = value
        activity.window.attributes = params
    }

    private companion object {
        const val MIN_BRIGHTNESS = 0.02f
        const val DEFAULT_BRIGHTNESS = 0.5f
        const val MAX_SYSTEM_VALUE = 255f
    }
}
