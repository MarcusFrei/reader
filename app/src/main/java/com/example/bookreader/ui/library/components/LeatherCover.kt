package com.example.bookreader.ui.library.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookreader.ui.theme.AppFonts
import com.example.bookreader.ui.theme.Medieval
import com.example.bookreader.ui.theme.OrnamentDivider

private val LEATHER_COLORS = listOf(0xFF6E1F1B, 0xFF1F3D2B, 0xFF1E2A44, 0xFF4A2C17, 0xFF3F1F3F, 0xFF4A3A12)

/** Обложка-«переплёт» для книг без своей обложки: кожа, золотое тиснение, рамка. Цвет зависит от названия. */
@Composable
fun LeatherCover(title: String, author: String?) {
    val base = Color(LEATHER_COLORS[(title.hashCode() and Int.MAX_VALUE) % LEATHER_COLORS.size])
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(lerp(base, Color.White, 0.08f), base, lerp(base, Color.Black, 0.4f)))
        )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val outer = 9.dp.toPx()
            drawRect(
                Medieval.GoldLight.copy(alpha = 0.85f), Offset(outer, outer),
                Size(size.width - 2 * outer, size.height - 2 * outer), style = Stroke(1.2.dp.toPx())
            )
            val inner = outer + 4.dp.toPx()
            drawRect(
                Medieval.GoldLight.copy(alpha = 0.45f), Offset(inner, inner),
                Size(size.width - 2 * inner, size.height - 2 * inner), style = Stroke(0.7.dp.toPx())
            )
        }
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OrnamentDivider(color = Medieval.GoldLight)
            Spacer(Modifier.height(6.dp))
            Text(
                title, color = Medieval.GoldLight, textAlign = TextAlign.Center,
                fontFamily = AppFonts.Head, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp,
                maxLines = 5, overflow = TextOverflow.Ellipsis
            )
            if (!author.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    author, color = Medieval.GoldLight.copy(alpha = 0.8f), textAlign = TextAlign.Center,
                    fontFamily = AppFonts.Garamond, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            OrnamentDivider(color = Medieval.GoldLight)
        }
    }
}
