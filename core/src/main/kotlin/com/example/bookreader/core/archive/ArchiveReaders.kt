package com.example.bookreader.core.archive

import com.github.junrar.Archive
import com.github.junrar.exception.UnsupportedRarEncryptedException
import com.github.junrar.exception.UnsupportedRarV5Exception
import org.apache.commons.compress.PasswordRequiredException
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.util.zip.ZipException
import java.util.zip.ZipFile

/** Читает один формат архива и складывает подходящие книги в [ExtractionSession]. */
internal interface ArchiveReader {
    fun extractInto(src: File, session: ExtractionSession)
}

internal object ZipArchiveReader : ArchiveReader {
    override fun extractInto(src: File, session: ExtractionSession) {
        open(src).use { zip ->
            for (entry in zip.entries().asSequence()) {
                if (entry.isDirectory || !session.wants(entry.name)) continue
                try {
                    zip.getInputStream(entry).use { input -> session.write(entry.name) { input.read(it) } }
                } catch (e: ArchiveException) {
                    throw e
                } catch (e: ZipException) {
                    throw if (e.message?.contains("encrypted", ignoreCase = true) == true) ArchiveException.PasswordProtected()
                    else ArchiveException.Unreadable(e)
                }
            }
        }
    }

    /** Старые русские архивы хранят имена в CP866, поэтому при ошибке пробуем эту кодировку. */
    private fun open(src: File): ZipFile =
        try {
            ZipFile(src)
        } catch (e: Exception) {
            try {
                ZipFile(src, Charset.forName("IBM866"))
            } catch (e2: Exception) {
                throw ArchiveException.Unreadable(e2)
            }
        }
}

internal object SevenZArchiveReader : ArchiveReader {
    override fun extractInto(src: File, session: ExtractionSession) {
        // Читаем прямо с диска через FileChannel (он доступен на Android 7), а не грузим архив в память
        RandomAccessFile(src, "r").use { raf ->
            try {
                SevenZFile(raf.channel).use { sevenZ ->
                    while (true) {
                        val entry = sevenZ.nextEntry ?: break
                        val name = entry.name ?: continue
                        if (entry.isDirectory || !session.wants(name)) continue
                        session.write(name) { sevenZ.read(it) }
                    }
                }
            } catch (e: PasswordRequiredException) {
                throw ArchiveException.PasswordProtected()
            } catch (e: ArchiveException) {
                throw e
            } catch (e: java.io.IOException) {
                throw ArchiveException.Unreadable(e)
            }
        }
    }
}

internal object RarArchiveReader : ArchiveReader {
    override fun extractInto(src: File, session: ExtractionSession) {
        val archive = try {
            Archive(src)
        } catch (e: UnsupportedRarV5Exception) {
            throw ArchiveException.Rar5NotSupported()
        } catch (e: UnsupportedRarEncryptedException) {
            throw ArchiveException.PasswordProtected()
        } catch (e: Exception) {
            throw ArchiveException.Unreadable(e)
        }
        archive.use { rar ->
            try {
                if (rar.isEncrypted) throw ArchiveException.PasswordProtected()
                while (true) {
                    val header = rar.nextFileHeader() ?: break
                    val name = header.fileName ?: continue
                    if (header.isDirectory || !session.wants(name)) continue
                    if (header.isEncrypted) throw ArchiveException.PasswordProtected()
                    session.writeWith(name) { out -> rar.extractFile(header, out) }
                }
            } catch (e: ArchiveException) {
                throw e
            } catch (e: UnsupportedRarEncryptedException) {
                throw ArchiveException.PasswordProtected()
            } catch (e: Exception) {
                // junrar оборачивает любые ошибки записи в RarException — достаём нашу
                throw (e.cause as? ArchiveException) ?: ArchiveException.Unreadable(e)
            }
        }
    }
}
