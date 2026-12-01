package com.example.bookreader.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import java.util.Calendar

/** Находит Activity, даже если Context обёрнут (Compose часто отдаёт ContextWrapper). */
fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Текущее время суток в минутах от полуночи. */
fun currentMinuteOfDay(): Int {
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}
