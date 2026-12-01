package com.example.bookreader.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.book.ReadingStatus
import com.example.bookreader.core.book.parser.BookParsers
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.core.settings.ReaderSettingsJson
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.data.repository.BookRepository
import com.example.bookreader.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Почему книгу не удалось открыть. Текст для пользователя формирует экран. */
sealed interface ReaderError {
    data object BookNotFound : ReaderError
    data object UnsupportedFormat : ReaderError
    data object EmptyBook : ReaderError
    data class Failed(val details: String?) : ReaderError
}

sealed interface LoadState {
    data object Loading : LoadState
    data class Ready(val content: BookContent, val startBlock: Int, val startOffset: Int) : LoadState
    data class Error(val reason: ReaderError) : LoadState
}

/**
 * Состояние читалки: загрузка книги, эффективные настройки (книга → глобальные) и сохранение позиции.
 * Запись, которая не должна потеряться при закрытии экрана, выполняется в [appScope].
 */
class ReaderViewModel(
    private val bookId: Long,
    private val books: BookRepository,
    private val settingsRepository: SettingsRepository,
    private val appScope: CoroutineScope,
    private val cpu: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    val book: StateFlow<BookEntity?> =
        books.observe(bookId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val globalSettings: StateFlow<ReaderSettings?> =
        settingsRepository.settings.map<ReaderSettings, ReaderSettings?> { it }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Настройки книги, если они заданы индивидуально, иначе глобальные; null — пока не загружены. */
    val settings: StateFlow<ReaderSettings?> = combine(book, globalSettings) { book, global ->
        val bookJson = book?.settingsJson
        if (bookJson != null) ReaderSettingsJson.decode(bookJson) else global
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val hasBookSettings: StateFlow<Boolean> =
        book.map { it?.settingsJson != null }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _loadState = MutableStateFlow<LoadState>(LoadState.Loading)
    val loadState: StateFlow<LoadState> = _loadState

    // Чтение-изменение-запись настроек выполняется под замком: два быстрых изменения не затрут друг друга
    private val settingsLock = Mutex()

    init {
        viewModelScope.launch { _loadState.value = load() }
    }

    private suspend fun load(): LoadState {
        val entity = books.get(bookId) ?: return LoadState.Error(ReaderError.BookNotFound)
        val format = entity.bookFormat ?: return LoadState.Error(ReaderError.UnsupportedFormat)
        return try {
            val content = withContext(cpu) { BookParsers.readContent(File(entity.filePath), format, entity.title) }
            if (content.isEmpty) {
                LoadState.Error(ReaderError.EmptyBook)
            } else {
                books.markOpened(bookId)
                LoadState.Ready(content, entity.lastIndex, entity.lastOffset)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadState.Error(ReaderError.Failed(e.message))
        }
    }

    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        appScope.launch {
            settingsLock.withLock {
                val bookJson = books.get(bookId)?.settingsJson
                if (bookJson != null) {
                    val updated = transform(ReaderSettingsJson.decode(bookJson))
                    books.saveBookSettings(bookId, ReaderSettingsJson.encode(updated))
                } else {
                    settingsRepository.update(transform)
                }
            }
        }
    }

    /** Включает или выключает индивидуальные настройки: при включении копируются текущие. */
    fun setBookSettingsEnabled(enabled: Boolean) {
        val current = settings.value ?: return
        appScope.launch {
            settingsLock.withLock {
                books.saveBookSettings(bookId, if (enabled) ReaderSettingsJson.encode(current) else null)
            }
        }
    }

    fun savePosition(block: Int, offset: Int, totalBlocks: Int) {
        if (totalBlocks <= 0) return
        val progress = if (totalBlocks <= 1) 0f else block.toFloat() / (totalBlocks - 1)
        appScope.launch {
            val current = ReadingStatus.fromId(book.value?.status ?: ReadingStatus.NEW.id)
            val status = ReadingStatus.afterReading(current, progress, hasMoved = block > 0 || offset > 0)
            books.savePosition(bookId, block, offset, progress, status.id)
        }
    }
}
