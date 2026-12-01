package com.example.bookreader.ui.library.components

import android.content.pm.PackageInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.example.bookreader.core.book.ReadingStatus
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.ui.library.LibraryViewModel
import com.example.bookreader.ui.theme.OrnamentDivider

private enum class MenuMode { MENU, EDIT, CONFIRM_DELETE }

/** Меню книги (долгое нажатие): избранное, статус, правка, скрытие, удаление. */
@Composable
fun BookMenuDialog(book: BookEntity, vm: LibraryViewModel, onDismiss: () -> Unit) {
    var mode by remember { mutableStateOf(MenuMode.MENU) }
    when (mode) {
        MenuMode.EDIT -> EditInfoDialog(book, onSave = { title, author -> vm.editInfo(book, title, author); onDismiss() }, onDismiss = onDismiss)
        MenuMode.CONFIRM_DELETE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Удалить книгу?") },
            text = { Text(book.title) },
            confirmButton = { TextButton(onClick = { vm.delete(book); onDismiss() }) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
        )
        MenuMode.MENU -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(book.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    val done = { onDismiss() }
                    MenuItem(if (book.isFavorite) "Убрать из избранного" else "В избранное") { vm.toggleFavorite(book); done() }
                    MenuItem("Статус: не начата") { vm.setStatus(book, ReadingStatus.NEW); done() }
                    MenuItem("Статус: читаю") { vm.setStatus(book, ReadingStatus.READING); done() }
                    MenuItem("Статус: прочитана") { vm.setStatus(book, ReadingStatus.FINISHED); done() }
                    MenuItem("Изменить название и автора") { mode = MenuMode.EDIT }
                    MenuItem(if (book.isHidden) "Показать в библиотеке" else "Скрыть из библиотеки") { vm.toggleHidden(book); done() }
                    MenuItem("Удалить") { mode = MenuMode.CONFIRM_DELETE }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
        )
    }
}

@Composable
private fun EditInfoDialog(book: BookEntity, onSave: (title: String, author: String) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(book.title) }
    var author by remember { mutableStateOf(book.author.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Изменить информацию") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") })
                OutlinedTextField(author, { author = it }, label = { Text("Автор") })
            }
        },
        confirmButton = { TextButton(onClick = { onSave(title, author) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
    }
}

/** «О программе»: версия и подсказка про обновление поверх установленной. */
@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val info: PackageInfo? = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = info?.versionName ?: "?"
    val versionCode = info?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Читалка") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrnamentDivider()
                Text("Версия $versionName (сборка $versionCode)", style = MaterialTheme.typography.bodyLarge)
                Text("Форматы: EPUB, FB2, TXT. Архивы: ZIP, 7z, RAR (RAR4).", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Обновление: скачайте новый APK и установите поверх — библиотека, закладки и настройки сохранятся.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}
