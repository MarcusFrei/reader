package com.example.bookreader.data.importing

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.bookreader.core.archive.ArchiveException
import com.example.bookreader.core.archive.ArchiveKind
import com.example.bookreader.core.archive.Archives
import com.example.bookreader.core.book.BookFormat
import com.example.bookreader.core.book.parser.BookParsers
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.data.repository.BookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Импорт книг из файлов и архивов: копирует в хранилище приложения, читает метаданные и обложку,
 * добавляет в библиотеку. Ошибки по отдельным файлам собираются в [ImportReport].
 */
class BookImporter(
    context: Context,
    private val books: BookRepository,
    private val storage: BookStorage,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun importAll(uris: List<Uri>): ImportReport = withContext(io) {
        var added = 0
        val failures = mutableListOf<ImportFailure>()
        for (uri in uris) {
            val name = displayName(uri) ?: "book"
            try {
                added += importUri(uri, name, failures)
            } catch (e: ImportException) {
                failures += ImportFailure(name, e.failure)
            } catch (e: ArchiveException) {
                failures += ImportFailure(name, ImportError.Archive(e))
            } catch (e: CancellationException) {
                throw e // отмену корутины нельзя превращать в «ошибку файла»
            } catch (e: Exception) {
                failures += ImportFailure(name, ImportError.BrokenFile(e.message))
            }
        }
        ImportReport(added, failures)
    }

    /** @return сколько книг добавлено; ошибки отдельных файлов архива дописываются в [failures] */
    private suspend fun importUri(uri: Uri, name: String, failures: MutableList<ImportFailure>): Int {
        val mime = resolver.getType(uri).orEmpty()
        val temp = storage.newTempFile()
        try {
            resolver.openInputStream(uri)?.use { input -> temp.outputStream().use { input.copyTo(it) } }
                ?: throw ImportException(ImportError.CannotOpen)

            val kind = detectArchive(temp, name, mime)
            return when {
                kind == null -> importFile(temp, name, mime).let { 1 }
                // ZIP, который на самом деле EPUB с «неправильным» расширением
                kind == ArchiveKind.ZIP && Archives.looksLikeEpub(temp) -> importFile(temp, name, mime, BookFormat.EPUB).let { 1 }
                else -> importArchive(kind, temp, failures)
            }
        } finally {
            temp.delete()
        }
    }

    private fun detectArchive(file: File, name: String, mime: String): ArchiveKind? {
        val head = ByteArray(HEADER_SIZE)
        val read = file.inputStream().use { it.read(head) }
        return Archives.detect(head, read, BookFormat.extensionOf(name), mime)
    }

    private suspend fun importArchive(kind: ArchiveKind, archive: File, failures: MutableList<ImportFailure>): Int {
        val outDir = storage.newTempDir()
        try {
            val extracted = Archives.extractBooks(kind, archive, outDir)
            if (extracted.isEmpty()) throw ImportException(ImportError.NoBooksInArchive)
            var added = 0
            for (book in extracted) {
                try {
                    importFile(book.file, book.name, mime = "")
                    added++
                } catch (e: ImportException) {
                    failures += ImportFailure(book.name, e.failure)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failures += ImportFailure(book.name, ImportError.BrokenFile(e.message))
                }
            }
            return added
        } finally {
            outDir.deleteRecursively()
        }
    }

    private suspend fun importFile(source: File, name: String, mime: String, forced: BookFormat? = null) {
        val format = forced ?: BookFormat.detect(name, mime) ?: throw ImportException(
            if (BookFormat.isPdf(name, mime)) ImportError.PdfNotSupported else ImportError.UnsupportedFormat
        )
        val fallbackTitle = name.substringBeforeLast('.')
        val dest = storage.newBookFile(format)
        source.copyTo(dest, overwrite = true)
        try {
            val meta = BookParsers.readMeta(dest, format, fallbackTitle)
            books.insert(
                BookEntity(
                    title = meta.title.ifBlank { fallbackTitle },
                    author = meta.author,
                    format = format.id,
                    filePath = dest.absolutePath,
                    coverPath = meta.cover?.let { storage.saveCover(it, dest) },
                    addedAt = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            dest.delete()
            throw e
        } catch (e: Exception) {
            dest.delete()
            throw ImportException(ImportError.BrokenFile(e.message))
        }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment

    private companion object {
        const val HEADER_SIZE = 8
    }
}
