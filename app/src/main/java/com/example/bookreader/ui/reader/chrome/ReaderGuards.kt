package com.example.bookreader.ui.reader.chrome

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

private const val EXIT_CONFIRM_MS = 2000L
private const val MILLIS_IN_MINUTE = 60_000L

/** Защита от случайного выхода: первое нажатие «Назад» только предупреждает, второе (в течение 2 с) закрывает. */
@Composable
fun ExitGuard(enabled: Boolean, onExit: () -> Unit) {
    val context = LocalContext.current
    var lastBackPress by remember { mutableLongStateOf(0L) }
    BackHandler {
        val now = SystemClock.elapsedRealtime()
        if (!enabled || now - lastBackPress < EXIT_CONFIRM_MS) {
            onExit()
        } else {
            lastBackPress = now
            Toast.makeText(context, "Нажмите «Назад» ещё раз, чтобы выйти из книги", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Таймер сна: по истечении времени `fired` становится true (экран перестаёт удерживаться включённым). */
@Stable
class SleepTimer {
    var minutes by mutableIntStateOf(0)
        private set
    var fired by mutableStateOf(false)
        private set

    fun start(minutes: Int) {
        this.minutes = minutes
        fired = false
    }

    fun cancel() {
        minutes = 0
        fired = false
    }

    internal fun markFired() {
        fired = true
    }
}

/** Запускает отсчёт; перезапускается при смене времени и отменяется, когда читалка закрыта. */
@Composable
fun SleepTimerEffect(timer: SleepTimer) {
    val minutes = timer.minutes
    LaunchedEffect(minutes) {
        if (minutes > 0) {
            delay(minutes * MILLIS_IN_MINUTE)
            timer.markFired()
        }
    }
}

@Composable
fun SleepTimerDialog(onCloseBook: () -> Unit, onKeepReading: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepReading,
        title = { Text("Таймер сна") },
        text = { Text("Время вышло. Пора отдыхать.") },
        confirmButton = { TextButton(onClick = onCloseBook) { Text("Закрыть книгу") } },
        dismissButton = { TextButton(onClick = onKeepReading) { Text("Ещё читаю") } }
    )
}
