package com.example.bookreader.core.library

import com.example.bookreader.core.book.ReadingStatus

enum class SortOpt { ADDED, LAST_READ, TITLE, AUTHOR }

enum class FilterOpt { ALL, FAVORITES, READING, FINISHED, HIDDEN }

/** То, что нужно знать о книге для поиска, фильтрации и сортировки. */
interface LibraryItem {
    val title: String
    val author: String?
    val readingStatus: ReadingStatus
    val isFavorite: Boolean
    val isHidden: Boolean
    val addedAt: Long
    val lastOpenedAt: Long?
}

/** Применяет фильтр, поиск по названию/автору и сортировку. Скрытые книги видны только в фильтре HIDDEN. */
fun <T : LibraryItem> List<T>.applyQuery(query: String, filter: FilterOpt, sort: SortOpt): List<T> {
    val filtered = when (filter) {
        FilterOpt.HIDDEN -> filter { it.isHidden }
        else -> filter { !it.isHidden }.filter { matches(it, filter) }
    }
    val searched = if (query.isBlank()) filtered else filtered.filter {
        it.title.contains(query, ignoreCase = true) || it.author?.contains(query, ignoreCase = true) == true
    }
    return when (sort) {
        SortOpt.ADDED -> searched.sortedByDescending { it.addedAt }
        SortOpt.LAST_READ -> searched.sortedByDescending { it.lastOpenedAt ?: 0L }
        SortOpt.TITLE -> searched.sortedBy { it.title.lowercase() }
        SortOpt.AUTHOR -> searched.sortedBy { (it.author ?: "").lowercase() }
    }
}

/** Последняя открытая (не скрытая) книга — для кнопки «Продолжить чтение». */
fun <T : LibraryItem> List<T>.lastRead(): T? =
    filter { !it.isHidden && it.lastOpenedAt != null }.maxByOrNull { it.lastOpenedAt ?: 0L }

private fun matches(item: LibraryItem, filter: FilterOpt): Boolean = when (filter) {
    FilterOpt.ALL -> true
    FilterOpt.FAVORITES -> item.isFavorite
    FilterOpt.READING -> item.readingStatus == ReadingStatus.READING
    FilterOpt.FINISHED -> item.readingStatus == ReadingStatus.FINISHED
    FilterOpt.HIDDEN -> item.isHidden
}
