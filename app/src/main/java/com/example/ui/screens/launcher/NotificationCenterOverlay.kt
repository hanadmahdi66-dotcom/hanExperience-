package com.example.ui.screens.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassConfig
import com.example.service.ActiveNotificationItem
import com.example.service.NotificationGroup
import com.example.ui.components.LiquidCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.IcePrimary
import com.example.ui.theme.LiquidRadii
import com.example.ui.theme.ObsidianScrim
import com.example.ui.theme.OnLightButton
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.buildIconContrastFilter

@Composable
fun NotificationCenterOverlay(
    visible: Boolean,
    config: GlassConfig,
    groups: List<NotificationGroup>,
    hasNotificationAccess: Boolean,
    onDismiss: () -> Unit,
    onClearAll: () -> Unit,
    onDismissItem: (String) -> Unit,
    onOpenItem: (ActiveNotificationItem) -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    val contrastFilter = remember(config.iconContrast) {
        buildIconContrastFilter(config.iconContrast)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 380f)),
        exit = fadeOut(spring(stiffness = 440f)),
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianScrim)
                .clickable(onClick = onDismiss),
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { -it / 4 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it / 4 }) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp)
                        .clickable(enabled = false, onClick = {}),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.notif_center_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (groups.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onClearAll)
                                        .testTag("notif_center_clear_all"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.notif_center_clear_all),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    )
                                }
                            }
                            LiquidCircleButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.notif_center_close),
                                active = false,
                                size = 48.dp,
                                onClick = onDismiss,
                                modifier = Modifier.testTag("notif_center_close_button"),
                            )
                        }
                    }

                    when {
                        !hasNotificationAccess -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(max = 460.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(LiquidRadii.Panel),
                                    baseDarkAlpha = 0.50f,
                                    edgeGlow = config.edgeGlowEnabled,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsOff,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.notif_center_permission_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = TextSecondary,
                                        )
                                        Button(
                                            onClick = onOpenNotificationAccess,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = IcePrimary,
                                                contentColor = OnLightButton,
                                            ),
                                            modifier = Modifier.testTag("notif_center_enable_access"),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.notif_center_open_access),
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        groups.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.notif_center_empty),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.notif_center_empty_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted,
                                    )
                                }
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(max = 560.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(items = groups, key = { it.packageName }) { group ->
                                    val isExpanded = expandedGroups[group.packageName] ?: false
                                    NotificationStackCard(
                                        group = group,
                                        config = config,
                                        expanded = isExpanded,
                                        contrastFilter = contrastFilter,
                                        onToggleExpand = {
                                            expandedGroups[group.packageName] = !isExpanded
                                        },
                                        onOpenItem = onOpenItem,
                                        onDismissItem = onDismissItem,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationStackCard(
    group: NotificationGroup,
    config: GlassConfig,
    expanded: Boolean,
    contrastFilter: androidx.compose.ui.graphics.ColorFilter,
    onToggleExpand: () -> Unit,
    onOpenItem: (ActiveNotificationItem) -> Unit,
    onDismissItem: (String) -> Unit,
) {
    val first = group.items.first()
    val extraCount = (group.items.size - 1).coerceAtLeast(0)
    val toneBase = Color(config.surfaceTone.baseArgb)

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(LiquidRadii.Card),
        tintColor = toneBase,
        tintAlpha = config.tintAlpha,
        baseDarkAlpha = 0.56f,
        edgeGlow = config.edgeGlowEnabled,
        shadowElevation = 14.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            NotificationEntryRow(
                item = first,
                contrastFilter = contrastFilter,
                extraCount = if (!expanded) extraCount else 0,
                expanded = expanded,
                onClick = {
                    if (extraCount > 0 && !expanded) onToggleExpand()
                    else onOpenItem(first)
                },
                onToggleExpand = if (extraCount > 0) onToggleExpand else null,
                onDismiss = { onDismissItem(first.key) },
            )

            AnimatedVisibility(
                visible = expanded && extraCount > 0,
                enter = expandVertically(spring(stiffness = 380f)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = 420f)) + fadeOut(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    group.items.drop(1).forEach { extraItem ->
                        HorizontalDivider(
                            color = GlassDivider,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        NotificationEntryRow(
                            item = extraItem,
                            contrastFilter = contrastFilter,
                            extraCount = 0,
                            expanded = true,
                            onClick = { onOpenItem(extraItem) },
                            onToggleExpand = null,
                            onDismiss = { onDismissItem(extraItem.key) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationEntryRow(
    item: ActiveNotificationItem,
    contrastFilter: androidx.compose.ui.graphics.ColorFilter,
    extraCount: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    onToggleExpand: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(13.dp),
            color = Color.White.copy(alpha = 0.14f),
        ) {
            Box(modifier = Modifier.padding(5.dp), contentAlignment = Alignment.Center) {
                item.iconBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.appName,
                        colorFilter = contrastFilter,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatRelativeTime(item.postTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.body.isNotBlank()) {
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (extraCount > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.notif_center_more_count, extraCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        if (onToggleExpand != null) {
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }
        } else {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.notif_center_dismiss),
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun formatRelativeTime(postTimeMillis: Long): String {
    val diffSec = ((System.currentTimeMillis() - postTimeMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "now"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86_400L -> "${diffSec / 3600L}h"
        else -> "${diffSec / 86_400L}d"
    }
}
