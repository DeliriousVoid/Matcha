package com.deliriousvoid.openvkmatcha.ui.screens.messages

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.data.repository.MessagesRepository
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.TopBarState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JoinChatUiState(
    val isLoading: Boolean = true,
    val joinedPeerId: Int? = null,
    val error: String? = null
)

class JoinChatViewModel(
    private val messagesRepository: MessagesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(JoinChatUiState())
    val uiState: StateFlow<JoinChatUiState> = _uiState.asStateFlow()

    fun joinChat(link: String) {
        if (link.isBlank()) {
            _uiState.update { it.copy(isLoading = false, error = "Пустая ссылка") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, joinedPeerId = null) }
            messagesRepository.joinChatByInviteLink(link)
                .onSuccess { peerId ->
                    _uiState.update { it.copy(isLoading = false, joinedPeerId = peerId) }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = exception.message ?: "Не удалось вступить в беседу"
                        )
                    }
                }
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = OpenVKMatchaApp.instance
                return JoinChatViewModel(app.messagesRepository) as T
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinChatScreen(
    link: String,
    onBack: () -> Unit,
    onChatJoined: (Int) -> Unit,
    viewModel: JoinChatViewModel = viewModel(factory = JoinChatViewModel.factory())
) {
    val state by viewModel.uiState.collectAsState()

    DisposableEffect(Unit) {
        AppEvents.setTopBarState(TopBarState(tag = "join_chat", title = "Присоединение к беседе"))
        onDispose {
            if (AppEvents.topBarState.value?.tag == "join_chat") {
                AppEvents.setTopBarState(null)
            }
        }
    }

    LaunchedEffect(link) {
        viewModel.joinChat(link)
    }

    LaunchedEffect(state.joinedPeerId) {
        state.joinedPeerId?.let { peerId ->
            if (peerId != 0) {
                onChatJoined(peerId)
            }
        }
    }

    Scaffold { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = matchaStringResource(R.string.joining_chat),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                state.error != null -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.GroupAdd,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = matchaStringResource(R.string.join_chat_error),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.error ?: "",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(onClick = onBack) {
                                    Text(matchaStringResource(R.string.cancel))
                                }
                                Button(onClick = { viewModel.joinChat(link) }) {
                                    Text(matchaStringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
