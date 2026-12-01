package com.example.bookreader.navigation

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/** Файлы, пришедшие в приложение через «Открыть с помощью» или «Поделиться». */
fun Intent.incomingFiles(): List<Uri> = when (action) {
    Intent.ACTION_VIEW -> listOfNotNull(data)
    Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java))
    Intent.ACTION_SEND_MULTIPLE ->
        IntentCompat.getParcelableArrayListExtra(this, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    else -> emptyList()
}
