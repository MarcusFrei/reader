package com.example.bookreader.ui.reader.chrome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bookreader.core.book.BookContent
import com.example.bookreader.core.util.estimateMinutes
import com.example.bookreader.ui.common.formatRemaining
import com.example.bookreader.ui.reader.BodyState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val BAR_ALPHA = 0.97f
private const val HINT_VISIBLE_MS = 900L

/** Верхняя панель: назад, название, оглавление, настройки. */
@Composable
fun ReaderTopBar(title: String, onBack: () -> Unit, onToc: () -> Unit, onSettings: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = BAR_ALPHA)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            Text(
                title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(onClick = onToc) { Icon(Icons.Filled.Menu, "Оглавление") }
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Настройки") }
        }
    }
}

/** Нижняя панель: ползунок по книге, глава, страница, процент и время до конца. */
@Composable
fun ReaderBottomBar(body: BodyState, content: BookContent) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = dragFraction ?: body.fraction
    val chapter = content.chapterAt(body.block)?.title.orEmpty()
    val minutesLeft = estimateMinutes(content.remainingWords(body.block))
    val pageInfo = if (body.pageText.isNotBlank()) "стр. ${body.pageText} · " else ""

    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = BAR_ALPHA)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Slider(
                value = fraction,
                onValueChange = { dragFraction = it },
                onValueChangeFinished = {
                    dragFraction?.let { body.jumpFraction(it) }
                    dragFraction = null
                }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    chapter, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "$pageInfo${(fraction * 100).roundToInt()}% · до конца ${formatRemaining(minutesLeft)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Краткая подсказка по центру экрана («Яркость 60%»); исчезает сама. */
@Composable
fun HintBadge(text: String?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(text) {
        if (text != null) {
            delay(HINT_VISIBLE_MS)
            onDismiss()
        }
    }
    if (text != null) {
        Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color(0xCC000000)) {
            Text(text, color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        }
    }
}
