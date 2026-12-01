package com.example.bookreader.core.book.parser

import com.example.bookreader.core.book.Block
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.book.BookMeta
import com.example.bookreader.core.book.ChapterRef
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.File

/** FB2 — XML; кодировка берётся из объявления `<?xml encoding=...?>`. */
object Fb2Parser : FormatParser {

    override fun readMeta(file: File, fallbackTitle: String): BookMeta {
        val doc = load(file)
        val info = doc.selectFirst("description > title-info")
        val title = info?.selectFirst("book-title")?.text()?.trim().orEmpty().ifBlank { fallbackTitle }
        val author = info?.select("author")
            ?.joinToString(", ") { authorName(it) }
            ?.ifBlank { null }
        return BookMeta(title, author, readCover(doc, info))
    }

    override fun readContent(file: File, fallbackTitle: String): BookContent {
        val doc = load(file)
        val blocks = ArrayList<Block>()
        val chapters = ArrayList<ChapterRef>()
        // Тело с name="notes" — это сноски, в основной текст их не берём
        for (body in doc.select("body").toList().filter { it.attr("name") != "notes" }) {
            walk(body, blocks, chapters)
        }
        if (chapters.firstOrNull()?.blockIndex != 0) chapters.add(0, ChapterRef(fallbackTitle, 0))
        return BookContent(blocks, chapters)
    }

    private fun load(file: File): Document =
        file.inputStream().use { Jsoup.parse(it, null, "", Parser.xmlParser()) }

    private fun authorName(author: Element): String =
        listOf("first-name", "middle-name", "last-name")
            .mapNotNull { tag -> author.selectFirst(tag)?.text()?.trim()?.takeIf { it.isNotEmpty() } }
            .joinToString(" ")

    private fun readCover(doc: Document, info: Element?): ByteArray? {
        val ref = info?.selectFirst("coverpage image")?.attributes()
            ?.firstOrNull { it.key.endsWith("href") }?.value?.removePrefix("#")
            ?: return null
        val binary = doc.select("binary").firstOrNull { it.attr("id") == ref } ?: return null
        return runCatching { Base64Decoder.decode(binary.text()) }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun walk(parent: Element, blocks: MutableList<Block>, chapters: MutableList<ChapterRef>) {
        for (child in parent.children()) {
            when (child.tagName()) {
                "section" -> {
                    child.children().firstOrNull { it.tagName() == "title" }
                        ?.text()?.cleanText()?.takeIf { it.isNotEmpty() }
                        ?.let { chapters += ChapterRef(it, blocks.size) }
                    walk(child, blocks, chapters)
                }
                "title", "subtitle" -> child.addBlock(blocks, heading = true)
                "p", "v", "text-author" -> child.addBlock(blocks, heading = false)
                "image", "empty-line" -> Unit
                else -> walk(child, blocks, chapters) // epigraph, cite, poem, stanza ...
            }
        }
    }

    private fun Element.addBlock(blocks: MutableList<Block>, heading: Boolean) {
        text().cleanText().takeIf { it.isNotEmpty() }?.let { blocks += Block(it, heading) }
    }
}
