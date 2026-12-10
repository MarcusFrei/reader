package com.example.bookreader.ui.reader.paged

import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.LeadingMarginSpan
import android.util.LruCache
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.pagination.ParagraphLayout
import java.util.Locale

/** Раскладка одного блока: адаптер StaticLayout к интерфейсу, который понимает алгоритм из core. */
class BuiltLayout(val layout: StaticLayout, private val charShift: Int) : ParagraphLayout {
    override val lineCount: Int get() = layout.lineCount
    override val height: Int get() = layout.height
    override fun lineTop(line: Int): Int = layout.getLineTop(line)
    override fun lineBottom(line: Int): Int = layout.getLineBottom(line)
    override fun charOffset(line: Int): Int = layout.getLineStart(line) + charShift
}

/** Создаёт раскладки блоков книги: заголовки, абзацы с красной строкой, буквицы. */
class TextLayoutFactory(
    private val content: BookContent,
    private val g: PageGeometry,
    private val fonts: FontSet,
    private val textColor: Int,
    private val accentColor: Int
) {
    private val locale = Locale.forLanguageTag(g.lang)
    private val bodyTypeface = fonts.body(g.font, g.bold)

    fun create(block: Int): BuiltLayout {
        val b = content.blocks[block]
        return if (b.heading) createHeading(b.text) else createParagraph(block, b.text)
    }

    private fun newPaint(color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textLocale = locale
        this.color = color
    }

    private fun createHeading(text: String): BuiltLayout {
        val paint = newPaint(accentColor).apply {
            typeface = fonts.heading
            textSize = g.textSizePx * HEADING_SCALE
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, g.widthPx)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, HEADING_LINE_MULT)
            .setIncludePad(false)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()
        return BuiltLayout(layout, 0)
    }

    private fun createParagraph(block: Int, text: String): BuiltLayout {
        val paint = newPaint(textColor).apply {
            typeface = bodyTypeface
            textSize = g.textSizePx
        }
        val firstAfterHeading = block > 0 && content.blocks[block - 1].heading
        val canDropCap = g.dropCap && firstAfterHeading && text.length > MIN_DROP_CAP_LENGTH && text[0].isLetter()

        val styled: SpannableString
        var shift = 0
        if (canDropCap) {
            styled = SpannableString(text.substring(1))
            shift = 1 // первая буква вынесена в буквицу и не входит в раскладку
            styled.span(DropCapSpan(text.substring(0, 1), dropCapPaint(paint), (g.textSizePx * DROP_CAP_GAP_EM).toInt()))
        } else {
            styled = SpannableString(text)
            // Красная строка; у первого абзаца после заголовка её по традиции нет
            if (!firstAfterHeading) styled.span(LeadingMarginSpan.Standard((g.textSizePx * INDENT_EM).toInt(), 0))
        }

        val builder = StaticLayout.Builder.obtain(styled, 0, styled.length, paint, g.widthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, g.lineMult)
            .setIncludePad(false)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NORMAL)
            // Быстрый «жадный» разбор строк в разы быстрее оптимального; улучшенный включается в настройках
            .setBreakStrategy(if (g.highQuality) Layout.BREAK_STRATEGY_HIGH_QUALITY else Layout.BREAK_STRATEGY_SIMPLE)
        if (g.justify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
        }
        return BuiltLayout(builder.build(), shift)
    }

    /** Буквица занимает две строки: размер подбирается от высоты строки. */
    private fun dropCapPaint(base: TextPaint) = TextPaint(base).apply {
        typeface = fonts.heading
        textSize = g.textSizePx * (PageGeometry.LINE_HEIGHT_EM * g.lineMult + CAP_HEIGHT_EM) / CAP_HEIGHT_EM
        color = accentColor
    }

    private fun SpannableString.span(what: Any) =
        setSpan(what, 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

    private companion object {
        const val HEADING_SCALE = 1.3f
        const val HEADING_LINE_MULT = 1.1f
        const val INDENT_EM = 1.4f
        const val DROP_CAP_GAP_EM = 0.18f
        const val MIN_DROP_CAP_LENGTH = 80
        const val CAP_HEIGHT_EM = 0.7f
    }
}

/** Буквица: крупная первая буква абзаца, занимающая две строки. */
class DropCapSpan(
    private val letter: String,
    private val paint: TextPaint,
    gap: Int
) : LeadingMarginSpan.LeadingMarginSpan2 {
    private val width = paint.measureText(letter).toInt() + gap

    override fun getLeadingMarginLineCount(): Int = 2
    override fun getLeadingMargin(first: Boolean): Int = if (first) width else 0

    override fun drawLeadingMargin(
        c: Canvas, p: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
        text: CharSequence, start: Int, end: Int, first: Boolean, layout: Layout
    ) {
        if (!first) return
        val y = if (layout.lineCount > 1) layout.getLineBaseline(1) else baseline
        c.drawText(letter, x.toFloat(), y.toFloat(), paint)
    }
}

/** Кэш раскладок для отрисовки: страницы хранят только описание, раскладка строится заново. */
class LayoutCache(private val factory: TextLayoutFactory, maxEntries: Int = 48) {
    private val lru = LruCache<Int, BuiltLayout>(maxEntries)

    fun get(block: Int): BuiltLayout = lru.get(block) ?: factory.create(block).also { lru.put(block, it) }
}
