package com.example.ui.util

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/**
 * Builds a Compose ColorFilter that increases icon contrast around the mid-tone pivot (128).
 * Values > 1.0f deepen shadows and sharpen highlights for stronger icon legibility over glass.
 */
fun buildIconContrastFilter(contrast: Float): ColorFilter {
    val c = contrast.coerceIn(1.0f, 1.8f)
    val translate = (-0.5f * c + 0.5f) * 255f
    val matrix = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    return ColorFilter.colorMatrix(matrix)
}
