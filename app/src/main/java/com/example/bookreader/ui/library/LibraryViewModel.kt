package com.example.bookreader.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookreader.core.book.ReadingStatus
import com.example.bookreader.core.library.FilterOpt
import com.example.bookreader.core.library.SortOpt
import com.example.bookreader.core.library.applyQuery
import com.example.bookreader.core.library.lastRead
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.data.importing.BookImporter
import com.example.bookreader.data.repository.BookRepository
import com.example.bookreader.data.repository.SettingsRepository
import com.example.bookreader.ui.common.toUserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Всё, что нужно экрану библиотеки, одним неизменяемым объектом. */
data class LibraryUiState(
    val books: List<BookEntity> = emptyList(),
    val lastRead: BookEntity? = null,
    val query: String = "",
    val sort: SortOpt = SortOpt.ADDED,
    val filter: FilterOpt = FilterOpt.ALL
)

/**
 * Состояние библиотеки. Данные текут в одну сторону: репозиторий + ввод пользователя → [uiState] → экран.
 * Экран сообщает о действиях вызовами функций.
 */
class LibraryViewModel(
    private val books: BookRepository,
    private val importer: BookImporter,
    private val settingsRepository: SettingsRepository,
    private val appScope: CoroutineScope
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val sort = MutableStateFlow(SortOpt.ADDED)
    private val filter = MutableStateFlow(FilterOpt.ALL)

    val uiState: StateFlow<LibraryUiState> = combine(books.observeAll(), query, sort, filter) { all, q, s, f ->
        LibraryUiState(all.applyQuery(q, f, s), all.lastRead(), q, s, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LibraryUiState())

    /** Общие настройки чтения (для всех книг); их можно менять прямо из библиотеки. */
    val settings: StateFlow<ReaderSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ReaderSettings())

    /** Запись идёт в [appScope], чтобы изменение не потерялось, если экран закроют сразу после него. */
    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        appScope.launch { settingsRepository.update(transform) }
    }

    // Разовые сообщения («Добавлено книг: 2»); Channel не теряет их, если экран ещё не подписался
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    fun onQueryChange(value: String) { query.value = value }
    fun onSortChange(value: SortOpt) { sort.value = value }
    fun onFilterChange(value: FilterOpt) { filter.value = value }

    /** Импорт идёт в [appScope]: пользователь может уйти с экрана, а книги всё равно должны добавиться. */
    fun import(uris: List<Uri>) {
        if (uris.isEmpty()) return
        appScope.launch {
            val report = importer.importAll(uris)
            if (!report.isEmpty) messageChannel.send(report.toUserMessage())
        }
    }

    fun toggleFavorite(book: BookEntity) = update { books.update(book.copy(isFavorite = !book.isFavorite)) }
    fun toggleHidden(book: BookEntity) = update { books.update(book.copy(isHidden = !book.isHidden)) }
    fun setStatus(book: BookEntity, status: ReadingStatus) = update { books.update(book.copy(status = status.id)) }
    fun delete(book: BookEntity) = update { books.delete(book) }

    fun editInfo(book: BookEntity, title: String, author: String) = update {
        books.update(book.copy(title = title.ifBlank { book.title }, author = author.ifBlank { null }))
    }

    private fun update(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
