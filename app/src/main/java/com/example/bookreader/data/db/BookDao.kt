package com.example.bookreader.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observe(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun get(id: Long): BookEntity?

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Delete
    suspend fun delete(book: BookEntity)

    @Query(
        "UPDATE books SET lastIndex = :index, lastOffset = :offset, progress = :progress, " +
            "status = :status, lastOpenedAt = :now WHERE id = :id"
    )
    suspend fun savePosition(id: Long, index: Int, offset: Int, progress: Float, status: String, now: Long)

    @Query("UPDATE books SET settingsJson = :json WHERE id = :id")
    suspend fun saveSettings(id: Long, json: String?)

    @Query("UPDATE books SET lastOpenedAt = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)
}
