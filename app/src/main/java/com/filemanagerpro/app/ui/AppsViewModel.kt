package com.filemanagerpro.app.ui

import android.app.Application
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Process
import android.os.storage.StorageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.AppInfoItem
import com.filemanagerpro.app.util.Access
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppsViewModel(app: Application) : AndroidViewModel(app) {
    var apps by mutableStateOf<List<AppInfoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var usageOk by mutableStateOf(false)
        private set
    private var lastUsage: Boolean? = null

    /** Loads on first use, and again when the Usage access state changed (so sizes appear after granting). */
    fun ensureLoaded() {
        val u = Access.hasUsage(getApplication())
        if (apps.isEmpty() || lastUsage != u) load()
    }

    fun load() {
        if (loading) return
        loading = true
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val usage = Access.hasUsage(ctx)
            usageOk = usage
            lastUsage = usage
            val base = withContext(Dispatchers.IO) { queryApps(ctx) }
            apps = base
            if (usage) apps = withContext(Dispatchers.IO) { withSizes(ctx, base) }
            loading = false
        }
    }

    private fun categoryName(c: Int): String = when (c) {
        ApplicationInfo.CATEGORY_GAME -> "Game"
        ApplicationInfo.CATEGORY_AUDIO -> "Audio"
        ApplicationInfo.CATEGORY_VIDEO -> "Video"
        ApplicationInfo.CATEGORY_IMAGE -> "Image"
        ApplicationInfo.CATEGORY_SOCIAL -> "Social"
        ApplicationInfo.CATEGORY_NEWS -> "News"
        ApplicationInfo.CATEGORY_MAPS -> "Maps"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
        else -> "Uncategorized"
    }

    @Suppress("DEPRECATION")
    private fun queryApps(ctx: Context): List<AppInfoItem> {
        val pm = ctx.packageManager
        return pm.getInstalledPackages(0).mapNotNull { p ->
            val ai = p.applicationInfo ?: return@mapNotNull null
            AppInfoItem(
                label = ai.loadLabel(pm).toString(),
                pkg = p.packageName,
                version = p.versionName ?: "-",
                installTime = p.firstInstallTime,
                category = categoryName(ai.category),
                isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                launchable = pm.getLaunchIntentForPackage(p.packageName) != null
            )
        }.sortedBy { it.label.lowercase() }
    }

    private fun withSizes(ctx: Context, base: List<AppInfoItem>): List<AppInfoItem> {
        val ssm = ctx.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val user = Process.myUserHandle()
        return base.map { a ->
            try {
                val st = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, a.pkg, user)
                // StorageStats.dataBytes already includes cache, so split it out for the chart.
                a.copy(
                    appBytes = st.appBytes,
                    dataBytes = (st.dataBytes - st.cacheBytes).coerceAtLeast(0L),
                    cacheBytes = st.cacheBytes
                )
            } catch (e: Exception) {
                a
            }
        }
    }
}
