@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.example.bookreader.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.ui.theme.Medieval
import java.io.File
import kotlin.math.roundToInt

/** Книга в сетке библиотеки: обложка с корешком, прогресс, избранное, название и автор. */
@Composable
fun BookCard(book: BookEntity, onClick: () -> Unit, onLongClick: () -> Unit) {
    val shape = RoundedCornerShape(3.dp)
    Column(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                .shadow(6.dp, shape)
                .clip(shape)
                .border(1.dp, Medieval.Gold.copy(alpha = 0.85f), shape)
        ) {
            val coverPath = book.coverPath
            if (coverPath != null) {
                AsyncImage(
                    model = File(coverPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LeatherCover(book.title, book.author)
            }
            SpineShadow(Modifier.align(Alignment.CenterStart))
            if (book.isFavorite) {
                Icon(
                    Icons.Filled.Favorite, contentDescription = null, tint = Medieval.GoldLight,
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp)
                )
            }
            if (book.progress > 0f) {
                LinearProgressIndicator(
                    progress = { book.progress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    color = Medieval.GoldLight,
                    trackColor = Color(0x66000000)
                )
            }
        }
        Text(
            book.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 6.dp)
        )
        book.author?.let {
            Text(
                it, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Тень корешка вдоль левого края обложки. */
@Composable
private fun SpineShadow(modifier: Modifier) {
    Box(
        modifier.fillMaxHeight().width(14.dp)
            .background(Brush.horizontalGradient(listOf(Color(0x77000000), Color.Transparent)))
    )
}

/** Карточка «Продолжить чтение» с прогрессом последней открытой книги. */
@Composable
fun ContinueCard(book: BookEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Medieval.Leather, contentColor = Medieval.ParchmentLight),
        border = BorderStroke(1.dp, Medieval.GoldLight)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Продолжить чтение", style = MaterialTheme.typography.labelMedium, color = Medieval.GoldLight)
                Text(
                    book.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium
                )
                LinearProgressIndicator(
                    progress = { book.progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    color = Medieval.GoldLight,
                    trackColor = Color(0x44D6A93E)
                )
            }
            Text(
                "${(book.progress * 100).roundToInt()}%",
                modifier = Modifier.padding(start = 14.dp),
                style = MaterialTheme.typography.titleMedium,
                color = Medieval.GoldLight
            )
        }
    }
}
