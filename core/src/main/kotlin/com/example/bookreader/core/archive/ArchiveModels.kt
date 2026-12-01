package com.example.bookreader.core.archive

import java.io.File

enum class ArchiveKind { ZIP, SEVEN_Z, RAR }

/** Книга, извлечённая из архива во временную папку. */
class ExtractedBook(val name: String, val file: File)

/** Типизированные ошибки: UI сам решает, как их показать пользователю. */
sealed class ArchiveException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class PasswordProtected : ArchiveException("Archive is password protected")
    class Rar5NotSupported : ArchiveException("RAR5 archives are not supported")
    class LimitExceeded(what: String) : ArchiveException("Archive limit exceeded: $what")
    class Unreadable(cause: Throwable) : ArchiveException("Archive is corrupted or unreadable: ${cause.message}", cause)
}
