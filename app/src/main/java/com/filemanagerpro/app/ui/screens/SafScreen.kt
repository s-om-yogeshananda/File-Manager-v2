package com.filemanagerpro.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.ui.DocItem
import com.filemanagerpro.app.ui.SafViewModel
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import com.filemanagerpro.app.util.formatBytes

private const val DATA_URI = "content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fdata"
private const val OBB_URI = "content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fobb"
private const val MEDIA_URI = "content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia"

@Composable
fun SafScreen(vm: SafViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.message = null }
    }
    BackHandler(enabled = vm.tree != null) { vm.up() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.addTree(uri)
    }

    Box(Modifier.fillMaxSize()) {
        if (vm.tree == null) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                ScreenHeader("Android folders", onBack)
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("Reach Android/data and Android/obb", color = FmColors.TextPrimary,
                            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when {
                                Build.VERSION.SDK_INT <= 29 ->
                                    "On your Android version these folders are open to normal browsing in the Files tab. " +
                                        "You can still use this screen."
                                Build.VERSION.SDK_INT <= 32 ->
                                    "Android 11 and 12 block picking Android/data or Android/obb as a whole, but let you " +
                                        "grant a folder inside them. Tap a button, open the folder you want (for example " +
                                        "Android/data/com.example.app) and press \"Use this folder\"."
                                else ->
                                    "Android 13 and newer don't let any normal app open Android/data or Android/obb, even " +
                                        "through the system folder picker. Android/media still works. Full access on these " +
                                        "versions needs a helper such as Shizuku, which isn't part of this app."
                            },
                            color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton("Pick a folder in Android/data", modifier = Modifier.fillMaxWidth()) {
                            picker.launch(Uri.parse(DATA_URI))
                        }
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("Pick a folder in Android/obb", modifier = Modifier.fillMaxWidth()) {
                            picker.launch(Uri.parse(OBB_URI))
                        }
                        Spacer(Modifier.height(8.dp))
                        GhostButton("Pick Android/media or any folder", Modifier.fillMaxWidth()) {
                            picker.launch(Uri.parse(MEDIA_URI))
                        }
                    }
                    if (vm.trees.isNotEmpty()) {
                        Text("GRANTED FOLDERS", color = FmColors.Accent, style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold)
                        vm.trees.forEach { t ->
                            val label = Uri.decode(Uri.parse(t).lastPathSegment ?: t).removePrefix("primary:")
                            GlassCard(Modifier.fillMaxWidth(), onClick = { vm.openTree(Uri.parse(t)) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Folder, null, tint = kindColor(com.filemanagerpro.app.data.FileKind.FOLDER))
                                    Spacer(Modifier.width(12.dp))
                                    Text(label, color = FmColors.TextPrimary, modifier = Modifier.weight(1f),
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    IconButton(onClick = { vm.removeTree(t) }) {
                                        Icon(Icons.Rounded.Delete, "Remove access", tint = FmColors.Danger)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        } else {
            SafBrowser(vm)
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(8.dp))
    }
}

@Composable
private fun SafBrowser(vm: SafViewModel) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var deleteItem by remember { mutableStateOf<DocItem?>(null) }
    var renameItem by remember { mutableStateOf<DocItem?>(null) }
    var picking by remember { mutableStateOf(false) }
    val shown = vm.items.filter { query.isBlank() || it.name.lowercase().contains(query.trim().lowercase()) }
    val path = Uri.decode(vm.stack.lastOrNull() ?: "").removePrefix("primary:")

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(path.substringAfterLast('/').ifEmpty { "Folder" }, onBack = { vm.up() })
        Text(path, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 20.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        InlineSearchField(query, { query = it }, "Search in this folder", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton("Add file from storage") { picking = true }
        }
        if (vm.loading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth()) { EmptyState(Icons.Rounded.Folder, "Nothing here") }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(shown, key = { it.docId }) { d ->
                    var menu by remember { mutableStateOf(false) }
                    GlassCard(Modifier.fillMaxWidth(), onClick = {
                        if (d.isDir) vm.enter(d) else openDoc(ctx, vm, d)
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (d.isDir) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile, null,
                                tint = if (d.isDir) kindColor(com.filemanagerpro.app.data.FileKind.FOLDER) else FmColors.TextSecondary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.name, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (d.isDir) "Folder" else formatBytes(ctx, d.size), color = FmColors.TextSecondary,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            Box {
                                IconButton(onClick = { menu = true }) {
                                    Icon(Icons.Rounded.MoreVert, "Options", tint = FmColors.TextSecondary)
                                }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    if (!d.isDir) {
                                        DropdownMenuItem(text = { Text("Open") }, onClick = { menu = false; openDoc(ctx, vm, d) })
                                        DropdownMenuItem(text = { Text("Share") }, onClick = { menu = false; shareDoc(ctx, vm, d) })
                                    }
                                    DropdownMenuItem(text = { Text("Copy to storage") }, onClick = { menu = false; vm.copyToStorage(d) })
                                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; renameItem = d })
                                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleteItem = d })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        FilePickerDialog("Choose a file to add", false, false, { true }, onDismiss = { picking = false }) {
            picking = false
            vm.importFile(it.first())
        }
    }
    deleteItem?.let { d ->
        FmDialog("Delete ${d.name}?", { deleteItem = null }, "Delete", danger = true,
            onConfirm = { deleteItem = null; vm.delete(d) }) {
            Text("This permanently deletes it from the app's data folder. It can't be restored.", color = FmColors.TextSecondary)
        }
    }
    renameItem?.let { d ->
        NameDialog("Rename", d.name, "Rename", false, { renameItem = null }) { n, _ ->
            renameItem = null
            if (n.isNotBlank()) vm.rename(d, n)
        }
    }
}

private fun openDoc(ctx: android.content.Context, vm: SafViewModel, d: DocItem) {
    val ok = try {
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(vm.docUri(d.docId), d.mime.ifEmpty { "*/*" })
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        true
    } catch (e: Exception) { false }
    if (!ok) vm.message = "No app can open this file. Use Copy to storage first."
}

private fun shareDoc(ctx: android.content.Context, vm: SafViewModel, d: DocItem) {
    val ok = try {
        val i = Intent(Intent.ACTION_SEND).setType(d.mime.ifEmpty { "*/*" })
            .putExtra(Intent.EXTRA_STREAM, vm.docUri(d.docId))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) { false }
    if (!ok) vm.message = "Could not share this file"
}
