package com.deliriousvoid.openvkmatcha.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.data.model.LikersTarget
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.viewmodel.LikersViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LikersBottomSheet(
    target: LikersTarget,
    onDismiss: () -> Unit,
    onOpenProfile: (Int) -> Unit,
    viewModel: LikersViewModel = viewModel(
        key = "${target.type}_${target.ownerId}_${target.itemId}",
        factory = LikersViewModel.factory(target.type, target.ownerId, target.itemId, target.count)
    )
) {
    val state by viewModel.uiState.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = Color.Transparent,
    ) {
        ThemedPopupBackground {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.totalCount > 0) {
                            "${matchaStringResource(R.string.title_likers)} (${state.totalCount})"
                        } else {
                            matchaStringResource(R.string.title_likers)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null)
                    }
                }

                // Content
                when {
                    state.isLoading && state.users.isEmpty() -> {
                        LoadingBox(modifier = Modifier.fillMaxWidth().height(250.dp))
                    }
                    state.error != null && state.users.isEmpty() -> {
                        ErrorText(
                            message = state.error!!,
                            modifier = Modifier.fillMaxWidth().height(200.dp),
                            onRetry = { viewModel.loadLikers(isRefresh = true) }
                        )
                    }
                    state.users.isEmpty() -> {
                        EmptyState(
                            message = matchaStringResource(R.string.likers_empty),
                            modifier = Modifier.fillMaxWidth().height(200.dp)
                        )
                    }
                    else -> {
                        val listState = rememberLazyListState()

                        val shouldLoadMore = remember {
                            derivedStateOf {
                                val layoutInfo = listState.layoutInfo
                                val totalItems = layoutInfo.totalItemsCount
                                val lastVisibleItemIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                lastVisibleItemIndex > totalItems - 5 && totalItems > 0
                            }
                        }

                        LaunchedEffect(shouldLoadMore.value) {
                            if (shouldLoadMore.value) {
                                viewModel.loadMore()
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 500.dp)
                        ) {
                            items(state.users, key = { it.id }) { user ->
                                UserListItem(
                                    user = user,
                                    onClick = {
                                        onDismiss()
                                        onOpenProfile(user.id)
                                    }
                                )
                            }

                            if (state.isLoadingMore) {
                                item {
                                    LoadingBox(modifier = Modifier.fillMaxWidth().padding(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
