package com.example.bookreader.ui.reader.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookreader.core.settings.AlignOpt
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.ui.reader.colors
import com.example.bookreader.ui.theme.AppFonts

private const val SAMPLE_TITLE = "Глава первая"
private const val SAMPLE_TEXT =
    "Съешь же ещё этих мягких французских булок, да выпей чаю. В старинных книгах каждая страница была произведением искусства."
private const val MAX_PREVIEW_FONT = 30f

/** Образец текста с текущими настройками: шрифт, размер, интервал, выравнивание и тема видны сразу. */
@Composable
fun SettingsPreview(settings: ReaderSettings, modifier: Modifier = Modifier) {
    val colors = settings.colors()
    val size = settings.fontSize.coerceAtMost(MAX_PREVIEW_FONT)
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier.fillMaxWidth()
            .clip(shape)
            .background(colors.bg)
            .border(1.dp, colors.accent.copy(alpha = 0.6f), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            SAMPLE_TITLE,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            style = TextStyle(
                fontFamily = AppFonts.Head, fontWeight = FontWeight.Bold, fontSize = (size * 1.2f).sp,
                color = colors.accent, textAlign = TextAlign.Center
            )
        )
        Text(
            SAMPLE_TEXT,
            style = TextStyle(
                fontFamily = AppFonts.forOption(settings.fontFamily),
                fontWeight = if (settings.bold) FontWeight.Bold else FontWeight.Normal,
                fontSize = size.sp,
                lineHeight = (size * settings.lineSpacing * 1.15f).sp,
                color = colors.fg,
                textAlign = if (settings.align == AlignOpt.JUSTIFY) TextAlign.Justify else TextAlign.Start,
                textIndent = TextIndent(firstLine = (size * 1.4f).sp)
            )
        )
    }
}
