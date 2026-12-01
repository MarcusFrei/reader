package com.example.bookreader.ui.reader.paged

import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.pagination.LayoutProvider
import com.example.bookreader.core.pagination.Page
import com.example.bookreader.core.pagination.paginate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Разбивает книгу на страницы в фоне. Отмена корутины прерывает вёрстку
 * (проверка идёт на каждом отчёте о прогрессе).
 */
suspend fun paginateBook(
    content: BookContent,
    geometry: PageGeometry,
    fonts: FontSet,
    onProgress: (Float) -> Unit
): List<Page> = withContext(Dispatchers.Default) {
    val context = coroutineContext
    // Цвета на разбиение не влияют, поэтому передаём нули
    val factory = TextLayoutFactory(content, geometry, fonts, textColor = 0, accentColor = 0)
    paginate(
        blocks = content.blocks,
        chapterStarts = content.chapters.map { it.blockIndex }.toHashSet(),
        config = geometry.toPaginationConfig(),
        layouts = LayoutProvider { factory.create(it) }
    ) { progress ->
        context.ensureActive()
        onProgress(progress)
    }
}
