package com.example.bookreader.core.archive

import java.io.File

/** Единая точка входа для работы с архивами ZIP, 7z и RAR. */
object Archives {

    /** Определяет тип архива по сигнатуре файла; null — это не архив, а обычная книга. */
    fun detect(head: ByteArray, length: Int, extension: String, mime: String = ""): ArchiveKind? {
        if (length >= 6 && head.startsWith(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C)) return ArchiveKind.SEVEN_Z
        if (length >= 4 && head.startsWith('R'.code, 'a'.code, 'r'.code, '!'.code)) return ArchiveKind.RAR
        val isZipSignature = length >= 4 && head.startsWith(0x50, 0x4B, 0x03, 0x04)
        // EPUB и FB2-в-ZIP тоже начинаются с «PK», поэтому смотрим на расширение и MIME
        val looksLikeZip = extension == "zip" || (extension != "epub" && extension != "fb2" && mime.lowercase().contains("zip"))
        if (isZipSignature && looksLikeZip) return ArchiveKind.ZIP
        return null
    }

    /** ZIP с META-INF/container.xml — это на самом деле EPUB с «неправильным» расширением. */
    fun looksLikeEpub(file: File): Boolean = runCatching {
        java.util.zip.ZipFile(file).use { it.getEntry("META-INF/container.xml") != null }
    }.getOrDefault(false)

    /**
     * Достаёт книги из архива в [outDir].
     * @throws ArchiveException если архив нельзя прочитать (пароль, RAR5, повреждение, лимиты)
     */
    fun extractBooks(
        kind: ArchiveKind,
        src: File,
        outDir: File,
        policy: ExtractionPolicy = ExtractionPolicy()
    ): List<ExtractedBook> {
        val session = ExtractionSession(outDir, policy)
        val reader: ArchiveReader = when (kind) {
            ArchiveKind.ZIP -> ZipArchiveReader
            ArchiveKind.SEVEN_Z -> SevenZArchiveReader
            ArchiveKind.RAR -> RarArchiveReader
        }
        try {
            reader.extractInto(src, session)
        } catch (e: OutOfMemoryError) {
            throw ArchiveException.LimitExceeded("not enough memory")
        }
        return session.result()
    }

    private fun ByteArray.startsWith(vararg signature: Int): Boolean =
        signature.indices.all { this[it] == signature[it].toByte() }
}
