package com.example.bookreader.di

import android.app.Application
import androidx.room.Room
import com.example.bookreader.data.db.ALL_MIGRATIONS
import com.example.bookreader.data.db.AppDatabase
import com.example.bookreader.data.importing.BookImporter
import com.example.bookreader.data.importing.BookStorage
import com.example.bookreader.data.repository.BookRepository
import com.example.bookreader.data.repository.DataStoreSettingsRepository
import com.example.bookreader.data.repository.RoomBookRepository
import com.example.bookreader.data.repository.SettingsRepository
import com.example.bookreader.device.DeviceCapabilities
import com.example.bookreader.device.HardwareKeyDispatcher
import com.example.bookreader.ui.reader.paged.FontSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Корень зависимостей (ручной DI). Все зависимости передаются через конструкторы,
 * поэтому любой класс можно подменить заглушкой в тестах. При росте проекта контейнер
 * без больших изменений заменяется на Hilt.
 */
class AppContainer(app: Application) {
    /** Для работы, которая должна пережить экран (сохранение позиции, импорт из «Поделиться»). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: AppDatabase =
        Room.databaseBuilder(app, AppDatabase::class.java, "reader.db")
            .addMigrations(*ALL_MIGRATIONS) // деструктивная миграция намеренно не используется
            .build()

    val storage = BookStorage(app)
    val books: BookRepository = RoomBookRepository(database.bookDao(), storage)
    val settings: SettingsRepository = DataStoreSettingsRepository(app)
    val importer = BookImporter(app, books, storage)
    val capabilities = DeviceCapabilities(app)

    /** Физические кнопки (громкость, страничные кнопки): их обрабатывает открытая читалка. */
    val hardwareKeys = HardwareKeyDispatcher()

    /** Шрифты загружаются один раз на всё приложение, а не при каждом открытии книги. */
    val fonts: FontSet by lazy { FontSet(app) }

    init {
        // Остатки прерванного импорта (временные файлы) убираем при старте
        appScope.launch { storage.cleanStaleTemp() }
    }
}
