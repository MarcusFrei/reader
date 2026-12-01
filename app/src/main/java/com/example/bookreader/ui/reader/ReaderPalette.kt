package com.example.bookreader.ui.reader

import androidx.compose.ui.graphics.Color
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.core.settings.ThemeOpt

/** Цвета бумаги, чернил и акцента (заголовки, рамка). */
class ReaderColors(val bg: Color, val fg: Color, val accent: Color)

/** Палитра темы чтения. Цвета живут в UI-слое, а core хранит только выбранную тему. */
fun ReaderSettings.colors(forTheme: ThemeOpt = theme): ReaderColors = when (forTheme) {
    ThemeOpt.PARCHMENT -> ReaderColors(Color(0xFFEADFC1), Color(0xFF2B1D12), Color(0xFF7A1F1B))
    ThemeOpt.SEPIA -> ReaderColors(Color(0xFFF4ECD8), Color(0xFF5B4636), Color(0xFF8A4B2A))
    ThemeOpt.LIGHT -> ReaderColors(Color(0xFFFFFFFF), Color(0xFF1C1C1C), Color(0xFF7A1F1B))
    ThemeOpt.DARK -> ReaderColors(Color(0xFF17110B), Color(0xFFD9C7A0), Color(0xFFC9983A))
    ThemeOpt.CUSTOM -> ReaderColors(Color(customBg), Color(customFg), Color(customFg))
}

/** Порядок переключения темы жестом «Сменить тему» (своя тема в цикл не входит). */
private val THEME_CYCLE = listOf(ThemeOpt.PARCHMENT, ThemeOpt.SEPIA, ThemeOpt.LIGHT, ThemeOpt.DARK)

fun ThemeOpt.next(): ThemeOpt {
    val index = THEME_CYCLE.indexOf(this)
    return if (index < 0) ThemeOpt.PARCHMENT else THEME_CYCLE[(index + 1) % THEME_CYCLE.size]
}
