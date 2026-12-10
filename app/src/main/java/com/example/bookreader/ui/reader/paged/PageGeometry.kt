package com.example.bookreader.ui.reader.paged

import com.example.bookreader.core.pagination.PaginationConfig
import com.example.bookreader.core.settings.FontFamilyOpt

/**
 * Всё, от чего зависит разбиение на страницы. Если хоть одно поле изменилось — страницы нужно
 * пересчитать; поэтому класс data (сравнивается по значению) и служит ключом для перезапуска вёрстки.
 */
data class PageGeometry(
    val widthPx: Int,
    val heightPx: Int,
    val textSizePx: Float,
    val lineMult: Float,
    val font: FontFamilyOpt,
    val bold: Boolean,
    val justify: Boolean,
    val dropCap: Boolean,
    val highQuality: Boolean,
    val lang: String
) {
    fun toPaginationConfig() = PaginationConfig(
        pageHeight = heightPx.toFloat(),
        headingTop = textSizePx * HEADING_TOP_EM,
        headingBottom = textSizePx * HEADING_BOTTOM_EM,
        lineEstimate = textSizePx * LINE_HEIGHT_EM * lineMult
    )

    companion object {
        const val HEADING_TOP_EM = 1.4f
        const val HEADING_BOTTOM_EM = 1.8f
        const val LINE_HEIGHT_EM = 1.2f
    }
}

/** Положение текстового блока на экране и его геометрия. */
data class PageSpec(val geometry: PageGeometry, val left: Int, val top: Int)
