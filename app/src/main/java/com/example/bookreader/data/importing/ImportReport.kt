package com.example.bookreader.data.importing

import com.example.bookreader.core.archive.ArchiveException

/** Что пошло не так при импорте. Тексты для пользователя формирует UI (см. ui/common/ImportMessages). */
sealed interface ImportError {
    data object PdfNotSupported : ImportError
    data object UnsupportedFormat : ImportError
    data object CannotOpen : ImportError
    data object NoBooksInArchive : ImportError
    data class Archive(val cause: ArchiveException) : ImportError
    data class BrokenFile(val details: String?) : ImportError
}

data class ImportFailure(val fileName: String, val error: ImportError)

data class ImportReport(val added: Int, val failures: List<ImportFailure>) {
    val isEmpty: Boolean get() = added == 0 && failures.isEmpty()
}

/** Внутреннее исключение: позволяет прервать импорт одного файла с типизированной причиной. */
internal class ImportException(val failure: ImportError) : Exception(failure.toString())
