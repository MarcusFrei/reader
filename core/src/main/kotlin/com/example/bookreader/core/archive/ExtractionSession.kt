package com.example.bookreader.core.archive

import com.example.bookreader.core.book.BookFormat
import java.io.File
import java.io.OutputStream

/** Ограничения распаковки: защита от «архивных бомб» и мусора. */
class ExtractionPolicy(
    val maxEntryBytes: Long = 300L * 1024 * 1024,
    val maxTotalBytes: Long = 1024L * 1024 * 1024,
    val maxBooks: Int = 300
) {
    /** Нужна ли запись архива: только книги поддерживаемых форматов, без служебного мусора. */
    fun isWanted(rawName: String): Boolean {
        if (rawName.contains("__MACOSX")) return false
        val name = baseName(rawName)
        if (name.startsWith(".")) return false
        val ext = BookFormat.extensionOf(name)
        if (ext !in BookFormat.supportedExtensions) return false
        val lower = name.lowercase()
        val isBoilerplate = ext == "txt" && listOf("readme", "license", "licence").any { lower.startsWith(it) }
        return !isBoilerplate
    }
}

/** Имя файла без пути (поддерживаются и «/», и «\»). Это же защищает от zip-slip («../../x»). */
internal fun baseName(rawName: String): String = rawName.substringAfterLast('/').substringAfterLast('\\')

/**
 * Один сеанс распаковки: решает, брать ли запись, и пишет её на диск с учётом лимитов.
 * Общий для всех форматов архивов — так логика лимитов и именования не дублируется.
 */
class ExtractionSession(private val outDir: File, private val policy: ExtractionPolicy = ExtractionPolicy()) {
    private val results = ArrayList<ExtractedBook>()
    private var totalBytes = 0L

    fun wants(rawName: String): Boolean = results.size < policy.maxBooks && policy.isWanted(rawName)

    /** Вариант «читаем сами»: [read] заполняет буфер и возвращает число байт или -1 в конце. */
    fun write(rawName: String, read: (ByteArray) -> Int): ExtractedBook = writeWith(rawName) { out ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
        }
    }

    /** Вариант «библиотека пишет сама»: [produce] получает поток с контролем лимитов. */
    fun writeWith(rawName: String, produce: (OutputStream) -> Unit): ExtractedBook {
        val name = baseName(rawName)
        val dest = File(outDir, "${results.size}_$name")
        try {
            dest.outputStream().buffered().use { raw -> produce(LimitedStream(raw, name)) }
        } catch (e: Throwable) {
            dest.delete()
            throw e
        }
        return ExtractedBook(name, dest).also { results += it }
    }

    fun result(): List<ExtractedBook> = results.toList()

    private inner class LimitedStream(private val target: OutputStream, private val name: String) : OutputStream() {
        private var entryBytes = 0L

        override fun write(b: Int) {
            account(1)
            target.write(b)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            account(len)
            target.write(b, off, len)
        }

        override fun flush() = target.flush()

        private fun account(n: Int) {
            entryBytes += n
            totalBytes += n
            if (entryBytes > policy.maxEntryBytes) throw ArchiveException.LimitExceeded("file $name is too large")
            if (totalBytes > policy.maxTotalBytes) throw ArchiveException.LimitExceeded("total size")
        }
    }
}
