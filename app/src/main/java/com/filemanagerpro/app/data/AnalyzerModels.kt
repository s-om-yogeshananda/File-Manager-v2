package com.filemanagerpro.app.data

data class FolderStat(val path: String, val size: Long, val fileCount: Int, val hidden: Boolean = false)

/** Files with identical content. [files] is sorted oldest first. */
data class DupGroup(val size: Long, val files: List<IndexedFile>) {
    val wasted: Long get() = size * (files.size - 1)
}

data class ApkInfo(
    val path: String,
    val size: Long,
    val modified: Long,
    val label: String,
    val pkg: String?,
    val versionName: String?,
    val status: String,
    /** True when the same or a newer version of this app is already installed. */
    val unused: Boolean
)

data class AnalysisResult(
    val scannedAt: Long,
    val fileCount: Int,
    val totalBytes: Long,
    val catBytes: Map<FileKind, Long>,
    val catCounts: Map<FileKind, Int>,
    val largestFiles: List<IndexedFile>,
    val largestFolders: List<FolderStat>,
    val emptyFolders: List<String>,
    val oldDownloads: List<IndexedFile>,
    val largeVideos: List<IndexedFile>,
    val unusedApks: List<ApkInfo>,
    val dupGroups: List<DupGroup>,
    val junk: List<IndexedFile> = emptyList()
) {
    fun withoutPaths(paths: Set<String>): AnalysisResult = copy(
        largestFiles = largestFiles.filter { it.path !in paths },
        emptyFolders = emptyFolders.filter { it !in paths },
        oldDownloads = oldDownloads.filter { it.path !in paths },
        largeVideos = largeVideos.filter { it.path !in paths },
        unusedApks = unusedApks.filter { it.path !in paths },
        junk = junk.filter { it.path !in paths },
        dupGroups = dupGroups.mapNotNull { g ->
            val left = g.files.filter { it.path !in paths }
            if (left.size >= 2) DupGroup(g.size, left) else null
        }
    )
}

data class AppInfoItem(
    val label: String,
    val pkg: String,
    val version: String,
    val installTime: Long,
    val category: String,
    val isSystem: Boolean,
    val launchable: Boolean,
    val appBytes: Long? = null,
    /** User data without cache. */
    val dataBytes: Long? = null,
    val cacheBytes: Long? = null
) {
    val total: Long? get() = if (appBytes == null) null else appBytes + (dataBytes ?: 0L) + (cacheBytes ?: 0L)
}
