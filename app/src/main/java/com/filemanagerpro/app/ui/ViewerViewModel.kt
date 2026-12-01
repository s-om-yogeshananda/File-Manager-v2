package com.filemanagerpro.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class ViewerViewModel : ViewModel() {
    var playlist by mutableStateOf<List<String>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set

    fun open(list: List<String>, i: Int) {
        playlist = list
        index = i.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    }
}
