package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppCategory(val order: Int) {
    SOCIAL(0),
    MEDIA(1),
    PRODUCTIVITY(2),
    GAMES(3),
    UTILITIES(4),
    OTHER(5),
}

data class InstalledAppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap,
    val category: AppCategory = AppCategory.OTHER,
) {
    val key: String get() = "$packageName/$activityName"
}

class InstalledAppsRepository(private val context: Context) {

    suspend fun loadLaunchableApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPackage = context.packageName
        resolved
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .mapNotNull { info ->
                runCatching {
                    val activityInfo = info.activityInfo
                    val appInfo = activityInfo.applicationInfo
                    val label = info.loadLabel(pm).toString().ifBlank { activityInfo.packageName }
                    val drawable = info.loadIcon(pm)
                    val bitmap = drawable.toBitmap(width = 160, height = 160)
                    InstalledAppItem(
                        packageName = activityInfo.packageName,
                        activityName = activityInfo.name,
                        label = label,
                        icon = bitmap.asImageBitmap(),
                        category = classifyApp(appInfo, activityInfo.packageName, label),
                    )
                }.getOrNull()
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun pickDockApps(apps: List<InstalledAppItem>): List<InstalledAppItem> {
        if (apps.size <= 4) return apps
        val preferredMatchers = listOf(
            listOf("dialer", "phone", "telecom"),
            listOf("messaging", "mms", "whatsapp", "telegram", "messages"),
            listOf("chrome", "browser", "firefox", "edge"),
            listOf("camera", "gallery", "photos"),
        )
        val picked = mutableListOf<InstalledAppItem>()
        for (matchers in preferredMatchers) {
            val match = apps.firstOrNull { app ->
                app !in picked && matchers.any { key ->
                    app.packageName.contains(key, ignoreCase = true) ||
                        app.label.contains(key, ignoreCase = true)
                }
            }
            if (match != null) picked.add(match)
        }
        for (app in apps) {
            if (picked.size >= 4) break
            if (app !in picked) picked.add(app)
        }
        return picked.take(4)
    }

    private fun classifyApp(
        appInfo: ApplicationInfo?,
        packageName: String,
        label: String,
    ): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_ACCESSIBILITY -> return AppCategory.UTILITIES
            }
        }
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()
        return when {
            listOf("instagram", "whatsapp", "telegram", "facebook", "snapchat", "tiktok", "twitter", "discord", "message", "sms", "mms", "dialer", "phone", "contact").any { it in pkg || it in lbl } -> AppCategory.SOCIAL
            listOf("youtube", "spotify", "netflix", "music", "video", "camera", "photo", "gallery", "podcast", "media").any { it in pkg || it in lbl } -> AppCategory.MEDIA
            listOf("gmail", "mail", "calendar", "note", "docs", "drive", "sheets", "office", "slack", "notion", "chrome", "browser", "keep", "tasks").any { it in pkg || it in lbl } -> AppCategory.PRODUCTIVITY
            listOf("game", "play", "chess", "pubg", "roblox", "minecraft").any { it in pkg || it in lbl } -> AppCategory.GAMES
            listOf("settings", "calc", "clock", "alarm", "weather", "files", "map", "navigation", "vpn", "compass", "store", "vending").any { it in pkg || it in lbl } -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }

    fun launchApp(item: InstalledAppItem): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(item.packageName, item.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
