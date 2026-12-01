package com.example.bookreader.ui.reader.paged

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.bookreader.R
import com.example.bookreader.core.settings.FontFamilyOpt

/** Typeface для android.text.StaticLayout (постраничная вёрстка). Создаётся один раз на приложение. */
class FontSet(private val context: Context) {
    private fun load(id: Int, fallback: Typeface): Typeface =
        runCatching { ResourcesCompat.getFont(context, id) }.getOrNull() ?: fallback

    private val garamond = load(R.font.eb_garamond, Typeface.SERIF)
    private val oldStandard = load(R.font.old_standard, Typeface.SERIF)
    private val oldStandardBold = load(R.font.old_standard_bold, Typeface.create(Typeface.SERIF, Typeface.BOLD))
    private val alegreya = load(R.font.alegreya, Typeface.SERIF)

    val heading: Typeface = load(R.font.philosopher_bold, Typeface.create(Typeface.SERIF, Typeface.BOLD))

    fun body(option: FontFamilyOpt, bold: Boolean): Typeface {
        if (option == FontFamilyOpt.OLD_STANDARD && bold) return oldStandardBold
        val base = when (option) {
            FontFamilyOpt.GARAMOND -> garamond
            FontFamilyOpt.OLD_STANDARD -> oldStandard
            FontFamilyOpt.ALEGREYA -> alegreya
            FontFamilyOpt.SERIF -> Typeface.SERIF
            FontFamilyOpt.SANS -> Typeface.SANS_SERIF
            FontFamilyOpt.MONO -> Typeface.MONOSPACE
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else base
    }
}
