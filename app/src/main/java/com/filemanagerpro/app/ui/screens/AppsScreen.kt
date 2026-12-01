package com.filemanagerpro.app.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import com.filemanagerpro.app.data.FileOps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil.compose.AsyncImage
import com.filemanagerpro.app.data.AppInfoItem
import com.filemanagerpro.app.ui.AppsViewModel
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.GlassChip
import com.filemanagerpro.app.ui.components.LegendRow
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.components.Segment
import com.filemanagerpro.app.ui.components.StackedBar
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes

private val AppColor = Color(0xFF8B5CF6)
private val DataColor = Color(0xFF06B6D4)
private val CacheColor = Color(0xFFF59E0B)

@Composable
private fun AppIcon(pkg: String, size: Dp) {
    val ctx = LocalContext.current
    val icon = remember(pkg) { runCatching { ctx.packageManager.getApplicationIcon(pkg) }.getOrNull() }
    AsyncImage(
        model = icon, contentDescription = null, contentScale = ContentScale.Fit,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size / 4))
    )
}

@Composable
fun AppsScreen(vm: AppsViewModel, onOpenApp: (String) -> Unit) {
    val ctx = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.ensureLoaded() }

    var query by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf("USER") }
    var sort by rememberSaveable { mutableStateOf("NAME") }

    val shown = remember(vm.apps, query, scope, sort) {
        val q = query.trim().lowercase()
        vm.apps.filter { a ->
            (scope == "ALL" || (scope == "SYSTEM") == a.isSystem) &&
                (q.isEmpty() || a.label.lowercase().contains(q) || a.pkg.lowercase().contains(q))
        }.let { list ->
            when (sort) {
                "SIZE" -> list.sortedByDescending { it.total ?: -1L }
                "DATE" -> list.sortedByDescending { it.installTime }
                else -> list
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenHeader("Apps") }
            IconButton(onClick = { vm.load() }) { Icon(Icons.Rounded.Refresh, "Refresh", tint = FmColors.TextPrimary) }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine = true,
            placeholder = { Text("Search apps", color = FmColors.TextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = FmColors.TextSecondary) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Clear, "Clear", tint = FmColors.TextSecondary)
                }
            },
            shape = RoundedCornerShape(18.dp), colors = fieldColors()
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { GlassChip("User apps", scope == "USER") { scope = "USER" } }
            item { GlassChip("System", scope == "SYSTEM") { scope = "SYSTEM" } }
            item { GlassChip("All", scope == "ALL") { scope = "ALL" } }
            item { Spacer(Modifier.width(8.dp)) }
            item { GlassChip("Name", sort == "NAME") { sort = "NAME" } }
            item { GlassChip("Size", sort == "SIZE") { sort = "SIZE" } }
            item { GlassChip("Installed", sort == "DATE") { sort = "DATE" } }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("${shown.size} app(s)", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium)
                    if (vm.usageOk) {
                        val sized = shown.filter { it.total != null }
                        val app = sized.sumOf { it.appBytes ?: 0L }
                        val data = sized.sumOf { it.dataBytes ?: 0L }
                        val cache = sized.sumOf { it.cacheBytes ?: 0L }
                        Text("Total ${formatBytes(ctx, app + data + cache)}", color = FmColors.TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        StackedBar(listOf(Segment("App", app, AppColor), Segment("Data", data, DataColor),
                            Segment("Cache", cache, CacheColor)))
                        Spacer(Modifier.height(6.dp))
                        LegendRow(AppColor, "App code", formatBytes(ctx, app))
                        LegendRow(DataColor, "Data", formatBytes(ctx, data))
                        LegendRow(CacheColor, "Cache", formatBytes(ctx, cache))
                    } else {
                        Text(
                            "App sizes need Usage access. Without it you still get the full app list.",
                            color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("Enable usage access", modifier = Modifier.fillMaxWidth()) {
                            Access.openUsageAccess(ctx)
                        }
                    }
                }
            }
            if (vm.loading) {
                item {
                    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Loading apps...", color = FmColors.TextSecondary)
                    }
                }
            }
            items(shown, key = { it.pkg }) { a -> AppRow(a, onClick = { onOpenApp(a.pkg) }) }
        }
    }
}

@Composable
private fun AppRow(a: AppInfoItem, onClick: () -> Unit) {
    val ctx = LocalContext.current
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(a.pkg, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.label, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(a.pkg, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("v${a.version}" + (a.total?.let { "  •  ${formatBytes(ctx, it)}" } ?: ""),
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun AppDetailScreen(vm: AppsViewModel, pkg: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val app = vm.apps.firstOrNull { it.pkg == pkg }
    val scope = rememberCoroutineScope()

    // Back out (and refresh the list) once the app has been uninstalled.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val stillInstalled = try {
            ctx.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (e: Exception) {
            false
        }
        if (!stillInstalled) {
            vm.load()
            onBack()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader(app?.label ?: "App details", onBack)
        if (app == null) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app.pkg, 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(app.label, color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge)
                        Text(app.pkg, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                InfoLine("Version", app.version)
                InfoLine("Installed", FileUtils.formatDate(app.installTime))
                InfoLine("Category", app.category)
                InfoLine("Type", if (app.isSystem) "System app" else "User app")
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Text("Storage", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (app.total == null) {
                    Text(
                        if (vm.usageOk) "Android did not return storage stats for this app."
                        else "Enable Usage access to see app, data and cache sizes.",
                        color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium
                    )
                    if (!vm.usageOk) {
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("Enable usage access", modifier = Modifier.fillMaxWidth()) {
                            Access.openUsageAccess(ctx)
                        }
                    }
                } else {
                    StackedBar(listOf(
                        Segment("App", app.appBytes ?: 0, AppColor),
                        Segment("Data", app.dataBytes ?: 0, DataColor),
                        Segment("Cache", app.cacheBytes ?: 0, CacheColor)
                    ))
                    Spacer(Modifier.height(8.dp))
                    LegendRow(AppColor, "App size", formatBytes(ctx, app.appBytes ?: 0))
                    LegendRow(DataColor, "Data size", formatBytes(ctx, app.dataBytes ?: 0))
                    LegendRow(CacheColor, "Cache size", formatBytes(ctx, app.cacheBytes ?: 0))
                    LegendRow(FmColors.TextPrimary, "Total storage used", formatBytes(ctx, app.total ?: 0))
                }
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Text("Actions", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                if (app.launchable) {
                    PrimaryButton("Open app", modifier = Modifier.fillMaxWidth()) {
                        ctx.packageManager.getLaunchIntentForPackage(app.pkg)?.let { Access.safeStart(ctx, it) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                GhostButton("App info (clear cache or data here)", Modifier.fillMaxWidth()) {
                    Access.safeStart(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${app.pkg}")))
                }
                Spacer(Modifier.height(8.dp))
                GhostButton(if (app.isSystem) "System apps can't be uninstalled" else "Uninstall",
                    Modifier.fillMaxWidth()) {
                    if (!app.isSystem) Access.safeStart(ctx, Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
                }
                Spacer(Modifier.height(8.dp))
                GhostButton("Backup APK to Download/AppBackup", Modifier.fillMaxWidth()) {
                    scope.launch {
                        val msg = withContext(Dispatchers.IO) { backupApk(ctx, app) }
                        Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Android doesn't let one app clear another app's cache or private data. Use App info > " +
                        "Storage for that; uninstalling always asks for confirmation from Android.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = FmColors.TextSecondary, modifier = Modifier.width(100.dp),
            style = MaterialTheme.typography.bodyMedium)
        Text(value, color = FmColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Suppress("DEPRECATION")
private fun backupApk(ctx: Context, app: AppInfoItem): String {
    return try {
        val ai = ctx.packageManager.getApplicationInfo(app.pkg, 0)
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AppBackup")
        dir.mkdirs()
        val safe = app.label.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val splits = ai.splitSourceDirs
        if (splits == null || splits.isEmpty()) {
            val out = FileOps.uniqueTarget(dir, "${safe}_${app.version}.apk")
            File(ai.sourceDir).copyTo(out)
            FileOps.rescan(ctx, listOf(out.path))
            "Saved Download/AppBackup/${out.name}"
        } else {
            val folder = FileOps.uniqueTarget(dir, "${safe}_${app.version}")
            folder.mkdirs()
            (listOf(ai.sourceDir) + splits).forEach { File(it).copyTo(File(folder, File(it).name)) }
            "Split APK app: saved ${splits.size + 1} files in Download/AppBackup/${folder.name}"
        }
    } catch (e: Exception) {
        "Backup failed: ${e.message}"
    }
}
