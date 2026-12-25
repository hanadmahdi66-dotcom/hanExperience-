package com.example

import android.app.WallpaperManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.GlassPreferencesRepository
import com.example.data.InstalledAppItem
import com.example.data.InstalledAppsRepository
import com.example.model.GlassConfig
import com.example.ui.components.GlassFooter
import com.example.ui.theme.GlassBlurTheme
import com.example.ui.theme.GlassStrokeBottom
import com.example.ui.theme.GlassStrokeTop
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.buildIconContrastFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional real Android Home Screen launcher rendering all installed apps over a blurred
 * wallpaper with frosted glass icon containers and live ColorMatrix icon contrast boost.
 */
class GlassHomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val prefsRepository = GlassPreferencesRepository(applicationContext)
        val appsRepository = InstalledAppsRepository(applicationContext)

        setContent {
            GlassBlurTheme {
                val config by prefsRepository.configFlow.collectAsStateWithLifecycle(
                    initialValue = GlassConfig()
                )
                var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
                var wallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
                val context = LocalContext.current

                LaunchedEffect(Unit) {
                    apps = appsRepository.loadLaunchableApps()
                    wallpaperBitmap = withContext(Dispatchers.IO) {
                        runCatching {
                            WallpaperManager.getInstance(context).drawable
                                ?.toBitmap(width = 720, height = 1280)
                                ?.asImageBitmap()
                        }.getOrNull()
                    }
                }

                GlassHomeScreen(
                    config = config,
                    apps = apps,
                    wallpaperBitmap = wallpaperBitmap,
                    onAppClick = { appsRepository.launchApp(it) },
                    onOpenSettings = {
                        finish()
                        startActivity(android.content.Intent(this, MainActivity::class.java))
                    },
                )
            }
        }
    }
}

@Composable
private fun GlassHomeScreen(
    config: GlassConfig,
    apps: List<InstalledAppItem>,
    wallpaperBitmap: ImageBitmap?,
    onAppClick: (InstalledAppItem) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val blurDp = (config.blurRadius * 0.55f).dp
    val toneBase = Color(config.surfaceTone.baseArgb)
    val toneSecondary = Color(config.surfaceTone.secondaryArgb)
    val rimColor = Color(config.surfaceTone.rimArgb)
    val contrastFilter = remember(config.iconContrast) {
        buildIconContrastFilter(config.iconContrast)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        val backdropModifier = Modifier
            .fillMaxSize()
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurRadius > 0) {
                    Modifier.blur(blurDp)
                } else {
                    Modifier
                }
            )

        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = stringResource(R.string.cd_backdrop),
                contentScale = ContentScale.Crop,
                modifier = backdropModifier,
            )
        } else {
            AsyncImage(
                model = R.drawable.img_glass_backdrop_1798225835657,
                contentDescription = stringResource(R.string.cd_backdrop),
                contentScale = ContentScale.Crop,
                modifier = backdropModifier,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            toneBase.copy(alpha = (config.tintAlpha * 0.85f).coerceIn(0.06f, 0.35f)),
                            ObsidianBase.copy(alpha = 0.28f),
                            toneSecondary.copy(alpha = (config.tintAlpha * 0.9f).coerceIn(0.08f, 0.38f)),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.glass_home_label),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(GlassStrokeTop, GlassStrokeBottom)),
                    ),
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("glass_home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.glass_home_settings_cd),
                            tint = TextPrimary,
                        )
                    }
                }
            }

            if (apps.isEmpty()) {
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
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 640.dp),
                ) {
                    items(
                        items = apps,
                        key = { "${it.packageName}/${it.activityName}" },
                    ) { app ->
                        GlassAppIconTile(
                            app = app,
                            tintColor = toneBase,
                            tintAlpha = config.tintAlpha,
                            rimColor = rimColor,
                            edgeGlow = config.edgeGlowEnabled,
                            contrastFilter = contrastFilter,
                            onClick = { onAppClick(app) },
                        )
                    }
                }
            }

            GlassFooter()
        }
    }
}

@Composable
private fun GlassAppIconTile(
    app: InstalledAppItem,
    tintColor: Color,
    tintAlpha: Float,
    rimColor: Color,
    edgeGlow: Boolean,
    contrastFilter: androidx.compose.ui.graphics.ColorFilter,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.size(60.dp),
            shape = RoundedCornerShape(18.dp),
            color = tintColor.copy(alpha = (tintAlpha * 0.9f).coerceIn(0.10f, 0.34f)),
            border = BorderStroke(
                width = if (edgeGlow) 1.dp else 0.75.dp,
                brush = Brush.linearGradient(
                    colors = if (edgeGlow) {
                        listOf(rimColor.copy(alpha = 0.72f), GlassStrokeBottom)
                    } else {
                        listOf(GlassStrokeTop, GlassStrokeBottom)
                    }
                ),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    colorFilter = contrastFilter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
        }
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
