package com.example.bookreader.ui.common

import com.example.bookreader.core.gestures.Gesture
import com.example.bookreader.core.gestures.HardwareKey
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import com.example.bookreader.core.library.FilterOpt
import com.example.bookreader.core.library.SortOpt
import com.example.bookreader.core.settings.AlignOpt
import com.example.bookreader.core.settings.FontFamilyOpt
import com.example.bookreader.core.settings.OrientationOpt
import com.example.bookreader.core.settings.PageAnim
import com.example.bookreader.core.settings.ScrollMode
import com.example.bookreader.core.settings.ThemeOpt
import com.example.bookreader.core.settings.VolumeKeyMode
import com.example.bookreader.core.settings.WidthOpt

/**
 * Подписи для перечислений из core. Весь пользовательский текст — только в UI-слое,
 * поэтому core не зависит от языка интерфейса.
 */
val FontFamilyOpt.label: String
    get() = when (this) {
        FontFamilyOpt.GARAMOND -> "EB Garamond"
        FontFamilyOpt.OLD_STANDARD -> "Old Standard"
        FontFamilyOpt.ALEGREYA -> "Alegreya"
        FontFamilyOpt.SERIF -> "Системный с засечками"
        FontFamilyOpt.SANS -> "Без засечек"
        FontFamilyOpt.MONO -> "Моноширинный"
    }

val WidthOpt.label: String
    get() = when (this) {
        WidthOpt.NARROW -> "Узкая"
        WidthOpt.STANDARD -> "Стандартная"
        WidthOpt.WIDE -> "Широкая"
    }

val AlignOpt.label: String
    get() = when (this) {
        AlignOpt.LEFT -> "По левому краю"
        AlignOpt.JUSTIFY -> "По ширине"
    }

val ThemeOpt.label: String
    get() = when (this) {
        ThemeOpt.PARCHMENT -> "Пергамент"
        ThemeOpt.SEPIA -> "Сепия"
        ThemeOpt.LIGHT -> "Светлая"
        ThemeOpt.DARK -> "Ночная свеча"
        ThemeOpt.CUSTOM -> "Своя"
    }

val OrientationOpt.label: String
    get() = when (this) {
        OrientationOpt.AUTO -> "Авто"
        OrientationOpt.PORTRAIT -> "Портрет"
        OrientationOpt.LANDSCAPE -> "Альбом"
    }

val ScrollMode.label: String
    get() = when (this) {
        ScrollMode.PAGED -> "Книжные страницы"
        ScrollMode.SCROLL -> "Лента"
    }

val PageAnim.label: String
    get() = when (this) {
        PageAnim.NONE -> "Без анимации"
        PageAnim.SLIDE -> "Сдвиг"
        PageAnim.FLIP -> "Перелистывание"
    }

val Zone.label: String
    get() = when (this) {
        Zone.LEFT_EDGE -> "Левый край (узкая полоса)"
        Zone.LEFT -> "Левая часть экрана"
        Zone.CENTER -> "Центр экрана"
        Zone.RIGHT -> "Правая часть экрана"
        Zone.RIGHT_EDGE -> "Правый край (узкая полоса)"
    }

val HardwareKey.label: String
    get() = when (this) {
        HardwareKey.VOLUME_UP -> "Громкость ▲ (вверх)"
        HardwareKey.VOLUME_DOWN -> "Громкость ▼ (вниз)"
        HardwareKey.PAGE_UP -> "Страничная кнопка «назад» / стрелка влево"
        HardwareKey.PAGE_DOWN -> "Страничная кнопка «вперёд» / стрелка вправо"
    }

val VolumeKeyMode.label: String
    get() = when (this) {
        VolumeKeyMode.OFF -> "Не листают"
        VolumeKeyMode.UP_PREVIOUS -> "▲ назад, ▼ вперёд"
        VolumeKeyMode.UP_NEXT -> "▲ вперёд, ▼ назад"
    }

val Gesture.label: String
    get() = when (this) {
        Gesture.TAP -> "Касание"
        Gesture.DOUBLE_TAP -> "Двойное касание"
        Gesture.LONG_PRESS -> "Долгое нажатие"
        Gesture.VERTICAL_DRAG -> "Свайп вверх/вниз"
    }

val ReaderAction.label: String
    get() = when (this) {
        ReaderAction.NONE -> "Нет действия"
        ReaderAction.NEXT_PAGE -> "Следующая страница"
        ReaderAction.PREV_PAGE -> "Предыдущая страница"
        ReaderAction.TOGGLE_UI -> "Показать/скрыть меню"
        ReaderAction.ZOOM_TOGGLE -> "Быстрый масштаб"
        ReaderAction.OPEN_TOC -> "Оглавление"
        ReaderAction.OPEN_SETTINGS -> "Настройки"
        ReaderAction.TOGGLE_THEME -> "Сменить тему"
        ReaderAction.BRIGHTNESS -> "Яркость"
        ReaderAction.FONT_SIZE -> "Размер шрифта"
    }

val SortOpt.label: String
    get() = when (this) {
        SortOpt.ADDED -> "По дате добавления"
        SortOpt.LAST_READ -> "По последнему чтению"
        SortOpt.TITLE -> "По названию"
        SortOpt.AUTHOR -> "По автору"
    }

val FilterOpt.label: String
    get() = when (this) {
        FilterOpt.ALL -> "Все"
        FilterOpt.FAVORITES -> "Избранное"
        FilterOpt.READING -> "Читаю"
        FilterOpt.FINISHED -> "Прочитано"
        FilterOpt.HIDDEN -> "Скрытые"
    }
