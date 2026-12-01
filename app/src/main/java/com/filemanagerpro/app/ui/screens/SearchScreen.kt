package com.filemanagerpro.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.filemanagerpro.app.data.FileIndex
import com.filemanagerpro.app.data.IndexedFile
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.data.SFilter
import com.filemanagerpro.app.ui.AppEntry
import com.filemanagerpro.app.ui.SearchViewModel
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.GlassChip
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import java.io.File

@Composable
fun SearchScreen(onBack: () -> Unit, onOpenFolder: (String) -> Unit, vm: SearchViewModel = viewModel()) {
    val ctx = LocalContext.current
    val idx by FileIndex.state.collectAsState()
    val focus = remember { FocusRequester() }
    val loader = remember {
        ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.crossfade(true).build()
    }
    val hasAccess = Access.hasStorage(ctx)
    LaunchedEffect(Unit) {
        vm.ensureIndex()
        focus.requestFocus()
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = FmColors.TextPrimary) }
            OutlinedTextField(
                value = vm.query,
                onValueChange = { vm.onQuery(it) },
                modifier = Modifier.weight(1f).focusRequester(focus),
                singleLine = true,
                placeholder = { Text("Search files, folders, apps", color = FmColors.TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = FmColors.TextSecondary) },
                trailingIcon = {
                    if (vm.query.isNotEmpty()) IconButton(onClick = { vm.onQuery("") }) {
                        Icon(Icons.Rounded.Clear, "Clear", tint = FmColors.TextSecondary)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.onQuery(vm.query) }),
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors()
            )
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SFilter.entries.toList()) { f -> GlassChip(f.label, vm.filter == f) { vm.onFilter(f) } }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            when {
                !hasAccess -> Text("Grant file access to search files.", color = FmColors.Danger,
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                idx.building -> {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Indexing storage...  ${idx.count} items", color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
                else -> {
                    Text("${idx.count} items indexed", color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.ensureIndex(force = true) }) { Text("Re-index") }
                }
            }
        }

        val nothing = vm.files.isEmpty() && vm.apps.isEmpty()
        if (nothing) {
            Column(Modifier.padding(20.dp)) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(if (vm.query.isBlank() && vm.filter == SFilter.ALL) "Search tips" else "No results",
                        color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    if (vm.query.isBlank() && vm.filter == SFilter.ALL) {
                        Spacer(Modifier.size(6.dp))
                        listOf(
                            "report - match part of a name",
                            ".pdf  or  ext:pdf - by extension",
                            "type:video - by file type",
                            "in:download - inside a folder named download",
                            "Recent chip - files changed in the last 7 days",
                            "Apps chip - installed apps"
                        ).forEach {
                            Text("•  $it", color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (vm.apps.isNotEmpty()) {
                    item { Header("Apps (${vm.apps.size})") }
                    items(vm.apps, key = { "app:" + it.pkg }) { AppRow(it) }
                }
                if (vm.files.isNotEmpty()) {
                    item { Header("Files and folders (${vm.files.size})") }
                    items(vm.files, key = { it.path }) { f ->
                        FileRow(f, loader, onOpenFolder)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(text.uppercase(), color = FmColors.Accent, style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp))
}

@Composable
private fun FileRow(f: IndexedFile, loader: ImageLoader, onOpenFolder: (String) -> Unit) {
    val ctx = LocalContext.current
    val item = FileItem(f.path, f.name, f.isDir, f.size, f.modified, -1, f.kind, f.ext)
    val parent = File(f.path).parent ?: ""
    GlassCard(Modifier.fillMaxWidth(), onClick = {
        if (f.isDir) onOpenFolder(f.path)
        else if (!FileUtils.open(ctx, File(f.path))) android.widget.Toast.makeText(ctx, "No app found to open this file", android.widget.Toast.LENGTH_SHORT).show()
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FileThumb(item, loader, Modifier.size(44.dp), 24.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text((if (f.isDir) "Folder" else formatBytes(ctx, f.size)) + "  •  " + parent.removePrefix("/storage/emulated/0"),
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            if (!f.isDir) {
                IconButton(onClick = { onOpenFolder(parent) }) {
                    Icon(Icons.Rounded.FolderOpen, "Show in folder", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun AppRow(a: AppEntry) {
    val ctx = LocalContext.current
    val icon = remember(a.pkg) { runCatching { ctx.packageManager.getApplicationIcon(a.pkg) }.getOrNull() }
    GlassCard(Modifier.fillMaxWidth(), onClick = {
        val launch = ctx.packageManager.getLaunchIntentForPackage(a.pkg)
        val intent = launch ?: Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.pkg}"))
        Access.safeStart(ctx, intent)
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(model = icon, contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.label, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(a.pkg, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
