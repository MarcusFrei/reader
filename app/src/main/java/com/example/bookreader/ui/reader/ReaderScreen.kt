package com.example.bookreader.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bookreader.di.AppContainer
import com.example.bookreader.ui.common.VMFactory

/** Вход на экран чтения: загружает книгу и показывает ожидание, ошибку или саму читалку. */
@Composable
fun ReaderScreen(bookId: Long, container: AppContainer, onClose: () -> Unit) {
    val vm: ReaderViewModel = viewModel(
        key = "reader-$bookId",
        factory = VMFactory { ReaderViewModel(bookId, container.books, container.settings, container.appScope) }
    )
    val loadState by vm.loadState.collectAsState()
    val settings by vm.settings.collectAsState()
    val hasBookSettings by vm.hasBookSettings.collectAsState()
    val book by vm.book.collectAsState()

    when (val state = loadState) {
        is LoadState.Error -> ReaderErrorView(state.reason, onClose)
        is LoadState.Ready -> {
            val current = settings
            if (current == null) {
                LoadingView()
            } else {
                ReaderShell(
                    vm = vm,
                    ready = state,
                    settings = current,
                    hasBookSettings = hasBookSettings,
                    title = book?.title.orEmpty(),
                    fonts = container.fonts,
                    keys = container.hardwareKeys,
                    onClose = onClose
                )
            }
        }
        LoadState.Loading -> LoadingView()
    }
}

@Composable
private fun LoadingView() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun ReaderErrorView(reason: ReaderError, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(reason.describe(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClose) { Text("Назад в библиотеку") }
    }
}

private fun ReaderError.describe(): String = when (this) {
    ReaderError.BookNotFound -> "Книга не найдена"
    ReaderError.UnsupportedFormat -> "Формат книги не поддерживается"
    ReaderError.EmptyBook -> "В книге не найден текст"
    is ReaderError.Failed -> "Не удалось открыть книгу" + (details?.let { ": $it" } ?: "")
}
