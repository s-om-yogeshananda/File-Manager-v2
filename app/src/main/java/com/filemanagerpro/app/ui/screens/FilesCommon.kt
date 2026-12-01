package com.filemanagerpro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

val LocalShowThumbs = staticCompositionLocalOf { true }

internal fun kindIcon(k: FileKind): ImageVector = when (k) {
    FileKind.FOLDER -> Icons.Rounded.Folder
    FileKind.IMAGE -> Icons.Rounded.Image
    FileKind.VIDEO -> Icons.Rounded.Movie
    FileKind.AUDIO -> Icons.Rounded.MusicNote
    FileKind.DOCUMENT -> Icons.Rounded.Description
    FileKind.APK -> Icons.Rounded.Android
    FileKind.ARCHIVE -> Icons.Rounded.FolderZip
    FileKind.OTHER -> Icons.Rounded.InsertDriveFile
}

internal fun kindColor(k: FileKind): Color = when (k) {
    FileKind.FOLDER -> Color(0xFFFBBF24)
    FileKind.IMAGE -> Color(0xFF14B8A6)
    FileKind.VIDEO -> Color(0xFF3B82F6)
    FileKind.AUDIO -> Color(0xFFF97316)
    FileKind.DOCUMENT -> Color(0xFFEF4444)
    FileKind.APK -> Color(0xFF22C55E)
    FileKind.ARCHIVE -> Color(0xFF8B5CF6)
    FileKind.OTHER -> Color(0xFF9CA3AF)
}

internal fun displayName(item: FileItem, cfg: AppSettings): String {
    if (item.isDir || cfg.showExtensions) return item.name
    val dot = item.name.lastIndexOf('.')
    return if (dot > 0) item.name.substring(0, dot) else item.name
}

@Composable
internal fun FileThumb(item: FileItem, loader: ImageLoader, modifier: Modifier, iconSize: Dp) {
    val ctx = LocalContext.current
    val color = kindColor(item.kind)
    val show = LocalShowThumbs.current
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        if (show && (item.kind == FileKind.IMAGE || item.kind == FileKind.VIDEO)) {
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(File(item.path)).size(256).crossfade(true).build(),
                imageLoader = loader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(kindIcon(item.kind), null, tint = color, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
internal fun EmptyState(icon: ImageVector, text: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = FmColors.TextSecondary, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(text, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = FmColors.TextPrimary,
    unfocusedTextColor = FmColors.TextPrimary,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = FmColors.GlassBorder,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = FmColors.TextSecondary,
    cursorColor = MaterialTheme.colorScheme.primary
)

/** Compact search box used on every list screen. */
@Composable
internal fun InlineSearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(hint, color = FmColors.TextSecondary) },
        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = FmColors.TextSecondary) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) {
                Icon(Icons.Rounded.Clear, "Clear", tint = FmColors.TextSecondary)
            }
        },
        shape = RoundedCornerShape(18.dp), colors = fieldColors()
    )
}

@Composable
internal fun NameDialog(
    title: String, initial: String, confirm: String, withContent: Boolean,
    onDismiss: () -> Unit, onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial) }
    var content by remember { mutableStateOf("") }
    FmDialog(title, onDismiss, confirm, onConfirm = { onConfirm(name.trim(), content) }) {
        OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") }, colors = fieldColors())
        if (withContent) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(content, { content = it }, label = { Text("Content (optional)") },
                minLines = 3, maxLines = 6, colors = fieldColors())
        }
    }
}

@Composable
internal fun DetailsDialog(item: FileItem, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val f = File(item.path)
    var folderSize by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(item.path) {
        if (item.isDir) {
            folderSize = withContext(Dispatchers.IO) { f.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
        }
    }
    FmDialog("Details", onDismiss, confirmText = null, dismissText = "Close") {
        val rows = listOf(
            "Name" to item.name,
            "Type" to (if (item.isDir) "Folder" else FileUtils.mime(item.name)),
            "Location" to (f.parent ?: "-"),
            "Size" to (if (item.isDir) (folderSize?.let { formatBytes(ctx, it) } ?: "Calculating...")
            else formatBytes(ctx, item.size) + " (${item.size} bytes)"),
            "Modified" to FileUtils.formatDate(item.modified),
            "Readable" to (if (f.canRead()) "Yes" else "No"),
            "Writable" to (if (f.canWrite()) "Yes" else "No"),
            "Hidden" to (if (f.isHidden || f.name.startsWith(".")) "Yes" else "No")
        )
        rows.forEach { (l, v) ->
            Text(l.uppercase(), color = FmColors.Accent, style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold)
            Text(v, color = FmColors.TextPrimary, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}
