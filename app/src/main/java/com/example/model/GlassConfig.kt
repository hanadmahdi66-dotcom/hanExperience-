package com.example.model

enum class SurfaceTone(
    val displayKey: String,
    val baseArgb: Long,
    val secondaryArgb: Long,
    val rimArgb: Long,
) {
    CLEAR(
        displayKey = "clear",
        baseArgb = 0xFFEAF6FFL,
        secondaryArgb = 0xFF9CD4FFL,
        rimArgb = 0xCCFFFFFFL,
    ),
    FROST(
        displayKey = "frost",
        baseArgb = 0xFFF2F6FAL,
        secondaryArgb = 0xFFC5DAF0L,
        rimArgb = 0xE6EAF4FFL,
    ),
    SMOKE(
        displayKey = "smoke",
        baseArgb = 0xFF0E1624L,
        secondaryArgb = 0xFF1E324FL,
        rimArgb = 0x9989C4FFL,
    );

    companion object {
        fun fromKey(key: String?): SurfaceTone =
            entries.firstOrNull { it.displayKey == key } ?: FROST
    }
}

data class GlassConfig(
    val hasStartedExperience: Boolean = false,
    val overlayEnabled: Boolean = false,
    val blurRadius: Int = 28,
    val tintAlpha: Float = 0.16f,
    val iconContrast: Float = 1.25f,
    val surfaceTone: SurfaceTone = SurfaceTone.FROST,
    val edgeGlowEnabled: Boolean = true,
) {
    companion object {
        const val MIN_BLUR_RADIUS = 0
        const val MAX_BLUR_RADIUS = 60
        const val MIN_TINT_ALPHA = 0.04f
        const val MAX_TINT_ALPHA = 0.45f
        const val MIN_ICON_CONTRAST = 1.0f
        const val MAX_ICON_CONTRAST = 1.8f
    }
}
