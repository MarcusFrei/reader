package com.example.bookreader.core.book

/** Абзац или заголовок книги. Книга — это плоский список блоков + оглавление. */
data class Block(val text: String, val heading: Boolean = false)

/** Глава: заголовок и индекс блока, с которого она начинается. */
data class ChapterRef(val title: String, val blockIndex: Int)

/** Метаданные книги, прочитанные из файла. */
class BookMeta(val title: String, val author: String?, val cover: ByteArray?)

/** Содержимое книги. Неизменяемо после создания. */
class BookContent(val blocks: List<Block>, val chapters: List<ChapterRef>) {

    private val cumulativeWords: IntArray by lazy {
        IntArray(blocks.size + 1).also { acc ->
            for (i in blocks.indices) acc[i + 1] = acc[i] + wordCount(blocks[i].text)
        }
    }

    val isEmpty: Boolean get() = blocks.isEmpty()

    /** Сколько слов осталось, считая с указанного блока. */
    fun remainingWords(fromBlock: Int): Int =
        cumulativeWords[blocks.size] - cumulativeWords[fromBlock.coerceIn(0, blocks.size)]

    /** Глава, в которой находится блок (или null, если до первой главы). */
    fun chapterAt(block: Int): ChapterRef? = chapters.lastOrNull { it.blockIndex <= block }

    private fun wordCount(text: String): Int = text.count { it == ' ' } + 1
}
