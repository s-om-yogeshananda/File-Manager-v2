package com.filemanagerpro.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.ui.components.FmDialog
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

private fun sha(salt: String, pin: String): String =
    MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()).joinToString("") { "%02x".format(it) }

private fun makeHash(pin: String): String {
    val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    return "$salt:${sha(salt, pin)}"
}

private fun checkPin(stored: String, pin: String): Boolean {
    val parts = stored.split(":")
    return parts.size == 2 && sha(parts[0], pin) == parts[1]
}

/**
 * Private vault: files are moved into the app's own private storage, which other apps cannot read,
 * and the vault only opens after the correct PIN. Files are not encrypted on disk.
 */
@Composable
fun VaultScreen(
    settings: AppSettings,
    onSetHash: (String) -> Unit,
    onBack: () -> Unit,
    onView: (List<String>, Int) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var unlocked by rememberSaveable { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var picking by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<File?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var changePin by remember { mutableStateOf(false) }
    val dir = remember { File(ctx.filesDir, "vault").also { it.mkdirs() } }
    val hasPin = settings.vaultHash.isNotEmpty()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Vault", onBack)
        if (!hasPin || changePin) {
            Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(if (hasPin) "Choose a new PIN" else "Create a vault PIN", color = FmColors.TextPrimary,
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("Use 4 to 8 digits. If you forget it, the vault files can't be recovered.",
                        color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(8) }, singleLine = true,
                        label = { Text("PIN") }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(pin2, { pin2 = it.filter(Char::isDigit).take(8) }, singleLine = true,
                        label = { Text("Repeat PIN") }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                    error?.let { Text(it, color = FmColors.Danger, modifier = Modifier.padding(top = 6.dp)) }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Save PIN", modifier = Modifier.fillMaxWidth()) {
                        when {
                            pin.length < 4 -> error = "PIN must be at least 4 digits"
                            pin != pin2 -> error = "The two PINs don't match"
                            else -> {
                                onSetHash(makeHash(pin)); pin = ""; pin2 = ""; error = null
                                unlocked = true; changePin = false
                            }
                        }
                    }
                }
            }
        } else if (!unlocked) {
            Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("Enter your PIN", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(8); error = null }, singleLine = true,
                        label = { Text("PIN") }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(), colors = fieldColors())
                    error?.let { Text(it, color = FmColors.Danger, modifier = Modifier.padding(top = 6.dp)) }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Unlock", modifier = Modifier.fillMaxWidth()) {
                        if (checkPin(settings.vaultHash, pin)) { unlocked = true; pin = ""; error = null }
                        else error = "Wrong PIN"
                    }
                    TextButton(onClick = { confirmReset = true }) {
                        Text("Forgot PIN? Reset vault", color = FmColors.Danger)
                    }
                }
            }
        } else {
            val files = remember(refresh) { (dir.listFiles() ?: emptyArray()).sortedBy { it.name.lowercase() } }
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton("Add files") { picking = true }
                GhostButton("Change PIN") { changePin = true }
                GhostButton("Lock") { unlocked = false }
            }
            Text("Files here are stored in the app's private storage. They are hidden from other apps but not encrypted, " +
                "and are removed if you uninstall the app.", color = FmColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            if (files.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { EmptyState(Icons.Rounded.Lock, "The vault is empty") }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(files, key = { it.path }) { f ->
                        val kind = FileOps.kindOf(f.name)
                        GlassCard(Modifier.fillMaxWidth(), onClick = {
                            val ext = FileOps.extOf(f.name)
                            if (kind == FileKind.IMAGE || kind == FileKind.VIDEO || kind == FileKind.AUDIO || ext == "pdf" || ext in TEXT_EXTS) {
                                onView(listOf(f.path), 0)
                            } else if (!FileUtils.open(ctx, f)) Toast.makeText(ctx, "No app can open this file", Toast.LENGTH_SHORT).show()
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(kindIcon(kind), null, tint = kindColor(kind))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(f.name, color = FmColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatBytes(ctx, f.length()), color = FmColors.TextSecondary,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = {
                                    scope.launch {
                                        val msg = withContext(Dispatchers.IO) { restore(f) }
                                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                                        refresh++
                                    }
                                }) { Text("Restore") }
                                TextButton(onClick = { confirmDelete = f }) { Text("Delete", color = FmColors.Danger) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        FilePickerDialog("Choose files to hide", true, false, { true }, onDismiss = { picking = false }) { picked ->
            picking = false
            scope.launch {
                val n = withContext(Dispatchers.IO) {
                    picked.count { f -> f.isFile && FileOps.move(f, FileOps.uniqueTarget(dir, f.name)) }
                }
                Toast.makeText(ctx, "Moved $n file(s) into the vault", Toast.LENGTH_SHORT).show()
                refresh++
            }
        }
    }
    confirmDelete?.let { f ->
        FmDialog("Delete ${f.name}?", { confirmDelete = null }, "Delete", danger = true, onConfirm = {
            confirmDelete = null
            f.delete()
            refresh++
        }) { Text("This permanently deletes the file from the vault.", color = FmColors.TextSecondary) }
    }
    if (confirmReset) {
        FmDialog("Reset the vault?", { confirmReset = false }, "Reset", danger = true, onConfirm = {
            confirmReset = false
            dir.listFiles()?.forEach { it.deleteRecursively() }
            onSetHash("")
            unlocked = false
            refresh++
        }) {
            Text("Without the PIN the files can't be opened. Resetting permanently deletes every file in the vault and removes the PIN.",
                color = FmColors.TextSecondary)
        }
    }
}

@Suppress("DEPRECATION")
private fun restore(f: File): String {
    val dest = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Restored")
    dest.mkdirs()
    val t = FileOps.uniqueTarget(dest, f.name)
    return if (FileOps.move(f, t)) "Restored to Download/Restored/${t.name}" else "Could not restore"
}
