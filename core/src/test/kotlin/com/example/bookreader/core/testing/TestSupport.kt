package com.example.bookreader.core.testing

import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Помощники для тестов: ресурсы, ZIP и минимальный EPUB. */
object TestSupport {

    /** Копирует ресурс теста во временную папку и возвращает файл. */
    fun resource(path: String, into: File): File {
        val stream = TestSupport::class.java.getResourceAsStream("/$path") ?: error("Нет ресурса теста: $path")
        val dest = File(into, path.substringAfterLast('/'))
        stream.use { input -> dest.outputStream().use { input.copyTo(it) } }
        return dest
    }

    fun zip(dest: File, entries: Map<String, ByteArray>, charset: Charset = Charsets.UTF_8): File {
        ZipOutputStream(dest.outputStream(), charset).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return dest
    }

    fun text(s: String) = s.toByteArray(Charsets.UTF_8)

    /** Собирает EPUB с обложкой, двумя авторами, главой в подпапке и именем файла с пробелом (%20). */
    fun epub(dest: File, withCover: Boolean = true): File {
        val container = """<?xml version="1.0"?>
            <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
              <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles>
            </container>"""
        val opf = """<?xml version="1.0" encoding="utf-8"?>
            <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
              <metadata xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:opf="http://www.idpf.org/2007/opf">
                <dc:title>Тестовая книга</dc:title>
                <dc:creator>Автор Один</dc:creator>
                <dc:creator>Автор Два</dc:creator>
                ${if (withCover) "<meta name=\"cover\" content=\"cover-img\"/>" else ""}
              </metadata>
              <manifest>
                <item id="cover-img" href="images/cover.png" media-type="image/png"/>
                <item id="c1" href="text/ch%201.xhtml" media-type="application/xhtml+xml"/>
                <item id="c2" href="text/../text/ch2.xhtml" media-type="application/xhtml+xml"/>
                <item id="css" href="style.css" media-type="text/css"/>
                <item id="empty" href="text/empty.xhtml" media-type="application/xhtml+xml"/>
              </manifest>
              <spine><itemref idref="c1"/><itemref idref="empty"/><itemref idref="c2"/></spine>
            </package>"""
        val ch1 = """<html xmlns="http://www.w3.org/1999/xhtml"><body>
            <h1>Первая глава</h1><p>Абзац   один.</p><p>Абзац&nbsp;два</p></body></html>"""
        val ch2 = """<html xmlns="http://www.w3.org/1999/xhtml"><body>
            <h2>Вторая глава</h2><div>Текст прямо в div<p>Абзац внутри div</p></div>
            <ul><li>пункт списка</li></ul></body></html>"""
        val empty = """<html xmlns="http://www.w3.org/1999/xhtml"><body><img src="x.png"/></body></html>"""
        val entries = linkedMapOf(
            "mimetype" to text("application/epub+zip"),
            "META-INF/container.xml" to text(container),
            "OEBPS/content.opf" to text(opf),
            "OEBPS/text/ch 1.xhtml" to text(ch1),
            "OEBPS/text/ch2.xhtml" to text(ch2),
            "OEBPS/text/empty.xhtml" to text(empty),
            "OEBPS/style.css" to text("p{}")
        )
        if (withCover) entries["OEBPS/images/cover.png"] = byteArrayOf(1, 2, 3, 4, 5)
        return zip(dest, entries)
    }
}
