package com.example.bookreader.core.book

/** Поддерживаемые форматы книг. */
enum class BookFormat(val id: String, private val extensions: Set<String>) {
    EPUB("epub", setOf("epub")),
    FB2("fb2", setOf("fb2")),
    TXT("txt", setOf("txt"));

    companion object {
        val supportedExtensions: Set<String> = entries.flatMap { it.extensions }.toSet()

        fun fromId(id: String): BookFormat? = entries.firstOrNull { it.id == id }

        /** Определяет формат по имени файла, а если расширения нет — по MIME-типу. */
        fun detect(fileName: String, mime: String = ""): BookFormat? {
            val ext = extensionOf(fileName)
            entries.firstOrNull { ext in it.extensions }?.let { return it }
            val m = mime.lowercase()
            return when {
                m.contains("epub") -> EPUB
                m.contains("fictionbook") -> FB2
                m == "text/plain" -> TXT
                else -> null
            }
        }

        /** PDF распознаём отдельно, чтобы дать понятное сообщение вместо «неизвестный формат». */
        fun isPdf(fileName: String, mime: String = ""): Boolean =
            extensionOf(fileName) == "pdf" || mime.lowercase().contains("pdf")

        fun extensionOf(fileName: String): String = fileName.substringAfterLast('.', "").lowercase()
    }
}

/** Статус чтения. Автоматически может только «расти»: new → reading → finished. */
enum class ReadingStatus(val id: String) {
    NEW("new"), READING("reading"), FINISHED("finished");

    companion object {
        fun fromId(id: String): ReadingStatus = entries.firstOrNull { it.id == id } ?: NEW

        /** Статус после того, как пользователь дочитал до [progress] и находится в позиции [hasMoved]. */
        fun afterReading(current: ReadingStatus, progress: Float, hasMoved: Boolean): ReadingStatus = when {
            current == FINISHED -> FINISHED
            progress >= FINISH_THRESHOLD -> FINISHED
            hasMoved -> READING
            else -> current
        }

        const val FINISH_THRESHOLD = 0.98f
    }
}
