package com.filemanagerpro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.components.SectionLabel
import com.filemanagerpro.app.ui.theme.FmColors

private data class ToolDef(val id: String, val title: String, val desc: String, val icon: ImageVector)

private val groups: List<Pair<String, List<ToolDef>>> = listOf(
    "Storage and cleanup" to listOf(
        ToolDef("analyzer", "Storage Analyzer", "Category breakdown and smart cleanup suggestions", Icons.Rounded.PieChart),
        ToolDef("duplicates", "Duplicate File Finder", "Files with identical content", Icons.Rounded.ContentCopy),
        ToolDef("large", "Large File Finder", "The biggest files on your storage", Icons.Rounded.Storage),
        ToolDef("junk", "Junk Cleaner", "Temporary, log and cache files", Icons.Rounded.CleaningServices),
        ToolDef("empty", "Empty Folder Finder", "Folders that contain no files", Icons.Rounded.FolderOff),
        ToolDef("apk", "APK Manager", "APK files, install status, install or remove", Icons.Rounded.Android),
        ToolDef("info", "Storage Information", "Device and storage volumes", Icons.Rounded.Info)
    ),
    "Archives and files" to listOf(
        ToolDef("zip_extract", "ZIP Extractor", "Extract a ZIP into a new folder", Icons.Rounded.Unarchive),
        ToolDef("zip_compress", "ZIP Compressor", "Pack files and folders into a ZIP", Icons.Rounded.Archive),
        ToolDef("hash", "File Hash Checker", "MD5 and SHA-256 checksums", Icons.Rounded.Fingerprint),
        ToolDef("share", "File Sharing", "Pick files and share them with any app", Icons.Rounded.Share),
        ToolDef("batch_rename", "Batch Rename", "Rename many files with a pattern", Icons.Rounded.DriveFileRenameOutline),
        ToolDef("vault", "Vault", "Hide private files behind a PIN", Icons.Rounded.Lock),
        ToolDef("saf", "Android Folders Access", "Open Android/data and Android/obb", Icons.Rounded.Android)
    ),
    "Viewers and players" to listOf(
        ToolDef("view_image", "Image Viewer", "Zoom and swipe through photos", Icons.Rounded.Image),
        ToolDef("view_video", "Video Player", "Play videos inside the app", Icons.Rounded.Movie),
        ToolDef("view_audio", "Audio Player", "Play music with a simple playlist", Icons.Rounded.MusicNote),
        ToolDef("view_pdf", "PDF Viewer", "Read PDF documents", Icons.Rounded.PictureAsPdf),
        ToolDef("view_text", "Text Viewer", "Open text, code and log files", Icons.Rounded.Description)
    )
)

@Composable
fun ToolsScreen(onOpenTool: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val needle = q.trim().lowercase()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Tools")
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InlineSearchField(q, { q = it }, "Search tools")
            groups.forEach { (label, all) ->
                val list = all.filter { needle.isEmpty() || it.title.lowercase().contains(needle) || it.desc.lowercase().contains(needle) }
                if (list.isEmpty()) return@forEach
                SectionLabel(label)
                list.forEach { t ->
                    GlassCard(Modifier.fillMaxWidth(), onClick = { onOpenTool(t.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(t.icon, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.title, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(t.desc, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
