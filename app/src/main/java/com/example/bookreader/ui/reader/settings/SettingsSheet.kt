@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.bookreader.ui.reader.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bookreader.core.settings.AlignOpt
import com.example.bookreader.core.settings.FontFamilyOpt
import com.example.bookreader.core.settings.OrientationOpt
import com.example.bookreader.core.settings.PageAnim
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.core.settings.ScrollMode
import com.example.bookreader.core.settings.ThemeOpt
import com.example.bookreader.core.settings.WidthOpt
import com.example.bookreader.ui.common.label
import kotlin.math.roundToInt

/** Функция, которой экран меняет настройки: получает старые, возвращает новые. */
typealias SettingsChange = ((ReaderSettings) -> ReaderSettings) -> Unit

private val SLEEP_OPTIONS = listOf(0, 15, 30, 45, 60)

/** Нижний лист настроек чтения. Разделы вынесены в отдельные функции — каждая отвечает за свою группу. */
@Composable
fun SettingsSheet(
    settings: ReaderSettings,
    perBook: Boolean,
    sleepMinutes: Int,
    onDismiss: () -> Unit,
    onChange: SettingsChange,
    onPerBookChange: (Boolean) -> Unit,
    onSleepChange: (Int) -> Unit,
    onOpenGestures: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SwitchRow("Только для этой книги", perBook, onPerBookChange)
            TypographySection(settings, onChange)
            PageLayoutSection(settings, onChange)
            ThemeSection(settings, onChange)
            BehaviorSection(settings, sleepMinutes, onChange, onSleepChange)
            Button(onClick = onOpenGestures, modifier = Modifier.fillMaxWidth()) { Text("Настроить жесты") }
        }
    }
}

@Composable
private fun TypographySection(s: ReaderSettings, onChange: SettingsChange) {
    SectionTitle("Шрифт")
    SliderRow("Размер", s.fontSize, 10f..40f, { "${it.roundToInt()}" }) { v -> onChange { it.copy(fontSize = v) } }
    ChipsRow("Семейство", FontFamilyOpt.entries, s.fontFamily, { it.label }) { v -> onChange { it.copy(fontFamily = v) } }
    SwitchRow("Жирное начертание", s.bold) { v -> onChange { it.copy(bold = v) } }
    SliderRow("Межстрочный интервал", s.lineSpacing, 1.0f..2.0f, { "%.2f".format(it) }) { v ->
        onChange { it.copy(lineSpacing = v) }
    }
    ChipsRow("Выравнивание", AlignOpt.entries, s.align, { it.label }) { v -> onChange { it.copy(align = v) } }
    SwitchRow("Буквица в начале главы", s.dropCap) { v -> onChange { it.copy(dropCap = v) } }
}

@Composable
private fun PageLayoutSection(s: ReaderSettings, onChange: SettingsChange) {
    SectionTitle("Страница")
    ChipsRow("Ширина текста", WidthOpt.entries, s.width, { it.label }) { v -> onChange { it.copy(width = v) } }
    MarginSlider("Поле слева", s.marginLeft, 64f) { v -> onChange { it.copy(marginLeft = v) } }
    MarginSlider("Поле справа", s.marginRight, 64f) { v -> onChange { it.copy(marginRight = v) } }
    MarginSlider("Поле сверху", s.marginTop, 96f) { v -> onChange { it.copy(marginTop = v) } }
    MarginSlider("Поле снизу", s.marginBottom, 96f) { v -> onChange { it.copy(marginBottom = v) } }
    SwitchRow("Рамка страницы", s.pageFrame) { v -> onChange { it.copy(pageFrame = v) } }
}

@Composable
private fun MarginSlider(title: String, value: Int, max: Float, onChange: (Int) -> Unit) {
    SliderRow(title, value.toFloat(), 0f..max, { "${it.roundToInt()}" }) { onChange(it.roundToInt()) }
}

@Composable
private fun ThemeSection(s: ReaderSettings, onChange: SettingsChange) {
    SectionTitle("Тема и яркость")
    ChipsRow("Тема", ThemeOpt.entries, s.theme, { it.label }) { v -> onChange { it.copy(theme = v) } }
    if (s.theme == ThemeOpt.CUSTOM) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HexColorField("Фон (RRGGBB)", s.customBg, Modifier.weight(1f)) { c -> onChange { it.copy(customBg = c) } }
            HexColorField("Текст (RRGGBB)", s.customFg, Modifier.weight(1f)) { c -> onChange { it.copy(customFg = c) } }
        }
    }
    SwitchRow("Системная яркость", s.usesSystemBrightness) { system ->
        onChange { it.copy(brightness = if (system) ReaderSettings.SYSTEM_BRIGHTNESS else DEFAULT_CUSTOM_BRIGHTNESS) }
    }
    if (!s.usesSystemBrightness) {
        SliderRow("Яркость", s.brightness, 0.02f..1f, { "${(it * 100).roundToInt()}%" }) { v ->
            onChange { it.copy(brightness = v) }
        }
    }
    SwitchRow("Ночная тема по времени", s.autoNight) { v -> onChange { it.copy(autoNight = v) } }
    if (s.autoNight) {
        HourSlider("Начало", s.nightStartMin) { m -> onChange { it.copy(nightStartMin = m) } }
        HourSlider("Конец", s.nightEndMin) { m -> onChange { it.copy(nightEndMin = m) } }
    }
}

private const val DEFAULT_CUSTOM_BRIGHTNESS = 0.6f

@Composable
private fun HourSlider(title: String, minutes: Int, onChange: (Int) -> Unit) {
    SliderRow(title, (minutes / 60).toFloat(), 0f..23f, { "${it.roundToInt()}:00" }, steps = 22) {
        onChange(it.roundToInt() * 60)
    }
}

@Composable
private fun BehaviorSection(
    s: ReaderSettings,
    sleepMinutes: Int,
    onChange: SettingsChange,
    onSleepChange: (Int) -> Unit
) {
    SectionTitle("Режим чтения")
    ChipsRow("Режим", ScrollMode.entries, s.scrollMode, { it.label }) { v -> onChange { it.copy(scrollMode = v) } }
    ChipsRow("Анимация страниц", PageAnim.entries, s.pageAnim, { it.label }) { v -> onChange { it.copy(pageAnim = v) } }
    ChipsRow("Ориентация", OrientationOpt.entries, s.orientation, { it.label }) { v -> onChange { it.copy(orientation = v) } }
    SwitchRow("Не выключать экран", s.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
    SwitchRow("Защита от случайного выхода", s.exitGuard) { v -> onChange { it.copy(exitGuard = v) } }
    ChipsRow("Таймер сна", SLEEP_OPTIONS, sleepMinutes, { if (it == 0) "Выкл" else "$it мин" }, onSleepChange)
}
