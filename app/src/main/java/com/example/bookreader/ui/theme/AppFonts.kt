package com.example.bookreader.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.bookreader.R
import com.example.bookreader.core.settings.FontFamilyOpt

/** Шрифты для Compose (интерфейс и режим «лента»). Для постраничной вёрстки см. FontSet. */
object AppFonts {
    val Head = FontFamily(
        Font(R.font.philosopher, FontWeight.Normal),
        Font(R.font.philosopher_bold, FontWeight.Bold)
    )
    val Garamond = FontFamily(
        Font(R.font.eb_garamond, FontWeight.Normal),
        Font(R.font.eb_garamond, FontWeight.Bold)
    )
    private val OldStandard = FontFamily(
        Font(R.font.old_standard, FontWeight.Normal),
        Font(R.font.old_standard_bold, FontWeight.Bold)
    )
    private val Alegreya = FontFamily(
        Font(R.font.alegreya, FontWeight.Normal),
        Font(R.font.alegreya, FontWeight.Bold)
    )

    fun forOption(opt: FontFamilyOpt): FontFamily = when (opt) {
        FontFamilyOpt.GARAMOND -> Garamond
        FontFamilyOpt.OLD_STANDARD -> OldStandard
        FontFamilyOpt.ALEGREYA -> Alegreya
        FontFamilyOpt.SERIF -> FontFamily.Serif
        FontFamilyOpt.SANS -> FontFamily.SansSerif
        FontFamilyOpt.MONO -> FontFamily.Monospace
    }
}
