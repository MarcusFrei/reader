package com.example.bookreader.core.library

import com.example.bookreader.core.book.ReadingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryQueryTest {
    private data class Item(
        override val title: String,
        override val author: String? = null,
        override val readingStatus: ReadingStatus = ReadingStatus.NEW,
        override val isFavorite: Boolean = false,
        override val isHidden: Boolean = false,
        override val addedAt: Long = 0,
        override val lastOpenedAt: Long? = null
    ) : LibraryItem

    private val items = listOf(
        Item("Война и мир", "Толстой", ReadingStatus.READING, isFavorite = true, addedAt = 3, lastOpenedAt = 100),
        Item("Анна Каренина", "Толстой", ReadingStatus.FINISHED, addedAt = 1, lastOpenedAt = 50),
        Item("Мастер и Маргарита", "Булгаков", addedAt = 2),
        Item("Секретная", "Аноним", isHidden = true, addedAt = 4, lastOpenedAt = 999),
        Item("dune", null, ReadingStatus.READING, addedAt = 5, lastOpenedAt = 10)
    )

    private fun titles(filter: FilterOpt = FilterOpt.ALL, sort: SortOpt = SortOpt.ADDED, q: String = "") =
        items.applyQuery(q, filter, sort).map { it.title }

    @Test fun `hidden books are excluded everywhere except the hidden filter`() {
        assertEquals(false, titles().contains("Секретная"))
        assertEquals(listOf("Секретная"), titles(FilterOpt.HIDDEN))
        assertEquals(false, titles(FilterOpt.READING).contains("Секретная"))
    }

    @Test fun `filters by status and favorites`() {
        assertEquals(listOf("dune", "Война и мир"), titles(FilterOpt.READING))
        assertEquals(listOf("Анна Каренина"), titles(FilterOpt.FINISHED))
        assertEquals(listOf("Война и мир"), titles(FilterOpt.FAVORITES))
    }

    @Test fun `search matches title or author ignoring case`() {
        assertEquals(setOf("Война и мир", "Анна Каренина"), titles(q = "толстой").toSet())
        assertEquals(listOf("dune"), titles(q = "DUN"))
        assertEquals(emptyList<String>(), titles(q = "нет такой"))
        assertEquals(titles(), titles(q = "   "))
    }

    @Test fun `sorting`() {
        assertEquals(listOf("dune", "Война и мир", "Мастер и Маргарита", "Анна Каренина"), titles(sort = SortOpt.ADDED))
        assertEquals(listOf("Война и мир", "Анна Каренина", "dune", "Мастер и Маргарита"), titles(sort = SortOpt.LAST_READ))
        assertEquals(listOf("dune", "Анна Каренина", "Война и мир", "Мастер и Маргарита"), titles(sort = SortOpt.TITLE))
        // автор null идёт первым, затем Булгаков, затем Толстой (равные сохраняют порядок)
        assertEquals(listOf("dune", "Мастер и Маргарита", "Война и мир", "Анна Каренина"), titles(sort = SortOpt.AUTHOR))
    }

    @Test fun `lastRead ignores hidden books and never opened ones`() {
        assertEquals("Война и мир", items.lastRead()?.title)
        assertNull(listOf(Item("x"), Item("y", isHidden = true, lastOpenedAt = 5)).lastRead())
    }
}
