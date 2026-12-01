package com.example.bookreader.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.bookreader.core.book.BookFormat
import com.example.bookreader.core.book.ReadingStatus
import com.example.bookreader.core.library.LibraryItem

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    override val title: String,
    override val author: String?,
    val format: String,            // BookFormat.id
    val filePath: String,
    val coverPath: String?,
    override val addedAt: Long,
    override val lastOpenedAt: Long? = null,
    val status: String = ReadingStatus.NEW.id,
    val rating: Int? = null,
    override val isFavorite: Boolean = false,
    override val isHidden: Boolean = false,
    val progress: Float = 0f,
    val lastIndex: Int = 0,        // позиция чтения: индекс блока текста
    @ColumnInfo(defaultValue = "0") val lastOffset: Int = 0, // смещение символа внутри блока (схема v2)
    val settingsJson: String? = null // индивидуальные настройки книги
) : LibraryItem {

    /** Типизированные представления «строковых» колонок: остальной код строки не видит. */
    override val readingStatus: ReadingStatus get() = ReadingStatus.fromId(status)
    val bookFormat: BookFormat? get() = BookFormat.fromId(format)
}
