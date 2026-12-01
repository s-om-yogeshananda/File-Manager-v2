package com.filemanagerpro.app.data

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.file.Files
import java.util.PriorityQueue

object ApkInspector {
    @Suppress("DEPRECATION")
    fun inspect(ctx: Context, f: File): ApkInfo {
        val pm = ctx.packageManager
        val info = try { pm.getPackageArchiveInfo(f.path, 0) } catch (e: Exception) { null }
            ?: return ApkInfo(f.path, f.length(), f.lastModified(), f.name, null, null, "Unreadable or incomplete", false)
        val ai = info.applicationInfo
        ai?.sourceDir = f.path
        ai?.publicSourceDir = f.path
        val label = try { ai?.loadLabel(pm)?.toString() } catch (e: Exception) { null } ?: f.name
        val pkg = info.packageName
        val apkVer = PackageInfoCompat.getLongVersionCode(info)
        val installed = try {
            pm.getPackageInfo(pkg, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        val (status, unused) = if (installed == null) {
            "Not installed" to false
        } else {
            val iv = PackageInfoCompat.getLongVersionCode(installed)
            when {
                iv > apkVer -> "Newer version installed" to true
                iv == apkVer -> "Already installed" to true
                else -> "Update available" to false
            }
        }
        return ApkInfo(f.path, f.length(), f.lastModified(), label, pkg, info.versionName, status, unused)
    }
}

/** One pass over shared storage that gathers everything the Storage Analyzer shows. */
class StorageScanner(
    private val ctx: Context,
    private val root: File,
    private val showHidden: Boolean,
    private val onProgress: (count: Int, phase: String) -> Unit
) {
    private companion object {
        const val DUP_MIN = 20L * 1024
        const val DUP_MAX = 500L * 1024 * 1024
        const val OLD_DAYS_MS = 30L * 24 * 60 * 60 * 1000
        const val TOP_FILES = 100
    }

    private val catBytes = HashMap<FileKind, Long>()
    private val catCounts = HashMap<FileKind, Int>()
    private val largest = PriorityQueue<IndexedFile>(compareBy<IndexedFile> { it.size })
    private val dirs = ArrayList<FolderStat>()
    private val sizeMap = HashMap<Long, ArrayList<String>>()
    private val oldDownloads = ArrayList<IndexedFile>()
    private val largeVideos = ArrayList<IndexedFile>()
    private val apkFiles = ArrayList<File>()
    private val junk = ArrayList<IndexedFile>()
    private val junkExt = setOf("tmp", "temp", "log", "bak", "old", "cache", "dmp", "thumb", "thumbdata3", "crdownload", "part")
    private var count = 0
    private var total = 0L
    private val downloadsPrefix = File(root, "Download").path + File.separator
    private val oldCutoff = System.currentTimeMillis() - OLD_DAYS_MS

    private fun File.toIndexed(len: Long = length()) = IndexedFile(
        path = path, name = name, lower = name.lowercase(), isDir = false, size = len,
        modified = lastModified(), kind = FileOps.kindOf(name), ext = FileOps.extOf(name)
    )

    private suspend fun walk(dir: File, depth: Int, hidden: Boolean): Pair<Long, Int> {
        currentCoroutineContext().ensureActive()
        val children = dir.listFiles() ?: return 0L to 0
        var size = 0L
        var files = 0
        for (c in children) {
            if (c.isDirectory) {
                if (depth == 0 && c.name == "Android") continue
                if (Files.isSymbolicLink(c.toPath())) continue
                val h = hidden || c.name.startsWith(".")
                val (s, n) = walk(c, depth + 1, h)
                dirs.add(FolderStat(c.path, s, n, h))
                size += s
                files += n
            } else {
                val len = c.length()
                size += len
                files++
                total += len
                val kind = FileOps.kindOf(c.name)
                catBytes[kind] = (catBytes[kind] ?: 0L) + len
                catCounts[kind] = (catCounts[kind] ?: 0) + 1
                if (++count % 500 == 0) onProgress(count, "Scanning files")
                if (len > 0 && (FileOps.extOf(c.name) in junkExt || dir.name == ".thumbnails" || dir.name == ".cache")) junk.add(c.toIndexed(len))
                if (!showHidden && (hidden || c.name.startsWith("."))) continue

                if (largest.size < TOP_FILES || len > (largest.peek()?.size ?: 0L)) {
                    largest.add(c.toIndexed(len))
                    if (largest.size > TOP_FILES) largest.poll()
                }
                if (len in DUP_MIN..DUP_MAX) sizeMap.getOrPut(len) { ArrayList() }.add(c.path)
                if (kind == FileKind.VIDEO && len >= FileOps.LARGE_BYTES) largeVideos.add(c.toIndexed(len))
                if (c.path.startsWith(downloadsPrefix) && c.lastModified() < oldCutoff) oldDownloads.add(c.toIndexed(len))
                if (kind == FileKind.APK) apkFiles.add(c)
            }
        }
        return size to files
    }

    suspend fun run(): AnalysisResult {
        walk(root, 0, false)

        onProgress(count, "Looking for duplicates")
        val groups = ArrayList<DupGroup>()
        for ((size, paths) in sizeMap) {
            if (paths.size < 2) continue
            currentCoroutineContext().ensureActive()
            for ((q, qp) in paths.groupBy { Hashing.quick(File(it)) }) {
                if (q == null || qp.size < 2) continue
                for ((h, fp) in qp.groupBy { Hashing.digest(File(it), "SHA-256") }) {
                    if (h == null || fp.size < 2) continue
                    groups.add(DupGroup(size, fp.map { File(it).toIndexed(size) }.sortedBy { it.modified }))
                }
            }
        }

        onProgress(count, "Checking APK files")
        val unused = apkFiles.map { ApkInspector.inspect(ctx, it) }.filter { it.unused }

        val emptySet = dirs.filter { it.fileCount == 0 && (showHidden || !it.hidden) }.map { it.path }.toSet()
        val emptyTop = emptySet.filter { p -> File(p).parent.let { it == null || it !in emptySet } }.sorted()

        return AnalysisResult(
            scannedAt = System.currentTimeMillis(),
            fileCount = count,
            totalBytes = total,
            catBytes = catBytes,
            catCounts = catCounts,
            largestFiles = largest.sortedByDescending { it.size },
            largestFolders = dirs.filter { showHidden || !it.hidden }.sortedByDescending { it.size }.take(30),
            emptyFolders = emptyTop,
            oldDownloads = oldDownloads.sortedByDescending { it.size },
            largeVideos = largeVideos.sortedByDescending { it.size },
            unusedApks = unused.sortedByDescending { it.size },
            dupGroups = groups.sortedByDescending { it.wasted }.take(100),
            junk = junk.sortedByDescending { it.size }.take(500)
        )
    }
}
