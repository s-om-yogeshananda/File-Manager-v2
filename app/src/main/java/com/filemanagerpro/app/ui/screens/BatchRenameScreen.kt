package com.filemanagerpro.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.GlassChip
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun split(name: String): Pair<String, String> {
    val dot = name.lastIndexOf('.')
    return if (dot > 0) name.substring(0, dot) to name.substring(dot) else name to ""
}

/** Renames many files at once: numbering, find and replace, prefix or suffix. Shows a preview first. */
@Composable
fun BatchRenameScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<List<File>>(emptyList()) }
    var show by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf("NUM") }
    var base by remember { mutableStateOf("Photo_") }
    var start by remember { mutableStateOf("1") }
    var digits by remember { mutableStateOf("3") }
    var find by remember { mutableStateOf("") }
    var repl by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun newName(f: File, i: Int): String {
        val (b, e) = split(f.name)
        return when (mode) {
            "NUM" -> base + (((start.toIntOrNull() ?: 1) + i).toString().padStart((digits.toIntOrNull() ?: 1).coerceIn(1, 8), '0')) + e
            "REPLACE" -> if (find.isEmpty()) f.name else b.replace(find, repl) + e
            "PREFIX" -> text + f.name
            else -> b + text + e
        }
    }

    val preview = picked.mapIndexed { i, f -> f to newName(f, i) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Batch Rename", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Pick several files, choose how to rename them, check the preview, then apply.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                PrimaryButton(if (picked.isEmpty()) "Choose files" else "${picked.size} files chosen - change",
                    modifier = Modifier.fillMaxWidth()) { show = true }
            }
            if (picked.isNotEmpty()) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassChip("Numbering", mode == "NUM") { mode = "NUM" }
                        GlassChip("Replace", mode == "REPLACE") { mode = "REPLACE" }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassChip("Prefix", mode == "PREFIX") { mode = "PREFIX" }
                        GlassChip("Suffix", mode == "SUFFIX") { mode = "SUFFIX" }
                    }
                    Spacer(Modifier.height(8.dp))
                    when (mode) {
                        "NUM" -> {
                            OutlinedTextField(base, { base = it }, label = { Text("Base name") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(start, { start = it.filter(Char::isDigit) }, label = { Text("Start at") },
                                    singleLine = true, modifier = Modifier.weight(1f), colors = fieldColors())
                                OutlinedTextField(digits, { digits = it.filter(Char::isDigit).take(1) }, label = { Text("Digits") },
                                    singleLine = true, modifier = Modifier.weight(1f), colors = fieldColors())
                            }
                        }
                        "REPLACE" -> {
                            OutlinedTextField(find, { find = it }, label = { Text("Find") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(repl, { repl = it }, label = { Text("Replace with") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                        }
                        else -> OutlinedTextField(text, { text = it }, singleLine = true,
                            label = { Text(if (mode == "PREFIX") "Text to add at the start" else "Text to add before the extension") },
                            modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                    }
                }
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Preview", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    preview.take(8).forEach { (f, n) ->
                        Text(f.name, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text("-> $n", color = FmColors.TextPrimary, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 6.dp))
                    }
                    if (preview.size > 8) Text("... and ${preview.size - 8} more", color = FmColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(if (busy) "Renaming..." else "Rename ${picked.size} files", enabled = !busy,
                        modifier = Modifier.fillMaxWidth()) {
                        busy = true
                        val plan = preview
                        scope.launch {
                            val (ok, skipped) = withContext(Dispatchers.IO) {
                                var o = 0
                                var s = 0
                                val touched = ArrayList<String>()
                                for ((f, n) in plan) {
                                    if (n == f.name || n.isBlank() || n.contains('/')) { s++; continue }
                                    val target = File(f.parentFile, n)
                                    if (target.exists()) { s++; continue }
                                    if (f.renameTo(target)) { o++; touched.add(f.path); touched.add(target.path) } else s++
                                }
                                FileOps.rescan(ctx, touched)
                                o to s
                            }
                            busy = false
                            Toast.makeText(ctx, "Renamed $ok, skipped $skipped", Toast.LENGTH_LONG).show()
                            picked = emptyList()
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    if (show) {
        FilePickerDialog("Choose files to rename", true, false, { true }, onDismiss = { show = false }) {
            show = false
            picked = it.filter { f -> f.isFile }.sortedBy { f -> f.name.lowercase() }
        }
    }
}
