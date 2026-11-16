package com.deliriousvoid.openvkmatcha.ui.screens.messages

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.deliriousvoid.openvkmatcha.data.model.AttachmentType
import com.deliriousvoid.openvkmatcha.ui.viewmodel.ChatSwipeAction
import com.deliriousvoid.openvkmatcha.ui.viewmodel.NotificationsViewModel
import com.deliriousvoid.openvkmatcha.ui.viewmodel.SettingsViewModel
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import com.deliriousvoid.openvkmatcha.ui.components.DragToSelectContainer
import com.deliriousvoid.openvkmatcha.ui.components.rememberDragToSelectState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.core.net.toUri
import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.data.model.ChatMessage
import com.deliriousvoid.openvkmatcha.data.model.PeerType
import com.deliriousvoid.openvkmatcha.ui.components.*
import com.deliriousvoid.openvkmatcha.ui.navigation.Routes
import androidx.compose.ui.res.painterResource
import com.deliriousvoid.openvkmatcha.ui.util.formatDatePill
import com.deliriousvoid.openvkmatcha.ui.util.getPlatformIconRes
import com.deliriousvoid.openvkmatcha.ui.util.isSameDay
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.viewmodel.ChatScrollEvent
import com.deliriousvoid.openvkmatcha.ui.viewmodel.ChatViewModel
import com.deliriousvoid.openvkmatcha.ui.viewmodel.MessagesViewModel
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.TopBarState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveHeaderItem(
    archivedCount: Int,
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = "Архив",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Архив",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = when {
                    archivedCount % 100 in 11..19 -> "$archivedCount чатов"
                    archivedCount % 10 == 1 -> "$archivedCount чат"
                    archivedCount % 10 in 2..4 -> "$archivedCount чата"
                    else -> "$archivedCount чатов"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (unreadCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    onConversationClick: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
    onCreateChat: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    viewModel: MessagesViewModel = viewModel(factory = MessagesViewModel.factory()),
) {
    val state by viewModel.uiState.collectAsState()
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory())
    val swipeLeftAction by settingsViewModel.swipeLeftAction.collectAsState()
    val swipeRightAction by settingsViewModel.swipeRightAction.collectAsState()

    var selectedPeerIds by remember { mutableStateOf(setOf<Int>()) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showLeaveConfirmDialog by remember { mutableStateOf(false) }
    var showBlockConfirmDialog by remember { mutableStateOf(false) }

    fun performSwipeAction(conversation: com.deliriousvoid.openvkmatcha.data.model.Conversation, action: ChatSwipeAction) {
        val peerId = conversation.peer.id
        when (action) {
            ChatSwipeAction.NONE -> {}
            ChatSwipeAction.MUTE -> viewModel.toggleMuteConversation(peerId, conversation.isMuted)
            ChatSwipeAction.ARCHIVE -> {
                if (conversation.isArchived) {
                    viewModel.unarchiveConversations(setOf(peerId))
                } else {
                    viewModel.archiveConversations(setOf(peerId))
                }
            }
            ChatSwipeAction.PIN -> {
                if (conversation.isPinned) {
                    viewModel.unpinConversations(setOf(peerId))
                } else {
                    viewModel.pinConversations(setOf(peerId))
                }
            }
            ChatSwipeAction.DELETE -> {
                selectedPeerIds = setOf(peerId)
                showDeleteConfirmDialog = true
            }
        }
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = viewModel.messagesListScrollIndex,
        initialFirstVisibleItemScrollOffset = viewModel.messagesListScrollOffset
    )
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                viewModel.messagesListScrollIndex = index
                viewModel.messagesListScrollOffset = offset
            }
    }
    var draggedItemIndex by remember { mutableStateOf<Int?>(null) }
    var draggingOffset by remember { mutableFloatStateOf(0f) }
    var pullOffsetY by remember { mutableFloatStateOf(0f) }
    var isArchiveRevealed by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val hasArchive = state.archivedConversations.isNotEmpty()
    val totalUnreadInArchive = remember(state.archivedConversations) {
        state.archivedConversations.sumOf { it.unreadCount }
    }

    LaunchedEffect(hasArchive) {
        if (!hasArchive) {
            isArchiveRevealed = false
        }
    }

    LaunchedEffect(isArchiveRevealed) {
        if (isArchiveRevealed) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            if (isArchiveRevealed && index > 1) {
                isArchiveRevealed = false
            }
        }
    }

    val isAtTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }

    LaunchedEffect(Unit) {
        if (state.conversations.isEmpty() && state.archivedConversations.isEmpty()) {
            viewModel.loadConversations(isRefresh = true)
        }
    }

    LaunchedEffect(state.conversations) {
        if (draggedItemIndex != null) {
            listState.scrollToItem(0)
        }
    }

    androidx.activity.compose.BackHandler(enabled = selectedPeerIds.isNotEmpty()) {
        selectedPeerIds = emptySet()
    }

    val selectedConvs = remember(selectedPeerIds, state.conversations) {
        state.conversations.filter { selectedPeerIds.contains(it.peer.id) }
    }
    val hasUser = remember(selectedConvs) {
        selectedConvs.any { it.peer.type == PeerType.USER && it.peer.id > 0 }
    }
    val hasChatOrGroup = remember(selectedConvs) {
        selectedConvs.any { it.peer.type == PeerType.CHAT || it.peer.type == PeerType.GROUP || it.peer.id >= 2000000000 || it.peer.id < 0 }
    }
    val allPinned = remember(selectedConvs) {
        selectedConvs.isNotEmpty() && selectedConvs.all { it.isPinned }
    }

    DisposableEffect(selectedPeerIds, state.conversations, hasUser, hasChatOrGroup, allPinned) {
        if (selectedPeerIds.isNotEmpty()) {
            val count = selectedPeerIds.size
            AppEvents.setTopBarState(
                TopBarState(
                    tag = "conversations_selection",
                    route = Routes.MAIN,
                    navigationIcon = {
                        IconButton(onClick = { selectedPeerIds = emptySet() }) {
                            Icon(Icons.Default.Close, contentDescription = "Отменить выделение")
                        }
                    },
                    customContent = {
                        Text(
                            text = "$count выбрано",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(onClick = {
                            if (allPinned) {
                                viewModel.unpinConversations(selectedPeerIds)
                            } else {
                                viewModel.pinConversations(selectedPeerIds)
                            }
                            selectedPeerIds = emptySet()
                        }) {
                            Icon(
                                imageVector = if (allPinned) Icons.Outlined.PushPin else Icons.Default.PushPin,
                                contentDescription = if (allPinned) "Открепить" else "Закрепить"
                            )
                        }
                        IconButton(onClick = {
                            viewModel.archiveConversations(selectedPeerIds)
                            selectedPeerIds = emptySet()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Archive,
                                contentDescription = "В архив"
                            )
                        }
                        IconButton(onClick = {
                            viewModel.markConversationsAsRead(selectedPeerIds)
                            selectedPeerIds = emptySet()
                        }) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Пометить как прочитанное"
                            )
                        }
                        if (hasChatOrGroup) {
                            IconButton(onClick = {
                                showLeaveConfirmDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Выйти из беседы",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        if (hasUser) {
                            IconButton(onClick = {
                                showBlockConfirmDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Block,
                                    contentDescription = "Заблокировать",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        IconButton(onClick = {
                            showDeleteConfirmDialog = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            )
        } else {
            if (AppEvents.topBarState.value?.tag == "conversations_selection") {
                AppEvents.setTopBarState(null)
            }
        }
        onDispose {
            if (AppEvents.topBarState.value?.tag == "conversations_selection") {
                AppEvents.setTopBarState(null)
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Удаление") },
            text = {
                Text(
                    if (selectedPeerIds.size == 1)
                        "Вы действительно хотите удалить выбранный чат?"
                    else
                        "Вы действительно хотите удалить выбранные беседы (${selectedPeerIds.size})?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmDialog = false
                    viewModel.deleteConversations(selectedPeerIds)
                    selectedPeerIds = emptySet()
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showLeaveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmDialog = false },
            title = { Text("Выход из беседы") },
            text = {
                Text(
                    if (selectedPeerIds.size == 1)
                        "Вы действительно хотите выйти из выбранной беседы?"
                    else
                        "Вы действительно хотите выйти из выбранных бесед?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveConfirmDialog = false
                    viewModel.leaveChats(selectedPeerIds)
                    selectedPeerIds = emptySet()
                }) {
                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirmDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmDialog = false },
            title = { Text("Заблокировать") },
            text = {
                Text(
                    if (selectedPeerIds.size == 1)
                        "Вы действительно хотите заблокировать выбранного пользователя?"
                    else
                        "Вы действительно хотите заблокировать выбранных пользователей?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showBlockConfirmDialog = false
                    viewModel.blockUsers(selectedPeerIds)
                    selectedPeerIds = emptySet()
                }) {
                    Text("Заблокировать", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirmDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    val pinnedConversations = remember(state.conversations) {
        state.conversations.filter { it.isPinned }
    }

    val revealThresholdPx = with(density) { 45.dp.toPx() }
    val openThresholdPx = with(density) { 90.dp.toPx() }
    val maxDragPx = with(density) { 180.dp.toPx() }

    val handleGestureRelease = remember(hasArchive, openThresholdPx, revealThresholdPx) {
        {
            if (pullOffsetY > openThresholdPx) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenArchive()
            } else if (pullOffsetY > revealThresholdPx) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                isArchiveRevealed = true
            }
            pullOffsetY = 0f
        }
    }

    val nestedScrollConnection = remember(hasArchive, maxDragPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullOffsetY > 0f && available.y < 0f) {
                    val delta = available.y
                    val newOffset = (pullOffsetY + delta).coerceAtLeast(0f)
                    val consumedY = newOffset - pullOffsetY
                    pullOffsetY = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (hasArchive && isAtTop && available.y > 0f && source == NestedScrollSource.UserInput) {
                    val newOffset = (pullOffsetY + available.y * 0.4f).coerceIn(0f, maxDragPx)
                    val consumedY = newOffset - pullOffsetY
                    pullOffsetY = newOffset
                    return Offset(0f, consumedY / 0.4f)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                handleGestureRelease()
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                handleGestureRelease()
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
            .pointerInput(hasArchive) {
                if (!hasArchive) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.all { !it.pressed } && pullOffsetY > 0f) {
                            handleGestureRelease()
                        }
                    }
                }
            }
    ) {
        when {
            state.isLoading && state.conversations.isEmpty() && state.archivedConversations.isEmpty() -> LoadingBox(modifier = Modifier.fillMaxSize())
            state.error != null && state.conversations.isEmpty() && state.archivedConversations.isEmpty() -> ErrorText(
                message = state.error!!,
                modifier = Modifier.fillMaxSize(),
                onRetry = { viewModel.loadConversations() }
            )
            state.conversations.isEmpty() && state.archivedConversations.isEmpty() -> EmptyState(
                message = matchaStringResource(R.string.messages_empty),
                modifier = Modifier.fillMaxSize()
            )
            else -> LazyColumn(
                state = listState,
                userScrollEnabled = draggedItemIndex == null,
                modifier = Modifier.fillMaxSize()
            ) {
                if (hasArchive && isArchiveRevealed) {
                    item(key = "archive_header") {
                        AnimatedVisibility(
                            visible = isArchiveRevealed,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                ArchiveHeaderItem(
                                    archivedCount = state.archivedConversations.size,
                                    unreadCount = totalUnreadInArchive,
                                    onClick = onOpenArchive
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 80.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                )
                            }
                        }
                    }
                }

                if (state.conversations.isEmpty()) {
                    item(key = "empty_active_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = matchaStringResource(R.string.messages_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(state.conversations, key = { _, conv -> conv.peer.id }) { index, conversation ->
                        val isSelected = selectedPeerIds.contains(conversation.peer.id)
                        val isPinned = conversation.isPinned
                        val pinnedIndex = if (isPinned) pinnedConversations.indexOfFirst { it.peer.id == conversation.peer.id } else -1
                        val isDragging = isPinned && draggedItemIndex == pinnedIndex

                        SwipeableConversationItem(
                            conversation = conversation,
                            swipeLeftAction = swipeLeftAction,
                            swipeRightAction = swipeRightAction,
                            onPerformAction = { conv, act -> performSwipeAction(conv, act) },
                            typingStatus = state.typingPeers[conversation.peer.id],
                            draftText = state.drafts[conversation.peer.id],
                            isSelected = isSelected,
                            showDragHandle = selectedPeerIds.isNotEmpty() && isPinned,
                            isDragging = isDragging,
                            draggingOffset = if (isDragging) draggingOffset else 0f,
                            onDragStart = {
                                if (pinnedIndex != -1) {
                                    draggedItemIndex = pinnedIndex
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDrag = { delta ->
                                val currentIdx = draggedItemIndex ?: return@SwipeableConversationItem
                                val itemHeight = with(density) { 73.dp.toPx() }
                                val threshold = itemHeight * 0.5f
                                var newOffset = draggingOffset + delta

                                if (currentIdx == 0) newOffset = newOffset.coerceAtLeast(0f)
                                if (currentIdx == pinnedConversations.size - 1) newOffset = newOffset.coerceAtMost(0f)

                                draggingOffset = newOffset

                                if (draggingOffset > threshold && currentIdx < pinnedConversations.size - 1) {
                                    val newIdx = currentIdx + 1
                                    viewModel.reorderPinnedChat(currentIdx, newIdx)
                                    draggedItemIndex = newIdx
                                    draggingOffset -= itemHeight
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (draggingOffset < -threshold && currentIdx > 0) {
                                    val newIdx = currentIdx - 1
                                    viewModel.reorderPinnedChat(currentIdx, newIdx)
                                    draggedItemIndex = newIdx
                                    draggingOffset += itemHeight
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                draggedItemIndex = null
                                draggingOffset = 0f
                            },
                            onClick = {
                                if (selectedPeerIds.isNotEmpty()) {
                                    selectedPeerIds = if (isSelected) {
                                        selectedPeerIds - conversation.peer.id
                                    } else {
                                        selectedPeerIds + conversation.peer.id
                                    }
                                } else {
                                    onConversationClick(conversation.peer.id, conversation.peer.title)
                                }
                            },
                            onLongClick = {
                                selectedPeerIds = if (isSelected) {
                                    selectedPeerIds - conversation.peer.id
                                } else {
                                    selectedPeerIds + conversation.peer.id
                                }
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 80.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        )
                    }
                }
            }
        }

        if (pullOffsetY > 0f) {
            val pullHeightDp = with(density) { pullOffsetY.toDp().coerceAtMost(68.dp) }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pullHeightDp)
                    .align(Alignment.TopCenter),
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                rotationZ = (pullOffsetY * 1.2f).coerceIn(0f, 180f)
                            }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    val bannerText = when {
                        pullOffsetY > openThresholdPx -> "Отпустите, чтобы открыть архив"
                        pullOffsetY > revealThresholdPx -> "Отпустите, чтобы показать архив"
                        else -> "Потяните вниз для архива"
                    }
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateChat,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(Icons.Default.Add, contentDescription = "Новая беседа")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedChatsScreen(
    onConversationClick: (Int, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MessagesViewModel = viewModel(factory = MessagesViewModel.factory()),
) {
    val state by viewModel.uiState.collectAsState()
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory())
    val swipeLeftAction by settingsViewModel.swipeLeftAction.collectAsState()
    val swipeRightAction by settingsViewModel.swipeRightAction.collectAsState()

    var selectedPeerIds by remember { mutableStateOf(setOf<Int>()) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    fun performSwipeAction(conversation: com.deliriousvoid.openvkmatcha.data.model.Conversation, action: ChatSwipeAction) {
        val peerId = conversation.peer.id
        when (action) {
            ChatSwipeAction.NONE -> {}
            ChatSwipeAction.MUTE -> viewModel.toggleMuteConversation(peerId, conversation.isMuted)
            ChatSwipeAction.ARCHIVE -> viewModel.unarchiveConversations(setOf(peerId))
            ChatSwipeAction.PIN -> {
                if (conversation.isPinned) {
                    viewModel.unpinConversations(setOf(peerId))
                } else {
                    viewModel.pinConversations(setOf(peerId))
                }
            }
            ChatSwipeAction.DELETE -> {
                selectedPeerIds = setOf(peerId)
                showDeleteConfirmDialog = true
            }
        }
    }

    androidx.activity.compose.BackHandler(enabled = selectedPeerIds.isNotEmpty()) {
        selectedPeerIds = emptySet()
    }

    DisposableEffect(selectedPeerIds, state.archivedConversations) {
        val count = selectedPeerIds.size
        if (selectedPeerIds.isNotEmpty()) {
            AppEvents.setTopBarState(
                TopBarState(
                    tag = "archived_conversations_selection",
                    route = Routes.ARCHIVE,
                    navigationIcon = {
                        IconButton(onClick = { selectedPeerIds = emptySet() }) {
                            Icon(Icons.Default.Close, contentDescription = "Отменить выделение")
                        }
                    },
                    customContent = {
                        Text(
                            text = "$count выбрано",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.unarchiveConversations(selectedPeerIds)
                            selectedPeerIds = emptySet()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Unarchive,
                                contentDescription = "Разархивировать"
                            )
                        }
                        IconButton(onClick = {
                            viewModel.markConversationsAsRead(selectedPeerIds)
                            selectedPeerIds = emptySet()
                        }) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Пометить как прочитанное"
                            )
                        }
                        IconButton(onClick = {
                            showDeleteConfirmDialog = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            )
        } else {
            val c = state.archivedConversations.size
            val subtitle = when {
                c % 100 in 11..19 -> "$c чатов"
                c % 10 == 1 -> "$c чат"
                c % 10 in 2..4 -> "$c чата"
                else -> "$c чатов"
            }
            AppEvents.setTopBarState(
                TopBarState(
                    tag = "archived_conversations_normal",
                    route = Routes.ARCHIVE,
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    customContent = {
                        Column {
                            Text(
                                text = "Архив",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            )
        }
        onDispose {
            if (AppEvents.topBarState.value?.tag == "archived_conversations_selection" ||
                AppEvents.topBarState.value?.tag == "archived_conversations_normal") {
                AppEvents.setTopBarState(null)
            }
        }
    }

    SideEffect {
        if (selectedPeerIds.isEmpty() && AppEvents.topBarState.value?.tag != "archived_conversations_selection") {
            if (AppEvents.topBarState.value?.tag != "archived_conversations_normal") {
                val c = state.archivedConversations.size
                val subtitle = when {
                    c % 100 in 11..19 -> "$c чатов"
                    c % 10 == 1 -> "$c чат"
                    c % 10 in 2..4 -> "$c чата"
                    else -> "$c чатов"
                }
                AppEvents.setTopBarState(
                    TopBarState(
                        tag = "archived_conversations_normal",
                        route = Routes.ARCHIVE,
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                            }
                        },
                        customContent = {
                            Column {
                                Text(
                                    text = "Архив",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                )
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Удаление") },
            text = {
                Text(
                    if (selectedPeerIds.size == 1)
                        "Вы действительно хотите удалить выбранный чат?"
                    else
                        "Вы действительно хотите удалить выбранные беседы (${selectedPeerIds.size})?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmDialog = false
                    viewModel.deleteConversations(selectedPeerIds)
                    selectedPeerIds = emptySet()
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = viewModel.archivedListScrollIndex,
        initialFirstVisibleItemScrollOffset = viewModel.archivedListScrollOffset
    )
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                viewModel.archivedListScrollIndex = index
                viewModel.archivedListScrollOffset = offset
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.isLoading && state.archivedConversations.isEmpty() -> LoadingBox(modifier = Modifier.fillMaxSize())
            state.archivedConversations.isEmpty() -> EmptyState(
                message = "В архиве нет чатов",
                modifier = Modifier.fillMaxSize()
            )
            else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(state.archivedConversations, key = { it.peer.id }) { conversation ->
                    val isSelected = selectedPeerIds.contains(conversation.peer.id)
                    SwipeableConversationItem(
                        conversation = conversation,
                        swipeLeftAction = swipeLeftAction,
                        swipeRightAction = swipeRightAction,
                        onPerformAction = { conv, act -> performSwipeAction(conv, act) },
                        typingStatus = state.typingPeers[conversation.peer.id],
                        draftText = state.drafts[conversation.peer.id],
                        isSelected = isSelected,
                        onClick = {
                            if (selectedPeerIds.isNotEmpty()) {
                                selectedPeerIds = if (isSelected) {
                                    selectedPeerIds - conversation.peer.id
                                } else {
                                    selectedPeerIds + conversation.peer.id
                                }
                            } else {
                                onConversationClick(conversation.peer.id, conversation.peer.title)
                            }
                        },
                        onLongClick = {
                            selectedPeerIds = if (isSelected) {
                                selectedPeerIds - conversation.peer.id
                            } else {
                                selectedPeerIds + conversation.peer.id
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 80.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

private data class FloatingDateInfo(
    val dateText: String,
    val pushOffsetPx: Float,
    val isVisible: Boolean
)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    title: String,
    peer: com.deliriousvoid.openvkmatcha.data.model.Peer?,
    isPeerTyping: Boolean,
    typingText: String?,
    isMuted: Boolean,
    selectedCount: Int,
    isSearchMode: Boolean = false,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onEnterSearch: () -> Unit = {},
    onExitSearch: () -> Unit = {},
    searchResultsCount: Int = 0,
    currentSearchIndex: Int = -1,
    onNextSearchResult: () -> Unit = {},
    onPrevSearchResult: () -> Unit = {},
    onBack: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenChatInfo: (Int) -> Unit,
    peerId: Int,
    onCopySelected: () -> Unit = {},
    onReplySelected: () -> Unit = {},
    onForwardSelected: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    context: android.content.Context,
    modifier: Modifier = Modifier
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        TopAppBar(
            title = {
                if (isSearchMode) {
                    val searchFocusRequester = remember { FocusRequester() }
                    LaunchedEffect(Unit) {
                        searchFocusRequester.requestFocus()
                    }
                    TextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Поиск в чате...", style = MaterialTheme.typography.bodyMedium) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Очистить", modifier = Modifier.size(20.dp))
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                    )
                } else if (selectedCount > 0) {
                    Text(
                        text = "$selectedCount выбрано",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenChatInfo(peerId) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        val photoUrl = peer?.photo?.takeIf { it.isNotBlank() }

                        Box(contentAlignment = Alignment.Center) {
                            if (photoUrl != null) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            peerId >= 2000000000 || peer?.type == PeerType.CHAT -> Icons.Default.Group
                                            peerId < 0 || peer?.type == PeerType.GROUP -> Icons.Default.Groups
                                            else -> Icons.Default.Person
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (peer?.type == PeerType.USER) {
                                OnlineIndicator(
                                    isOnline = peer.online,
                                    isMobile = peer.mobileOnline,
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                    dotSize = 8.dp,
                                    iconSize = 10.dp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(horizontalAlignment = Alignment.Start) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = peer?.title?.takeIf { it.isNotBlank() } ?: title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee()
                                )
                                if (isMuted) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = "Muted",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            AnimatedContent(
                                targetState = isPeerTyping || typingText != null,
                                transitionSpec = {
                                    (fadeIn(tween(200)) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                                },
                                label = "typingStatus"
                            ) { isTyping ->
                                if (isTyping) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TypingIndicator(modifier = Modifier.padding(end = 6.dp))
                                        Text(
                                            text = typingText ?: "печатает...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    if (peer?.online == true && peer.type == PeerType.USER) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "В сети",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            val iconRes = getPlatformIconRes(peer.lastSeen?.platform, peer.mobileOnline)
                                            if (iconRes != 0) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    painter = painterResource(id = iconRes),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    } else {
                                        val statusText = formatPeerStatus(peer)
                                        if (!statusText.isNullOrBlank()) {
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            navigationIcon = {
                if (isSearchMode) {
                    IconButton(onClick = onExitSearch) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Закрыть поиск")
                    }
                } else if (selectedCount > 0) {
                    IconButton(onClick = onClearSelection) {
                        Icon(Icons.Default.Close, contentDescription = "Отменить выделение")
                    }
                } else {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            },
            actions = {
                if (isSearchMode) {
                    if (searchQuery.isNotBlank()) {
                        val counterText = if (searchResultsCount > 0) {
                            "${currentSearchIndex + 1}/$searchResultsCount"
                        } else {
                            "0/0"
                        }
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onNextSearchResult,
                        enabled = searchResultsCount > 0 && currentSearchIndex + 1 < searchResultsCount
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Предыдущее (старее)")
                    }
                    IconButton(
                        onClick = onPrevSearchResult,
                        enabled = searchResultsCount > 0 && currentSearchIndex > 0
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Следующее (новее)")
                    }
                } else if (selectedCount > 0) {
                    IconButton(onClick = onCopySelected) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Копировать")
                    }
                    if (selectedCount == 1) {
                        IconButton(onClick = onReplySelected) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Ответить")
                        }
                    }
                    IconButton(onClick = onForwardSelected) {
                        Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = "Переслать")
                    }
                    IconButton(onClick = onDeleteSelected) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                    }
                } else {
                    IconButton(onClick = onEnterSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Поиск")
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    peerId: Int,
    title: String,
    onBack: () -> Unit,
    onOpenProfile: (Any) -> Unit = {},
    onOpenChatInfo: (Int) -> Unit = {},
    onOpenPost: (Int, Int) -> Unit = { _, _ -> },
    onOpenMusic: (Int) -> Unit = {},
    onOpenPlaylist: (Int, Int) -> Unit = { _, _ -> },
    onOpenChat: (Int, String) -> Unit = { _, _ -> },
    onSendGift: (Int) -> Unit = {},
    onOpenExplore: () -> Unit = {},
    onOpenGraffiti: () -> Unit = {},
    resultGraffiti: android.net.Uri? = null,
    backgroundContent: (@Composable () -> Unit)? = null,
    viewModel: ChatViewModel = viewModel(factory = ChatViewModel.factory(peerId)),
    messagesViewModel: MessagesViewModel = viewModel(factory = MessagesViewModel.factory()),
    settingsViewModel: SettingsViewModel? = null,
    notificationsViewModel: NotificationsViewModel? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val isScrolledUp by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }
    val scope = rememberCoroutineScope()
    var selectedMessages by remember { mutableStateOf(setOf<Int>()) }
    val dragToSelectState = rememberDragToSelectState(
        lazyListState = listState,
        items = state.messages,
        getItemKey = { it.id },
        selectedIds = selectedMessages,
        onSelectionChanged = { selectedMessages = it },
        isReverseLayout = true
    )
    var highlightedMessageId by remember { mutableStateOf<Int?>(null) }
    var viewerInitialIndex by remember { mutableIntStateOf(-1) }
    var viewerImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var showStickerPicker by remember { mutableStateOf(false) }
    var messagesToDelete by remember { mutableStateOf<List<ChatMessage>?>(null) }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var showMusicPicker by remember { mutableStateOf(false) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            viewModel.addAttachment(uri, AttachmentType.PHOTO)
        }
    }
    var lastConsumedGraffiti by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(resultGraffiti) {
        if (resultGraffiti != null && resultGraffiti.toString() != lastConsumedGraffiti) {
            lastConsumedGraffiti = resultGraffiti.toString()
            viewModel.addAttachment(resultGraffiti, AttachmentType.GRAFFITI, name = "graffiti_${System.currentTimeMillis()}.png")
        }
    }
    val context = LocalContext.current
    val effectiveSettingsViewModel: SettingsViewModel = settingsViewModel ?: viewModel(factory = SettingsViewModel.factory())
    val enableChatMarkdown by effectiveSettingsViewModel.enableChatMarkdown.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val baseUrl = OpenVKMatchaApp.instance.api.baseUrl

    val screenSwipeOffset = remember(peerId) { androidx.compose.animation.core.Animatable(0f) }
    var isExiting by remember(peerId) { mutableStateOf(false) }
    var hasTriggeredBackHaptic by remember(peerId) { mutableStateOf(false) }
    val isSwiping by remember(peerId) { derivedStateOf { screenSwipeOffset.value > 0f } }
    var inputBarTopY by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val screenWidthPx = with(density) { screenWidthDp.toPx() }
    val backThresholdDistance = screenWidthPx * 0.30f
    val fastFlingVelocity = with(density) { 800.dp.toPx() }
    val minFlingOffset = with(density) { 24.dp.toPx() }
    val messagesState by messagesViewModel.uiState.collectAsState()

    val handleSwipe: (Float) -> Unit = { dragAmount ->
        if (!isExiting) {
            scope.launch {
                val newOffset = (screenSwipeOffset.value + dragAmount).coerceAtLeast(0f)
                screenSwipeOffset.snapTo(newOffset)
                if (newOffset >= backThresholdDistance && !hasTriggeredBackHaptic) {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    hasTriggeredBackHaptic = true
                } else if (newOffset < backThresholdDistance && hasTriggeredBackHaptic) {
                    hasTriggeredBackHaptic = false
                }
            }
        }
    }

    val handleSwipeEnd: (Float) -> Unit = { velocityX ->
        if (!isExiting) {
            val isFlingingBackToCancel = velocityX < -fastFlingVelocity * 0.5f
            val shouldClose = !isFlingingBackToCancel && (
                (screenSwipeOffset.value >= backThresholdDistance && velocityX >= -with(density) { 200.dp.toPx() }) ||
                (velocityX >= fastFlingVelocity && screenSwipeOffset.value >= minFlingOffset)
            )

            if (shouldClose) {
                isExiting = true
                keyboardController?.hide()
                scope.launch {
                    screenSwipeOffset.animateTo(
                        targetValue = screenWidthPx,
                        initialVelocity = velocityX.coerceAtLeast(0f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessHigh
                        )
                    )
                    onBack()
                }
            } else {
                scope.launch {
                    screenSwipeOffset.animateTo(
                        targetValue = 0f,
                        initialVelocity = velocityX,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }
            hasTriggeredBackHaptic = false
        }
    }

    val handleBack: () -> Unit = {
        if (state.isSearchMode) {
            viewModel.exitSearchMode()
        } else if (showStickerPicker) {
            showStickerPicker = false
        } else if (selectedMessages.isNotEmpty()) {
            selectedMessages = emptySet()
        } else if (!isExiting) {
            isExiting = true
            keyboardController?.hide()
            scope.launch {
                screenSwipeOffset.animateTo(
                    targetValue = screenWidthPx,
                    animationSpec = tween(
                        durationMillis = 180,
                        easing = FastOutLinearInEasing
                    )
                )
                onBack()
            }
        }
    }

    androidx.activity.compose.BackHandler(enabled = true, onBack = handleBack)

    LaunchedEffect(state.inputText) {
        if (state.inputText.isNotEmpty() && showStickerPicker) {
            showStickerPicker = false
        }
    }

    LaunchedEffect(Unit) {
        if (messagesState.conversations.isEmpty() && !messagesState.isLoading) {
            messagesViewModel.loadConversations(isRefresh = false)
        }
    }

    LaunchedEffect(peerId) {
        viewModel.checkPendingForward()
    }

    var scrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    LaunchedEffect(Unit) {
        viewModel.scrollEvents.collect { event ->
            when (event) {
                is ChatScrollEvent.ScrollToBottom -> {
                    if (state.messages.isNotEmpty()) {
                        scrollJob?.cancel()
                        scrollJob = scope.launch {
                            if (listState.firstVisibleItemIndex > 15) {
                                listState.scrollToItem(15)
                            }
                            listState.animateScrollToItem(0)
                        }
                    }
                }
                is ChatScrollEvent.ScrollToBottomIfAtBottom -> {
                    if (state.messages.isNotEmpty() && !isScrolledUp && !state.isSearchMode) {
                        scrollJob?.cancel()
                        scrollJob = scope.launch {
                            if (listState.firstVisibleItemIndex > 15) {
                                listState.scrollToItem(15)
                            }
                            listState.animateScrollToItem(0)
                        }
                    }
                }
                is ChatScrollEvent.JumpToId -> {
                    scrollJob?.cancel()
                    scrollJob = scope.launch {
                        val currentMsgs = if (state.messages.any { it.id == event.id }) state.messages
                                          else snapshotFlow { state.messages }.first { list -> list.any { it.id == event.id } }
                        val targetIndex = currentMsgs.indexOfFirst { it.id == event.id }
                        if (targetIndex != -1) {
                            val viewportHeight = listState.layoutInfo.viewportSize.height
                            val centerOffset = -(viewportHeight / 3)

                            val isAlreadyVisible = listState.layoutInfo.visibleItemsInfo.any { item ->
                                currentMsgs.getOrNull(item.index)?.id == event.id
                            }

                            if (!isAlreadyVisible) {
                                if (event.isSmooth) {
                                    if (kotlin.math.abs(listState.firstVisibleItemIndex - targetIndex) > 15) {
                                        val snapIndex = if (targetIndex > listState.firstVisibleItemIndex) {
                                            (targetIndex - 8).coerceAtLeast(0)
                                        } else {
                                            (targetIndex + 8).coerceAtMost(currentMsgs.lastIndex)
                                        }
                                        listState.scrollToItem(snapIndex)
                                    }
                                    listState.animateScrollToItem(index = targetIndex, scrollOffset = centerOffset)
                                } else {
                                    listState.scrollToItem(index = targetIndex, scrollOffset = centerOffset)
                                }
                            }
                            if (event.highlight) {
                                highlightedMessageId = event.id
                                delay(2000)
                                if (highlightedMessageId == event.id) {
                                    highlightedMessageId = null
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val firstMessageId = state.messages.firstOrNull()?.id
    LaunchedEffect(listState, firstMessageId) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { index ->
                val visibleMsg = viewModel.uiState.value.messages.getOrNull(index)
                if (visibleMsg != null && visibleMsg.id > 0) {
                    viewModel.onMessageVisible(index, visibleMsg.id)
                }
            }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            Triple(lastVisibleIndex, totalItems, state.hasMore && !state.isLoadingMore && !state.isJumped && !state.isLoading)
        }.collect { (lastVisibleIndex, totalItems, canLoadMore) ->
            if (canLoadMore && totalItems > 0 && lastVisibleIndex >= totalItems - 6) {
                viewModel.loadMessages(false)
            }
        }
    }



    val canSwipeBack = !isExiting && viewerInitialIndex == -1 && selectedMessages.isEmpty() && !dragToSelectState.isDragging && !state.isSearchMode
    val edgeThreshold = with(density) { 72.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(canSwipeBack, peerId) {
                if (!canSwipeBack) return@pointerInput
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val isEdgeSwipe = down.position.x <= edgeThreshold
                    val isInInputBar = down.position.y >= inputBarTopY

                    if (isInInputBar && !isEdgeSwipe) {
                        return@awaitEachGesture
                    }

                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var totalDx = 0f
                    var totalDy = 0f
                    var isSwipeRightActive = false
                    var swipeEndHandled = false
                    val touchSlop = viewConfiguration.touchSlop

                    try {
                        if (screenSwipeOffset.value > 0f) {
                            scope.launch { screenSwipeOffset.stop() }
                            isSwipeRightActive = true
                        }

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (!change.pressed) {
                                if (isSwipeRightActive) {
                                    change.consume()
                                    val velocity = velocityTracker.calculateVelocity()
                                    handleSwipeEnd(velocity.x)
                                    swipeEndHandled = true
                                }
                                break
                            }

                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val dragX = change.position.x - change.previousPosition.x
                            val dragY = change.position.y - change.previousPosition.y

                            if (!isSwipeRightActive) {
                                totalDx += dragX
                                totalDy += dragY
                                val absDx = kotlin.math.abs(totalDx)
                                val absDy = kotlin.math.abs(totalDy)

                                if (totalDx > touchSlop && absDx > absDy * 1.5f) {
                                    isSwipeRightActive = true
                                    change.consume()
                                    keyboardController?.hide()
                                    handleSwipe(totalDx - touchSlop)
                                } else if (absDy > touchSlop || totalDx < -touchSlop) {
                                    break
                                }
                            } else {
                                change.consume()
                                handleSwipe(dragX)
                            }
                        }
                    } finally {
                        if (isSwipeRightActive && !swipeEndHandled) {
                            handleSwipeEnd(0f)
                        }
                    }
                }
            }
    ) {
        if (isSwiping && backgroundContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = (screenSwipeOffset.value / screenWidthPx).coerceIn(0f, 1f)
                        translationX = -0.3f * (1f - progress) * screenWidthPx
                    }
            ) {
                backgroundContent()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 1f - (screenSwipeOffset.value / screenWidthPx).coerceIn(0f, 1f)
                    }
                    .background(Color.Black.copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(16.dp)
                    .graphicsLayer {
                        translationX = screenSwipeOffset.value.coerceAtLeast(0f) - 16.dp.toPx()
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f))
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = screenSwipeOffset.value.coerceAtLeast(0f)
                }
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars).union(WindowInsets.ime))
        ) {
            ChatTopBar(
                title = title,
                peer = state.peer,
                isPeerTyping = state.isPeerTyping,
                typingText = state.typingText,
                isMuted = state.isMuted,
                selectedCount = selectedMessages.size,
                isSearchMode = state.isSearchMode,
                searchQuery = state.searchQuery,
                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                onEnterSearch = { viewModel.enterSearchMode() },
                onExitSearch = { viewModel.exitSearchMode() },
                searchResultsCount = state.searchResultIds.size,
                currentSearchIndex = state.currentSearchIndex,
                onNextSearchResult = { viewModel.navigateToNextSearchResult() },
                onPrevSearchResult = { viewModel.navigateToPrevSearchResult() },
                onBack = handleBack,
                onClearSelection = { selectedMessages = emptySet() },
                onOpenChatInfo = { onOpenChatInfo(peerId) },
                peerId = peerId,
                onCopySelected = {
                    val selectedMsgs = state.messages.filter { it.id in selectedMessages }.sortedBy { it.date }
                    val textToCopy = selectedMsgs.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }.joinToString("\n\n")
                    if (textToCopy.isNotBlank()) {
                        clipboardManager.setText(AnnotatedString(textToCopy))
                        Toast.makeText(context, "Скопировано в буфер обмена", Toast.LENGTH_SHORT).show()
                    }
                    selectedMessages = emptySet()
                },
                onReplySelected = {
                    val msgToReply = state.messages.find { it.id in selectedMessages }
                    if (msgToReply != null) {
                        viewModel.startReply(msgToReply)
                    }
                    selectedMessages = emptySet()
                },
                onForwardSelected = {
                    val selectedMsgs = state.messages.filter { it.id in selectedMessages }.sortedBy { it.date }
                    if (selectedMsgs.isNotEmpty()) {
                        viewModel.openForwardPicker(selectedMsgs)
                    }
                    selectedMessages = emptySet()
                },
                onDeleteSelected = {
                    messagesToDelete = state.messages.filter { it.id in selectedMessages }
                },
                context = context
            )

            com.deliriousvoid.openvkmatcha.ui.components.ChatCompactMiniPlayer()

            // Pinned message
            state.messages.find { it.isPinned }?.let { pinned ->
                PinnedMessageBar(
                    message = pinned,
                    onUnpin = { viewModel.unpinMessage() },
                    onClick = {
                        viewModel.jumpToMessage(pinned.id)
                    }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
            ) {
                if (state.isLoading && state.messages.isEmpty()) {
                    LoadingBox(modifier = Modifier.fillMaxSize())
                } else {
                    DragToSelectContainer(
                        state = dragToSelectState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            reverseLayout = true,
                            contentPadding = PaddingValues(bottom = 8.dp, top = 8.dp)
                        ) {
                            itemsIndexed(
                                items = state.messages,
                                key = { _, message -> message.id },
                                contentType = { _, msg -> if (msg.action != null) "system" else "message" }
                            ) { index, message ->
                                val nextMessage = state.messages.getOrNull(index - 1) // next is newer, so index - 1
                                val prevMessage = state.messages.getOrNull(index + 1) // prev is older, so index + 1
                                
                                val isFirstInBlock = prevMessage == null || prevMessage.fromId != message.fromId
                                val isLastInBlock = nextMessage == null || nextMessage.fromId != message.fromId

                                val isSelected = selectedMessages.contains(message.id)
                                val isHighlighted = message.id == highlightedMessageId
                                val highlightColor by animateColorAsState(
                                    targetValue = when {
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                        else -> Color.Transparent
                                    },
                                    animationSpec = if (isHighlighted || isSelected) tween(300) else tween(1000),
                                    label = "highlightColor"
                                )

                                val isNewDay = prevMessage == null || !isSameDay(message.date, prevMessage.date)

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (isNewDay) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            DatePill(
                                                dateText = formatDatePill(message.date)
                                            )
                                        }
                                    }

                                    Box(modifier = Modifier
                                        .fillMaxWidth()
                                        .background(highlightColor)
                                        .clickable(
                                            enabled = selectedMessages.isNotEmpty(),
                                            onClick = {
                                                if (selectedMessages.contains(message.id)) selectedMessages -= message.id
                                                else selectedMessages += message.id
                                            }
                                        )
                                    ) {
                                        if (message.action != null) {
                                            val currentUserId = remember {
                                                com.deliriousvoid.openvkmatcha.data.security.AccountManager(context).getCurrentAccount()?.userId?.toIntOrNull()
                                            }
                                            SystemMessagePlaque(
                                                text = getSystemEventText(
                                                    action = message.action,
                                                    actorId = message.fromId,
                                                    authors = state.authors,
                                                    currentUserId = currentUserId
                                                )
                                            )
                                        } else {
                                            MessageBubble(
                                            message = message,
                                            authors = state.authors,
                                            showAvatar = isLastInBlock,
                                            showName = isFirstInBlock,
                                            isFirstInBlock = isFirstInBlock,
                                            isLastInBlock = isLastInBlock,
                                            isHighlighted = isHighlighted,
                                            isSelectionMode = selectedMessages.isNotEmpty(),
                                            searchQuery = state.searchQuery,
                                            parseMarkdown = enableChatMarkdown,
                                        onSendGift = onSendGift,
                                        onOpenExplore = onOpenExplore,
                                        onReplyClick = { viewModel.startReply(it) },
                                        onEditClick = { viewModel.startEdit(it) },
                                        onCopyClick = { msg ->
                                            val textToCopy = msg.text.ifBlank {
                                                msg.attachments.mapNotNull { att ->
                                                    when (att) {
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Photo -> "[Фотография]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Video -> "[Видеозапись]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Audio -> "[Аудиозапись: ${att.artist} - ${att.title}]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Doc -> "[Документ: ${att.title}]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Sticker -> "[Стикер]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Gift -> if (!att.message.isNullOrBlank()) "[Подарок: ${att.message}]" else "[Подарок]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.MoneyTransfer -> if (!att.message.isNullOrBlank()) "[Перевод: ${att.amount} голосов - ${att.message}]" else "[Перевод: ${att.amount} голосов]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Wall -> "[Запись на стене]"
                                                        is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Link -> att.url
                                                        else -> null
                                                    }
                                                }.joinToString("\n")
                                            }.ifBlank {
                                                com.deliriousvoid.openvkmatcha.Constants.UNSUPPORTED_MESSAGE_TEXT
                                            }
                                            if (textToCopy.isNotBlank()) {
                                                clipboardManager.setText(AnnotatedString(textToCopy))
                                                Toast.makeText(context, "Скопировано в буфер обмена", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onForwardClick = {
                                            viewModel.openForwardPicker(listOf(it))
                                            selectedMessages = emptySet()
                                        },
                                        onPinClick = { msg ->
                                            if (msg.isPinned) {
                                                viewModel.unpinMessage()
                                            } else {
                                                viewModel.pinMessage(msg.id)
                                            }
                                        },
                                        onDeleteClick = { msg -> messagesToDelete = listOf(msg) },
                                        onClick = {
                                            if (selectedMessages.isNotEmpty()) {
                                                if (selectedMessages.contains(message.id)) selectedMessages -= message.id
                                                else selectedMessages += message.id
                                            }
                                        },
                                        onReplyPreviewClick = { replyId ->
                                            viewModel.jumpToMessage(replyId)
                                        },
                                        onLongClick = { 
                                            if (!dragToSelectState.isDragging) {
                                                if (selectedMessages.contains(it.id)) selectedMessages -= it.id
                                                else selectedMessages += it.id
                                            }
                                        },
                                        onAuthorClick = { id -> onOpenProfile(id) },
                                        onProfileClick = { target -> onOpenProfile(target) },
                                        onMusicClick = onOpenMusic,
                                        onPlaylistClick = onOpenPlaylist,
                                        onChatClick = { targetPeerId -> onOpenChat(targetPeerId, "") },
                                        onUrlClick = { url ->
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                            } catch (_: Exception) {}
                                        },
                                        onImageClick = { images, index ->
                                            viewerImages = images
                                            viewerInitialIndex = index
                                        },
                                        onAudioClick = { tracks, index ->
                                            OpenVKMatchaApp.instance.playerManager.play(tracks, index, com.deliriousvoid.openvkmatcha.data.model.PlaylistSource.Unknown)
                                        },
                                        onVideoClick = { video ->
                                            val urlStr = video.videoUrl ?: video.playerUrl ?: "$baseUrl/video${video.ownerId}_${video.id}"
                                            context.startActivity(Intent(Intent.ACTION_VIEW, urlStr.toUri()))
                                        },
                                        onDocumentClick = { doc ->
                                            val docUrl = doc.url
                                            if (!docUrl.isNullOrBlank()) {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, docUrl.toUri()))
                                            }
                                        },
                                        onWallPostClick = { ownerId, postId ->
                                            onOpenPost(ownerId, postId)
                                        }
                                    )
                                    }
                                }
                            }
                        }

                        if (state.isLoadingMore) {
                            item(key = "loading_more_indicator") {
                                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }

                if (state.isLoading && state.messages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = state.isJumped || state.jumpSourceId != null || isScrolledUp,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) {
                FloatingActionButton(
                    onClick = {
                        scrollJob?.cancel()
                        if (state.isJumped || state.jumpSourceId != null) {
                            viewModel.returnFromJump()
                        }
                        scrollJob = scope.launch {
                            if (listState.firstVisibleItemIndex > 15) {
                                listState.scrollToItem(15)
                            }
                            listState.animateScrollToItem(0)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (state.isJumped || state.jumpSourceId != null) 
                            Icons.Default.KeyboardDoubleArrowDown else Icons.Default.ArrowDownward,
                        contentDescription = null
                    )
                }
            }
            
            if (state.isLoading) {
                LoadingBox(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.3f)))
            }

            val density = LocalDensity.current
            val pillApproxHeightPx = remember(density) { with(density) { 36.dp.toPx() } }

            val floatingDateInfo by remember(listState, state.messages) {
                derivedStateOf {
                    @Suppress("UNUSED_VARIABLE")
                    val scrollIndex = listState.firstVisibleItemIndex
                    @Suppress("UNUSED_VARIABLE")
                    val scrollOffset = listState.firstVisibleItemScrollOffset

                    val visibleItems = listState.layoutInfo.visibleItemsInfo
                    if (visibleItems.isEmpty() || state.messages.isEmpty()) {
                        return@derivedStateOf FloatingDateInfo(dateText = "", pushOffsetPx = 0f, isVisible = false)
                    }

                    // In reverseLayout = true, the item with the highest index in visibleItemsInfo is the top-most visible message on screen.
                    val topItem = visibleItems.maxByOrNull { it.index }
                        ?: return@derivedStateOf FloatingDateInfo(dateText = "", pushOffsetPx = 0f, isVisible = false)

                    val topMsg = state.messages.getOrNull(topItem.index)
                        ?: return@derivedStateOf FloatingDateInfo(dateText = "", pushOffsetPx = 0f, isVisible = false)

                    val topDateText = formatDatePill(topMsg.date)

                    var pushOffset = 0f
                    for (item in visibleItems) {
                        if (item.index >= topItem.index) continue

                        val msg = state.messages.getOrNull(item.index) ?: continue
                        val prevMsg = state.messages.getOrNull(item.index + 1)
                        val isNewDay = prevMsg == null || !isSameDay(msg.date, prevMsg.date)

                        if (isNewDay) {
                            val distancePx = (item.offset - topItem.offset).toFloat()
                            if (distancePx in 0f..pillApproxHeightPx) {
                                pushOffset = distancePx - pillApproxHeightPx
                                break
                            }
                        }
                    }

                    FloatingDateInfo(
                        dateText = topDateText,
                        pushOffsetPx = pushOffset,
                        isVisible = topDateText.isNotEmpty()
                    )
                }
            }

            val isScrollInProgress = listState.isScrollInProgress
            val datePillAlpha = remember { androidx.compose.animation.core.Animatable(0f) }

            LaunchedEffect(isScrollInProgress) {
                if (isScrollInProgress) {
                    datePillAlpha.animateTo(1f, animationSpec = tween(150))
                } else {
                    kotlinx.coroutines.delay(1500)
                    datePillAlpha.animateTo(0f, animationSpec = tween(350))
                }
            }

            if (floatingDateInfo.isVisible && datePillAlpha.value > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .graphicsLayer {
                            translationY = floatingDateInfo.pushOffsetPx
                            alpha = datePillAlpha.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    DatePill(
                        dateText = floatingDateInfo.dateText
                    )
                }
            }
        }

        if (viewerInitialIndex != -1) {
            ImageViewer(
                imageUrls = viewerImages,
                initialIndex = viewerInitialIndex,
                onDismiss = { viewerInitialIndex = -1 }
            )
        }

        // Input Bar
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    inputBarTopY = coordinates.positionInRoot().y
                }
        ) {
            if (!state.canSendMessages) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Вы больше не можете отправлять сообщения",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column {
                    // Forward preview
                    AnimatedVisibility(visible = state.forwardedMessages.isNotEmpty()) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Forward, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val count = state.forwardedMessages.size
                                val subtitle = state.forwardedMessages.take(2).joinToString(", ") { msg ->
                                    val authorName = state.authors[msg.fromId]?.name ?: "ID ${msg.fromId}"
                                    when {
                                        msg.text.isNotBlank() -> "$authorName: ${msg.text}"
                                        msg.attachments.isNotEmpty() -> {
                                            val gift = msg.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Gift>().firstOrNull()
                                            val transfer = msg.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.MoneyTransfer>().firstOrNull()
                                            when {
                                                gift != null -> "$authorName: [Подарок]"
                                                transfer != null -> "$authorName: [Перевод голосов]"
                                                else -> "$authorName: [Вложение]"
                                            }
                                        }
                                        msg.fwdMessages.isNotEmpty() -> "$authorName: [Пересланное сообщение]"
                                        else -> "$authorName: ${com.deliriousvoid.openvkmatcha.Constants.UNSUPPORTED_MESSAGE_TEXT}"
                                    }
                                }
                                Text("Пересылаемые сообщения ($count)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                if (subtitle.isNotBlank()) {
                                    Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = viewModel::cancelForward) { Icon(Icons.Default.Close, null) }
                        }
                    }
                    AnimatedVisibility(visible = state.replyingTo != null) {
                        state.replyingTo?.let {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.Reply, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val authorName = state.authors[it.fromId]?.name ?: "ID ${it.fromId}"
                                    val replyText = when {
                                        it.text.isNotBlank() -> it.text
                                        it.stickerId != null || it.attachments.any { att -> att is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Sticker } -> "[Стикер]"
                                        it.attachments.isNotEmpty() -> {
                                            val audio = it.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Audio>().firstOrNull()
                                            val gift = it.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Gift>().firstOrNull()
                                            val transfer = it.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.MoneyTransfer>().firstOrNull()
                                            val photo = it.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Photo>().firstOrNull()
                                            val video = it.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Video>().firstOrNull()
                                            val doc = it.attachments.filterIsInstance<com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.Doc>().firstOrNull()
                                            when {
                                                audio != null -> {
                                                    val artist = audio.artist.trim()
                                                    val title = audio.title.trim()
                                                    when {
                                                        artist.isNotBlank() && title.isNotBlank() -> "[♫ $artist - $title]"
                                                        title.isNotBlank() -> "[♫ $title]"
                                                        artist.isNotBlank() -> "[♫ $artist]"
                                                        else -> "[♫ Аудиозапись]"
                                                    }
                                                }
                                                photo != null -> "[Фотография]"
                                                video != null -> "[Видеозапись]"
                                                doc != null -> "[Документ: ${doc.title}]"
                                                gift != null -> if (!gift.message.isNullOrBlank()) "[Подарок: ${gift.message}]" else "[Подарок]"
                                                transfer != null -> if (!transfer.message.isNullOrBlank()) "[Перевод: ${transfer.amount} голосов - ${transfer.message}]" else "[Перевод: ${transfer.amount} голосов]"
                                                else -> matchaStringResource(R.string.attachment)
                                            }
                                        }
                                        it.fwdMessages.isNotEmpty() -> "[Пересланное сообщение]"
                                        it.replyMessage != null -> "[Ответ на сообщение]"
                                        else -> com.deliriousvoid.openvkmatcha.Constants.UNSUPPORTED_MESSAGE_TEXT
                                    }
                                    Text("Ответ $authorName", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(replyText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = viewModel::cancelReply) { Icon(Icons.Default.Close, null) }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.editingMessage != null) {
                        state.editingMessage?.let {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Редактирование", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(it.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = viewModel::cancelEdit) { Icon(Icons.Default.Close, null) }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.pendingAttachments.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.pendingAttachments) { attachment ->
                                PendingAttachmentItem(
                                    attachment = attachment,
                                    onRemove = { viewModel.removeAttachment(attachment) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .padding(8.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = state.inputText.isEmpty(),
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            IconButton(onClick = {
                                if (!showStickerPicker) {
                                    showStickerPicker = true
                                    viewModel.loadStickerPacks()
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                } else {
                                    showStickerPicker = false
                                    focusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                            }) {
                                Icon(
                                    imageVector = if (showStickerPicker) Icons.Default.Keyboard else Icons.Default.Mood,
                                    contentDescription = "Стикеры"
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.inputText,
                            onValueChange = viewModel::updateInput,
                            placeholder = { Text(matchaStringResource(R.string.chat_input_placeholder)) },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused && showStickerPicker) {
                                        showStickerPicker = false
                                    }
                                },
                            maxLines = 5,
                            shape = RoundedCornerShape(24.dp),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            )
                        )

                        Box {
                            IconButton(
                                onClick = { showAttachmentMenu = true },
                                enabled = state.pendingAttachments.size < 10 && !state.isSending
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = "Прикрепить вложение"
                                )
                            }

                            DropdownMenu(
                                expanded = showAttachmentMenu,
                                onDismissRequest = { showAttachmentMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(matchaStringResource(R.string.attachment_photo)) },
                                    leadingIcon = { Icon(Icons.Default.Photo, null) },
                                    onClick = {
                                        showAttachmentMenu = false
                                        photoPickerLauncher.launch("image/*")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(matchaStringResource(R.string.graffiti)) },
                                    leadingIcon = { Icon(Icons.Default.Gesture, null) },
                                    onClick = {
                                        showAttachmentMenu = false
                                        onOpenGraffiti()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(matchaStringResource(R.string.attachment_audio)) },
                                    leadingIcon = { Icon(Icons.Default.MusicNote, null) },
                                    onClick = {
                                        showAttachmentMenu = false
                                        showMusicPicker = true
                                    }
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                showStickerPicker = false
                                viewModel.sendMessage()
                            },
                            enabled = (state.inputText.isNotBlank() || state.pendingAttachments.isNotEmpty() || state.forwardedMessages.isNotEmpty() || state.editingMessage != null) && !state.isSending,
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, null)
                        }
                    }

                    AnimatedVisibility(visible = showStickerPicker) {
                        StickerPickerPanel(
                            stickerPacks = state.stickerPacks,
                            recentStickers = state.recentStickers,
                            isLoading = state.isLoadingStickers,
                            onStickerSelected = { sticker ->
                                viewModel.sendSticker(sticker)
                                showStickerPicker = false
                            }
                        )
                    }
                }
            }
        }
    }

    if (isExiting) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {}
        )
    }
}

    messagesToDelete?.let { msgs ->
        val allOutgoing = msgs.all { it.isOutgoing }
        AlertDialog(
            onDismissRequest = { messagesToDelete = null },
            title = { Text(if (msgs.size > 1) "Удалить сообщения?" else "Удалить сообщение?") },
            text = {
                Text(
                    if (msgs.size > 1)
                        "Выберите параметр удаления для ${msgs.size} сообщений"
                    else
                        "Вы уверены, что хотите удалить это сообщение?"
                )
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (allOutgoing) {
                        TextButton(onClick = {
                            viewModel.deleteMessages(msgs.map { it.id }, forAll = true)
                            selectedMessages = emptySet()
                            messagesToDelete = null
                        }) {
                            Text("Удалить у всех", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = {
                        viewModel.deleteMessages(msgs.map { it.id }, forAll = false)
                        selectedMessages = emptySet()
                        messagesToDelete = null
                    }) {
                        Text("Удалить у себя", color = if (!allOutgoing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { messagesToDelete = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showMusicPicker) {
        MusicPickerBottomSheet(
            onDismiss = { showMusicPicker = false },
            onTrackSelect = { track ->
                showMusicPicker = false
                viewModel.addExistingAttachment(
                    "audio${track.ownerId}_${track.id}",
                    AttachmentType.AUDIO,
                    "${track.artist} - ${track.title}"
                )
            }
        )
    }

    if (state.messagesToForward != null) {
        ForwardRecipientBottomSheet(
            messagesToForward = state.messagesToForward!!,
            conversations = state.forwardDialogs,
            isLoading = state.isLoadingForwardDialogs,
            currentPeerId = peerId,
            onDismiss = viewModel::closeForwardPicker,
            onSelectRecipient = { targetPeerId, targetTitle ->
                val msgsToForward = state.messagesToForward!!
                if (targetPeerId == peerId) {
                    viewModel.confirmForwardToCurrentChat()
                } else {
                    viewModel.closeForwardPicker()
                    selectedMessages = emptySet()
                    AppEvents.setPendingForward(targetPeerId, msgsToForward)
                    onOpenChat(targetPeerId, targetTitle)
                }
            }
        )
    }
}

private fun formatPeerStatus(peer: com.deliriousvoid.openvkmatcha.data.model.Peer?): String? {
    if (peer == null || peer.id == 0) return null
    return when (peer.type) {
        com.deliriousvoid.openvkmatcha.data.model.PeerType.USER -> {
            if (peer.online) {
                "В сети"
            } else if (peer.lastSeen != null && peer.lastSeen.time > 0) {
                val timeStr = com.deliriousvoid.openvkmatcha.ui.util.formatTimeAgo(peer.lastSeen.time)
                if (timeStr.isNotBlank()) "был(а) в сети $timeStr" else "не в сети"
            } else {
                "не в сети"
            }
        }
        com.deliriousvoid.openvkmatcha.data.model.PeerType.GROUP -> "сообщество"
        com.deliriousvoid.openvkmatcha.data.model.PeerType.CHAT -> {
            val count = peer.membersCount
            if (count != null && count > 0) "$count участников" else "беседа"
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableConversationItem(
    conversation: com.deliriousvoid.openvkmatcha.data.model.Conversation,
    swipeLeftAction: ChatSwipeAction,
    swipeRightAction: ChatSwipeAction,
    onPerformAction: (com.deliriousvoid.openvkmatcha.data.model.Conversation, ChatSwipeAction) -> Unit,
    typingStatus: String? = null,
    draftText: String? = null,
    isSelected: Boolean = false,
    showDragHandle: Boolean = false,
    isDragging: Boolean = false,
    draggingOffset: Float = 0f,
    onDragStart: (() -> Unit)? = null,
    onDrag: ((Float) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (swipeLeftAction == ChatSwipeAction.NONE && swipeRightAction == ChatSwipeAction.NONE) {
        ConversationItem(
            conversation = conversation,
            typingStatus = typingStatus,
            draftText = draftText,
            isSelected = isSelected,
            showDragHandle = showDragHandle,
            isDragging = isDragging,
            draggingOffset = draggingOffset,
            onDragStart = onDragStart,
            onDrag = onDrag,
            onDragEnd = onDragEnd,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )
        return
    }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val swipeOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val thresholdPx = with(density) { 90.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(androidx.compose.ui.graphics.RectangleShape)
    ) {
        val currentOffset = swipeOffset.value
        if (currentOffset != 0f) {
            val isSwipingLeft = currentOffset < 0f
            val activeAction = if (isSwipingLeft) swipeLeftAction else swipeRightAction

            if (activeAction != ChatSwipeAction.NONE) {
                val actionBgColor = when (activeAction) {
                    ChatSwipeAction.NONE -> MaterialTheme.colorScheme.surfaceVariant
                    ChatSwipeAction.MUTE -> Color(0xFFFF9800)
                    ChatSwipeAction.ARCHIVE -> Color(0xFF2196F3)
                    ChatSwipeAction.PIN -> Color(0xFF009688)
                    ChatSwipeAction.DELETE -> MaterialTheme.colorScheme.error
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(actionBgColor),
                    contentAlignment = if (isSwipingLeft) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activeAction.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { androidx.compose.ui.unit.IntOffset(swipeOffset.value.toInt(), 0) }
                .pointerInput(conversation.peer.id, swipeLeftAction, swipeRightAction) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            coroutineScope.launch {
                                val offset = swipeOffset.value
                                if (offset < -thresholdPx && swipeLeftAction != ChatSwipeAction.NONE) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPerformAction(conversation, swipeLeftAction)
                                } else if (offset > thresholdPx && swipeRightAction != ChatSwipeAction.NONE) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPerformAction(conversation, swipeRightAction)
                                }
                                swipeOffset.animateTo(0f, animationSpec = tween(200))
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                swipeOffset.animateTo(0f, animationSpec = tween(200))
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val newOffset = swipeOffset.value + dragAmount
                            val canSwipeLeft = swipeLeftAction != ChatSwipeAction.NONE
                            val canSwipeRight = swipeRightAction != ChatSwipeAction.NONE

                            val boundedOffset = when {
                                newOffset < 0f && canSwipeLeft -> newOffset.coerceAtLeast(-with(density) { 160.dp.toPx() })
                                newOffset > 0f && canSwipeRight -> newOffset.coerceAtMost(with(density) { 160.dp.toPx() })
                                else -> 0f
                            }

                            coroutineScope.launch {
                                swipeOffset.snapTo(boundedOffset)
                            }
                        }
                    )
                }
        ) {
            ConversationItem(
                conversation = conversation,
                typingStatus = typingStatus,
                draftText = draftText,
                isSelected = isSelected,
                showDragHandle = showDragHandle,
                isDragging = isDragging,
                draggingOffset = draggingOffset,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                onClick = onClick,
                onLongClick = onLongClick
            )
        }
    }
}



