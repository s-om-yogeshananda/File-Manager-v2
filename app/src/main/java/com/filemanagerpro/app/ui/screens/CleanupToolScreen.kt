package com.filemanagerpro.app.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.filemanagerpro.app.data.AnalysisResult
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.data.IndexedFile
import com.filemanagerpro.app.ui.AnalyzerViewModel
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import com.filemanagerpro.app.util.shortPath
import java.io.File

data class CleanItem(val path: String, val title: String, val subtitle: String, val size: Long, val kind: FileKind)

sealed interface CleanRow {
    data class Header(val text: String) : CleanRow
    data class Item(val item: CleanItem) : CleanRow
}

/** Reusable "review, tick, delete" list. Nothing is deleted until the user ticks items and confirms. */
@Composable
fun CleanupList(
    title: String,
    intro: String,
    rows: List<CleanRow>,
    settings: AppSettings,
    vm: AnalyzerViewModel,
    onBack: () -> Unit,
    emptyText: String,
    permanentOnly: Boolean = false,
    canOpen: Boolean = true,
    autoSelect: ((List<CleanRow>) -> Set<String>)? = null,
    autoSelectLabel: String = ""
) {
    val ctx = LocalContext.current
    val loader = remember {
        ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.crossfade(true).build()
    }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.consumeMessage() }
    }
    var search by remember { mutableStateOf("") }
    val sq = search.trim().lowercase()
    val allItems = rows.filterIsInstance<CleanRow.Item>().map { it.item }
    val shownRows = if (sq.isEmpty()) rows else rows.filter { it is CleanRow.Item && (it.item.title.lowercase().contains(sq) || it.item.subtitle.lowercase().contains(sq)) }
    val items = allItems
    var selected by remember { mutableStateOf(setOf<String>()) }
    // Drop ticks for rows that no longer exist (after a delete).
    val valid = selected.filter { p -> items.any { it.path == p } }.toSet()
    val selSize = items.filter { it.path in valid }.sumOf { it.size }
    var confirm by remember { mutableStateOf(false) }
    val trash = settings.useTrash && !permanentOnly

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(title, onBack)
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            Text(intro, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            if (items.isNotEmpty()) InlineSearchField(search, { search = it }, "Search in this list", Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            if (items.isNotEmpty()) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selected = items.map { it.path }.toSet() }) { Text("Select all") }
                    TextButton(onClick = { selected = emptySet() }) { Text("Clear") }
                    if (autoSelect != null) TextButton(onClick = { selected = autoSelect(rows) }) { Text(autoSelectLabel) }
                }
            }
            if (items.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { EmptyState(Icons.Rounded.Folder, emptyText) }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(shownRows, key = { idx, r -> if (r is CleanRow.Item) r.item.path else "header#$idx" }) { _, row ->
                        when (row) {
                            is CleanRow.Header -> Text(
                                row.text, color = FmColors.Accent, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(start = 4.dp, top = 10.dp)
                            )
                            is CleanRow.Item -> {
                                val it = row.item
                                val on = it.path in valid
                                GlassCard(Modifier.fillMaxWidth(), onClick = {
                                    selected = if (on) valid - it.path else valid + it.path
                                }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = on, onCheckedChange = { c ->
                                            selected = if (c) valid + it.path else valid - it.path
                                        })
                                        FileThumb(FileItem(it.path, it.title, it.kind == FileKind.FOLDER, it.size, 0, -1, it.kind, ""),
                                            loader, Modifier.size(44.dp), 24.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(it.title, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(it.subtitle, color = FmColors.TextSecondary,
                                                style = MaterialTheme.typography.bodySmall, maxLines = 2,
                                                overflow = TextOverflow.Ellipsis)
                                        }
                                        if (canOpen && it.kind != FileKind.FOLDER) {
                                            IconButton(onClick = { FileUtils.open(ctx, File(it.path)) }) {
                                                Icon(Icons.Rounded.OpenInNew, "Open", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (valid.isNotEmpty()) {
            GlassCard(Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${valid.size} selected  •  ${formatBytes(ctx, selSize)}", color = FmColors.TextPrimary,
                        modifier = Modifier.weight(1f))
                    PrimaryButton(if (trash) "Move to bin" else "Delete") { confirm = true }
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = if (valid.isNotEmpty()) 96.dp else 8.dp))
    }

    if (confirm) {
        FmDialog(
            title = "${if (trash) "Move" else "Delete"} ${valid.size} item(s)?",
            onDismiss = { confirm = false },
            confirmText = if (trash) "Move to bin" else "Delete",
            danger = !trash,
            onConfirm = {
                confirm = false
                vm.delete(valid, settings.useTrash, emptyFolders = permanentOnly)
                selected = emptySet()
            }
        ) {
            Text(
                if (permanentOnly) "These empty folders will be removed."
                else if (trash) "Frees ${formatBytes(ctx, selSize)}. You can restore items from the Recycle Bin."
                else "Frees ${formatBytes(ctx, selSize)}. This cannot be undone.",
                color = FmColors.TextSecondary
            )
        }
    }
}

private fun IndexedFile.toClean(ctx: android.content.Context) = CleanItem(
    path, name,
    formatBytes(ctx, size) + "  •  " + FileUtils.formatDate(modified) + "\n" + shortPath(File(path).parent ?: ""),
    size, kind
)

/** Runs the scan if needed, then shows [content] with the result. */
@Composable
private fun ScanGate(title: String, vm: AnalyzerViewModel, onBack: () -> Unit, content: @Composable (AnalysisResult) -> Unit) {
    LaunchedEffect(Unit) { if (vm.result == null && !vm.scanning) vm.scan() }
    val r = vm.result
    if (r != null) content(r) else Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack)
        Column(Modifier.padding(horizontal = 20.dp)) { ScanStatusCard(vm) }
    }
}

@Composable
fun ToolScreen(
    id: String,
    vm: AnalyzerViewModel,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTool: (String) -> Unit,
    toolsVm: com.filemanagerpro.app.ui.ToolsViewModel,
    onView: (List<String>, Int) -> Unit
) {
    val ctx = LocalContext.current
    when (id) {
        "zip_extract" -> ZipExtractScreen(toolsVm, onBack, onOpenFolder)
        "zip_compress" -> ZipCompressScreen(toolsVm, onBack, onOpenFolder)
        "hash" -> HashScreen(toolsVm, onBack)
        "share" -> PickerLaunchScreen("File Sharing", "Pick one or more files and send them with any app on your phone.",
            "Choose files to share", true, onBack, filter = { true }) { files ->
            val f = files.filter { it.isFile }
            if (f.isEmpty() || !FileUtils.share(ctx, f)) android.widget.Toast.makeText(ctx, "Nothing to share", android.widget.Toast.LENGTH_SHORT).show()
        }
        "view_image" -> PickerLaunchScreen("Image Viewer", "Choose an image. Swipe between images in the same folder is available from the Files tab.",
            "Choose image", false, onBack, filter = { it.kind == FileKind.IMAGE }) { onView(listOf(it.first().path), 0) }
        "view_video" -> PickerLaunchScreen("Video Player", "Choose a video to play inside the app.",
            "Choose video", false, onBack, filter = { it.kind == FileKind.VIDEO }) { onView(listOf(it.first().path), 0) }
        "view_audio" -> PickerLaunchScreen("Audio Player", "Choose one or more songs to build a playlist. Playback stops when you leave the player.",
            "Choose audio", true, onBack, filter = { it.kind == FileKind.AUDIO }) { onView(it.map { f -> f.path }, 0) }
        "view_pdf" -> PickerLaunchScreen("PDF Viewer", "Choose a PDF document.",
            "Choose PDF", false, onBack, filter = { it.ext == "pdf" }) { onView(listOf(it.first().path), 0) }
        "view_text" -> PickerLaunchScreen("Text Viewer", "Choose a text, code or log file.",
            "Choose text file", false, onBack, filter = { it.ext in TEXT_EXTS }) { onView(listOf(it.first().path), 0) }
        "analyzer" -> AnalyzerScreen(vm, onBack, onOpenTool)
        "info" -> StorageInfoScreen(onBack)
        "apk" -> {
            LaunchedEffect(Unit) { vm.loadApks() }
            val list = vm.apks
            val rows = (list ?: emptyList()).map { a ->
                CleanRow.Item(CleanItem(
                    a.path, if (a.label == File(a.path).name) a.label else "${a.label}  (${File(a.path).name})",
                    listOfNotNull(a.pkg, a.versionName?.let { "v$it" }).joinToString("  •  ").ifEmpty { "-" } +
                        "\n${a.status}  •  ${formatBytes(ctx, a.size)}",
                    a.size, FileKind.APK
                ))
            }
            if (list == null) Column(Modifier.fillMaxSize()) {
                ScreenHeader("APK Manager", onBack)
                Text("Searching for APK files...", color = FmColors.TextSecondary, modifier = Modifier.padding(20.dp))
            } else CleanupList(
                "APK Manager", "Tap the open icon to install an APK with Android's installer. Tick files to remove.",
                rows, settings, vm, onBack, "No APK files found"
            )
        }
        "duplicates" -> ScanGate("Duplicate Finder", vm, onBack) { r ->
            val rows = r.dupGroups.flatMap { g ->
                listOf<CleanRow>(CleanRow.Header("${g.files.size} copies  •  ${formatBytes(ctx, g.size)} each")) +
                    g.files.map { CleanRow.Item(it.toClean(ctx)) }
            }
            CleanupList(
                "Duplicate Finder",
                "Files with identical content (20 KB to 500 MB), confirmed by checksum. Oldest copy is listed first.",
                rows, settings, vm, onBack, "No duplicate files found",
                autoSelect = { all ->
                    val out = HashSet<String>()
                    var first = true
                    all.forEach { row ->
                        when (row) {
                            is CleanRow.Header -> first = true
                            is CleanRow.Item -> if (first) first = false else out.add(row.item.path)
                        }
                    }
                    out
                },
                autoSelectLabel = "Keep oldest, tick rest"
            )
        }
        "large" -> ScanGate("Large File Finder", vm, onBack) { r ->
            CleanupList("Large File Finder", "The biggest files on your storage. Review before deleting.",
                r.largestFiles.map { CleanRow.Item(it.toClean(ctx)) }, settings, vm, onBack, "No files found")
        }
        "videos" -> ScanGate("Large Videos", vm, onBack) { r ->
            CleanupList("Large Videos", "Videos of 50 MB or more.",
                r.largeVideos.map { CleanRow.Item(it.toClean(ctx)) }, settings, vm, onBack, "No large videos found")
        }
        "downloads" -> ScanGate("Old Downloads", vm, onBack) { r ->
            CleanupList("Old Downloads", "Files in your Download folder not modified for 30 days or more.",
                r.oldDownloads.map { CleanRow.Item(it.toClean(ctx)) }, settings, vm, onBack, "No old downloads found")
        }
        "unusedapk" -> ScanGate("Unused APK Files", vm, onBack) { r ->
            CleanupList("Unused APK Files", "APK files whose app (same or newer version) is already installed.",
                r.unusedApks.map { a ->
                    CleanRow.Item(CleanItem(a.path, a.label,
                        "${a.status}  •  ${formatBytes(ctx, a.size)}\n${shortPath(File(a.path).parent ?: "")}",
                        a.size, FileKind.APK))
                }, settings, vm, onBack, "No unused APK files found")
        }
        "junk" -> ScanGate("Junk Files", vm, onBack) { r ->
            CleanupList("Junk Files", "Temporary, log, backup and thumbnail-cache files that are normally safe to remove.",
                r.junk.map { CleanRow.Item(it.toClean(ctx)) }, settings, vm, onBack, "No junk files found")
        }
        "empty" -> ScanGate("Empty Folders", vm, onBack) { r ->
            CleanupList("Empty Folders", "Folders that contain no files (top-most empty folders shown).",
                r.emptyFolders.map { p ->
                    CleanRow.Item(CleanItem(p, File(p).name, shortPath(p), 0L, FileKind.FOLDER))
                }, settings, vm, onBack, "No empty folders found", permanentOnly = true, canOpen = false)
        }
        "folders" -> ScanGate("Largest Folders", vm, onBack) { r ->
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("Largest Folders", onBack)
                Text("Tap a folder to open it in Files. Sizes include sub-folders.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                LazyColumn(
                    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(r.largestFolders, key = { it.path }) { f ->
                        GlassCard(Modifier.fillMaxWidth(), onClick = { onOpenFolder(f.path) }) {
                            Text(File(f.path).name, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                            Text("${formatBytes(ctx, f.size)}  •  ${f.fileCount} files", color = FmColors.TextSecondary,
                                style = MaterialTheme.typography.bodySmall)
                            Text(shortPath(f.path), color = FmColors.TextSecondary,
                                style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        else -> if (id.startsWith("cat_")) {
            val cat = runCatching { com.filemanagerpro.app.data.Cat.valueOf(id.removePrefix("cat_")) }.getOrNull()
            LaunchedEffect(id) { if (cat != null) vm.loadCategory(cat) }
            val list = vm.categoryItems
            if (cat == null || list == null) Column(Modifier.fillMaxSize()) {
                ScreenHeader(cat?.title ?: "Files", onBack)
                Text("Loading...", color = FmColors.TextSecondary, modifier = Modifier.padding(20.dp))
            } else CleanupList(
                cat.title, "Everything of this type on your storage. Tap a row to tick it, or use the open icon to view it.",
                list.map { f ->
                    CleanRow.Item(CleanItem(f.path, f.name,
                        formatBytes(ctx, f.size) + "  •  " + FileUtils.formatDate(f.modified) + "\n" + shortPath(File(f.path).parent ?: ""),
                        f.size, f.kind))
                }, settings, vm, onBack, "No files found"
            )
        } else Column { ScreenHeader("Tool", onBack) }
    }
}
