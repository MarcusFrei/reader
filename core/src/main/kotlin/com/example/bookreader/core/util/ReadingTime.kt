package com.example.bookreader.core.util

import kotlin.math.ceil

const val DEFAULT_WORDS_PER_MINUTE = 200

/** Сколько минут читать [words] слов со скоростью [wordsPerMinute]. */
fun estimateMinutes(words: Int, wordsPerMinute: Int = DEFAULT_WORDS_PER_MINUTE): Int =
    ceil(words.coerceAtLeast(0).toDouble() / wordsPerMinute).toInt()

/** Попадает ли время суток [nowMinute] (минуты от полуночи) в интервал, возможно переходящий через полночь. */
fun isInTimeRange(nowMinute: Int, startMinute: Int, endMinute: Int): Boolean =
    if (startMinute <= endMinute) nowMinute in startMinute until endMinute
    else nowMinute >= startMinute || nowMinute < endMinute
