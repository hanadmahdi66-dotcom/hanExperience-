package com.example.ui.screens.launcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InstalledAppItem
import com.example.model.GlassConfig
import com.example.ui.components.LiquidCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.ActiveBlue
import com.example.ui.theme.GlassStrokeBottom
import com.example.ui.theme.GlassStrokeTop
import com.example.ui.theme.LiquidRadii
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.buildIconContrastFilter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomePage(
    config: GlassConfig,
    gridApps: List<InstalledAppItem>,
    dockApps: List<InstalledAppItem>,
    unreadNotificationCount: Int,
    onAppClick: (InstalledAppItem) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenControlCenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contrastFilter = remember(config.iconContrast) {
        buildIconContrastFilter(config.iconContrast)
    }
    val toneBase = Color(config.surfaceTone.baseArgb)
    val rimColor = Color(config.surfaceTone.rimArgb)

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Minimalist Live Clock Header + Liquid Glass Triggers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(top = 14.dp, bottom = 18.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Box {
                    LiquidCircleButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = stringResource(R.string.notif_center_cd),
                        active = false,
                        size = 48.dp,
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button"),
                    )
                    if (unreadNotificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ActiveBlue)
                        )
                    }
                }

                LiquidCircleButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.control_center_cd),
                    active = false,
                    size = 48.dp,
                    onClick = onOpenControlCenter,
                    modifier = Modifier.testTag("home_control_center_button"),
                )
            }
        }

        // Balanced 4-Column Home App Grid
        if (gridApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.glass_home_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp),
            ) {
                items(items = gridApps, key = { it.key }) { app ->
                    LiquidAppIconTile(
                        app = app,
                        toneBase = toneBase,
                        tintAlpha = config.tintAlpha,
                        rimColor = rimColor,
                        edgeGlow = config.edgeGlowEnabled,
                        contrastFilter = contrastFilter,
                        showLabel = true,
                        iconSize = 60.dp,
                        onClick = { onAppClick(app) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Floating Liquid Glass Dock
        if (dockApps.isNotEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("floating_glass_dock"),
                shape = RoundedCornerShape(LiquidRadii.Dock),
                tintColor = toneBase,
                tintAlpha = config.tintAlpha,
                baseDarkAlpha = 0.42f,
                edgeGlow = config.edgeGlowEnabled,
                shadowElevation = 20.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dockApps.forEach { app ->
                        LiquidAppIconTile(
                            app = app,
                            toneBase = toneBase,
                            tintAlpha = config.tintAlpha,
                            rimColor = rimColor,
                            edgeGlow = config.edgeGlowEnabled,
                            contrastFilter = contrastFilter,
                            showLabel = false,
                            iconSize = 58.dp,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidAppIconTile(
    app: InstalledAppItem,
    toneBase: Color,
    tintAlpha: Float,
    rimColor: Color,
    edgeGlow: Boolean,
    contrastFilter: ColorFilter,
    showLabel: Boolean,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "icon_press_scale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(LiquidRadii.Icon + 4.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 2.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Surface(
            modifier = Modifier.size(iconSize),
            shape = RoundedCornerShape(LiquidRadii.Icon),
            color = toneBase.copy(alpha = (tintAlpha * 0.78f).coerceIn(0.08f, 0.28f)),
            border = BorderStroke(
                width = if (edgeGlow) 0.95.dp else 0.7.dp,
                brush = Brush.linearGradient(
                    colors = if (edgeGlow) {
                        listOf(
                            rimColor.copy(alpha = 0.68f),
                            GlassStrokeTop.copy(alpha = 0.20f),
                            GlassStrokeBottom,
                        )
                    } else {
                        listOf(GlassStrokeTop.copy(alpha = 0.35f), GlassStrokeBottom)
                    }
                ),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    colorFilter = contrastFilter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(13.dp)),
                )
            }
        }

        if (showLabel) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
