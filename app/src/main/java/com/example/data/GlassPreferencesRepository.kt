package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GlassConfig
import com.example.model.SurfaceTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.glassDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "glass_blur_settings"
)

class GlassPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_STARTED = booleanPreferencesKey("has_started_experience")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val BLUR_RADIUS = intPreferencesKey("blur_radius")
        val TINT_ALPHA = floatPreferencesKey("tint_alpha")
        val ICON_CONTRAST = floatPreferencesKey("icon_contrast")
        val SURFACE_TONE = stringPreferencesKey("surface_tone")
        val EDGE_GLOW_ENABLED = booleanPreferencesKey("edge_glow_enabled")
    }

    val configFlow: Flow<GlassConfig> = context.glassDataStore.data.map { prefs ->
        GlassConfig(
            hasStartedExperience = prefs[Keys.HAS_STARTED] ?: false,
            overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            blurRadius = (prefs[Keys.BLUR_RADIUS] ?: 28)
                .coerceIn(GlassConfig.MIN_BLUR_RADIUS, GlassConfig.MAX_BLUR_RADIUS),
            tintAlpha = (prefs[Keys.TINT_ALPHA] ?: 0.16f)
                .coerceIn(GlassConfig.MIN_TINT_ALPHA, GlassConfig.MAX_TINT_ALPHA),
            iconContrast = (prefs[Keys.ICON_CONTRAST] ?: 1.25f)
                .coerceIn(GlassConfig.MIN_ICON_CONTRAST, GlassConfig.MAX_ICON_CONTRAST),
            surfaceTone = SurfaceTone.fromKey(prefs[Keys.SURFACE_TONE]),
            edgeGlowEnabled = prefs[Keys.EDGE_GLOW_ENABLED] ?: true,
        )
    }

    suspend fun setHasStartedExperience(started: Boolean) {
        context.glassDataStore.edit { it[Keys.HAS_STARTED] = started }
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.glassDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun saveFullConfig(config: GlassConfig) {
        context.glassDataStore.edit { prefs ->
            prefs[Keys.OVERLAY_ENABLED] = config.overlayEnabled
            prefs[Keys.BLUR_RADIUS] = config.blurRadius
                .coerceIn(GlassConfig.MIN_BLUR_RADIUS, GlassConfig.MAX_BLUR_RADIUS)
            prefs[Keys.TINT_ALPHA] = config.tintAlpha
                .coerceIn(GlassConfig.MIN_TINT_ALPHA, GlassConfig.MAX_TINT_ALPHA)
            prefs[Keys.ICON_CONTRAST] = config.iconContrast
                .coerceIn(GlassConfig.MIN_ICON_CONTRAST, GlassConfig.MAX_ICON_CONTRAST)
            prefs[Keys.SURFACE_TONE] = config.surfaceTone.displayKey
            prefs[Keys.EDGE_GLOW_ENABLED] = config.edgeGlowEnabled
        }
    }

    suspend fun setBlurRadius(radius: Int) {
        val clamped = radius.coerceIn(GlassConfig.MIN_BLUR_RADIUS, GlassConfig.MAX_BLUR_RADIUS)
        context.glassDataStore.edit { it[Keys.BLUR_RADIUS] = clamped }
    }

    suspend fun setTintAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(GlassConfig.MIN_TINT_ALPHA, GlassConfig.MAX_TINT_ALPHA)
        context.glassDataStore.edit { it[Keys.TINT_ALPHA] = clamped }
    }

    suspend fun setIconContrast(contrast: Float) {
        val clamped = contrast.coerceIn(GlassConfig.MIN_ICON_CONTRAST, GlassConfig.MAX_ICON_CONTRAST)
        context.glassDataStore.edit { it[Keys.ICON_CONTRAST] = clamped }
    }

    suspend fun setSurfaceTone(tone: SurfaceTone) {
        context.glassDataStore.edit { it[Keys.SURFACE_TONE] = tone.displayKey }
    }

    suspend fun setEdgeGlowEnabled(enabled: Boolean) {
        context.glassDataStore.edit { it[Keys.EDGE_GLOW_ENABLED] = enabled }
    }
}
