package com.example.bookreader.core.gestures

/** Таблица «зона × жест → действие». Пользователь редактирует её в настройках. */
enum class Zone { LEFT_EDGE, LEFT, CENTER, RIGHT, RIGHT_EDGE }

enum class Gesture { TAP, DOUBLE_TAP, LONG_PRESS, VERTICAL_DRAG }

/** [continuous] — действие, которое выполняется непрерывно во время свайпа (яркость, шрифт). */
enum class ReaderAction(val continuous: Boolean = false) {
    NONE,
    NEXT_PAGE,
    PREV_PAGE,
    TOGGLE_UI,
    ZOOM_TOGGLE,
    OPEN_TOC,
    OPEN_SETTINGS,
    TOGGLE_THEME,
    BRIGHTNESS(continuous = true),
    FONT_SIZE(continuous = true);

    /** Допустимо ли действие для жеста: непрерывные — только для свайпа, остальные — для остальных. */
    fun isAllowedFor(gesture: Gesture): Boolean =
        this == NONE || (continuous == (gesture == Gesture.VERTICAL_DRAG))
}

fun gestureKey(zone: Zone, gesture: Gesture): String = "${zone.name}|${gesture.name}"

fun defaultGestures(): Map<String, String> = mapOf(
    gestureKey(Zone.LEFT_EDGE, Gesture.VERTICAL_DRAG) to ReaderAction.BRIGHTNESS.name,
    gestureKey(Zone.RIGHT_EDGE, Gesture.VERTICAL_DRAG) to ReaderAction.FONT_SIZE.name,
    gestureKey(Zone.LEFT_EDGE, Gesture.TAP) to ReaderAction.PREV_PAGE.name,
    gestureKey(Zone.LEFT, Gesture.TAP) to ReaderAction.PREV_PAGE.name,
    gestureKey(Zone.CENTER, Gesture.TAP) to ReaderAction.TOGGLE_UI.name,
    gestureKey(Zone.CENTER, Gesture.DOUBLE_TAP) to ReaderAction.ZOOM_TOGGLE.name,
    gestureKey(Zone.CENTER, Gesture.LONG_PRESS) to ReaderAction.OPEN_SETTINGS.name,
    gestureKey(Zone.RIGHT, Gesture.TAP) to ReaderAction.NEXT_PAGE.name,
    gestureKey(Zone.RIGHT_EDGE, Gesture.TAP) to ReaderAction.NEXT_PAGE.name
)

/** По горизонтальной координате касания определяет зону экрана. */
fun zoneOf(x: Float, width: Float): Zone = when {
    x < width * EDGE_FRACTION -> Zone.LEFT_EDGE
    x > width * (1f - EDGE_FRACTION) -> Zone.RIGHT_EDGE
    x < width * LEFT_THIRD -> Zone.LEFT
    x > width * (1f - LEFT_THIRD) -> Zone.RIGHT
    else -> Zone.CENTER
}

const val EDGE_FRACTION = 0.10f
private const val LEFT_THIRD = 0.33f
