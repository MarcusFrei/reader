package com.example.bookreader.data.repository

import com.example.bookreader.data.db.BookDao
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.data.importing.BookStorage
import kotlinx.coroutines.flow.Flow

/** Доступ к библиотеке книг. Интерфейс позволяет подменять хранилище заглушкой в тестах. */
interface BookRepository {
    fun observeAll(): Flow<List<BookEntity>>
    fun observe(id: Long): Flow<BookEntity?>
    suspend fun get(id: Long): BookEntity?
    suspend fun insert(book: BookEntity): Long
    suspend fun update(book: BookEntity)

    /** Удаляет книгу вместе с файлами (текст и обложка). */
    suspend fun delete(book: BookEntity)

    suspend fun savePosition(id: Long, block: Int, offset: Int, progress: Float, status: String)
    suspend fun saveBookSettings(id: Long, json: String?)
    suspend fun markOpened(id: Long)
}

class RoomBookRepository(
    private val dao: BookDao,
    private val storage: BookStorage,
    private val clock: () -> Long = System::currentTimeMillis
) : BookRepository {
    override fun observeAll() = dao.observeAll()
    override fun observe(id: Long) = dao.observe(id)
    override suspend fun get(id: Long) = dao.get(id)
    override suspend fun insert(book: BookEntity) = dao.insert(book)
    override suspend fun update(book: BookEntity) = dao.update(book)

    override suspend fun delete(book: BookEntity) {
        storage.deleteFiles(book)
        dao.delete(book)
    }

    override suspend fun savePosition(id: Long, block: Int, offset: Int, progress: Float, status: String) =
        dao.savePosition(id, block, offset, progress, status, clock())

    override suspend fun saveBookSettings(id: Long, json: String?) = dao.saveSettings(id, json)
    override suspend fun markOpened(id: Long) = dao.touch(id, clock())
}
