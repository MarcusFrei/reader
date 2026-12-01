package com.example.bookreader.core.book.parser

import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.book.BookFormat
import com.example.bookreader.core.book.BookMeta
import java.io.File

/** Стратегия разбора одного формата книги. */
interface FormatParser {
    fun readMeta(file: File, fallbackTitle: String): BookMeta
    fun readContent(file: File, fallbackTitle: String): BookContent
}

/** Реестр парсеров: единая точка входа для остального кода. */
object BookParsers {
    private val parsers: Map<BookFormat, FormatParser> = mapOf(
        BookFormat.EPUB to EpubParser,
        BookFormat.FB2 to Fb2Parser,
        BookFormat.TXT to TxtParser
    )

    fun forFormat(format: BookFormat): FormatParser =
        parsers.getValue(format)

    fun readMeta(file: File, format: BookFormat, fallbackTitle: String): BookMeta =
        forFormat(format).readMeta(file, fallbackTitle)

    fun readContent(file: File, format: BookFormat, fallbackTitle: String): BookContent =
        forFormat(format).readContent(file, fallbackTitle)
}
