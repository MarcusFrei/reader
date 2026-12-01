package com.example.bookreader.core.settings

import com.example.bookreader.core.gestures.Gesture
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import com.example.bookreader.core.gestures.defaultGestures
import com.example.bookreader.core.gestures.gestureKey

enum class FontFamilyOpt { GARAMOND, OLD_STANDARD, ALEGREYA, SERIF, SANS, MONO }

enum class WidthOpt(val fraction: Float) { NARROW(0.72f), STANDARD(0.88f), WIDE(1f) }

enum class AlignOpt { LEFT, JUSTIFY }

enum class ThemeOpt { PARCHMENT, SEPIA, LIGHT, DARK, CUSTOM }

enum class OrientationOpt { AUTO, PORTRAIT, LANDSCAPE }

enum class ScrollMode { PAGED, SCROLL }

enum class PageAnim { NONE, SLIDE, FLIP }

/** Все настройки чтения. Неизменяемы: меняются через copy(). Сериализация — в [ReaderSettingsJson]. */
data class ReaderSettings(
    // Шрифт и текст
    val fontSize: Float = 20f,
    val fontFamily: FontFamilyOpt = FontFamilyOpt.GARAMOND,
    val bold: Boolean = false,
    val lineSpacing: Float = 1.25f,
    val align: AlignOpt = AlignOpt.JUSTIFY,
    val dropCap: Boolean = true,

    // Макет страницы
    val width: WidthOpt = WidthOpt.WIDE,
    val marginLeft: Int = 20,
    val marginRight: Int = 20,
    val marginTop: Int = 8,
    val marginBottom: Int = 8,
    val pageFrame: Boolean = true,

    // Тема и яркость
    val theme: ThemeOpt = ThemeOpt.PARCHMENT,
    val customBg: Int = 0xFF1B1B1F.toInt(),
    val customFg: Int = 0xFFE0E0E0.toInt(),
    val brightness: Float = SYSTEM_BRIGHTNESS,
    val autoNight: Boolean = false,
    val nightStartMin: Int = 22 * 60,
    val nightEndMin: Int = 7 * 60,

    // Поведение
    val orientation: OrientationOpt = OrientationOpt.AUTO,
    val scrollMode: ScrollMode = ScrollMode.PAGED,
    val pageAnim: PageAnim = PageAnim.FLIP,
    val keepScreenOn: Boolean = true,
    val exitGuard: Boolean = true,
    val gestures: Map<String, String> = defaultGestures()
) {
    val usesSystemBrightness: Boolean get() = brightness < 0f

    fun actionFor(zone: Zone, gesture: Gesture): ReaderAction =
        gestures[gestureKey(zone, gesture)]
            ?.let { name -> ReaderAction.entries.firstOrNull { it.name == name } }
            ?: ReaderAction.NONE

    fun withGesture(zone: Zone, gesture: Gesture, action: ReaderAction): ReaderSettings =
        copy(gestures = gestures + (gestureKey(zone, gesture) to action.name))

    companion object {
        /** Признак «брать яркость из системы». */
        const val SYSTEM_BRIGHTNESS = -1f
    }
}
