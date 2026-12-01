package com.filemanagerpro.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.Cat
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.ui.FilesViewModel
import com.filemanagerpro.app.ui.VolumeInfo
import com.filemanagerpro.app.ui.components.CategoryGrid
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.GlassChip
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.components.SectionLabel
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import java.io.File

private sealed interface Dlg {
    data object NewFolder : Dlg
    data object NewText : Dlg
    data object Delete : Dlg
    data object Compress : Dlg
    data class Rename(val item: FileItem) : Dlg
    data class Details(val item: FileItem) : Dlg
    data class Extract(val item: FileItem) : Dlg
}

private data class ChipDef(val label: String, val selected: Boolean, val onClick: () -> Unit)

private val wordExt = setOf("doc", "docx", "odt", "rtf")
private val excelExt = setOf("xls", "xlsx", "csv")
private val pptExt = setOf("ppt", "pptx")

private fun docMatches(ext: String, tab: String): Boolean = when (tab) {
    "PDF" -> ext == "pdf"
    "WORD" -> ext in wordExt
    "EXCEL" -> ext in excelExt
    "PPT" -> ext in pptExt
    "TEXT" -> ext in TEXT_EXTS && ext !in excelExt
    else -> ext != "pdf" && ext !in wordExt && ext !in excelExt && ext !in pptExt && ext !in TEXT_EXTS
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilesScreen(
    onOpenPermissions: () -> Unit,
    onView: (List<String>, Int) -> Unit,
    onHash: (String) -> Unit,
    onOpenSaf: () -> Unit,
    onOpenVault: () -> Unit,
    onGlobalSearch: (String) -> Unit,
    vm: FilesViewModel = viewModel()
) {
    val ctx = LocalContext.current
    val ui = vm.ui
    val cfg = vm.cfg
    val eff = vm.eff
    val accent = MaterialTheme.colorScheme.primary

    var hasAccess by remember { mutableStateOf(Access.hasStorage(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val now = Access.hasStorage(ctx)
        if (now && !hasAccess) vm.refresh()
        hasAccess = now
        vm.refreshVolumes()
    }

    val loader = remember {
        ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.crossfade(true).build()
    }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(ui.message) {
        ui.message?.let {
            snack.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    var dialog by remember { mutableStateOf<Dlg?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var docTab by remember { mutableStateOf("ALL") }
    var albums by remember { mutableStateOf(false) }
    LaunchedEffect(ui.category) { docTab = "ALL"; albums = false }

    val selecting = ui.selected.isNotEmpty()
    val selectedItems = ui.items.filter { it.path in ui.selected }

    BackHandler(enabled = vm.canGoBack) {
        if (searchOpen && vm.query.isEmpty() && ui.selected.isEmpty()) searchOpen = false
        vm.handleBack()
    }

    val download = File(vm.root, "Download")

    // Returns true when the item was handled by a built-in action (viewer or ZIP extract).
    val special: (FileItem) -> Boolean = { item ->
        when {
            item.ext == "zip" -> { dialog = Dlg.Extract(item); true }
            !cfg.builtInViewers -> false
            item.kind == FileKind.IMAGE || item.kind == FileKind.VIDEO || item.kind == FileKind.AUDIO -> {
                val same = ui.items.filter { it.kind == item.kind }.map { it.path }
                vm.recordOpened(item.path)
                onView(same, same.indexOf(item.path).coerceAtLeast(0))
                true
            }
            item.ext == "pdf" || item.ext in TEXT_EXTS -> {
                vm.recordOpened(item.path)
                onView(listOf(item.path), 0)
                true
            }
            else -> false
        }
    }

    val requestDelete: () -> Unit = { if (cfg.confirmDelete) dialog = Dlg.Delete else vm.deleteSelected() }

    val rowAction: (FileItem, String) -> Unit = { item, act ->
        when (act) {
            "open" -> itemClick(item, false, ctx, vm, special)
            "rename" -> { vm.selectOnly(item.path); dialog = Dlg.Rename(item) }
            "copy" -> { vm.selectOnly(item.path); vm.copySelected(false) }
            "cut" -> { vm.selectOnly(item.path); vm.copySelected(true) }
            "share" -> {
                if (item.isDir) vm.say("Folders can't be shared - open the folder and select files")
                else if (!FileUtils.share(ctx, listOf(File(item.path)))) vm.say("Could not share")
            }
            "delete" -> { vm.selectOnly(item.path); requestDelete() }
            "details" -> dialog = Dlg.Details(item)
            "fav" -> { vm.selectOnly(item.path); vm.toggleFavorites() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (vm.atVolumes) {
            VolumesHome(vm, hasAccess, onOpenPermissions, onOpenSaf, onOpenVault) { onGlobalSearch("") }
        } else {
            Column(Modifier.fillMaxSize()) {
                if (selecting) {
                    SelectTop(vm)
                } else {
                    BrowseBar(
                        vm, eff, vm.hasLocPref, searchOpen,
                        onToggleSearch = { searchOpen = !searchOpen; if (!searchOpen) vm.query = "" },
                        onNewFolder = { dialog = Dlg.NewFolder }, onNewText = { dialog = Dlg.NewText }
                    )
                }
                if (searchOpen && !selecting) {
                    InlineSearchField(vm.query, { vm.query = it }, "Search in this folder",
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                    if (vm.query.isNotBlank()) {
                        TextButton(onClick = { onGlobalSearch(vm.query) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text("Search everywhere for \"${vm.query}\"")
                        }
                    }
                }

                if (!hasAccess) {
                    Column(Modifier.padding(20.dp)) {
                        GlassCard {
                            Icon(Icons.Rounded.Lock, null, tint = FmColors.Danger)
                            Spacer(Modifier.height(8.dp))
                            Text("File access needed", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium)
                            Text("Grant file access to browse and manage your files.", color = FmColors.TextSecondary)
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton("Open permissions", modifier = Modifier.fillMaxWidth(), onClick = onOpenPermissions)
                        }
                    }
                } else {
                    val chips = buildList {
                        add(ChipDef("All files", ui.category == null && ui.dir.path != download.path) { vm.open(vm.browseRoot) })
                        add(ChipDef("Downloads", ui.category == null && ui.dir.path == download.path) { vm.open(download) })
                        add(ChipDef(Cat.FAVORITES.title, ui.category == Cat.FAVORITES) { vm.openCategory(Cat.FAVORITES) })
                        Cat.entries.filter { it != Cat.FAVORITES }.forEach { c ->
                            add(ChipDef(c.title, ui.category == c) { vm.openCategory(c) })
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) { items(chips) { c -> GlassChip(c.label, c.selected, c.onClick) } }

                    if (ui.category == null) Breadcrumbs(vm)

                    // Sample-style sub tabs: document types, or All / Albums for media.
                    if (ui.category == Cat.DOCUMENTS) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(listOf("ALL" to "All", "PDF" to "PDF", "WORD" to "Word", "EXCEL" to "Excel",
                                "PPT" to "PPT", "TEXT" to "Text", "OTHER" to "Other")) { (k, label) ->
                                GlassChip(label, docTab == k) { docTab = k }
                            }
                        }
                    } else if (ui.category == Cat.IMAGES || ui.category == Cat.VIDEOS || ui.category == Cat.AUDIO) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassChip("All", !albums) { albums = false }
                            GlassChip("Albums", albums) { albums = true }
                        }
                    }

                    val q = vm.query.trim().lowercase()
                    val base = if (q.isEmpty()) ui.items else ui.items.filter { it.name.lowercase().contains(q) }
                    val shown = if (ui.category == Cat.DOCUMENTS && docTab != "ALL") base.filter { docMatches(it.ext, docTab) } else base
                    val albumsMode = albums && (ui.category == Cat.IMAGES || ui.category == Cat.VIDEOS || ui.category == Cat.AUDIO)
                    val bottomPad = when {
                        selecting -> 110.dp
                        ui.clipboard != null -> 96.dp
                        else -> 16.dp
                    }

                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            ui.loading && ui.items.isEmpty() ->
                                CircularProgressIndicator(Modifier.align(Alignment.Center), color = accent)
                            ui.error != null -> EmptyState(Icons.Rounded.Lock, ui.error)
                            shown.isEmpty() -> EmptyState(
                                Icons.Rounded.Folder,
                                when {
                                    q.isNotEmpty() -> "Nothing matches \"${vm.query}\""
                                    ui.category == null -> "This folder is empty"
                                    ui.category == Cat.FAVORITES -> "No favourites yet. Select items and use More > Add to favourites."
                                    else -> "No files found in ${ui.category.title}"
                                }
                            )
                            albumsMode -> {
                                val groups = shown.groupBy { File(it.path).parent ?: "" }
                                    .entries.sortedBy { File(it.key).name.lowercase() }
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(groups, key = { it.key }) { g ->
                                        GlassCard(Modifier.fillMaxWidth(), onClick = { vm.open(File(g.key)) }) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Folder, null, tint = kindColor(FileKind.FOLDER),
                                                    modifier = Modifier.size(36.dp))
                                                Spacer(Modifier.width(12.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(File(g.key).name, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
                                                    Text("${g.value.size} item(s)", color = FmColors.TextSecondary,
                                                        style = MaterialTheme.typography.bodySmall)
                                                }
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                            eff.gridLayout -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(104.dp),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(shown, key = { it.path }) { item ->
                                    GridTile(item, cfg, loader, item.path in ui.selected, selecting,
                                        item.path in cfg.favorites, ctx, vm, special)
                                }
                            }
                            else -> LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(shown, key = { it.path }) { item ->
                                    ListRow(item, cfg, loader, item.path in ui.selected, selecting,
                                        item.path in cfg.favorites, ctx, vm, special, rowAction)
                                }
                            }
                        }
                        if (ui.loading && ui.items.isNotEmpty()) {
                            CircularProgressIndicator(Modifier.align(Alignment.TopCenter).padding(8.dp).size(24.dp),
                                color = accent, strokeWidth = 2.dp)
                        }
                    }
                }
            }

            // Bottom area: paste bar and the selection action bar (cut / copy / delete ... live here).
            Column(Modifier.align(Alignment.BottomCenter)) {
                ui.clipboard?.let { cb ->
                    GlassCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ContentPaste, null, tint = accent)
                            Spacer(Modifier.width(10.dp))
                            Text("${cb.paths.size} item(s) ${if (cb.cut) "to move" else "to copy"}",
                                color = FmColors.TextPrimary, modifier = Modifier.weight(1f))
                            GhostButton("Cancel") { vm.cancelClipboard() }
                            Spacer(Modifier.width(8.dp))
                            PrimaryButton("Paste here", enabled = ui.category == null) { vm.paste() }
                        }
                    }
                }
                if (selecting) {
                    ActionBar(
                        selected = selectedItems, favs = cfg.favorites,
                        onCopy = { vm.copySelected(false) }, onCut = { vm.copySelected(true) },
                        onDelete = requestDelete,
                        onShare = {
                            val files = vm.selectedFiles().filter { it.isFile }
                            when {
                                files.isEmpty() -> vm.say("Folders can't be shared - select files")
                                !FileUtils.share(ctx, files) -> vm.say("Could not share")
                            }
                        },
                        onRename = { dialog = Dlg.Rename(it) },
                        onDetails = { dialog = Dlg.Details(it) },
                        onCompress = { dialog = Dlg.Compress },
                        onExtract = { dialog = Dlg.Extract(it) },
                        onHash = { onHash(it.path); vm.clearSelection() },
                        onFav = { vm.toggleFavorites() }
                    )
                }
            }
        }

        SnackbarHost(
            snack,
            Modifier.align(Alignment.BottomCenter).padding(bottom = if (selecting || ui.clipboard != null) 110.dp else 8.dp)
        )
    }

    // ---- dialogs ----
    when (val d = dialog) {
        null -> {}
        Dlg.NewFolder -> NameDialog("New folder", "", "Create", false, { dialog = null }) { n, _ ->
            dialog = null; vm.createFolder(n)
        }
        Dlg.NewText -> NameDialog("New text file", "new_file.txt", "Create", true, { dialog = null }) { n, c ->
            dialog = null; vm.createTextFile(n, c)
        }
        is Dlg.Rename -> NameDialog("Rename", d.item.name, "Rename", false, { dialog = null }) { n, _ ->
            dialog = null; vm.rename(d.item.path, n)
        }
        Dlg.Compress -> NameDialog("Compress to ZIP", "archive.zip", "Compress", false, { dialog = null }) { n, _ ->
            dialog = null; vm.compressSelected(n)
        }
        Dlg.Delete -> FmDialog(
            title = "Delete ${ui.selected.size} item(s)?",
            onDismiss = { dialog = null },
            confirmText = if (cfg.useTrash) "Move to bin" else "Delete",
            danger = !cfg.useTrash,
            onConfirm = { dialog = null; vm.deleteSelected() }
        ) {
            Text(
                if (cfg.useTrash) "The selected items will be moved to the Recycle Bin. You can restore them from there."
                else "The selected items will be permanently deleted. This cannot be undone.",
                color = FmColors.TextSecondary
            )
        }
        is Dlg.Details -> DetailsDialog(d.item) { dialog = null }
        is Dlg.Extract -> FmDialog(
            title = "Extract ZIP?",
            onDismiss = { dialog = null },
            confirmText = "Extract",
            onConfirm = { dialog = null; vm.extractZip(d.item.path) }
        ) {
            Text("Extract \"${d.item.name}\" into a new folder next to it?", color = FmColors.TextSecondary)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Files home: storage volumes, categories, special folders
// ---------------------------------------------------------------------------------------

@Composable
private fun VolumesHome(
    vm: FilesViewModel,
    hasAccess: Boolean,
    onOpenPermissions: () -> Unit,
    onOpenSaf: () -> Unit,
    onOpenVault: () -> Unit,
    onSearch: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenHeader("Files") }
            IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, "Search", tint = FmColors.TextPrimary) }
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!hasAccess) {
                GlassCard(Modifier.fillMaxWidth(), onClick = onOpenPermissions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = FmColors.Danger)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("File access is off", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Tap to enable it.", color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            SectionLabel("Storage")
            vm.volumes.forEach { v -> VolumeCard(v) { vm.openVolume(v) } }

            SectionLabel("Categories")
            GlassCard(Modifier.fillMaxWidth()) { CategoryGrid { vm.enterCategory(it) } }

            SectionLabel("Special")
            SpecialCard("Android/data", "Open app data folders", Icons.Rounded.Android) {
                if (Build.VERSION.SDK_INT <= 29) vm.openAt(File(vm.root, "Android/data")) else onOpenSaf()
            }
            SpecialCard("Android/obb", "Open game and app OBB files", Icons.Rounded.Android) {
                if (Build.VERSION.SDK_INT <= 29) vm.openAt(File(vm.root, "Android/obb")) else onOpenSaf()
            }
            SpecialCard("Vault", "Private files protected by a PIN", Icons.Rounded.Lock, onOpenVault)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun VolumeCard(v: VolumeInfo, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val used = if (v.total > 0) ((v.total - v.free).toFloat() / v.total).coerceIn(0f, 1f) else 0f
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (v.removable) Icons.Rounded.SdCard else Icons.Rounded.Storage, null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(v.label, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium)
                Text("${formatBytes(ctx, v.free)} free of ${formatBytes(ctx, v.total)}",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { used }, modifier = Modifier.fillMaxWidth())
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
        }
    }
}

@Composable
private fun SpecialCard(title: String, sub: String, icon: ImageVector, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(sub, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Bars
// ---------------------------------------------------------------------------------------

@Composable
private fun BrowseBar(
    vm: FilesViewModel,
    eff: AppSettings,
    hasPref: Boolean,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit,
    onNewFolder: () -> Unit,
    onNewText: () -> Unit
) {
    val ui = vm.ui
    val rootLabel = vm.volumes.firstOrNull { it.root.path == vm.browseRoot.path }?.label ?: "Internal Storage"
    val title = ui.category?.title ?: if (ui.dir.path == vm.browseRoot.path) rootLabel else ui.dir.name
    var sortMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { vm.navigateUp() }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = FmColors.TextPrimary)
        }
        Text(title, Modifier.weight(1f), color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(onClick = onToggleSearch) {
            Icon(if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search, "Search", tint = FmColors.TextPrimary)
        }
        IconButton(onClick = { vm.toggleGrid() }) {
            Icon(if (eff.gridLayout) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                if (eff.gridLayout) "List view" else "Grid view", tint = FmColors.TextPrimary)
        }
        Box {
            IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.Sort, "Sort", tint = FmColors.TextPrimary) }
            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Sort for this folder only", style = MaterialTheme.typography.labelMedium,
                        color = FmColors.TextSecondary) },
                    enabled = false, onClick = {}
                )
                listOf("NAME" to "Name", "DATE" to "Date", "SIZE" to "Size", "TYPE" to "Type").forEach { (k, label) ->
                    DropdownMenuItem(
                        text = { Text(if (eff.sortBy == k) "$label  ✓" else label) },
                        onClick = { vm.setSort(k); sortMenu = false }
                    )
                }
                DropdownMenuItem(
                    text = { Text(if (eff.sortAscending) "Order: ascending (A-Z, old-new)" else "Order: descending (Z-A, new-old)") },
                    onClick = { vm.toggleOrder(); sortMenu = false }
                )
                if (hasPref) DropdownMenuItem(
                    text = { Text("Reset to default") },
                    onClick = { vm.resetLoc(); sortMenu = false }
                )
            }
        }
        Box {
            IconButton(onClick = { moreMenu = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = FmColors.TextPrimary) }
            DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                if (ui.category == null) {
                    DropdownMenuItem(text = { Text("New folder") },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                        onClick = { moreMenu = false; onNewFolder() })
                    DropdownMenuItem(text = { Text("New text file") },
                        leadingIcon = { Icon(Icons.Rounded.NoteAdd, null) },
                        onClick = { moreMenu = false; onNewText() })
                }
                DropdownMenuItem(text = { Text("Refresh") },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                    onClick = { moreMenu = false; vm.refresh() })
            }
        }
    }
}

@Composable
private fun SelectTop(vm: FilesViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { vm.clearSelection() }) { Icon(Icons.Rounded.Close, "Cancel selection", tint = FmColors.TextPrimary) }
        Text("${vm.ui.selected.size} selected", Modifier.weight(1f), color = FmColors.TextPrimary,
            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = { vm.selectAll() }) { Icon(Icons.Rounded.SelectAll, "Select all", tint = FmColors.TextPrimary) }
    }
}

@Composable
private fun ActionBar(
    selected: List<FileItem>,
    favs: Set<String>,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onRename: (FileItem) -> Unit,
    onDetails: (FileItem) -> Unit,
    onCompress: () -> Unit,
    onExtract: (FileItem) -> Unit,
    onHash: (FileItem) -> Unit,
    onFav: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val allFav = selected.isNotEmpty() && selected.all { it.path in favs }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp)).background(FmColors.Surface)
            .border(1.dp, FmColors.GlassBorder, RoundedCornerShape(24.dp))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BarButton(Icons.Rounded.ContentCopy, "Copy", FmColors.TextPrimary, onCopy)
        BarButton(Icons.Rounded.ContentCut, "Cut", FmColors.TextPrimary, onCut)
        BarButton(Icons.Rounded.Delete, "Delete", FmColors.Danger, onDelete)
        BarButton(Icons.Rounded.Share, "Share", FmColors.TextPrimary, onShare)
        Box {
            BarButton(Icons.Rounded.MoreVert, "More", FmColors.TextPrimary) { menu = true }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (selected.size == 1) {
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename(selected[0]) })
                    DropdownMenuItem(text = { Text("Details & properties") }, onClick = { menu = false; onDetails(selected[0]) })
                }
                DropdownMenuItem(text = { Text("Compress to ZIP") }, onClick = { menu = false; onCompress() })
                if (selected.size == 1 && selected[0].ext == "zip") {
                    DropdownMenuItem(text = { Text("Extract here") }, onClick = { menu = false; onExtract(selected[0]) })
                }
                if (selected.size == 1 && !selected[0].isDir) {
                    DropdownMenuItem(text = { Text("Hash (MD5 / SHA-256)") }, onClick = { menu = false; onHash(selected[0]) })
                }
                DropdownMenuItem(
                    text = { Text(if (allFav) "Remove from favourites" else "Add to favourites") },
                    leadingIcon = { Icon(Icons.Rounded.Star, null) },
                    onClick = { menu = false; onFav() })
            }
        }
    }
}

@Composable
private fun BarButton(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = tint)
        Text(label, color = tint, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Breadcrumbs(vm: FilesViewModel) {
    val dir = vm.ui.dir
    val base = vm.browseRoot
    val rootLabel = vm.volumes.firstOrNull { it.root.path == base.path }?.label ?: "Internal Storage"
    val crumbs = remember(dir.path, base.path) {
        val list = ArrayList<File>()
        var f: File? = dir
        while (f != null && f.path.length >= base.path.length) {
            list.add(0, f)
            if (f.path == base.path) break
            f = f.parentFile
        }
        if (list.isEmpty()) list.add(dir)
        list
    }
    val state = rememberLazyListState()
    LaunchedEffect(crumbs.size) { state.animateScrollToItem((crumbs.size - 1).coerceAtLeast(0)) }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(crumbs.size) { i ->
            val f = crumbs[i]
            val last = i == crumbs.size - 1
            Text(
                if (f.path == base.path) rootLabel else f.name,
                color = if (last) FmColors.TextPrimary else MaterialTheme.colorScheme.primary,
                fontWeight = if (last) FontWeight.SemiBold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { vm.open(f) }.padding(4.dp)
            )
            if (!last) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                tint = FmColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------
// Items
// ---------------------------------------------------------------------------------------

private fun itemClick(
    item: FileItem, selecting: Boolean, ctx: android.content.Context, vm: FilesViewModel,
    special: (FileItem) -> Boolean
) {
    when {
        selecting -> vm.toggle(item.path)
        item.isDir -> vm.open(File(item.path))
        special(item) -> {}
        else -> {
            vm.recordOpened(item.path)
            if (!FileUtils.open(ctx, File(item.path))) vm.say("No app found to open this file")
        }
    }
}

@Composable
private fun Modifier.itemSurface(selected: Boolean): Modifier {
    val shape = RoundedCornerShape(18.dp)
    val accent = MaterialTheme.colorScheme.primary
    return this
        .clip(shape)
        .background(if (selected) accent.copy(alpha = 0.28f) else FmColors.Glass)
        .border(1.dp, if (selected) accent else FmColors.GlassBorder, shape)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListRow(
    item: FileItem, cfg: AppSettings, loader: ImageLoader, selected: Boolean, selecting: Boolean,
    favorite: Boolean, ctx: android.content.Context, vm: FilesViewModel,
    special: (FileItem) -> Boolean, onAction: (FileItem, String) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val sub = if (item.isDir) {
        if (item.childCount >= 0) "${item.childCount} Files" else "Folder"
    } else formatBytes(ctx, item.size) + "  •  " + FileUtils.formatDate(item.modified)
    Row(
        Modifier.fillMaxWidth().itemSurface(selected)
            .combinedClickable(onClick = { itemClick(item, selecting, ctx, vm, special) }, onLongClick = { vm.toggle(item.path) })
            .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumb(item, loader, Modifier.size(48.dp), 28.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(displayName(item, cfg), color = FmColors.TextPrimary, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (favorite) Icon(Icons.Rounded.Star, "Favourite", tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
        if (selecting) {
            Spacer(Modifier.width(8.dp))
            Icon(if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null,
                tint = if (selected) MaterialTheme.colorScheme.primary else FmColors.TextSecondary)
            Spacer(Modifier.width(10.dp))
        } else if (item.isDir) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.MoreVert, "Options", tint = FmColors.TextSecondary)
                }
                RowMenu(menu, item, favorite, onAction) { menu = false }
            }
        } else {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Rounded.MoreVert, "Options", tint = FmColors.TextSecondary)
                }
                RowMenu(menu, item, favorite, onAction) { menu = false }
            }
        }
    }
}

@Composable
private fun RowMenu(expanded: Boolean, item: FileItem, favorite: Boolean, onAction: (FileItem, String) -> Unit, dismiss: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = dismiss) {
        val entries = buildList {
            add("open" to "Open")
            add("rename" to "Rename")
            add("copy" to "Copy")
            add("cut" to "Cut")
            if (!item.isDir) add("share" to "Share")
            add("fav" to if (favorite) "Remove from favourites" else "Add to favourites")
            add("details" to "Details")
            add("delete" to "Delete")
        }
        entries.forEach { (k, label) ->
            DropdownMenuItem(text = { Text(label) }, onClick = { dismiss(); onAction(item, k) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridTile(
    item: FileItem, cfg: AppSettings, loader: ImageLoader, selected: Boolean, selecting: Boolean,
    favorite: Boolean, ctx: android.content.Context, vm: FilesViewModel, special: (FileItem) -> Boolean
) {
    Column(
        Modifier.fillMaxWidth().itemSurface(selected)
            .combinedClickable(onClick = { itemClick(item, selecting, ctx, vm, special) }, onLongClick = { vm.toggle(item.path) })
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            FileThumb(item, loader, Modifier.fillMaxSize(), 38.dp)
            if (favorite) Icon(Icons.Rounded.Star, null, tint = Color(0xFFFBBF24),
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp).size(18.dp))
            if (selecting) Icon(if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null,
                tint = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(displayName(item, cfg), color = FmColors.TextPrimary, style = MaterialTheme.typography.bodySmall,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(if (item.isDir) (if (item.childCount >= 0) "${item.childCount} Files" else "Folder")
        else formatBytes(ctx, item.size),
            color = FmColors.TextSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
