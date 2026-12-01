package com.filemanagerpro.app.data

import java.io.File

enum class FileKind { FOLDER, IMAGE, VIDEO, AUDIO, DOCUMENT, APK, ARCHIVE, OTHER }

/** Virtual categories that are filled by scanning storage (or favourites). */
enum class Cat(val title: String, val kind: FileKind?) {
    IMAGES("Images", FileKind.IMAGE),
    VIDEOS("Videos", FileKind.VIDEO),
    AUDIO("Audio", FileKind.AUDIO),
    DOCUMENTS("Documents", FileKind.DOCUMENT),
    APK("APK Files", FileKind.APK),
    ZIP("ZIP Archives", FileKind.ARCHIVE),
    OTHER("Other Files", FileKind.OTHER),
    RECENT("Recent Files", null),
    LARGE("Large Files", null),
    FAVORITES("Favourites", null)
}

data class FileItem(
    val path: String,
    val name: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
    val childCount: Int,
    val kind: FileKind,
    val ext: String
)

data class Clipboard(val paths: List<String>, val cut: Boolean)

data class FilesUiState(
    val dir: File,
    val category: Cat? = null,
    val items: List<FileItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val selected: Set<String> = emptySet(),
    val clipboard: Clipboard? = null,
    val message: String? = null
)
