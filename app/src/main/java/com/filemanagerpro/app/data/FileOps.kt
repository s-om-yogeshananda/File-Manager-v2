package com.filemanagerpro.app.data

import android.content.Context
import android.media.MediaScannerConnection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.util.PriorityQueue

data class PasteResult(val ok: Int, val fail: Int, val created: List<File>)

object FileOps {
    const val LARGE_BYTES = 50L * 1024 * 1024
    private const val RECENT_LIMIT = 100

    private val kindByExt: Map<String, FileKind> = buildMap {
        fun add(kind: FileKind, vararg exts: String) = exts.forEach { put(it, kind) }
        add(FileKind.IMAGE, "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")
        add(FileKind.VIDEO, "mp4", "mkv", "avi", "mov", "3gp", "webm", "flv", "wmv", "m4v", "ts")
        add(FileKind.AUDIO, "mp3", "wav", "flac", "aac", "m4a", "ogg", "opus", "wma", "amr", "mid")
        add(FileKind.DOCUMENT, "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "csv", "epub", "md", "json", "xml", "html")
        add(FileKind.APK, "apk", "xapk", "apks")
        add(FileKind.ARCHIVE, "zip", "rar", "7z", "tar", "gz", "bz2")
    }

    fun extOf(name: String): String {
        val dot = name.lastIndexOf('.')
        return if (dot > 0 && dot < name.length - 1) name.substring(dot + 1).lowercase() else ""
    }

    fun kindOf(name: String): FileKind = kindByExt[extOf(name)] ?: FileKind.OTHER

    fun File.toItem(): FileItem {
        val dir = isDirectory
        return FileItem(
            path = path,
            name = name,
            isDir = dir,
            size = if (dir) 0L else length(),
            modified = lastModified(),
            childCount = if (dir) (list()?.size ?: -1) else -1,
            kind = if (dir) FileKind.FOLDER else kindOf(name),
            ext = if (dir) "" else extOf(name)
        )
    }

    fun comparator(cfg: AppSettings): Comparator<FileItem> {
        val key: Comparator<FileItem> = when (cfg.sortBy) {
            "DATE" -> compareBy<FileItem> { it.modified }
            "SIZE" -> compareBy<FileItem> { it.size }
            "TYPE" -> compareBy<FileItem> { it.ext }.thenBy { it.name.lowercase() }
            else -> compareBy<FileItem> { it.name.lowercase() }
        }
        val k = if (cfg.sortAscending) key else key.reversed()
        return compareBy<FileItem> { !it.isDir }.then(k)
    }

    /** Lists a folder. Returns null when Android does not let us read it. */
    fun list(dir: File, cfg: AppSettings): List<FileItem>? {
        val arr = dir.listFiles() ?: return null
        return arr.asSequence()
            .filter { cfg.showHidden || !it.name.startsWith(".") }
            .map { it.toItem() }
            .sortedWith(comparator(cfg))
            .toList()
    }

    /** Scans shared storage for a category. Skips the Android/ folder (private app data). */
    suspend fun scan(root: File, cat: Cat, cfg: AppSettings): List<FileItem> {
        if (cat == Cat.FAVORITES) {
            return cfg.favorites.map { File(it) }.filter { it.exists() }
                .map { it.toItem() }.sortedWith(comparator(cfg))
        }
        val out = ArrayList<FileItem>()
        val recent = PriorityQueue<Pair<Long, File>>(compareBy<Pair<Long, File>> { it.first })
        val walk = root.walkTopDown().onEnter { d ->
            d == root || ((cfg.showHidden || !d.name.startsWith(".")) &&
                !(d.parentFile == root && d.name == "Android"))
        }
        var n = 0
        for (f in walk) {
            if (++n % 64 == 0) currentCoroutineContext().ensureActive()
            if (!f.isFile) continue
            if (!cfg.showHidden && f.name.startsWith(".")) continue
            when (cat) {
                Cat.RECENT -> {
                    recent.add(f.lastModified() to f)
                    if (recent.size > RECENT_LIMIT) recent.poll()
                }
                Cat.LARGE -> if (f.length() >= LARGE_BYTES) out.add(f.toItem())
                else -> if (kindOf(f.name) == cat.kind) out.add(f.toItem())
            }
        }
        return when (cat) {
            Cat.RECENT -> recent.map { it.second.toItem() }.sortedByDescending { it.modified }
            Cat.LARGE -> out.sortedByDescending { it.size }
            else -> out.sortedWith(comparator(cfg))
        }
    }

    fun uniqueTarget(dir: File, name: String): File {
        var t = File(dir, name)
        if (!t.exists()) return t
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (t.exists()) {
            t = File(dir, "$base ($i)$ext")
            i++
        }
        return t
    }

    fun move(src: File, target: File): Boolean {
        if (src.renameTo(target)) return true
        return try {
            if (src.copyRecursively(target, overwrite = false)) src.deleteRecursively() else false
        } catch (e: Exception) {
            false
        }
    }

    fun paste(srcs: List<File>, destDir: File, cut: Boolean): PasteResult {
        var ok = 0
        var fail = 0
        val created = ArrayList<File>()
        val destCanon = destDir.canonicalPath
        for (s in srcs) {
            try {
                if (!s.exists()) { fail++; continue }
                val srcCanon = s.canonicalPath
                if (s.isDirectory && (destCanon == srcCanon || destCanon.startsWith(srcCanon + File.separator))) {
                    fail++; continue
                }
                if (cut && s.parentFile?.canonicalPath == destCanon) { ok++; continue }
                val target = uniqueTarget(destDir, s.name)
                val success = if (cut) move(s, target) else s.copyRecursively(target, overwrite = false)
                if (success) { ok++; created.add(target) } else fail++
            } catch (e: Exception) {
                fail++
            }
        }
        return PasteResult(ok, fail, created)
    }

    fun delete(files: List<File>): Pair<Int, Int> {
        var ok = 0
        var fail = 0
        for (f in files) {
            val done = try { if (f.isDirectory) f.deleteRecursively() else f.delete() } catch (e: Exception) { false }
            if (done) ok++ else fail++
        }
        return ok to fail
    }

    fun rename(file: File, newName: String): String? {
        val target = File(file.parentFile, newName)
        if (target.exists()) return "\"$newName\" already exists"
        return if (file.renameTo(target)) null else "Could not rename (access denied?)"
    }

    /** Paths of real files under the given files/folders, for media-scanner refresh. */
    fun mediaPaths(files: List<File>): List<String> = files.flatMap { f ->
        if (f.isFile) listOf(f.path)
        else f.walkTopDown().filter { it.isFile }.take(300).map { it.path }.toList()
    }

    fun rescan(ctx: Context, paths: List<String>) {
        if (paths.isEmpty()) return
        MediaScannerConnection.scanFile(ctx.applicationContext, paths.toTypedArray(), null, null)
    }
}
