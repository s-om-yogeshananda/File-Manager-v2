package com.filemanagerpro.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.filemanagerpro.app.data.TrashEntry
import com.filemanagerpro.app.data.TrashRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrashViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TrashRepository(app)

    val entries: StateFlow<List<TrashEntry>> =
        repo.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var message by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    private fun launchOp(block: suspend () -> String) {
        viewModelScope.launch {
            busy = true
            message = try { block() } catch (e: Exception) { "Failed: ${e.message}" }
            busy = false
        }
    }

    fun restore(e: TrashEntry) = launchOp { repo.restore(e) }
    fun deleteForever(e: TrashEntry) = launchOp { repo.deleteForever(e); "Deleted permanently" }
    fun emptyAll() = launchOp { repo.emptyAll(); "Recycle Bin emptied" }
    fun consume() { message = null }
}
