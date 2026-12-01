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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.data.TrashEntry
import com.filemanagerpro.app.ui.TrashViewModel
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import java.io.File

@Composable
fun RecycleBinScreen(onBack: () -> Unit, vm: TrashViewModel = viewModel()) {
    val ctx = LocalContext.current
    val entries by vm.entries.collectAsState()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let {
            snack.showSnackbar(it)
            vm.consume()
        }
    }
    var confirmForever by remember { mutableStateOf<TrashEntry?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val shownEntries = entries.filter { search.isBlank() || it.originalName.lowercase().contains(search.trim().lowercase()) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Recycle Bin", onBack)
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(
                            "${entries.size} item(s)  •  ${formatBytes(ctx, entries.sumOf { it.size })}",
                            color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Only files deleted inside File Manager Pro appear here. Files removed by other apps " +
                                "can't be recovered from this bin.",
                            color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall
                        )
                        if (entries.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            GhostButton("Empty Recycle Bin", Modifier.fillMaxWidth()) { confirmEmpty = true }
                        }
                    }
                }
                if (entries.isNotEmpty()) item { InlineSearchField(search, { search = it }, "Search the Recycle Bin") }
                if (entries.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().height(260.dp)) {
                            EmptyState(Icons.Rounded.Delete, "The Recycle Bin is empty")
                        }
                    }
                }
                items(shownEntries, key = { it.id }) { e ->
                    TrashRow(e, onRestore = { vm.restore(e) }, onDelete = { confirmForever = e })
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(8.dp))
    }

    confirmForever?.let { e ->
        FmDialog(
            title = "Delete permanently?",
            onDismiss = { confirmForever = null },
            confirmText = "Delete forever",
            danger = true,
            onConfirm = { confirmForever = null; vm.deleteForever(e) }
        ) { Text("\"${e.originalName}\" will be erased and can't be restored.", color = FmColors.TextSecondary) }
    }
    if (confirmEmpty) {
        FmDialog(
            title = "Empty Recycle Bin?",
            onDismiss = { confirmEmpty = false },
            confirmText = "Empty",
            danger = true,
            onConfirm = { confirmEmpty = false; vm.emptyAll() }
        ) { Text("All ${entries.size} item(s) will be permanently erased.", color = FmColors.TextSecondary) }
    }
}

@Composable
private fun TrashRow(e: TrashEntry, onRestore: () -> Unit, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    val kind = if (e.isDir) FileKind.FOLDER else FileOps.kindOf(e.originalName)
    val color = kindColor(kind)
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Icon(kindIcon(kind), null, tint = color) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.originalName, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(File(e.originalPath).parent ?: "", color = FmColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Deleted ${FileUtils.formatDate(e.deletedAt)}  •  ${formatBytes(ctx, e.size)}",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDelete) { Text("Delete forever", color = FmColors.Danger) }
            TextButton(onClick = onRestore) {
                Text("Restore", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
