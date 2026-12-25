package com.example.ui.screens.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppCategory
import com.example.data.InstalledAppItem
import com.example.model.GlassConfig
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.GlassStrokeTop
import com.example.ui.theme.IceAccent
import com.example.ui.theme.LiquidRadii
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.buildIconContrastFilter

@Composable
fun AppLibraryPage(
    config: GlassConfig,
    apps: List<InstalledAppItem>,
    onAppClick: (InstalledAppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    BackHandler(enabled = selectedCategory != null || searchQuery.isNotEmpty()) {
        if (selectedCategory != null) {
            selectedCategory = null
        } else {
            searchQuery = ""
        }
    }

    val toneBase = Color(config.surfaceTone.baseArgb)
    val rimColor = Color(config.surfaceTone.rimArgb)
    val contrastFilter = remember(config.iconContrast) {
        buildIconContrastFilter(config.iconContrast)
    }

    val groupedCategories = remember(apps) {
        apps.groupBy { it.category }
            .entries
            .sortedBy { it.key.order }
            .map { it.key to it.value }
    }

    val filteredApps = remember(apps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else apps.filter { it.label.lowercase().contains(q) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(top = 18.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.app_library_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                modifier = Modifier.padding(start = 4.dp),
            )

            // Liquid Glass Search Bar
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("app_library_search_bar"),
                shape = CircleShape,
                tintColor = toneBase,
                tintAlpha = config.tintAlpha,
                baseDarkAlpha = 0.40f,
                edgeGlow = config.edgeGlowEnabled,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.app_library_search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextMuted,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                if (it.isNotEmpty()) selectedCategory = null
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            cursorBrush = SolidColor(IceAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_library_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("app_library_clear_search"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.app_library_clear_search),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = Triple(searchQuery.isNotBlank(), selectedCategory, filteredApps),
            transitionSpec = {
                (fadeIn(spring(stiffness = 380f)) + scaleIn(initialScale = 0.96f)) togetherWith
                    (fadeOut(spring(stiffness = 420f)) + scaleOut(targetScale = 0.96f))
            },
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp),
            label = "app_library_content",
        ) { (isSearching, category, searchResults) ->
            when {
                isSearching -> {
                    if (searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.app_library_empty_search),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            items(items = searchResults, key = { it.key }) { app ->
                                LiquidAppIconTile(
                                    app = app,
                                    toneBase = toneBase,
                                    tintAlpha = config.tintAlpha,
                                    rimColor = rimColor,
                                    edgeGlow = config.edgeGlowEnabled,
                                    contrastFilter = contrastFilter,
                                    showLabel = true,
                                    iconSize = 58.dp,
                                    onClick = { onAppClick(app) },
                                )
                            }
                        }
                    }
                }

                category != null -> {
                    val categoryApps = apps.filter { it.category == category }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 12.dp),
                        ) {
                            IconButton(
                                onClick = { selectedCategory = null },
                                modifier = Modifier.testTag("category_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = TextPrimary,
                                )
                            }
                            Text(
                                text = stringResource(categoryLabelRes(category)),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(items = categoryApps, key = { it.key }) { app ->
                                LiquidAppIconTile(
                                    app = app,
                                    toneBase = toneBase,
                                    tintAlpha = config.tintAlpha,
                                    rimColor = rimColor,
                                    edgeGlow = config.edgeGlowEnabled,
                                    contrastFilter = contrastFilter,
                                    showLabel = true,
                                    iconSize = 58.dp,
                                    onClick = { onAppClick(app) },
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(items = groupedCategories, key = { it.first.name }) { (cat, catApps) ->
                            CategoryGlassPod(
                                category = cat,
                                apps = catApps,
                                toneBase = toneBase,
                                tintAlpha = config.tintAlpha,
                                edgeGlow = config.edgeGlowEnabled,
                                contrastFilter = contrastFilter,
                                onPodClick = { selectedCategory = cat },
                                onQuickAppClick = onAppClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGlassPod(
    category: AppCategory,
    apps: List<InstalledAppItem>,
    toneBase: Color,
    tintAlpha: Float,
    edgeGlow: Boolean,
    contrastFilter: ColorFilter,
    onPodClick: () -> Unit,
    onQuickAppClick: (InstalledAppItem) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(LiquidRadii.Panel))
                .clickable(onClick = onPodClick)
                .testTag("category_pod_${category.name.lowercase()}"),
            shape = RoundedCornerShape(LiquidRadii.Panel),
            tintColor = toneBase,
            tintAlpha = tintAlpha,
            baseDarkAlpha = 0.36f,
            edgeGlow = edgeGlow,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    apps.getOrNull(0)?.let { app ->
                        PodIcon(app, contrastFilter, Modifier.weight(1f)) { onQuickAppClick(app) }
                    } ?: Spacer(Modifier.weight(1f))

                    apps.getOrNull(1)?.let { app ->
                        PodIcon(app, contrastFilter, Modifier.weight(1f)) { onQuickAppClick(app) }
                    } ?: Spacer(Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    apps.getOrNull(2)?.let { app ->
                        PodIcon(app, contrastFilter, Modifier.weight(1f)) { onQuickAppClick(app) }
                    } ?: Spacer(Modifier.weight(1f))

                    if (apps.size == 4) {
                        PodIcon(apps[3], contrastFilter, Modifier.weight(1f)) {
                            onQuickAppClick(apps[3])
                        }
                    } else if (apps.size > 4) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onPodClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+${apps.size - 3}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Text(
            text = stringResource(categoryLabelRes(category)),
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PodIcon(
    app: InstalledAppItem,
    contrastFilter: ColorFilter,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(0.75.dp, GlassStrokeTop.copy(alpha = 0.35f)),
    ) {
        Box(modifier = Modifier.padding(5.dp), contentAlignment = Alignment.Center) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                colorFilter = contrastFilter,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp)),
            )
        }
    }
}

private fun categoryLabelRes(category: AppCategory): Int = when (category) {
    AppCategory.SOCIAL -> R.string.category_social
    AppCategory.MEDIA -> R.string.category_media
    AppCategory.PRODUCTIVITY -> R.string.category_productivity
    AppCategory.GAMES -> R.string.category_games
    AppCategory.UTILITIES -> R.string.category_utilities
    AppCategory.OTHER -> R.string.category_other
}
