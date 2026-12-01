package com.example.bookreader.data.importing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.bookreader.core.book.BookFormat
import com.example.bookreader.data.db.BookEntity
import java.io.File
import java.util.UUID

/** Все файловые операции библиотеки: где лежат книги и обложки, временные файлы, очистка. */
class BookStorage(context: Context) {
    private val appContext = context.applicationContext

    private val booksDir get() = File(appContext.filesDir, "books").apply { mkdirs() }
    private val coversDir get() = File(appContext.filesDir, "covers").apply { mkdirs() }
    private val cacheDir get() = appContext.cacheDir

    fun newBookFile(format: BookFormat): File = File(booksDir, "${UUID.randomUUID()}.${format.id}")

    fun newTempFile(): File = File(cacheDir, "$TEMP_IMPORT_PREFIX${UUID.randomUUID()}.tmp")

    fun newTempDir(): File = File(cacheDir, "$TEMP_EXTRACT_PREFIX${UUID.randomUUID()}").apply { mkdirs() }

    /** Сохраняет обложку уменьшенным JPEG; возвращает путь или null, если картинка повреждена. */
    fun saveCover(bytes: ByteArray, bookFile: File): String? {
        val dest = File(coversDir, bookFile.nameWithoutExtension + ".jpg")
        return if (CoverEncoder.encode(bytes, dest)) dest.absolutePath else null
    }

    fun deleteFiles(book: BookEntity) {
        File(book.filePath).delete()
        book.coverPath?.let { File(it).delete() }
    }

    /** Удаляет временные файлы, оставшиеся от прерванного импорта. */
    fun cleanStaleTemp() {
        cacheDir.listFiles()?.forEach {
            if (it.name.startsWith(TEMP_IMPORT_PREFIX) || it.name.startsWith(TEMP_EXTRACT_PREFIX)) {
                it.deleteRecursively()
            }
        }
    }

    private companion object {
        const val TEMP_IMPORT_PREFIX = "import_"
        const val TEMP_EXTRACT_PREFIX = "extract_"
    }
}

/** Кодирует обложку в уменьшенный JPEG, не загружая в память картинку полного размера. */
internal object CoverEncoder {
    private const val MAX_HEIGHT = 1200
    private const val JPEG_QUALITY = 85

    fun encode(bytes: ByteArray, dest: File): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outHeight / sample > MAX_HEIGHT || bounds.outWidth / sample > MAX_HEIGHT) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }
        )
        if (bitmap == null) {
            false
        } else {
            try {
                dest.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            } finally {
                bitmap.recycle()
            }
            true
        }
    }.getOrDefault(false)
}
