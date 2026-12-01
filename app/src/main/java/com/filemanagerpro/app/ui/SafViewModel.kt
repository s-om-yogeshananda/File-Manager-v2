package com.filemanagerpro.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DocItem(val docId: String, val name: String, val mime: String, val size: Long, val modified: Long) {
    val isDir: Boolean get() = mime == DocumentsContract.Document.MIME_TYPE_DIR
}

/**
 * Browses folders the user granted through Android's folder picker (Storage Access Framework).
 * This is the only legitimate way for a normal app to reach Android/data and Android/obb on Android 11+.
 */
class SafViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)

    var trees by mutableStateOf<Set<String>>(emptySet())
        private set
    var tree by mutableStateOf<Uri?>(null)
        private set
    var stack by mutableStateOf<List<String>>(emptyList())
        private set
    var items by mutableStateOf<List<DocItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)

    init {
        viewModelScope.launch { repo.settings.collect { trees = it.safTrees } }
    }

    fun addTree(uri: Uri) {
        try {
            app.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) {
            message = "Could not keep access to this folder: ${e.message}"
        }
        viewModelScope.launch { repo.addSafTree(uri.toString()) }
        openTree(uri)
    }

    fun removeTree(uriString: String) {
        try {
            app.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        viewModelScope.launch { repo.removeSafTree(uriString) }
    }

    fun openTree(uri: Uri) {
        tree = uri
        stack = listOf(DocumentsContract.getTreeDocumentId(uri))
        reload()
    }

    fun enter(item: DocItem) {
        stack = stack + item.docId
        reload()
    }

    /** Goes up one folder, or back to the list of granted folders. Returns false when already at the list. */
    fun up(): Boolean {
        if (tree == null) return false
        if (stack.size > 1) {
            stack = stack.dropLast(1)
            reload()
        } else {
            tree = null
            items = emptyList()
        }
        return true
    }

    fun docUri(docId: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree!!, docId)

    fun reload() {
        val t = tree ?: return
        val parent = stack.lastOrNull() ?: return
        loading = true
        viewModelScope.launch {
            items = withContext(Dispatchers.IO) {
                try { queryChildren(t, parent) } catch (e: Exception) { emptyList() }
            }
            loading = false
        }
    }

    private fun queryChildren(t: Uri, parentId: String): List<DocItem> {
        val out = ArrayList<DocItem>()
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(t, parentId)
        app.contentResolver.query(
            uri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ), null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                out.add(
                    DocItem(
                        c.getString(0), c.getString(1) ?: "", c.getString(2) ?: "",
                        if (c.isNull(3)) 0L else c.getLong(3), if (c.isNull(4)) 0L else c.getLong(4)
                    )
                )
            }
        }
        return out.sortedWith(compareBy<DocItem> { !it.isDir }.thenBy { it.name.lowercase() })
    }

    // ---- operations ---------------------------------------------------------------------

    @Suppress("DEPRECATION")
    fun copyToStorage(item: DocItem) {
        val t = tree ?: return
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    val destRoot = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AndroidCopy")
                    destRoot.mkdirs()
                    val target = FileOps.uniqueTarget(destRoot, item.name)
                    val n = copyDoc(t, item, target)
                    FileOps.rescan(app, FileOps.mediaPaths(listOf(target)))
                    "Copied $n file(s) to Download/AndroidCopy/${target.name}"
                } catch (e: Exception) {
                    "Copy failed: ${e.message}"
                }
            }
            message = msg
        }
    }

    private fun copyDoc(t: Uri, item: DocItem, target: File): Int {
        if (item.isDir) {
            target.mkdirs()
            var n = 0
            queryChildren(t, item.docId).forEach { n += copyDoc(t, it, File(target, it.name)) }
            return n
        }
        val uri = DocumentsContract.buildDocumentUriUsingTree(t, item.docId)
        app.contentResolver.openInputStream(uri)?.use { ins -> target.outputStream().use { ins.copyTo(it) } }
        return 1
    }

    fun delete(item: DocItem) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try { DocumentsContract.deleteDocument(app.contentResolver, docUri(item.docId)) } catch (e: Exception) { false }
            }
            message = if (ok) "Deleted ${item.name}" else "Could not delete ${item.name}"
            reload()
        }
    }

    fun rename(item: DocItem, newName: String) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try { DocumentsContract.renameDocument(app.contentResolver, docUri(item.docId), newName) != null } catch (e: Exception) { false }
            }
            message = if (ok) "Renamed" else "Could not rename"
            reload()
        }
    }

    /** Copies a file from normal storage into the folder currently open here (for example OBB files). */
    fun importFile(file: File) {
        val t = tree ?: return
        val parentId = stack.lastOrNull() ?: return
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    val parentUri = DocumentsContract.buildDocumentUriUsingTree(t, parentId)
                    val ext = file.extension.lowercase()
                    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
                    val doc = DocumentsContract.createDocument(app.contentResolver, parentUri, mime, file.name)
                        ?: return@withContext "Could not create the file here"
                    app.contentResolver.openOutputStream(doc)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    "Added ${file.name}"
                } catch (e: Exception) {
                    "Add failed: ${e.message}"
                }
            }
            message = msg
            reload()
        }
    }
}
