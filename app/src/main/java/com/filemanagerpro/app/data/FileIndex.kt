package com.filemanagerpro.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class IndexedFile(
    val path: String,
    val name: String,
    val lower: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
    val kind: FileKind,
    val ext: String
)

enum class SFilter(val label: String) {
    ALL("All"), IMAGES("Images"), VIDEOS("Videos"), AUDIO("Audio"), DOCS("Documents"),
    APK("APK"), ZIP("ZIP"), FOLDERS("Folders"), RECENT("Recent"), APPS("Apps")
}

/** In-memory index of shared storage so search is instant. Built in the background. */
object FileIndex {
    data class State(val building: Boolean = false, val count: Int = 0, val builtAt: Long = 0L)

    private const val MAX_ENTRIES = 250_000
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    @Volatile
    var entries: List<IndexedFile> = emptyList()
        private set

    private val mutex = Mutex()

    suspend fun build(root: File, showHidden: Boolean) = mutex.withLock {
        withContext(Dispatchers.IO) {
            _state.value = _state.value.copy(building = true, count = 0)
            try {
                val list = ArrayList<IndexedFile>()
                val walk = root.walkTopDown().onEnter { d ->
                    d == root || ((showHidden || !d.name.startsWith(".")) &&
                        !(d.parentFile == root && d.name == "Android"))
                }
                var n = 0
                for (f in walk) {
                    if (f == root) continue
                    if (++n % 256 == 0) {
                        currentCoroutineContext().ensureActive()
                        _state.value = _state.value.copy(count = list.size)
                    }
                    if (!showHidden && f.name.startsWith(".")) continue
                    if (list.size >= MAX_ENTRIES) break
                    val dir = f.isDirectory
                    list.add(
                        IndexedFile(
                            path = f.path, name = f.name, lower = f.name.lowercase(), isDir = dir,
                            size = if (dir) 0L else f.length(), modified = f.lastModified(),
                            kind = if (dir) FileKind.FOLDER else FileOps.kindOf(f.name),
                            ext = if (dir) "" else FileOps.extOf(f.name)
                        )
                    )
                }
                entries = list
                _state.value = State(false, list.size, System.currentTimeMillis())
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (_state.value.building) _state.value = _state.value.copy(building = false)
            }
        }
    }
}

/**
 * Query syntax: plain words match the file name; ".pdf" or "ext:pdf" filters by extension;
 * "type:image|video|audio|doc|apk|zip|folder" filters by type; "in:download" filters by folder name.
 */
object FileSearch {
    private const val MAX_RESULTS = 300
    private const val RECENT_MS = 7L * 24 * 60 * 60 * 1000

    private fun kindFromWord(w: String): FileKind? = when (w) {
        "image", "images", "photo", "photos" -> FileKind.IMAGE
        "video", "videos" -> FileKind.VIDEO
        "audio", "music", "song", "songs" -> FileKind.AUDIO
        "doc", "docs", "document", "documents" -> FileKind.DOCUMENT
        "apk", "apks" -> FileKind.APK
        "zip", "archive", "archives" -> FileKind.ARCHIVE
        "folder", "folders", "dir" -> FileKind.FOLDER
        else -> null
    }

    private fun chipKind(f: SFilter): FileKind? = when (f) {
        SFilter.IMAGES -> FileKind.IMAGE
        SFilter.VIDEOS -> FileKind.VIDEO
        SFilter.AUDIO -> FileKind.AUDIO
        SFilter.DOCS -> FileKind.DOCUMENT
        SFilter.APK -> FileKind.APK
        SFilter.ZIP -> FileKind.ARCHIVE
        SFilter.FOLDERS -> FileKind.FOLDER
        else -> null
    }

    fun search(entries: List<IndexedFile>, raw: String, filter: SFilter): List<IndexedFile> {
        if (filter == SFilter.APPS) return emptyList()
        val terms = ArrayList<String>()
        val exts = HashSet<String>()
        val kinds = HashSet<FileKind>()
        var folder: String? = null
        for (tok in raw.lowercase().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }) {
            when {
                tok.startsWith("ext:") -> tok.removePrefix("ext:").trimStart('.').takeIf { it.isNotEmpty() }?.let { exts.add(it) }
                tok.startsWith("type:") -> kindFromWord(tok.removePrefix("type:"))?.let { kinds.add(it) }
                tok.startsWith("in:") -> tok.removePrefix("in:").takeIf { it.isNotEmpty() }?.let { folder = it }
                tok.length > 1 && tok.startsWith(".") && !tok.substring(1).contains('.') -> exts.add(tok.substring(1))
                else -> terms.add(tok)
            }
        }
        val chip = chipKind(filter)
        val recentOnly = filter == SFilter.RECENT
        if (terms.isEmpty() && exts.isEmpty() && kinds.isEmpty() && folder == null && chip == null && !recentOnly) {
            return emptyList()
        }
        val cutoff = System.currentTimeMillis() - RECENT_MS
        val folderLower = folder
        val out = ArrayList<IndexedFile>()
        for (e in entries) {
            if (chip != null && e.kind != chip) continue
            if (kinds.isNotEmpty() && e.kind !in kinds) continue
            if (recentOnly && (e.isDir || e.modified < cutoff)) continue
            if (exts.isNotEmpty() && e.ext !in exts) continue
            if (terms.isNotEmpty() && !terms.all { e.lower.contains(it) }) continue
            if (folderLower != null && !e.path.lowercase().contains("/$folderLower/") &&
                !(e.isDir && e.lower == folderLower)
            ) continue
            out.add(e)
        }
        val t0 = terms.firstOrNull()
        val sorted = if (recentOnly || t0 == null) {
            out.sortedByDescending { it.modified }
        } else {
            out.sortedWith(
                compareBy<IndexedFile> { if (it.lower == t0) 0 else if (it.lower.startsWith(t0)) 1 else 2 }
                    .thenBy { it.lower }
            )
        }
        return sorted.take(MAX_RESULTS)
    }
}
