package com.example.bookreader.ui.reader.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bookreader.core.book.ChapterRef
import com.example.bookreader.core.gestures.Gesture
import com.example.bookreader.core.gestures.HardwareKey
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import com.example.bookreader.core.gestures.defaultGestures
import com.example.bookreader.core.gestures.defaultKeyBindings
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.ui.common.label

/** Оглавление: выбор главы. */
@Composable
fun TocDialog(chapters: List<ChapterRef>, onPick: (blockIndex: Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Оглавление") },
        text = {
            LazyColumn {
                itemsIndexed(chapters) { _, chapter ->
                    TextButton(onClick = { onPick(chapter.blockIndex) }, modifier = Modifier.fillMaxWidth()) {
                        Text(chapter.title, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

/**
 * Расширенные настройки: что делает каждое касание экрана и каждая кнопка устройства.
 * Касания и кнопки хранятся в настройках как таблицы «что нажали → действие».
 */
@Composable
fun AdvancedSettingsDialog(settings: ReaderSettings, onChange: SettingsChange, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Расширенные настройки") },
        text = {
            LazyColumn {
                item(key = "hint") {
                    Text(
                        "Выберите действие для каждого касания и каждой кнопки. «Нет действия» — ничего не происходит. " +
                            "Если убрать все способы открыть меню, центр экрана всё равно будет его показывать.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item(key = "touch-title") { GroupTitle("Касания экрана") }
                Zone.entries.forEach { zone ->
                    item(key = zone.name) {
                        Text(
                            zone.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    Gesture.entries.forEach { gesture ->
                        item(key = "${zone.name}|${gesture.name}") { GestureRow(zone, gesture, settings, onChange) }
                    }
                }
                item(key = "keys-title") { GroupTitle("Кнопки устройства") }
                HardwareKey.entries.forEach { key ->
                    item(key = "key-${key.name}") { KeyRow(key, settings, onChange) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
        dismissButton = {
            TextButton(onClick = {
                onChange { it.copy(gestures = defaultGestures(), keyBindings = defaultKeyBindings()) }
            }) { Text("Сбросить") }
        }
    )
}

@Composable
private fun GroupTitle(title: String) {
    Text(
        title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 18.dp)
    )
}

@Composable
private fun GestureRow(zone: Zone, gesture: Gesture, settings: ReaderSettings, onChange: SettingsChange) {
    val options = ReaderAction.entries.filter { it.isAllowedFor(gesture) }
    ActionRow(gesture.label, settings.actionFor(zone, gesture), options) { action ->
        onChange { it.withGesture(zone, gesture, action) }
    }
}

@Composable
private fun KeyRow(key: HardwareKey, settings: ReaderSettings, onChange: SettingsChange) {
    val options = ReaderAction.entries.filter { it.isAllowedFor(Gesture.TAP) } // кнопка — это «нажатие»
    ActionRow(key.label, settings.actionForKey(key), options) { action ->
        onChange { it.withKeyAction(key, action) }
    }
}

/** Строка «что нажали — действие» с выпадающим списком действий. */
@Composable
private fun ActionRow(title: String, current: ReaderAction, options: List<ReaderAction>, onPick: (ReaderAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box {
            TextButton(onClick = { open = true }) { Text(current.label) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        onClick = {
                            onPick(action)
                            open = false
                        }
                    )
                }
            }
        }
    }
}
