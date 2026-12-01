package com.filemanagerpro.app.ui

import android.app.Application
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.AnalysisResult
import com.filemanagerpro.app.data.ApkInfo
import com.filemanagerpro.app.data.ApkInspector
import com.filemanagerpro.app.data.Cat
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.data.SettingsRepository
import com.filemanagerpro.app.data.StorageScanner
import com.filemanagerpro.app.data.TrashRepository
import com.filemanagerpro.app.util.Access
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Shared by the Storage Analyzer and all cleanup tools so one scan serves every screen. */
class AnalyzerViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)
    private val trash = TrashRepository(app)

    @Suppress("DEPRECATION")
    private val root: File = Environment.getExternalStorageDirectory()

    var result by mutableStateOf<AnalysisResult?>(null)
        private set
    var scanning by mutableStateOf(false)
        private set
    var progress by mutableStateOf(0)
        private set
    var phase by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var apks by mutableStateOf<List<ApkInfo>?>(null)
        private set
    var apksLoading by mutableStateOf(false)
        private set
    var categoryItems by mutableStateOf<List<com.filemanagerpro.app.data.FileItem>?>(null)
        private set

    private var job: Job? = null

    fun scan() {
        if (scanning) return
        if (!Access.hasStorage(app)) {
            message = "Grant file access first (Settings > Storage permission)"
            return
        }
        scanning = true
        progress = 0
        phase = "Starting"
        job = viewModelScope.launch {
            try {
                val hidden = repo.settings.first().showHidden
                result = withContext(Dispatchers.IO) {
                    StorageScanner(app, root, hidden) { c, p -> progress = c; phase = p }.run()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Scan failed: ${e.message}"
            } finally {
                scanning = false
            }
        }
    }

    fun cancelScan() { job?.cancel() }

    fun consumeMessage() { message = null }

    fun loadApks() {
        if (apksLoading) return
        apksLoading = true
        viewModelScope.launch {
            val cfg = repo.settings.first()
            apks = withContext(Dispatchers.IO) {
                try {
                    FileOps.scan(root, Cat.APK, cfg).map { ApkInspector.inspect(app, File(it.path)) }
                } catch (e: Exception) {
                    emptyList()
                }
            }
            apksLoading = false
        }
    }

    /** Lists every file of one category (images, videos ...) so the user can look inside it. */
    fun loadCategory(cat: Cat) {
        categoryItems = null
        viewModelScope.launch {
            val cfg = repo.settings.first()
            categoryItems = withContext(Dispatchers.IO) {
                try { FileOps.scan(root, cat, cfg) } catch (e: Exception) { emptyList() }
            }
        }
    }

    /** Deletes only what the user ticked and confirmed. Empty folders are removed directly (no data in them). */
    fun delete(paths: Set<String>, useTrash: Boolean, emptyFolders: Boolean = false) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            busy = true
            val msg = try {
                withContext(Dispatchers.IO) {
                    val files = paths.map { File(it) }
                    when {
                        emptyFolders -> {
                            var ok = 0
                            files.forEach { f ->
                                if (f.isDirectory && f.walkTopDown().none { it.isFile } && f.deleteRecursively()) ok++
                            }
                            "Removed $ok empty folder(s)"
                        }
                        useTrash -> {
                            val (ok, fail) = trash.moveToTrash(files)
                            "Moved $ok item(s) to Recycle Bin" + if (fail > 0) ", $fail failed" else ""
                        }
                        else -> {
                            val media = FileOps.mediaPaths(files)
                            val (ok, fail) = FileOps.delete(files)
                            FileOps.rescan(app, media)
                            "Deleted $ok item(s) permanently" + if (fail > 0) ", $fail failed" else ""
                        }
                    }
                }
            } catch (e: Exception) {
                "Failed: ${e.message}"
            }
            result = result?.withoutPaths(paths)
            apks = apks?.filter { it.path !in paths }
            categoryItems = categoryItems?.filter { it.path !in paths }
            message = msg
            busy = false
        }
    }
}
