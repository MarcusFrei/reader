package com.example.bookreader.ui.reader.paged

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.pagination.Page
import com.example.bookreader.ui.theme.AppFonts
import kotlin.math.max

/** Всё, что нужно для отрисовки страниц одной вёрстки. Пересоздаётся при смене вёрстки или темы. */
class PageEnv(
    val pages: List<Page>,
    val spec: PageSpec,
    val cache: LayoutCache,
    val content: BookContent,
    val paper: Color,
    val ink: Color,
    val accent: Color,
    val accentArgb: Int,
    val showFrame: Boolean
)

/** Одна страница книги: бумага, рамка, колонтитул, текст и номер. */
@Composable
fun PageView(index: Int, env: PageEnv) {
    val page = env.pages[index]
    val chapterTitle = remember(index, env) {
        env.content.chapterAt(page.firstBlock)?.title.orEmpty()
    }
    Box(Modifier.fillMaxSize().background(env.paper)) {
        Canvas(Modifier.fillMaxSize()) {
            drawPaperShading()
            if (env.showFrame) drawFrame(env.accent)
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.translate(env.spec.left.toFloat(), env.spec.top.toFloat())
                drawPageText(native, page, env.cache, env.spec.geometry, env.accentArgb)
                native.restore()
            }
            drawFooterOrnament(env.accent)
        }
        Text(
            chapterTitle,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp, start = 36.dp, end = 36.dp),
            color = env.accent.copy(alpha = 0.85f),
            fontFamily = AppFonts.Head,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "${index + 1}",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
            color = env.ink.copy(alpha = 0.8f),
            fontFamily = AppFonts.Head,
            fontSize = 15.sp
        )
    }
}

/** Старая бумага: потемнение к краям. */
private fun DrawScope.drawPaperShading() {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0x2A000000)),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = max(size.width, size.height) * 0.78f
        )
    )
}

/** Двойная рамка страницы с квадратиками по углам. */
private fun DrawScope.drawFrame(color: Color) {
    val w = size.width
    val h = size.height
    val outer = 8.dp.toPx()
    drawRect(
        color = color.copy(alpha = 0.6f),
        topLeft = Offset(outer, outer),
        size = Size(w - 2 * outer, h - 2 * outer),
        style = Stroke(1.3.dp.toPx())
    )
    val inner = outer + 4.dp.toPx()
    drawRect(
        color = color.copy(alpha = 0.35f),
        topLeft = Offset(inner, inner),
        size = Size(w - 2 * inner, h - 2 * inner),
        style = Stroke(0.7.dp.toPx())
    )
    val q = 4.dp.toPx()
    val square = Size(q, q)
    val corner = color.copy(alpha = 0.7f)
    drawRect(corner, Offset(outer - q / 2, outer - q / 2), square)
    drawRect(corner, Offset(w - outer - q / 2, outer - q / 2), square)
    drawRect(corner, Offset(outer - q / 2, h - outer - q / 2), square)
    drawRect(corner, Offset(w - outer - q / 2, h - outer - q / 2), square)
}

/** Линии с квадратиками по бокам от номера страницы. */
private fun DrawScope.drawFooterOrnament(color: Color) {
    val cx = size.width / 2f
    val y = size.height - 21.dp.toPx()
    val gap = 24.dp.toPx()
    val len = 36.dp.toPx()
    val tint = color.copy(alpha = 0.55f)
    val stroke = 1.dp.toPx()
    drawLine(tint, Offset(cx - gap - len, y), Offset(cx - gap, y), strokeWidth = stroke)
    drawLine(tint, Offset(cx + gap, y), Offset(cx + gap + len, y), strokeWidth = stroke)
    val d = 2.5.dp.toPx()
    drawRect(tint, Offset(cx - gap - len - d, y - d), Size(2 * d, 2 * d))
    drawRect(tint, Offset(cx + gap + len - d, y - d), Size(2 * d, 2 * d))
}
