package com.filemanagerpro.app.ui

import android.app.Application
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.Cat
import com.filemanagerpro.app.data.Clipboard
import com.filemanagerpro.app.data.FileItem
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.data.FilesUiState
import com.filemanagerpro.app.data.FolderPref
import com.filemanagerpro.app.data.SettingsRepository
import com.filemanagerpro.app.data.TrashRepository
import com.filemanagerpro.app.data.ZipUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class VolumeInfo(val root: File, val label: String, val removable: Boolean, val total: Long, val free: Long)

class FilesViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)
    private val trash = TrashRepository(app)

    /** Primary (internal) storage root. */
    @Suppress("DEPRECATION")
    val root: File = Environment.getExternalStorageDirectory()

    var browseRoot by mutableStateOf(root)
        private set
    var atVolumes by mutableStateOf(true)
        private set
    var volumes by mutableStateOf<List<VolumeInfo>>(emptyList())
        private set
    var query by mutableStateOf("")
    var cfg by mutableStateOf(AppSettings())
        private set
    var ui by mutableStateOf(FilesUiState(dir = root, loading = false))
        private set

    private var loadJob: Job? = null
    private var started = false

    /** Key under which sort/view choices are remembered for the current location. */
    val locKey: String get() = ui.category?.let { "cat:${it.name}" } ?: ui.dir.path

    /** Settings with this location's own sort/view applied on top of the defaults. */
    val eff: AppSettings get() = effectiveFor(cfg, locKey)

    val hasLocPref: Boolean get() = cfg.folderPrefs.containsKey(locKey)

    val canGoBack: Boolean get() = ui.selected.isNotEmpty() || query.isNotEmpty() || !atVolumes

    private fun effectiveFor(c: AppSettings, key: String): AppSettings {
        val p = c.folderPrefs[key] ?: return c
        return c.copy(sortBy = p.sortBy, sortAscending = p.asc, gridLayout = p.grid)
    }

    init {
        viewModelScope.launch {
            repo.settings.collect { s ->
                val old = cfg
                cfg = s
                if (started && !atVolumes) {
                    val e0 = effectiveFor(old, locKey)
                    val e1 = effectiveFor(s, locKey)
                    if (e0.sortBy != e1.sortBy || e0.sortAscending != e1.sortAscending ||
                        old.showHidden != s.showHidden ||
                        (ui.category == Cat.FAVORITES && old.favorites != s.favorites)
                    ) load()
                }
                started = true
            }
        }
        refreshVolumes()
    }

    fun <T> setPref(key: Preferences.Key<T>, value: T) {
        viewModelScope.launch { repo.set(key, value) }
    }

    // ---- per-folder sort / view ---------------------------------------------------------

    private fun updateLoc(f: (FolderPref) -> FolderPref) {
        val key = locKey
        val e = eff
        val cur = FolderPref(e.sortBy, e.sortAscending, e.gridLayout)
        viewModelScope.launch { repo.setFolderPref(key, f(cur)) }
    }

    fun setSort(by: String) = updateLoc { it.copy(sortBy = by) }
    fun toggleOrder() = updateLoc { it.copy(asc = !it.asc) }
    fun toggleGrid() = updateLoc { it.copy(grid = !it.grid) }
    fun resetLoc() {
        val key = locKey
        viewModelScope.launch { repo.removeFolderPref(key) }
    }

    // ---- volumes ------------------------------------------------------------------------

    fun refreshVolumes() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            volumes = withContext(Dispatchers.IO) {
                try {
                    val sm = ctx.getSystemService(StorageManager::class.java)
                    val dirs = ContextCompat.getExternalFilesDirs(ctx, null).filterNotNull()
                    val list = dirs.mapIndexedNotNull { i, d ->
                        val volRoot = File(d.path.substringBefore("/Android/data"))
                        if (!volRoot.exists()) return@mapIndexedNotNull null
                        val vol = try { sm.getStorageVolume(d) } catch (e: Exception) { null }
                        val removable = vol?.isRemovable ?: (i > 0)
                        val label = when {
                            vol?.isPrimary == true || i == 0 -> "Internal Storage"
                            else -> vol?.getDescription(ctx) ?: "SD card / OTG"
                        }
                        val (t, f) = try {
                            val st = StatFs(volRoot.path)
                            st.totalBytes to st.availableBytes
                        } catch (e: Exception) { 0L to 0L }
                        VolumeInfo(volRoot, label, removable, t, f)
                    }
                    list.ifEmpty {
                        val st = try { StatFs(root.path) } catch (e: Exception) { null }
                        listOf(VolumeInfo(root, "Internal Storage", false, st?.totalBytes ?: 0L, st?.availableBytes ?: 0L))
                    }
                } catch (e: Exception) {
                    listOf(VolumeInfo(root, "Internal Storage", false, 0L, 0L))
                }
            }
        }
    }

    fun openVolume(v: VolumeInfo) {
        browseRoot = v.root
        atVolumes = false
        query = ""
        val start = if (v.root.path == root.path && cfg.defaultLocation.isNotBlank())
            File(root, cfg.defaultLocation) else v.root
        open(if (start.isDirectory) start else v.root)
    }

    fun showVolumes() {
        atVolumes = true
        query = ""
        ui = ui.copy(selected = emptySet(), category = null)
        refreshVolumes()
    }

    /** Opens a category (for example Images) over primary storage. */
    fun enterCategory(c: Cat) {
        browseRoot = root
        atVolumes = false
        query = ""
        ui = ui.copy(dir = root)
        openCategory(c)
    }

    /** Jumps straight to a folder on primary storage. */
    fun openAt(dir: File) {
        browseRoot = root
        atVolumes = false
        query = ""
        open(dir)
    }

    // ---- navigation ---------------------------------------------------------------------

    fun open(dir: File) {
        atVolumes = false
        ui = ui.copy(dir = dir, category = null, selected = emptySet())
        query = ""
        load()
    }

    fun openCategory(c: Cat) {
        atVolumes = false
        ui = ui.copy(category = c, selected = emptySet())
        query = ""
        load()
    }

    fun refresh() = load()

    fun handleBack(): Boolean {
        when {
            ui.selected.isNotEmpty() -> clearSelection()
            query.isNotEmpty() -> query = ""
            ui.category != null -> open(ui.dir)
            atVolumes -> return false
            ui.dir.path != browseRoot.path -> ui.dir.parentFile?.let { open(it) } ?: showVolumes()
            else -> showVolumes()
        }
        return true
    }

    fun navigateUp() { handleBack() }

    private fun load() {
        loadJob?.cancel()
        val snap = ui
        val c = eff
        val base = browseRoot
        ui = ui.copy(loading = true, error = null)
        loadJob = viewModelScope.launch {
            var oom = false
            val result: List<FileItem>? = try {
                withContext(Dispatchers.IO) {
                    if (snap.category == null) FileOps.list(snap.dir, c) else FileOps.scan(base, snap.category, c)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                oom = true
                null
            } catch (e: Exception) {
                null
            }
            ui = ui.copy(
                items = result ?: emptyList(),
                loading = false,
                error = when {
                    oom -> "Not enough memory to list this many files. Try a smaller folder."
                    result == null -> "Can't read this folder. Android blocks some system folders (for example Android/data on Android 11+), or file access isn't granted. Use the Android folders option on the Files home screen."
                    else -> null
                }
            )
        }
    }

    // ---- selection ----------------------------------------------------------------------

    fun toggle(path: String) {
        ui = ui.copy(selected = if (path in ui.selected) ui.selected - path else ui.selected + path)
    }

    fun selectOnly(path: String) { ui = ui.copy(selected = setOf(path)) }

    fun clearSelection() { ui = ui.copy(selected = emptySet()) }

    fun selectAll() { ui = ui.copy(selected = ui.items.map { it.path }.toSet()) }

    fun selectedFiles(): List<File> = ui.items.filter { it.path in ui.selected }.map { File(it.path) }

    fun say(msg: String) { ui = ui.copy(message = msg) }

    fun consumeMessage() { ui = ui.copy(message = null) }

    // ---- operations ---------------------------------------------------------------------

    private fun runOp(block: suspend () -> String) {
        viewModelScope.launch {
            ui = ui.copy(loading = true, selected = emptySet())
            val msg = try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                "Operation failed: ${e.message}"
            } catch (e: OutOfMemoryError) {
                "Operation failed: out of memory"
            }
            ui = ui.copy(message = msg)
            load()
        }
    }

    private fun validName(name: String): Boolean =
        name.isNotBlank() && !name.contains('/') && name != "." && name != ".."

    fun copySelected(cut: Boolean) {
        val paths = ui.selected.toList()
        if (paths.isEmpty()) return
        ui = ui.copy(
            clipboard = Clipboard(paths, cut), selected = emptySet(),
            message = "${paths.size} item(s) ${if (cut) "cut" else "copied"} - open a folder and tap Paste"
        )
    }

    fun cancelClipboard() { ui = ui.copy(clipboard = null) }

    fun paste() {
        val cb = ui.clipboard ?: return
        if (ui.category != null) { say("Open a folder to paste into"); return }
        val dest = ui.dir
        val srcs = cb.paths.map { File(it) }
        val app = getApplication<Application>()
        if (cb.cut) ui = ui.copy(clipboard = null)
        runOp {
            val old = if (cb.cut) FileOps.mediaPaths(srcs) else emptyList()
            val r = FileOps.paste(srcs, dest, cb.cut)
            FileOps.rescan(app, old + FileOps.mediaPaths(r.created))
            (if (cb.cut) "Moved " else "Copied ") + "${r.ok} item(s)" + if (r.fail > 0) ", ${r.fail} failed" else ""
        }
    }

    fun deleteSelected() {
        val files = selectedFiles()
        if (files.isEmpty()) return
        val app = getApplication<Application>()
        val useTrash = cfg.useTrash
        runOp {
            if (useTrash) {
                val (ok, fail) = trash.moveToTrash(files)
                "Moved $ok item(s) to Recycle Bin" + if (fail > 0) ", $fail failed" else ""
            } else {
                val paths = FileOps.mediaPaths(files)
                val (ok, fail) = FileOps.delete(files)
                FileOps.rescan(app, paths)
                "Deleted $ok item(s) permanently" + if (fail > 0) ", $fail failed" else ""
            }
        }
    }

    fun rename(path: String, newName: String) {
        if (!validName(newName)) { say("Invalid name"); return }
        val app = getApplication<Application>()
        runOp {
            val f = File(path)
            val old = FileOps.mediaPaths(listOf(f))
            val err = FileOps.rename(f, newName)
            if (err == null) {
                FileOps.rescan(app, old + FileOps.mediaPaths(listOf(File(f.parentFile, newName))))
                "Renamed to \"$newName\""
            } else err
        }
    }

    fun createFolder(name: String) {
        if (!validName(name)) { say("Invalid name"); return }
        val dir = ui.dir
        runOp {
            val t = File(dir, name)
            when {
                t.exists() -> "\"$name\" already exists"
                t.mkdirs() -> "Folder created"
                else -> "Could not create folder (access denied?)"
            }
        }
    }

    fun createTextFile(name: String, content: String) {
        if (!validName(name)) { say("Invalid name"); return }
        val fileName = if (name.contains('.')) name else "$name.txt"
        val dir = ui.dir
        val app = getApplication<Application>()
        runOp {
            val t = File(dir, fileName)
            if (t.exists()) "\"$fileName\" already exists" else {
                t.writeText(content)
                FileOps.rescan(app, listOf(t.path))
                "File created"
            }
        }
    }

    fun toggleFavorites() {
        val paths = ui.selected.toList()
        if (paths.isEmpty()) return
        viewModelScope.launch { repo.toggleFavorites(paths) }
        ui = ui.copy(selected = emptySet(), message = "Favourites updated")
    }

    fun recordOpened(path: String) {
        viewModelScope.launch { repo.addRecent(path) }
    }

    fun extractZip(path: String) {
        val zip = File(path)
        val parent = zip.parentFile ?: return
        val app = getApplication<Application>()
        runOp {
            val dest = FileOps.uniqueTarget(parent, zip.nameWithoutExtension)
            val r = ZipUtil.extract(zip, dest) {}
            if (r.error == null) {
                FileOps.rescan(app, FileOps.mediaPaths(listOf(dest)))
                "Extracted ${r.count} item(s) to \"${dest.name}\""
            } else "Extract failed: ${r.error}"
        }
    }

    fun compressSelected(name: String) {
        val sources = selectedFiles()
        if (sources.isEmpty()) return
        if (!validName(name)) { say("Invalid name"); return }
        val dir = if (ui.category == null) ui.dir else File(root, "Download")
        val app = getApplication<Application>()
        runOp {
            dir.mkdirs()
            val out = FileOps.uniqueTarget(dir, if (name.endsWith(".zip", true)) name else "$name.zip")
            val r = ZipUtil.compress(sources, out) {}
            if (r.error == null) {
                FileOps.rescan(app, listOf(out.path))
                "Created \"${out.name}\" (${r.count} file(s))"
            } else "Compress failed: ${r.error}"
        }
    }
}
