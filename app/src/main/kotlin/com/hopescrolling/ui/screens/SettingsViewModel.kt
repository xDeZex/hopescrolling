package com.hopescrolling.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hopescrolling.data.feed.Feed
import com.hopescrolling.data.feed.FeedRepository
import com.hopescrolling.data.update.AppUpdateRepository
import com.hopescrolling.data.update.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class SettingsUiState(
    val feeds: List<Feed> = emptyList(),
    val updateState: UpdateState = UpdateState.Loading,
    val isDownloading: Boolean = false,
)

class SettingsViewModel(
    private val repository: FeedRepository,
    private val appUpdateRepository: AppUpdateRepository,
) : ViewModel() {
    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Loading)
    private val _isDownloading = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.getAll(),
        _updateState,
        _isDownloading,
    ) { feeds, updateState, isDownloading ->
        SettingsUiState(
            feeds = feeds,
            updateState = updateState,
            isDownloading = isDownloading,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    init {
        viewModelScope.launch {
            _updateState.value = appUpdateRepository.getUpdateState()
        }
    }

    fun startDownload() {
        _isDownloading.value = true
    }

    fun addFeed(url: String) {
        viewModelScope.launch {
            val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val name = runCatching { java.net.URI(normalizedUrl).host }.getOrNull() ?: url
            repository.add(Feed(id = UUID.randomUUID().toString(), name = name, url = normalizedUrl))
        }
    }

    fun deleteFeed(id: String) {
        viewModelScope.launch { repository.remove(id) }
    }

    fun renameFeed(id: String, newName: String) {
        val current = uiState.value.feeds.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { repository.update(current.copy(name = newName)) }
    }
}
