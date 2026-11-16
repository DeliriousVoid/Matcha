package com.deliriousvoid.openvkmatcha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.data.model.UserProfile
import com.deliriousvoid.openvkmatcha.data.repository.ProfileRepository
import com.deliriousvoid.openvkmatcha.util.AppEvents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LikersUiState(
    val users: List<UserProfile> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = true,
    val error: String? = null
)

class LikersViewModel(
    private val profileRepository: ProfileRepository,
    private val type: String,
    private val ownerId: Int,
    private val itemId: Int,
    initialCount: Int = 0
) : ViewModel() {
    private val _uiState = MutableStateFlow(LikersUiState(isLoading = true, totalCount = initialCount))
    val uiState: StateFlow<LikersUiState> = _uiState.asStateFlow()
    private val pageSize = 50

    init {
        loadLikers(isRefresh = true)
        viewModelScope.launch {
            AppEvents.accountChanged.collect {
                _uiState.update { LikersUiState(isLoading = true, totalCount = initialCount) }
                loadLikers(isRefresh = true)
            }
        }
    }

    fun loadLikers(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) {
                _uiState.update { it.copy(isLoading = true, error = null, canLoadMore = true) }
            } else {
                _uiState.update { it.copy(isLoadingMore = true, error = null) }
            }

            val offset = if (isRefresh) 0 else _uiState.value.users.size
            val result = profileRepository.getLikers(
                type = type,
                ownerId = ownerId,
                itemId = itemId,
                offset = offset,
                count = pageSize
            )

            result.onSuccess { (users, count) ->
                _uiState.update { state ->
                    val newList = if (isRefresh) users else (state.users + users)
                    state.copy(
                        users = newList,
                        totalCount = if (count > 0) count else newList.size,
                        isLoading = false,
                        isLoadingMore = false,
                        canLoadMore = users.size >= pageSize && newList.size < count
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, isLoadingMore = false, error = err.message) }
            }
        }
    }

    fun loadMore() {
        if (_uiState.value.isLoading || _uiState.value.isLoadingMore || !_uiState.value.canLoadMore) return
        loadLikers(isRefresh = false)
    }

    companion object {
        fun factory(type: String, ownerId: Int, itemId: Int, count: Int = 0): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = OpenVKMatchaApp.instance
                return LikersViewModel(app.profileRepository, type, ownerId, itemId, count) as T
            }
        }
    }
}
