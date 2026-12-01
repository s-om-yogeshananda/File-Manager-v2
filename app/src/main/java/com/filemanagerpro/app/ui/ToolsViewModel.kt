package com.filemanagerpro.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.data.Hashing
import com.filemanagerpro.app.data.ZipUtil
import com.filemanagerpro.app.util.shortPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** State for the ZIP tools and the hash checker (shared so the Files screen can hand a file over). */
class ToolsViewModel(private val app: Application) : AndroidViewModel(app) {
    var zipBusy by mutableStateOf(false)
        private set
    var zipCount by mutableIntStateOf(0)
        private set
    var zipMessage by mutableStateOf<String?>(null)
        private set
    /** Folder to show in Files after a successful operation. */
    var zipOutput by mutableStateOf<String?>(null)
        private set

    fun clearZip() { zipMessage = null; zipOutput = null }

    fun extract(zip: File) {
        if (zipBusy) return
        val parent = zip.parentFile ?: return
        zipBusy = true
        zipCount = 0
        clearZip()
        viewModelScope.launch {
            val dest = withContext(Dispatchers.IO) { FileOps.uniqueTarget(parent, zip.nameWithoutExtension) }
            val r = withContext(Dispatchers.IO) { ZipUtil.extract(zip, dest) { zipCount = it } }
            if (r.error == null) {
                withContext(Dispatchers.IO) { FileOps.rescan(app, FileOps.mediaPaths(listOf(dest))) }
                zipMessage = "Extracted ${r.count} item(s) to ${shortPath(dest.path)}"
                zipOutput = dest.path
            } else {
                zipMessage = "Failed: ${r.error}"
            }
            zipBusy = false
        }
    }

    fun compress(sources: List<File>, name: String, dir: File) {
        if (zipBusy || sources.isEmpty()) return
        val clean = name.trim().ifEmpty { "archive" }
        val fileName = if (clean.endsWith(".zip", ignoreCase = true)) clean else "$clean.zip"
        zipBusy = true
        zipCount = 0
        clearZip()
        viewModelScope.launch {
            val out = withContext(Dispatchers.IO) { dir.mkdirs(); FileOps.uniqueTarget(dir, fileName) }
            val r = withContext(Dispatchers.IO) { ZipUtil.compress(sources, out) { zipCount = it } }
            if (r.error == null) {
                withContext(Dispatchers.IO) { FileOps.rescan(app, listOf(out.path)) }
                zipMessage = "Created ${out.name} with ${r.count} file(s) in ${shortPath(dir.path)}"
                zipOutput = dir.path
            } else {
                zipMessage = "Failed: ${r.error}"
            }
            zipBusy = false
        }
    }

    // ---- hash checker ----
    var hashPath by mutableStateOf<String?>(null)
        private set
    var hashing by mutableStateOf(false)
        private set
    var hashProgress by mutableFloatStateOf(0f)
        private set
    var md5 by mutableStateOf<String?>(null)
        private set
    var sha256 by mutableStateOf<String?>(null)
        private set
    var hashError by mutableStateOf<String?>(null)
        private set

    fun hash(path: String) {
        hashPath = path
        md5 = null
        sha256 = null
        hashError = null
        hashing = true
        hashProgress = 0f
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { Hashing.both(File(path)) { hashProgress = it } }
            if (r == null) hashError = "Could not read this file" else { md5 = r.first; sha256 = r.second }
            hashing = false
        }
    }
}
