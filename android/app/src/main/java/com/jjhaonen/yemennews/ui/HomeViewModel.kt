package com.jjhaonen.yemennews.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jjhaonen.yemennews.data.FeedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SyncState(val loading: Boolean = false, val failed: Boolean = false, val lastSync: Long = 0L)

class HomeViewModel(private val repository: FeedRepository) : ViewModel() {
    val articles = repository.articles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val stats = repository.stats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sync = MutableStateFlow(SyncState(lastSync = repository.lastSync))
    val sync = _sync.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_sync.value.loading) return
        _sync.value = _sync.value.copy(loading = true)
        viewModelScope.launch {
            val ok = repository.refresh()
            _sync.value = SyncState(failed = !ok, lastSync = repository.lastSync)
        }
    }
}
