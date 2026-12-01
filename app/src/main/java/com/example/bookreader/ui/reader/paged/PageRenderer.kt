package com.example.bookreader.ui.reader.paged

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.example.bookreader.core.pagination.Page

/** Рисует текст страницы. Каждый кусок абзаца отсекается по границам строк — половинок строк не бывает. */
fun drawPageText(canvas: Canvas, page: Page, cache: LayoutCache, g: PageGeometry, accentColor: Int) {
    for (item in page.items) {
        val layout = cache.get(item.block).layout
        val top = layout.getLineTop(item.startLine)
        val bottom = layout.getLineBottom(item.endLine - 1)
        canvas.save()
        canvas.translate(0f, item.y)
        // Небольшой запас сверху, чтобы не срезать верх буквицы
        canvas.clipRect(0f, -g.textSizePx * 0.15f, g.widthPx.toFloat(), (bottom - top).toFloat())
        canvas.translate(0f, -top.toFloat())
        layout.draw(canvas)
        canvas.restore()
        if (item.heading) {
            drawOrnament(canvas, g.widthPx, item.y + (bottom - top) + g.textSizePx * 0.9f, g.textSizePx, accentColor)
        }
    }
}

/** Орнамент под заголовком главы: линия, ромб, линия. */
private fun drawOrnament(canvas: Canvas, width: Int, y: Float, size: Float, color: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        alpha = 190
        strokeWidth = maxOf(1f, size * 0.05f)
        style = Paint.Style.STROKE
    }
    val cx = width / 2f
    val gap = size * 0.55f
    val len = width * 0.22f
    canvas.drawLine(cx - gap - len, y, cx - gap, y, paint)
    canvas.drawLine(cx + gap, y, cx + gap + len, y, paint)
    val r = size * 0.28f
    val diamond = Path().apply {
        moveTo(cx, y - r)
        lineTo(cx + r, y)
        lineTo(cx, y + r)
        lineTo(cx - r, y)
        close()
    }
    paint.style = Paint.Style.FILL
    canvas.drawPath(diamond, paint)
}
