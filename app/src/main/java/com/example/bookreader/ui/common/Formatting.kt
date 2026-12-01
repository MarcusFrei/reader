package com.example.bookreader.ui.common

/** «~45 мин» или «~2 ч 15 мин». */
fun formatRemaining(minutes: Int): String =
    if (minutes < 60) "~$minutes мин" else "~${minutes / 60} ч ${minutes % 60} мин"
