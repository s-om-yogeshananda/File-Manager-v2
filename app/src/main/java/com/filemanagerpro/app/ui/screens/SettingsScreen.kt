package com.filemanagerpro.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.filemanagerpro.app.CrashHandler
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.Keys
import com.filemanagerpro.app.ui.SettingsViewModel
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.GlassChip
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.components.SectionLabel
import com.filemanagerpro.app.ui.components.SwitchRow
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access

private val accents = listOf(
    0xFF8B5CF6, 0xFF14B8A6, 0xFF06B6D4, 0xFF3B82F6, 0xFFEC4899, 0xFF22C55E, 0xFFF59E0B, 0xFFEF4444
)
private val sortOptions = listOf("NAME" to "Name", "DATE" to "Date", "SIZE" to "Size", "TYPE" to "Type")
private val locationOptions = listOf(
    "" to "Internal storage", "Download" to "Download", "DCIM" to "DCIM",
    "Pictures" to "Pictures", "Documents" to "Documents"
)
private data class GradPreset(val name: String, val a: Long, val b: Long)
private val gradients = listOf(
    GradPreset("Midnight", 0xFF080B16, 0xFF11182A), GradPreset("Violet", 0xFF140A33, 0xFF3B1D7A),
    GradPreset("Ocean", 0xFF06141F, 0xFF14506B), GradPreset("Forest", 0xFF06201A, 0xFF14604A),
    GradPreset("Sunset", 0xFF2A0A1F, 0xFF7A1D3B), GradPreset("Ember", 0xFF1F0A06, 0xFF6B2A14),
    GradPreset("Slate", 0xFF0F172A, 0xFF334155), GradPreset("Teal", 0xFF042B2B, 0xFF0F766E)
)

private fun parseHex(s: String): Long? {
    val h = s.trim().removePrefix("#")
    if (h.length != 6) return null
    return h.toLongOrNull(16)?.let { 0xFF000000L or it }
}

private fun hexOf(c: Long): String = "#%06X".format(c and 0xFFFFFF)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    vm: SettingsViewModel,
    onPermissions: () -> Unit,
    onRecycle: () -> Unit,
    onDeveloper: () -> Unit,
    onSaf: () -> Unit,
    onVault: () -> Unit
) {
    val ctx = LocalContext.current
    var storageOk by remember { mutableStateOf(Access.hasStorage(ctx)) }
    var usageOk by remember { mutableStateOf(Access.hasUsage(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        storageOk = Access.hasStorage(ctx)
        usageOk = Access.hasUsage(ctx)
    }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "-"
    }
    var search by remember { mutableStateOf("") }
    var gradAText by remember(settings.gradA) { mutableStateOf(hexOf(settings.gradA)) }
    var gradBText by remember(settings.gradB) { mutableStateOf(hexOf(settings.gradB)) }
    var crash by remember { mutableStateOf<String?>(null) }
    var hasCrash by remember { mutableStateOf(CrashHandler.read(ctx) != null) }

    val q = search.trim().lowercase()
    fun show(keywords: String) = q.isEmpty() || keywords.contains(q)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Settings")
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            InlineSearchField(search, { search = it }, "Search settings")

            if (show("theme appearance light dark gradient color accent background")) GlassCard {
                SectionLabel("Theme")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Light", settings.themeMode == "LIGHT") { vm.set(Keys.THEME_MODE, "LIGHT") }
                    GlassChip("Dark", settings.themeMode == "DARK") { vm.set(Keys.THEME_MODE, "DARK") }
                    GlassChip("Gradient", settings.themeMode == "GRADIENT") { vm.set(Keys.THEME_MODE, "GRADIENT") }
                }
                if (settings.themeMode == "GRADIENT") {
                    Spacer(Modifier.height(10.dp))
                    Text("Gradient colors", color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        gradients.forEach { g ->
                            val sel = settings.gradA == g.a && settings.gradB == g.b
                            Box(
                                Modifier.size(40.dp).clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(g.a), Color(g.b))))
                                    .border(if (sel) 3.dp else 1.dp, if (sel) FmColors.TextPrimary else FmColors.GlassBorder, CircleShape)
                                    .clickable { vm.set(Keys.GRAD_A, g.a); vm.set(Keys.GRAD_B, g.b) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Or type your own colors (dark colors read best)", color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(gradAText, {
                            gradAText = it
                            parseHex(it)?.let { c -> vm.set(Keys.GRAD_A, c) }
                        }, label = { Text("Top color") }, singleLine = true, modifier = Modifier.weight(1f), colors = fieldColors())
                        OutlinedTextField(gradBText, {
                            gradBText = it
                            parseHex(it)?.let { c -> vm.set(Keys.GRAD_B, c) }
                        }, label = { Text("Bottom color") }, singleLine = true, modifier = Modifier.weight(1f), colors = fieldColors())
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Accent color", color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    accents.forEach { c ->
                        val selected = settings.accent == c
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                .then(if (selected) Modifier.border(3.dp, FmColors.TextPrimary, CircleShape) else Modifier)
                                .clickable { vm.set(Keys.ACCENT, c) }
                        )
                    }
                }
            }

            if (show("files layout sort order hidden extension thumbnail default location viewer confirm delete")) GlassCard {
                SectionLabel("Files and display")
                Text("Default layout", color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("List", !settings.gridLayout) { vm.set(Keys.GRID, false) }
                    GlassChip("Grid", settings.gridLayout) { vm.set(Keys.GRID, true) }
                }
                Spacer(Modifier.height(10.dp))
                Text("Default sort", color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortOptions.forEach { (k, label) ->
                        GlassChip(label, settings.sortBy == k) { vm.set(Keys.SORT_BY, k) }
                    }
                }
                SwitchRow("Ascending by default", "Each folder can still have its own order from the sort menu",
                    settings.sortAscending) { vm.set(Keys.SORT_ASC, it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Folders with their own sort or view are remembered.", color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.clearFolderPrefs(); Toast.makeText(ctx, "Per-folder settings cleared", Toast.LENGTH_SHORT).show() }) {
                        Text("Reset all")
                    }
                }
                SwitchRow("Show hidden files", "Files and folders starting with a dot",
                    settings.showHidden) { vm.set(Keys.SHOW_HIDDEN, it) }
                SwitchRow("Show file extensions", null, settings.showExtensions) { vm.set(Keys.SHOW_EXT, it) }
                SwitchRow("Show image and video thumbnails", "Turn off to save memory on low-end phones",
                    settings.showThumbs) { vm.set(Keys.SHOW_THUMBS, it) }
                SwitchRow("Open files with built-in viewers", "Images, video, audio, PDF and text open inside the app",
                    settings.builtInViewers) { vm.set(Keys.BUILTIN_VIEWERS, it) }
                SwitchRow("Confirm before deleting", "Ask before moving files to the bin or deleting",
                    settings.confirmDelete) { vm.set(Keys.CONFIRM_DELETE, it) }
                Spacer(Modifier.height(6.dp))
                Text("Open internal storage at", color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    locationOptions.forEach { (k, label) ->
                        GlassChip(label, settings.defaultLocation == k) { vm.set(Keys.DEFAULT_LOC, k) }
                    }
                }
            }

            if (show("recycle bin trash delete auto empty")) GlassCard {
                SectionLabel("Recycle Bin")
                SwitchRow("Move deleted files to Recycle Bin", "When off, delete is permanent",
                    settings.useTrash) { vm.set(Keys.USE_TRASH, it) }
                Spacer(Modifier.height(6.dp))
                Text("Auto-empty", color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Never", 7 to "After 7 days", 30 to "After 30 days").forEach { (d, label) ->
                        GlassChip(label, settings.trashRetentionDays == d) { vm.set(Keys.TRASH_DAYS, d) }
                    }
                }
            }

            if (show("access permission storage usage android data obb folders")) GlassCard {
                SectionLabel("Access")
                LinkRow("Storage permission", if (storageOk) "Granted" else "Not granted - tap to fix",
                    if (storageOk) FmColors.Success else FmColors.Danger, onPermissions)
                LinkRow("Usage access", if (usageOk) "Granted" else "Not granted - tap to open settings",
                    if (usageOk) FmColors.Success else FmColors.Danger) { Access.openUsageAccess(ctx) }
                LinkRow("Android/data and Android/obb access", "Grant folder access through Android",
                    FmColors.TextSecondary, onSaf)
            }

            if (show("privacy vault recent history crash report data")) GlassCard {
                SectionLabel("Privacy and data")
                LinkRow("Vault", "Private files behind a PIN", FmColors.TextSecondary, onVault)
                LinkRow("Clear recently opened list", "Removes the list shown on Home", FmColors.TextSecondary) {
                    vm.clearRecent()
                    Toast.makeText(ctx, "Cleared", Toast.LENGTH_SHORT).show()
                }
                LinkRow("Last crash report", if (hasCrash) "A crash was recorded - tap to view" else "No crash recorded",
                    if (hasCrash) FmColors.Danger else FmColors.TextSecondary) {
                    crash = CrashHandler.read(ctx) ?: "No crash report saved."
                }
            }

            if (show("more recycle developer about")) GlassCard {
                SectionLabel("More")
                LinkRow("Recycle Bin", "Manage files deleted in this app", FmColors.TextSecondary, onRecycle)
                LinkRow("Developer Information", "About the developer", FmColors.TextSecondary, onDeveloper)
            }

            if (show("about version")) GlassCard {
                SectionLabel("About")
                Text("File Manager Pro", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text("Version $version", color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "A private, offline file manager. No internet permission, no tracking, no ads. " +
                        "Settings are stored only on this device.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    crash?.let { text ->
        FmDialog("Last crash report", { crash = null }, confirmText = "Clear", danger = true,
            onConfirm = { CrashHandler.clear(ctx); hasCrash = false; crash = null }, dismissText = "Close") {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                Text(text, color = FmColors.TextSecondary, fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("Copy") {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                        .setPrimaryClip(ClipData.newPlainText("crash", text))
                    Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
                }
                GhostButton("Share") {
                    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    Access.safeStart(ctx, Intent.createChooser(i, "Share crash report"))
                }
            }
        }
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String, subtitleColor: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, color = subtitleColor, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
    }
}
