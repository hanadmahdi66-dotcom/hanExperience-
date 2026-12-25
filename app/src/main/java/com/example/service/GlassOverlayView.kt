package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import com.example.model.GlassConfig
import kotlin.math.roundToInt

/**
 * Lightweight optical glass surface drawn on top of underlying windows.
 * Remains strictly non-interactive so underlying apps receive all touch input.
 */
class GlassOverlayView(context: Context) : View(context) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val bounds = RectF()
    private var config: GlassConfig = GlassConfig()

    private val density = context.resources.displayMetrics.density

    init {
        setWillNotDraw(false)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun updateConfig(newConfig: GlassConfig) {
        if (config == newConfig) return
        config = newConfig
        rebuildShaders(width.toFloat(), height.toFloat())
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShaders(w.toFloat(), h.toFloat())
    }

    private fun rebuildShaders(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return

        val tone = config.surfaceTone
        val baseAlpha = (config.tintAlpha.coerceIn(0f, 0.48f) * 255f).roundToInt()
        val secondaryAlpha = ((config.tintAlpha * 0.68f).coerceIn(0f, 0.36f) * 255f).roundToInt()

        val topColor = withAlpha(tone.baseArgb.toInt(), baseAlpha)
        val bottomColor = withAlpha(tone.secondaryArgb.toInt(), secondaryAlpha)

        fillPaint.shader = LinearGradient(
            0f,
            0f,
            w,
            h,
            topColor,
            bottomColor,
            Shader.TileMode.CLAMP,
        )

        val sheenAlpha = ((config.tintAlpha * 0.32f).coerceIn(0.01f, 0.14f) * 255f).roundToInt()
        sheenPaint.shader = LinearGradient(
            0f,
            0f,
            w * 0.72f,
            h * 0.45f,
            intArrayOf(
                Color.argb(sheenAlpha, 255, 255, 255),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )

        val strokePx = (1.5f * density).coerceAtLeast(2f)
        rimPaint.strokeWidth = strokePx
        rimPaint.shader = LinearGradient(
            0f,
            0f,
            w,
            h,
            intArrayOf(
                withAlpha(tone.rimArgb.toInt(), 110),
                withAlpha(tone.secondaryArgb.toInt(), 42),
                withAlpha(tone.rimArgb.toInt(), 82),
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, h, fillPaint)
        canvas.drawRect(0f, 0f, w, h, sheenPaint)

        if (config.edgeGlowEnabled) {
            val inset = rimPaint.strokeWidth * 0.5f
            bounds.set(inset, inset, w - inset, h - inset)
            val cornerRadius = 24f * density
            canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, rimPaint)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }
}
