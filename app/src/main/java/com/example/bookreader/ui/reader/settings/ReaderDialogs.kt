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
import com.example.bookreader.core.gestures.ReaderAction
import com.example.bookreader.core.gestures.Zone
import com.example.bookreader.core.gestures.defaultGestures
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

/** Редактор таблицы «зона × жест → действие». */
@Composable
fun GestureDialog(settings: ReaderSettings, onChange: SettingsChange, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Жесты") },
        text = {
            LazyColumn {
                Zone.entries.forEach { zone ->
                    item(key = zone.name) {
                        Text(
                            zone.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    Gesture.entries.forEach { gesture ->
                        item(key = "${zone.name}|${gesture.name}") { GestureRow(zone, gesture, settings, onChange) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
        dismissButton = {
            TextButton(onClick = { onChange { it.copy(gestures = defaultGestures()) } }) { Text("Сбросить") }
        }
    )
}

@Composable
private fun GestureRow(zone: Zone, gesture: Gesture, settings: ReaderSettings, onChange: SettingsChange) {
    var open by remember { mutableStateOf(false) }
    val current = settings.actionFor(zone, gesture)
    val options = ReaderAction.entries.filter { it.isAllowedFor(gesture) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(gesture.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box {
            TextButton(onClick = { open = true }) { Text(current.label) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        onClick = {
                            onChange { it.withGesture(zone, gesture, action) }
                            open = false
                        }
                    )
                }
            }
        }
    }
}
