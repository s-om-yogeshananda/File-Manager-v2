package com.filemanagerpro.app.ui.screens

import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.ui.ToolsViewModel
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import java.io.File

/** Generic "choose file(s) then act" screen used by the viewers and the sharing tool. */
@Composable
fun PickerLaunchScreen(
    title: String,
    desc: String,
    buttonLabel: String,
    multi: Boolean,
    onBack: () -> Unit,
    allowFolders: Boolean = false,
    filter: (FileItem) -> Boolean,
    onPicked: (List<File>) -> Unit
) {
    val ctx = LocalContext.current
    var show by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack)
        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(desc, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                if (!Access.hasStorage(ctx)) {
                    Text("Grant file access first (Settings > Storage permission).", color = FmColors.Danger,
                        style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                }
                PrimaryButton(buttonLabel, modifier = Modifier.fillMaxWidth()) { show = true }
            }
        }
    }
    if (show) {
        FilePickerDialog(title, multi, allowFolders, filter, onDismiss = { show = false }) {
            show = false
            onPicked(it)
        }
    }
}

@Composable
private fun StatusCard(vm: ToolsViewModel, onOpenFolder: (String) -> Unit) {
    if (!vm.zipBusy && vm.zipMessage == null) return
    GlassCard(Modifier.fillMaxWidth()) {
        if (vm.zipBusy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text("Working... ${vm.zipCount} file(s) processed", color = FmColors.TextPrimary)
            }
        } else {
            val failed = vm.zipMessage?.startsWith("Failed") == true
            Text(vm.zipMessage ?: "", color = if (failed) FmColors.Danger else FmColors.Success,
                fontWeight = FontWeight.SemiBold)
            vm.zipOutput?.let { out ->
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Show in Files", modifier = Modifier.fillMaxWidth()) { onOpenFolder(out) }
            }
        }
    }
}

@Composable
fun ZipExtractScreen(vm: ToolsViewModel, onBack: () -> Unit, onOpenFolder: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("ZIP Extractor", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(
                    "Choose a .zip file. It is extracted into a new folder next to it, with the same name. " +
                        "Unsafe paths inside the archive are skipped and free space is checked first.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton("Choose ZIP file", enabled = !vm.zipBusy, modifier = Modifier.fillMaxWidth()) { show = true }
            }
            StatusCard(vm, onOpenFolder)
        }
    }
    if (show) {
        FilePickerDialog("Choose a ZIP", false, false, { it.ext == "zip" }, onDismiss = { show = false }) {
            show = false
            vm.extract(it.first())
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun ZipCompressScreen(vm: ToolsViewModel, onBack: () -> Unit, onOpenFolder: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<List<File>>(emptyList()) }
    var name by remember { mutableStateOf("archive.zip") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("ZIP Compressor", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Pick files and folders to put into one ZIP. The archive is saved in your Download folder.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                PrimaryButton(if (picked.isEmpty()) "Choose files and folders" else "Change selection",
                    enabled = !vm.zipBusy, modifier = Modifier.fillMaxWidth()) { show = true }
                if (picked.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("${picked.size} item(s): " + picked.take(3).joinToString { it.name } +
                        if (picked.size > 3) "..." else "", color = FmColors.TextPrimary,
                        style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Archive name") },
                        modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("Create ZIP", enabled = !vm.zipBusy, modifier = Modifier.fillMaxWidth()) {
                        vm.compress(picked, name,
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
                    }
                }
            }
            StatusCard(vm, onOpenFolder)
        }
    }
    if (show) {
        FilePickerDialog("Choose items to compress", true, true, { true }, onDismiss = { show = false }) {
            show = false
            picked = it
            vm.clearZip()
        }
    }
}

@Composable
fun HashScreen(vm: ToolsViewModel, onBack: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var expected by remember { mutableStateOf("") }
    val clip: ClipboardManager = LocalClipboardManager.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("File Hash Checker", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Calculates MD5 and SHA-256 checksums so you can verify a download or compare two files.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                PrimaryButton("Choose file", enabled = !vm.hashing, modifier = Modifier.fillMaxWidth()) { show = true }
            }
            vm.hashPath?.let { p ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(File(p).name, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    if (vm.hashing) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = { vm.hashProgress }, modifier = Modifier.fillMaxWidth())
                    }
                    vm.hashError?.let { Text(it, color = FmColors.Danger) }
                    vm.md5?.let { HashLine("MD5", it) { clip.setText(AnnotatedString(it)) } }
                    vm.sha256?.let { HashLine("SHA-256", it) { clip.setText(AnnotatedString(it)) } }
                }
                if (vm.md5 != null && vm.sha256 != null) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("Compare with expected hash", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(expected, { expected = it }, singleLine = true,
                            label = { Text("Paste MD5 or SHA-256") }, modifier = Modifier.fillMaxWidth(),
                            colors = fieldColors())
                        val e = expected.trim().lowercase()
                        if (e.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            val ok = e == vm.md5 || e == vm.sha256
                            Text(if (ok) "Match - the file is identical to the expected hash." else "No match - the file differs.",
                                color = if (ok) FmColors.Success else FmColors.Danger, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
    if (show) {
        FilePickerDialog("Choose a file", false, false, { true }, onDismiss = { show = false }) {
            show = false
            expected = ""
            vm.hash(it.first().path)
        }
    }
}

@Composable
private fun HashLine(label: String, value: String, onCopy: () -> Unit) {
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = FmColors.Accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        TextButton(onClick = onCopy) { Text("Copy") }
    }
    Text(value, color = FmColors.TextPrimary, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
}
