package com.example.bookreader.core.book.parser

import com.example.bookreader.core.book.Block
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.book.BookMeta
import com.example.bookreader.core.book.ChapterRef
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.File
import java.util.zip.ZipFile

/** EPUB = ZIP с container.xml → OPF (метаданные, манифест, порядок глав) → XHTML-главы. */
object EpubParser : FormatParser {

    private class ManifestItem(val href: String, val mediaType: String, val properties: String)

    private class Package(
        val title: String?,
        val author: String?,
        val manifest: Map<String, ManifestItem>,
        val spine: List<String>,
        val coverId: String?,
        val baseDir: String
    )

    override fun readMeta(file: File, fallbackTitle: String): BookMeta = ZipFile(file).use { zip ->
        val pkg = readPackage(zip)
        val cover = pkg.coverId
            ?.let { pkg.manifest[it] }
            ?.takeIf { it.mediaType.startsWith("image") }
            ?.let { item -> zip.readBytes(resolvePath(pkg.baseDir, item.href)) }
        BookMeta(pkg.title?.takeIf { it.isNotBlank() } ?: fallbackTitle, pkg.author, cover)
    }

    override fun readContent(file: File, fallbackTitle: String): BookContent = ZipFile(file).use { zip ->
        val pkg = readPackage(zip)
        val blocks = ArrayList<Block>()
        val chapters = ArrayList<ChapterRef>()
        var chapterNumber = 0
        for (id in pkg.spine) {
            val item = pkg.manifest[id] ?: continue
            if (!item.mediaType.contains("html")) continue
            val html = zip.readText(resolvePath(pkg.baseDir, item.href)) ?: continue
            val chapterBlocks = extractBlocks(Jsoup.parse(html).body())
            if (chapterBlocks.isEmpty()) continue
            chapterNumber++
            chapters += ChapterRef(chapterBlocks.firstOrNull { it.heading }?.text ?: "Глава $chapterNumber", blocks.size)
            blocks += chapterBlocks
        }
        BookContent(blocks, chapters)
    }

    private fun readPackage(zip: ZipFile): Package {
        val container = zip.readText("META-INF/container.xml") ?: error("EPUB: нет META-INF/container.xml")
        val opfPath = Jsoup.parse(container, "", Parser.xmlParser())
            .selectFirst("rootfile")?.attr("full-path")?.takeIf { it.isNotBlank() }
            ?: error("EPUB: не указан файл OPF")
        val opf = Jsoup.parse(zip.readText(opfPath) ?: error("EPUB: нет файла $opfPath"), "", Parser.xmlParser())

        val manifest = opf.select("manifest > item").associate {
            it.attr("id") to ManifestItem(it.attr("href"), it.attr("media-type"), it.attr("properties"))
        }
        val coverId = opf.select("meta[name=cover]").firstOrNull()?.attr("content")
            ?: manifest.entries.firstOrNull { "cover-image" in it.value.properties }?.key

        return Package(
            title = opf.getElementsByTag("dc:title").firstOrNull()?.text()?.trim(),
            author = opf.getElementsByTag("dc:creator").joinToString(", ") { it.text().trim() }.ifBlank { null },
            manifest = manifest,
            spine = opf.select("spine > itemref").map { it.attr("idref") },
            coverId = coverId,
            baseDir = opfPath.substringBeforeLast('/', "")
        )
    }

    /** Превращает HTML-главу в плоский список абзацев и заголовков. */
    private fun extractBlocks(body: Element): List<Block> {
        val out = ArrayList<Block>()
        for (el in body.select("h1,h2,h3,h4,h5,h6,p,li,blockquote,div,pre")) {
            val tag = el.tagName()
            val raw = when (tag) {
                "div", "blockquote" -> el.ownText()                      // вложенные p обработаются отдельно
                "li" -> if (el.selectFirst("p") != null) "" else el.text() // иначе текст задвоится
                else -> el.text()
            }
            val text = raw.cleanText()
            if (text.isEmpty()) continue
            out += Block(text, heading = tag.length == 2 && tag[0] == 'h' && tag[1].isDigit())
        }
        return out
    }

    // ── пути внутри архива ──

    private fun resolvePath(baseDir: String, href: String): String {
        val decoded = PercentDecoder.decode(href.substringBefore('#'))
        return normalizePath(if (baseDir.isEmpty()) decoded else "$baseDir/$decoded")
    }

    /** Убирает «.» и «..» в пути, не позволяя выйти выше корня архива. */
    internal fun normalizePath(path: String): String {
        val parts = ArrayList<String>()
        for (segment in path.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(segment)
            }
        }
        return parts.joinToString("/")
    }

    private fun ZipFile.readBytes(path: String): ByteArray? =
        getEntry(path)?.let { entry -> getInputStream(entry).use { it.readBytes() } }

    private fun ZipFile.readText(path: String): String? =
        readBytes(path)?.toString(Charsets.UTF_8)
}
