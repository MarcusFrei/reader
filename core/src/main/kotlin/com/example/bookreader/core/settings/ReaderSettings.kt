package com.example.bookreader.core.settings

import com.example.bookreader.core.gestures.Gesture
import com.example.bookreader.core.gestures.HardwareKey
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import com.example.bookreader.core.gestures.defaultGestures
import com.example.bookreader.core.gestures.defaultKeyBindings
import com.example.bookreader.core.gestures.gestureKey

enum class FontFamilyOpt { GARAMOND, OLD_STANDARD, ALEGREYA, SERIF, SANS, MONO }

enum class WidthOpt(val fraction: Float) { NARROW(0.72f), STANDARD(0.88f), WIDE(1f) }

enum class AlignOpt { LEFT, JUSTIFY }

enum class ThemeOpt { PARCHMENT, SEPIA, LIGHT, DARK, CUSTOM }

enum class OrientationOpt { AUTO, PORTRAIT, LANDSCAPE }

enum class ScrollMode { PAGED, SCROLL }

enum class PageAnim { NONE, SLIDE, FLIP }

/** Как кнопки громкости листают страницы (простой переключатель в настройках). */
enum class VolumeKeyMode { OFF, UP_PREVIOUS, UP_NEXT }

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

    // Качество разбиения на строки: «улучшенное» красивее, но верстается заметно медленнее
    val highQualityBreaks: Boolean = false,

    // Жесты и кнопки (расширенные настройки)
    val gestures: Map<String, String> = defaultGestures(),
    val keyBindings: Map<String, String> = defaultKeyBindings()
) {
    val usesSystemBrightness: Boolean get() = brightness < 0f

    fun actionFor(zone: Zone, gesture: Gesture): ReaderAction = parseAction(gestures[gestureKey(zone, gesture)])

    fun withGesture(zone: Zone, gesture: Gesture, action: ReaderAction): ReaderSettings =
        copy(gestures = gestures + (gestureKey(zone, gesture) to action.name))

    fun actionForKey(key: HardwareKey): ReaderAction = parseAction(keyBindings[key.name])

    fun withKeyAction(key: HardwareKey, action: ReaderAction): ReaderSettings =
        copy(keyBindings = keyBindings + (key.name to action.name))

    /** Хоть что-то открывает меню или настройки (жестом или кнопкой). */
    val hasMenuAccess: Boolean
        get() = (gestures.values + keyBindings.values).any {
            it == ReaderAction.TOGGLE_UI.name || it == ReaderAction.OPEN_SETTINGS.name
        }

    /**
     * Действие для касания с «защитой от блокировки»: если пользователь убрал все способы открыть меню,
     * касание по центру всё равно его показывает — иначе до настроек было бы не добраться.
     */
    fun resolvedAction(zone: Zone, gesture: Gesture): ReaderAction {
        val action = actionFor(zone, gesture)
        val isMenuFallback = action == ReaderAction.NONE && zone == Zone.CENTER && gesture == Gesture.TAP && !hasMenuAccess
        return if (isMenuFallback) ReaderAction.TOGGLE_UI else action
    }

    /** Режим кнопок громкости, выведенный из привязок. */
    val volumeKeyMode: VolumeKeyMode
        get() = when {
            actionForKey(HardwareKey.VOLUME_UP) == ReaderAction.PREV_PAGE &&
                actionForKey(HardwareKey.VOLUME_DOWN) == ReaderAction.NEXT_PAGE -> VolumeKeyMode.UP_PREVIOUS
            actionForKey(HardwareKey.VOLUME_UP) == ReaderAction.NEXT_PAGE &&
                actionForKey(HardwareKey.VOLUME_DOWN) == ReaderAction.PREV_PAGE -> VolumeKeyMode.UP_NEXT
            else -> VolumeKeyMode.OFF
        }

    fun withVolumeKeyMode(mode: VolumeKeyMode): ReaderSettings {
        val (up, down) = when (mode) {
            VolumeKeyMode.OFF -> ReaderAction.NONE to ReaderAction.NONE
            VolumeKeyMode.UP_PREVIOUS -> ReaderAction.PREV_PAGE to ReaderAction.NEXT_PAGE
            VolumeKeyMode.UP_NEXT -> ReaderAction.NEXT_PAGE to ReaderAction.PREV_PAGE
        }
        return withKeyAction(HardwareKey.VOLUME_UP, up).withKeyAction(HardwareKey.VOLUME_DOWN, down)
    }

    companion object {
        /** Признак «брать яркость из системы». */
        const val SYSTEM_BRIGHTNESS = -1f

        private fun parseAction(name: String?): ReaderAction =
            ReaderAction.entries.firstOrNull { it.name == name } ?: ReaderAction.NONE
    }
}
