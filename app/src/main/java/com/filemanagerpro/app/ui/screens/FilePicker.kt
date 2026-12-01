package com.filemanagerpro.app.ui.screens

import android.os.Environment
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import com.filemanagerpro.app.util.shortPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * In-app file chooser used by the tools. Browse folders; in single mode tapping a file picks it,
 * in multi mode tick files (and folders when [allowFolders]) and press Select.
 */
@Suppress("DEPRECATION")
@Composable
fun FilePickerDialog(
    title: String,
    multi: Boolean,
    allowFolders: Boolean,
    filter: (FileItem) -> Boolean,
    onDismiss: () -> Unit,
    onPicked: (List<File>) -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    var dir by remember { mutableStateOf(root) }
    var items by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(dir) {
        items = withContext(Dispatchers.IO) { FileOps.list(dir, AppSettings()) ?: emptyList() }
    }
    val shown = items.filter { it.isDir || filter(it) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = FmColors.Background) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (dir.path != root.path) dir = dir.parentFile ?: root else onDismiss()
                    }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = FmColors.TextPrimary) }
                    Column(Modifier.weight(1f)) {
                        Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium)
                        Text(shortPath(dir.path), color = FmColors.TextSecondary,
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Close", color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDismiss).padding(10.dp))
                }
                if (shown.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) { EmptyState(Icons.Rounded.Folder, "Nothing to pick here") }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(shown, key = { it.path }) { item ->
                            val color = kindColor(item.kind)
                            val on = item.path in selected
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(FmColors.Glass)
                                    .clickable {
                                        when {
                                            item.isDir -> dir = File(item.path)
                                            multi -> selected = if (on) selected - item.path else selected + item.path
                                            else -> onPicked(listOf(File(item.path)))
                                        }
                                    }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center) {
                                    Icon(kindIcon(item.kind), null, tint = color)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, color = FmColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (item.isDir) (if (item.childCount >= 0) "${item.childCount} items" else "Folder")
                                    else formatBytes(ctx, item.size) + "  •  " + FileUtils.formatDate(item.modified),
                                        color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                                if (multi && (!item.isDir || allowFolders)) {
                                    Checkbox(checked = on, onCheckedChange = {
                                        selected = if (it) selected + item.path else selected - item.path
                                    })
                                }
                            }
                        }
                    }
                }
                if (multi) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${selected.size} selected", color = FmColors.TextPrimary, modifier = Modifier.weight(1f))
                        PrimaryButton("Select", enabled = selected.isNotEmpty()) {
                            onPicked(selected.map { File(it) })
                        }
                    }
                }
            }
        }
    }
}
