package com.jjhaonen.yemennews.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jjhaonen.yemennews.data.FeedRepository
import com.jjhaonen.yemennews.data.Settings
import com.jjhaonen.yemennews.data.SettingsStore
import com.jjhaonen.yemennews.data.Update
import com.jjhaonen.yemennews.domain.Article
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SyncState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val feedUpdatedAt: Long = 0L,
    val checkedAt: Long = 0L,
)

class NewsViewModel(private val repository: FeedRepository, private val store: SettingsStore) : ViewModel() {
    val articles = repository.articles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites = repository.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val stats = repository.stats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings = store.settings

    private val _sync = MutableStateFlow(SyncState(feedUpdatedAt = repository.feedUpdatedAt, checkedAt = repository.checkedAt))
    val sync = _sync.asStateFlow()

    private val _update = MutableStateFlow<Update?>(null)
    val update = _update.asStateFlow()

    init {
        viewModelScope.launch { _update.value = repository.newerVersion() }
        refresh()
    }

    fun refresh() {
        if (_sync.value.loading) return
        _sync.value = _sync.value.copy(loading = true)
        viewModelScope.launch {
            val ok = repository.refresh()
            _sync.value = SyncState(failed = !ok, feedUpdatedAt = repository.feedUpdatedAt, checkedAt = repository.checkedAt)
        }
    }

    fun setFavorite(article: Article, saved: Boolean) {
        viewModelScope.launch { repository.setFavorite(article, saved) }
    }

    fun updateSettings(change: (Settings) -> Settings) = store.update(change)
}
