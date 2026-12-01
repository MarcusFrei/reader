package com.example.bookreader.ui.common

import com.example.bookreader.core.archive.ArchiveException
import com.example.bookreader.data.importing.ImportError
import com.example.bookreader.data.importing.ImportReport

/** Тексты для пользователя: логика импорта о них не знает, поэтому её легко тестировать и переводить. */
fun ImportReport.toUserMessage(): String = buildString {
    if (added > 0) append("Добавлено книг: $added")
    if (failures.isNotEmpty()) {
        if (isNotEmpty()) append(". ")
        append("Не удалось: ")
        append(failures.joinToString("; ") { "${it.fileName}: ${it.error.describe()}" })
    }
}

fun ImportError.describe(): String = when (this) {
    ImportError.PdfNotSupported -> "PDF пока не поддерживается"
    ImportError.UnsupportedFormat -> "неподдерживаемый формат"
    ImportError.CannotOpen -> "не удалось открыть файл"
    ImportError.NoBooksInArchive -> "в архиве нет книг (EPUB, FB2, TXT)"
    is ImportError.Archive -> cause.describe()
    is ImportError.BrokenFile -> details?.let { "повреждённый файл ($it)" } ?: "повреждённый файл"
}

fun ArchiveException.describe(): String = when (this) {
    is ArchiveException.PasswordProtected -> "архив защищён паролем"
    is ArchiveException.Rar5NotSupported -> "формат RAR5 не поддерживается — пересохраните архив как ZIP, 7z или RAR4"
    is ArchiveException.LimitExceeded -> "архив слишком большой"
    is ArchiveException.Unreadable -> "архив повреждён или не читается"
}
