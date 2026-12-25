package com.example.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.R
import com.example.model.GlassConfig
import com.example.model.SurfaceTone
import kotlin.math.abs
import kotlin.math.roundToInt

data class LiquidNotificationPayload(
    val appName: String,
    val title: String,
    val body: String,
    val iconBitmap: Bitmap?,
    val contentIntent: PendingIntent? = null,
)

/**
 * Renders a compact, floating Liquid Glass notification banner at the top of the screen
 * with fluid droplet entrance, optical shimmer sweep, staggered content reveal, and
 * silky upward retract exit animation.
 */
object LiquidNotificationBanner {

    private const val TAG = "LiquidNotificationBanner"
    private const val AUTO_DISMISS_MS = 5200L
    private const val ENTER_DURATION_MS = 460L
    private const val EXIT_DURATION_MS = 300L
    private const val SHIMMER_DURATION_MS = 1050L

    private val liquidEnterInterpolator = PathInterpolator(0.20f, 1.22f, 0.34f, 1.0f)
    private val liquidExitInterpolator = PathInterpolator(0.42f, 0.0f, 0.80f, 1.0f)
    private val contentFadeInterpolator = PathInterpolator(0.4f, 0.0f, 0.2f, 1.0f)

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeContainer: View? = null
    private var activeCard: View? = null
    private var activeIconHolder: View? = null
    private var activeTextColumn: View? = null
    private var activeDrawable: LiquidGlassDrawable? = null
    private var activeWindowManager: WindowManager? = null
    private var dismissRunnable: Runnable? = null
    private var activeAnimator: Animator? = null
    private var shimmerAnimator: ValueAnimator? = null
    private var isDismissing: Boolean = false

    fun show(
        context: Context,
        payload: LiquidNotificationPayload,
        config: GlassConfig,
    ): Boolean {
        if (!OverlayPermissionHelper.canDrawOverlays(context)) {
            LiquidNotificationState.setError("Overlay permission required")
            return false
        }

        val appContext = context.applicationContext
        var success = true

        mainHandler.post {
            dismissImmediate()
            isDismissing = false

            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            if (wm == null) {
                success = false
                return@post
            }

            val density = appContext.resources.displayMetrics.density
            val topMargin = getStatusBarHeightPx(appContext) + (10 * density).roundToInt()

            val container = FrameLayout(appContext).apply {
                clipToPadding = false
                clipChildren = false
                setPadding(
                    (14 * density).roundToInt(),
                    topMargin,
                    (14 * density).roundToInt(),
                    (24 * density).roundToInt(),
                )
            }

            val parts = buildLiquidGlassCard(
                context = appContext,
                payload = payload,
                config = config,
                density = density,
                onTap = {
                    payload.contentIntent?.let { pi ->
                        runCatching { pi.send() }
                            .onFailure { Log.w(TAG, "Unable to launch notification intent", it) }
                    }
                    dismissAnimated(density)
                },
                onDismiss = { dismissAnimated(density) },
            )

            val cardParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL or Gravity.TOP,
            ).apply {
                val maxWidthPx = (460 * density).roundToInt()
                val screenWidth = appContext.resources.displayMetrics.widthPixels
                width = minOf(screenWidth - (28 * density).roundToInt(), maxWidthPx)
            }
            container.addView(parts.root, cardParams)

            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val blurSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                wm.isCrossWindowBlurEnabled && config.blurRadius > 0
            } else {
                false
            }

            var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

            if (blurSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                flags,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurSupported) {
                    blurBehindRadius = config.blurRadius
                }
            }

            try {
                wm.addView(container, params)
                activeContainer = container
                activeCard = parts.root
                activeIconHolder = parts.iconHolder
                activeTextColumn = parts.textColumn
                activeDrawable = parts.drawable
                activeWindowManager = wm
                LiquidNotificationState.setError(null)

                playEnterAnimation(parts, density)

                val runnable = Runnable { dismissAnimated(density) }
                dismissRunnable = runnable
                mainHandler.postDelayed(runnable, AUTO_DISMISS_MS)
            } catch (e: Exception) {
                Log.e(TAG, "Unable to show liquid glass notification banner", e)
                LiquidNotificationState.setError(e.localizedMessage ?: "Overlay rejected")
                success = false
            }
        }
        return success
    }

    private fun playEnterAnimation(parts: BannerParts, density: Float) {
        val card = parts.root
        val icon = parts.iconHolder
        val text = parts.textColumn
        val drawable = parts.drawable

        card.pivotY = 0f
        card.alpha = 0f
        card.translationY = -92f * density
        card.scaleX = 0.72f
        card.scaleY = 0.56f

        icon.alpha = 0f
        icon.scaleX = 0.65f
        icon.scaleY = 0.65f

        text.alpha = 0f
        text.translationY = 12f * density

        val cardMoveY = ObjectAnimator.ofFloat(card, View.TRANSLATION_Y, -92f * density, 0f).apply {
            duration = ENTER_DURATION_MS
            interpolator = liquidEnterInterpolator
        }
        val cardScaleX = ObjectAnimator.ofFloat(card, View.SCALE_X, 0.72f, 1.0f).apply {
            duration = ENTER_DURATION_MS
            interpolator = liquidEnterInterpolator
        }
        val cardScaleY = ObjectAnimator.ofFloat(card, View.SCALE_Y, 0.56f, 1.0f).apply {
            duration = ENTER_DURATION_MS
            interpolator = liquidEnterInterpolator
        }
        val cardAlpha = ObjectAnimator.ofFloat(card, View.ALPHA, 0f, 1f).apply {
            duration = 210L
            interpolator = contentFadeInterpolator
        }

        val iconAlpha = ObjectAnimator.ofFloat(icon, View.ALPHA, 0f, 1f).apply {
            startDelay = 70L
            duration = 220L
            interpolator = contentFadeInterpolator
        }
        val iconScaleX = ObjectAnimator.ofFloat(icon, View.SCALE_X, 0.65f, 1.0f).apply {
            startDelay = 70L
            duration = 360L
            interpolator = liquidEnterInterpolator
        }
        val iconScaleY = ObjectAnimator.ofFloat(icon, View.SCALE_Y, 0.65f, 1.0f).apply {
            startDelay = 70L
            duration = 360L
            interpolator = liquidEnterInterpolator
        }

        val textAlpha = ObjectAnimator.ofFloat(text, View.ALPHA, 0f, 1f).apply {
            startDelay = 110L
            duration = 240L
            interpolator = contentFadeInterpolator
        }
        val textMoveY = ObjectAnimator.ofFloat(text, View.TRANSLATION_Y, 12f * density, 0f).apply {
            startDelay = 110L
            duration = 340L
            interpolator = liquidEnterInterpolator
        }

        activeAnimator = AnimatorSet().apply {
            playTogether(
                cardMoveY,
                cardScaleX,
                cardScaleY,
                cardAlpha,
                iconAlpha,
                iconScaleX,
                iconScaleY,
                textAlpha,
                textMoveY,
            )
            start()
        }

        shimmerAnimator = ValueAnimator.ofFloat(-0.35f, 1.35f).apply {
            startDelay = 120L
            duration = SHIMMER_DURATION_MS
            interpolator = contentFadeInterpolator
            addUpdateListener { anim ->
                drawable.shimmerProgress = anim.animatedValue as Float
                drawable.invalidateSelf()
            }
            start()
        }
    }

    private data class BannerParts(
        val root: FrameLayout,
        val iconHolder: FrameLayout,
        val textColumn: LinearLayout,
        val drawable: LiquidGlassDrawable,
    )

    @SuppressLint("ClickableViewAccessibility")
    private fun buildLiquidGlassCard(
        context: Context,
        payload: LiquidNotificationPayload,
        config: GlassConfig,
        density: Float,
        onTap: () -> Unit,
        onDismiss: () -> Unit,
    ): BannerParts {
        val cornerRadius = 26f * density
        val glassDrawable = LiquidGlassDrawable(
            tone = config.surfaceTone,
            tintAlpha = config.tintAlpha,
            edgeGlow = config.edgeGlowEnabled,
            cardCornerRadius = cornerRadius,
            rimStrokeWidth = 1.4f * density,
        )

        val root = FrameLayout(context).apply {
            elevation = 16f * density
            background = glassDrawable
            clipToOutline = true
        }

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                (14 * density).roundToInt(),
                (12 * density).roundToInt(),
                (16 * density).roundToInt(),
                (12 * density).roundToInt(),
            )
        }

        val iconHolder = FrameLayout(context).apply {
            val size = (44 * density).roundToInt()
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = (12 * density).roundToInt()
            }
            background = GradientDrawable().apply {
                setCornerRadius(14f * density)
                setColor(Color.argb(46, 255, 255, 255))
                setStroke((1f * density).roundToInt().coerceAtLeast(1), Color.argb(95, 255, 255, 255))
            }
            val pad = (6 * density).roundToInt()
            setPadding(pad, pad, pad, pad)
        }

        val iconView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            colorFilter = buildContrastColorFilter(config.iconContrast)
            if (payload.iconBitmap != null) {
                setImageBitmap(payload.iconBitmap)
            } else {
                setImageResource(R.drawable.ic_launcher_foreground)
            }
        }
        iconHolder.addView(
            iconView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        row.addView(iconHolder)

        val textColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val primaryTextColor = Color.rgb(245, 248, 252)
        val secondaryTextColor = Color.argb(205, 218, 232, 246)
        val mutedTextColor = Color.argb(155, 196, 214, 234)

        val appLabel = TextView(context).apply {
            text = payload.appName
            setTextColor(mutedTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val timeLabel = TextView(context).apply {
            text = context.getString(R.string.notification_just_now)
            setTextColor(mutedTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        }
        headerRow.addView(appLabel)
        headerRow.addView(timeLabel)

        val titleView = TextView(context).apply {
            text = payload.title
            setTextColor(primaryTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val bodyView = TextView(context).apply {
            text = payload.body
            setTextColor(secondaryTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            visibility = if (payload.body.isBlank()) View.GONE else View.VISIBLE
        }

        textColumn.addView(headerRow)
        textColumn.addView(titleView)
        textColumn.addView(bodyView)
        row.addView(textColumn)
        root.addView(row)

        var downY = 0f
        var dragging = false
        root.setOnTouchListener { v, event ->
            if (isDismissing) return@setOnTouchListener true
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    dragging = false
                    dismissRunnable?.let { mainHandler.removeCallbacks(it) }
                    v.animate()
                        .scaleX(0.965f)
                        .scaleY(0.965f)
                        .setDuration(110L)
                        .setInterpolator(contentFadeInterpolator)
                        .start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaY = event.rawY - downY
                    if (deltaY < -8f * density) {
                        dragging = true
                        v.translationY = deltaY
                        val progress = (abs(deltaY) / (130f * density)).coerceIn(0f, 1f)
                        v.alpha = (1f - progress * 0.72f).coerceIn(0.28f, 1f)
                        v.scaleX = (1f - progress * 0.14f).coerceIn(0.84f, 1f)
                        v.scaleY = (1f - progress * 0.18f).coerceIn(0.80f, 1f)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val deltaY = event.rawY - downY
                    if (dragging && deltaY < -42f * density) {
                        onDismiss()
                    } else if (!dragging && abs(deltaY) < 18f * density) {
                        onTap()
                    } else {
                        v.animate()
                            .translationY(0f)
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(260L)
                            .setInterpolator(liquidEnterInterpolator)
                            .start()
                        val runnable = Runnable { dismissAnimated(density) }
                        dismissRunnable = runnable
                        mainHandler.postDelayed(runnable, AUTO_DISMISS_MS / 2)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .translationY(0f)
                        .alpha(1f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(240L)
                        .setInterpolator(liquidEnterInterpolator)
                        .start()
                    true
                }
                else -> false
            }
        }

        return BannerParts(
            root = root,
            iconHolder = iconHolder,
            textColumn = textColumn,
            drawable = glassDrawable,
        )
    }

    private fun dismissAnimated(density: Float) {
        if (isDismissing) return
        isDismissing = true

        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        activeAnimator?.cancel()
        activeAnimator = null

        val card = activeCard
        val icon = activeIconHolder
        val text = activeTextColumn
        val drawable = activeDrawable
        if (card == null) {
            dismissImmediate()
            return
        }

        shimmerAnimator?.cancel()
        shimmerAnimator = ValueAnimator.ofFloat(drawable?.shimmerProgress ?: -0.35f, 1.35f).apply {
            duration = EXIT_DURATION_MS
            interpolator = liquidExitInterpolator
            addUpdateListener { anim ->
                drawable?.shimmerProgress = anim.animatedValue as Float
                drawable?.invalidateSelf()
            }
            start()
        }

        val exitSet = AnimatorSet()
        val anims = mutableListOf<Animator>(
            ObjectAnimator.ofFloat(card, View.TRANSLATION_Y, card.translationY, -88f * density).apply {
                duration = EXIT_DURATION_MS
                interpolator = liquidExitInterpolator
            },
            ObjectAnimator.ofFloat(card, View.SCALE_X, card.scaleX, 0.78f).apply {
                duration = EXIT_DURATION_MS
                interpolator = liquidExitInterpolator
            },
            ObjectAnimator.ofFloat(card, View.SCALE_Y, card.scaleY, 0.62f).apply {
                duration = EXIT_DURATION_MS
                interpolator = liquidExitInterpolator
            },
            ObjectAnimator.ofFloat(card, View.ALPHA, card.alpha, 0f).apply {
                duration = EXIT_DURATION_MS
                interpolator = liquidExitInterpolator
            },
        )
        icon?.let {
            anims.add(
                ObjectAnimator.ofFloat(it, View.ALPHA, it.alpha, 0f).apply {
                    duration = 150L
                    interpolator = contentFadeInterpolator
                }
            )
        }
        text?.let {
            anims.add(
                ObjectAnimator.ofFloat(it, View.ALPHA, it.alpha, 0f).apply {
                    duration = 130L
                    interpolator = contentFadeInterpolator
                }
            )
        }

        exitSet.playTogether(anims)
        exitSet.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                dismissImmediate()
            }
        })
        activeAnimator = exitSet
        exitSet.start()
    }

    fun dismissImmediate() {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        activeAnimator?.cancel()
        activeAnimator = null
        shimmerAnimator?.cancel()
        shimmerAnimator = null
        isDismissing = false

        val view = activeContainer ?: return
        val wm = activeWindowManager
        try {
            wm?.removeViewImmediate(view)
        } catch (e: Exception) {
            Log.w(TAG, "Overlay banner already removed", e)
        } finally {
            activeContainer = null
            activeCard = null
            activeIconHolder = null
            activeTextColumn = null
            activeDrawable = null
            activeWindowManager = null
        }
    }

    private fun buildContrastColorFilter(contrast: Float): ColorMatrixColorFilter {
        val c = contrast.coerceIn(1.0f, 1.8f)
        val t = (-0.5f * c + 0.5f) * 255f
        return ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
    }

    private fun getStatusBarHeightPx(context: Context): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
    }
}

private class LiquidGlassDrawable(
    private val tone: SurfaceTone,
    private val tintAlpha: Float,
    private val edgeGlow: Boolean,
    private val cardCornerRadius: Float,
    private val rimStrokeWidth: Float,
) : GradientDrawable() {

    var shimmerProgress: Float = -0.35f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = rimStrokeWidth
    }
    private val rect = RectF()

    init {
        setColor(Color.TRANSPARENT)
        setCornerRadius(cardCornerRadius)
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        rect.set(
            bounds.left.toFloat(),
            bounds.top.toFloat(),
            bounds.right.toFloat(),
            bounds.bottom.toFloat(),
        )

        val darkBaseAlpha = when (tone) {
            SurfaceTone.CLEAR -> (0.58f + tintAlpha * 0.4f).coerceIn(0.55f, 0.80f)
            SurfaceTone.FROST -> (0.66f + tintAlpha * 0.35f).coerceIn(0.62f, 0.84f)
            SurfaceTone.SMOKE -> (0.76f + tintAlpha * 0.35f).coerceIn(0.72f, 0.90f)
        }
        val topTint = blendWithDarkGlass(tone.baseArgb.toInt(), darkBaseAlpha, tintAlpha * 0.42f)
        val bottomTint = blendWithDarkGlass(tone.secondaryArgb.toInt(), darkBaseAlpha + 0.04f, tintAlpha * 0.30f)

        bgPaint.shader = LinearGradient(
            rect.left,
            rect.top,
            rect.right,
            rect.bottom,
            topTint,
            bottomTint,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, cardCornerRadius, cardCornerRadius, bgPaint)

        sheenPaint.shader = LinearGradient(
            rect.left,
            rect.top,
            rect.left + w * 0.55f,
            rect.top + h * 0.78f,
            intArrayOf(
                Color.argb(74, 255, 255, 255),
                Color.argb(24, 200, 232, 255),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.38f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, cardCornerRadius, cardCornerRadius, sheenPaint)

        // Animated liquid caustic light sweep across the glass surface
        if (shimmerProgress in -0.3f..1.3f) {
            val center = rect.left + w * shimmerProgress
            val band = w * 0.34f
            shimmerPaint.shader = LinearGradient(
                center - band,
                rect.top,
                center + band,
                rect.bottom,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(72, 230, 246, 255),
                    Color.argb(96, 255, 255, 255),
                    Color.argb(46, 145, 210, 255),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.32f, 0.5f, 0.68f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(rect, cardCornerRadius, cardCornerRadius, shimmerPaint)
        }

        val inset = rimStrokeWidth * 0.5f
        rect.inset(inset, inset)
        val rimColor = tone.rimArgb.toInt()
        rimPaint.shader = LinearGradient(
            rect.left,
            rect.top,
            rect.right,
            rect.bottom,
            intArrayOf(
                withAlpha(rimColor, if (edgeGlow) 215 else 115),
                withAlpha(tone.secondaryArgb.toInt(), if (edgeGlow) 120 else 55),
                withAlpha(rimColor, if (edgeGlow) 175 else 90),
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, cardCornerRadius - inset, cardCornerRadius - inset, rimPaint)
    }

    private fun blendWithDarkGlass(tint: Int, alphaFraction: Float, tintWeight: Float): Int {
        val baseR = 14
        val baseG = 20
        val baseB = 31
        val r = (baseR * (1f - tintWeight) + Color.red(tint) * tintWeight).roundToInt().coerceIn(0, 255)
        val g = (baseG * (1f - tintWeight) + Color.green(tint) * tintWeight).roundToInt().coerceIn(0, 255)
        val b = (baseB * (1f - tintWeight) + Color.blue(tint) * tintWeight).roundToInt().coerceIn(0, 255)
        val a = (alphaFraction.coerceIn(0f, 0.94f) * 255f).roundToInt()
        return Color.argb(a, r, g, b)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
