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
import androidx.compose.material3.MaterialTheme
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
import com.example.bookreader.core.settings.VolumeKeyMode
import com.example.bookreader.core.settings.WidthOpt
import com.example.bookreader.ui.common.label
import kotlin.math.roundToInt

/** Функция, которой экран меняет настройки: получает старые, возвращает новые. */
typealias SettingsChange = ((ReaderSettings) -> ReaderSettings) -> Unit

/** То, что есть только внутри читалки: настройки отдельной книги и таймер сна. */
class ReaderOnlyOptions(
    val perBook: Boolean,
    val onPerBookChange: (Boolean) -> Unit,
    val sleepMinutes: Int,
    val onSleepChange: (Int) -> Unit
)

private val SLEEP_OPTIONS = listOf(0, 15, 30, 45, 60)
private const val DEFAULT_CUSTOM_BRIGHTNESS = 0.6f

/**
 * Настройки чтения. Один и тот же лист открывается из читалки (с [readerOnly]) и из библиотеки
 * (общие настройки для всех книг, [readerOnly] = null).
 */
@Composable
fun SettingsSheet(
    settings: ReaderSettings,
    readerOnly: ReaderOnlyOptions?,
    onDismiss: () -> Unit,
    onChange: SettingsChange,
    onOpenAdvanced: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Настройки чтения", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            ScopeSection(readerOnly)
            SettingsPreview(settings)
            TextSection(settings, onChange)
            PageSection(settings, onChange)
            AppearanceSection(settings, onChange)
            TurningSection(settings, onChange)
            ScreenSection(settings, readerOnly, onChange)
            PerformanceSection(settings, onChange)
            AdvancedSection(onOpenAdvanced)
        }
    }
}

@Composable
private fun ScopeSection(readerOnly: ReaderOnlyOptions?) {
    if (readerOnly == null) {
        HintText("Это общие настройки для всех книг. Для отдельной книги их можно изменить внутри читалки.")
    } else {
        SettingsSection(title = "Для какой книги") {
            SwitchRow(
                title = "Только для этой книги",
                checked = readerOnly.perBook,
                description = if (readerOnly.perBook) "Изменения касаются только этой книги" else "Изменения касаются всех книг",
                onChecked = readerOnly.onPerBookChange
            )
        }
    }
}

@Composable
private fun TextSection(s: ReaderSettings, onChange: SettingsChange) {
    SettingsSection("Текст", "Образец выше показывает, как будет выглядеть книга") {
        SliderRow(
            "Размер шрифта", s.fontSize, 10f..40f, { "${it.roundToInt()}" },
            description = "Страницы пересчитаются, когда ползунок остановится"
        ) { v -> onChange { it.copy(fontSize = v) } }
        ChipsRow("Шрифт", FontFamilyOpt.entries, s.fontFamily, { it.label }) { v -> onChange { it.copy(fontFamily = v) } }
        SwitchRow("Жирный шрифт", s.bold) { v -> onChange { it.copy(bold = v) } }
        SliderRow("Расстояние между строками", s.lineSpacing, 1.0f..2.0f, { "%.2f".format(it) }) { v ->
            onChange { it.copy(lineSpacing = v) }
        }
        ChipsRow("Выравнивание", AlignOpt.entries, s.align, { it.label }) { v -> onChange { it.copy(align = v) } }
    }
}

@Composable
private fun PageSection(s: ReaderSettings, onChange: SettingsChange) {
    SettingsSection("Страница", "Размеры текстового поля и украшения") {
        ChipsRow("Ширина текста", WidthOpt.entries, s.width, { it.label }) { v -> onChange { it.copy(width = v) } }
        MarginSlider("Отступ слева", s.marginLeft, 64f) { v -> onChange { it.copy(marginLeft = v) } }
        MarginSlider("Отступ справа", s.marginRight, 64f) { v -> onChange { it.copy(marginRight = v) } }
        MarginSlider("Отступ сверху", s.marginTop, 96f) { v -> onChange { it.copy(marginTop = v) } }
        MarginSlider("Отступ снизу", s.marginBottom, 96f) { v -> onChange { it.copy(marginBottom = v) } }
        SwitchRow("Рамка вокруг страницы", s.pageFrame) { v -> onChange { it.copy(pageFrame = v) } }
        SwitchRow("Буквица в начале главы", s.dropCap, "Большая первая буква, как в старинных книгах") { v ->
            onChange { it.copy(dropCap = v) }
        }
    }
}

@Composable
private fun MarginSlider(title: String, value: Int, max: Float, onChange: (Int) -> Unit) {
    SliderRow(title, value.toFloat(), 0f..max, { "${it.roundToInt()}" }) { onChange(it.roundToInt()) }
}

@Composable
private fun AppearanceSection(s: ReaderSettings, onChange: SettingsChange) {
    SettingsSection("Оформление", "Цвета бумаги и яркость экрана") {
        ChipsRow("Тема", ThemeOpt.entries, s.theme, { it.label }) { v -> onChange { it.copy(theme = v) } }
        if (s.theme == ThemeOpt.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HexColorField("Фон (RRGGBB)", s.customBg, Modifier.weight(1f)) { c -> onChange { it.copy(customBg = c) } }
                HexColorField("Текст (RRGGBB)", s.customFg, Modifier.weight(1f)) { c -> onChange { it.copy(customFg = c) } }
            }
        }
        SwitchRow("Яркость как в системе", s.usesSystemBrightness) { system ->
            onChange { it.copy(brightness = if (system) ReaderSettings.SYSTEM_BRIGHTNESS else DEFAULT_CUSTOM_BRIGHTNESS) }
        }
        if (!s.usesSystemBrightness) {
            SliderRow("Яркость в читалке", s.brightness, 0.02f..1f, { "${(it * 100).roundToInt()}%" }) { v ->
                onChange { it.copy(brightness = v) }
            }
        }
        SwitchRow("Ночная тема по времени", s.autoNight, "В заданные часы включается тема «Ночная свеча»") { v ->
            onChange { it.copy(autoNight = v) }
        }
        if (s.autoNight) {
            HourSlider("Включать в", s.nightStartMin) { m -> onChange { it.copy(nightStartMin = m) } }
            HourSlider("Выключать в", s.nightEndMin) { m -> onChange { it.copy(nightEndMin = m) } }
        }
    }
}

@Composable
private fun HourSlider(title: String, minutes: Int, onChange: (Int) -> Unit) {
    SliderRow(title, (minutes / 60).toFloat(), 0f..23f, { "${it.roundToInt()}:00" }, steps = 22) {
        onChange(it.roundToInt() * 60)
    }
}

@Composable
private fun TurningSection(s: ReaderSettings, onChange: SettingsChange) {
    SettingsSection("Листание", "Касание левой половины экрана листает назад, правой — вперёд, центр показывает меню") {
        ChipsRow("Режим", ScrollMode.entries, s.scrollMode, { it.label }) { v -> onChange { it.copy(scrollMode = v) } }
        ChipsRow("Анимация", PageAnim.entries, s.pageAnim, { it.label }) { v -> onChange { it.copy(pageAnim = v) } }
        ChipsRow(
            "Кнопки громкости",
            VolumeKeyMode.entries, s.volumeKeyMode, { it.label },
            description = "Листание физическими кнопками. Страничные кнопки читалок работают всегда"
        ) { v -> onChange { it.withVolumeKeyMode(v) } }
    }
}

@Composable
private fun ScreenSection(s: ReaderSettings, readerOnly: ReaderOnlyOptions?, onChange: SettingsChange) {
    SettingsSection("Экран") {
        ChipsRow("Ориентация", OrientationOpt.entries, s.orientation, { it.label }) { v -> onChange { it.copy(orientation = v) } }
        SwitchRow("Не выключать экран во время чтения", s.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
        SwitchRow(
            "Защита от случайного выхода", s.exitGuard,
            "Чтобы выйти из книги кнопкой «Назад», её нужно нажать дважды"
        ) { v -> onChange { it.copy(exitGuard = v) } }
        if (readerOnly != null) {
            ChipsRow(
                "Таймер сна", SLEEP_OPTIONS, readerOnly.sleepMinutes, { if (it == 0) "Выкл" else "$it мин" },
                description = "Через заданное время чтение остановится и экран перестанет удерживаться включённым",
                onSelect = readerOnly.onSleepChange
            )
        }
    }
}

@Composable
private fun PerformanceSection(s: ReaderSettings, onChange: SettingsChange) {
    SettingsSection("Скорость вёрстки") {
        SwitchRow(
            "Улучшенный перенос строк", s.highQualityBreaks,
            "Строки ложатся ровнее, но вёрстка длинных книг занимает заметно больше времени"
        ) { v -> onChange { it.copy(highQualityBreaks = v) } }
    }
}

@Composable
private fun AdvancedSection(onOpenAdvanced: () -> Unit) {
    SettingsSection("Расширенные настройки", "Что делает каждое касание экрана и каждая кнопка устройства") {
        Button(onClick = onOpenAdvanced, modifier = Modifier.fillMaxWidth()) { Text("Открыть расширенные настройки") }
    }
}
