package com.filemanagerpro.app.ui

import android.app.Application
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.FileIndex
import com.filemanagerpro.app.data.FileSearch
import com.filemanagerpro.app.data.IndexedFile
import com.filemanagerpro.app.data.SFilter
import com.filemanagerpro.app.data.SettingsRepository
import com.filemanagerpro.app.util.Access
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AppEntry(val label: String, val pkg: String)

class SearchViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)

    @Suppress("DEPRECATION")
    private val root: File = Environment.getExternalStorageDirectory()

    var query by mutableStateOf("")
        private set
    var filter by mutableStateOf(SFilter.ALL)
        private set
    var files by mutableStateOf<List<IndexedFile>>(emptyList())
        private set
    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set

    private var allApps: List<AppEntry> = emptyList()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            allApps = withContext(Dispatchers.IO) { loadApps() }
            run()
        }
    }

    @Suppress("DEPRECATION")
    private fun loadApps(): List<AppEntry> {
        val pm = getApplication<Application>().packageManager
        return try {
            pm.getInstalledApplications(0)
                .map { AppEntry(it.loadLabel(pm).toString(), it.packageName) }
                .sortedBy { it.label.lowercase() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun ensureIndex(force: Boolean = false) {
        if (!Access.hasStorage(getApplication())) return
        val st = FileIndex.state.value
        if (st.building) return
        val stale = System.currentTimeMillis() - st.builtAt > 5 * 60 * 1000
        if (!force && st.builtAt != 0L && !stale) return
        viewModelScope.launch {
            val hidden = repo.settings.first().showHidden
            FileIndex.build(root, hidden)
            run()
        }
    }

    fun onQuery(q: String) { query = q; run() }

    fun onFilter(f: SFilter) { filter = f; run() }

    private fun run() {
        job?.cancel()
        val q = query
        val f = filter
        job = viewModelScope.launch {
            delay(120)
            val result = withContext(Dispatchers.Default) {
                val fs = FileSearch.search(FileIndex.entries, q, f)
                val ap = if (f == SFilter.ALL || f == SFilter.APPS) matchApps(q) else emptyList()
                fs to ap
            }
            files = result.first
            apps = result.second
        }
    }

    private fun matchApps(raw: String): List<AppEntry> {
        val terms = raw.lowercase().trim().split(Regex("\\s+"))
            .filter { it.isNotEmpty() && !it.contains(':') && !it.startsWith(".") }
        if (terms.isEmpty()) return emptyList()
        return allApps.filter { a ->
            val l = a.label.lowercase()
            val p = a.pkg.lowercase()
            terms.all { l.contains(it) || p.contains(it) }
        }.take(20)
    }
}
