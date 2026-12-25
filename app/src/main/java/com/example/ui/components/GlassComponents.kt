package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ActiveBlue
import com.example.ui.theme.GlassShadow
import com.example.ui.theme.GlassStrokeBottom
import com.example.ui.theme.GlassStrokeMid
import com.example.ui.theme.GlassStrokeTop
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidRadii
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_glass_backdrop_1798225835657)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        AsyncImage(
            model = R.drawable.img_glass_backdrop_1798225835657,
            contentDescription = stringResource(R.string.cd_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBase.copy(alpha = 0.52f),
                            ObsidianBase.copy(alpha = 0.28f),
                            ObsidianBase.copy(alpha = 0.68f),
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Core Liquid Glass container with layered optical fill, diagonal top-left specular
 * reflection, crisp multi-stop refraction border, and soft ambient elevation shadow.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LiquidRadii.Card),
    containerColor: Color = GlassSurface,
    edgeGlow: Boolean = true,
    shadowElevation: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val strokeBrush = remember(edgeGlow) {
        Brush.linearGradient(
            colors = if (edgeGlow) {
                listOf(GlassStrokeTop, GlassStrokeMid, GlassStrokeBottom, GlassStrokeMid.copy(alpha = 0.14f))
            } else {
                listOf(GlassStrokeTop.copy(alpha = 0.35f), GlassStrokeBottom)
            }
        )
    }

    Surface(
        modifier = modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = GlassShadow,
            spotColor = GlassShadow,
        ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(width = if (edgeGlow) 1.dp else 0.75.dp, brush = strokeBrush),
    ) {
        Column(
            modifier = Modifier.drawBehind {
                // Soft top-edge glass reflection catchlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.11f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f,
                    ),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                )
            },
            content = content,
        )
    }
}

/**
 * Floating translucent glass surface used for dock, notification cards, and control capsules.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LiquidRadii.Card),
    tintColor: Color = Color.White,
    tintAlpha: Float = 0.14f,
    baseDarkAlpha: Float = 0.46f,
    edgeGlow: Boolean = true,
    shadowElevation: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val borderBrush = Brush.linearGradient(
        colors = if (edgeGlow) {
            listOf(
                Color.White.copy(alpha = 0.48f),
                Color(0xFFCDE7FF).copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.12f),
                Color(0xFF9ACFFF).copy(alpha = 0.26f),
            )
        } else {
            listOf(GlassStrokeTop.copy(alpha = 0.3f), GlassStrokeBottom)
        }
    )

    Surface(
        modifier = modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = GlassShadow,
            spotColor = GlassShadow,
        ),
        shape = shape,
        color = Color(0xFF0A101B).copy(alpha = baseDarkAlpha),
        border = BorderStroke(if (edgeGlow) 1.dp else 0.75.dp, borderBrush),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            tintColor.copy(alpha = (tintAlpha * 0.72f).coerceIn(0.05f, 0.28f)),
                            Color.Transparent,
                            tintColor.copy(alpha = (tintAlpha * 0.36f).coerceIn(0.02f, 0.16f)),
                        ),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                    )
                )
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.46f,
                        )
                    )
                },
            content = content,
        )
    }
}

/**
 * Circular Liquid Glass toggle button used in the Control Center and top launcher bar.
 */
@Composable
fun LiquidCircleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    activeColor: Color = ActiveBlue,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
        label = "circle_btn_scale",
    )

    val fillColor = if (active) activeColor else Color.White.copy(alpha = 0.14f)
    val borderBrush = if (active) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), activeColor.copy(alpha = 0.4f)))
    } else {
        Brush.linearGradient(listOf(GlassStrokeTop, GlassStrokeBottom))
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(fillColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush),
        ) {}
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = TextPrimary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun GlassFooter(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 12.dp, bottom = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.footer_powered_by),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
        )
    }
}
