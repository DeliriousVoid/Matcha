package com.deliriousvoid.openvkmatcha.ui.screens.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.deliriousvoid.openvkmatcha.data.model.LikersTarget
import com.deliriousvoid.openvkmatcha.ui.components.LikersBottomSheet
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.data.model.TopicComment
import com.deliriousvoid.openvkmatcha.ui.components.EmptyState
import com.deliriousvoid.openvkmatcha.ui.components.ErrorText
import com.deliriousvoid.openvkmatcha.ui.components.LoadingBox
import com.deliriousvoid.openvkmatcha.ui.components.CommentAttachmentsList
import com.deliriousvoid.openvkmatcha.data.model.AudioTrack
import com.deliriousvoid.openvkmatcha.data.model.PlaylistSource
import com.deliriousvoid.openvkmatcha.data.model.Document
import com.deliriousvoid.openvkmatcha.ui.viewmodel.MusicActionsViewModel
import com.deliriousvoid.openvkmatcha.ui.viewmodel.PlayerViewModel
import com.deliriousvoid.openvkmatcha.ui.viewmodel.BoardViewModel
import com.deliriousvoid.openvkmatcha.ui.util.formatTimeAgo
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.deliriousvoid.openvkmatcha.data.model.AttachmentType
import com.deliriousvoid.openvkmatcha.data.model.PendingAttachment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Description
import com.deliriousvoid.openvkmatcha.ui.screens.comments.PendingAttachmentItem
import com.deliriousvoid.openvkmatcha.ui.components.MusicPickerBottomSheet
import com.deliriousvoid.openvkmatcha.ui.components.VideoPickerBottomSheet
import com.deliriousvoid.openvkmatcha.ui.components.DocsPickerBottomSheet
import com.deliriousvoid.openvkmatcha.ui.components.ReportDialog
import com.deliriousvoid.openvkmatcha.ui.components.ParsedText
import com.deliriousvoid.openvkmatcha.ui.components.ImageViewer
import com.deliriousvoid.openvkmatcha.ui.theme.LocalExtraColors
import com.deliriousvoid.openvkmatcha.util.downloadDocument
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicCommentsScreen(
    groupId: Int,
    topicId: Int,
    title: String,
    vidGuess: Int? = null,
    onOpenProfile: (Any) -> Unit,
    onOpenPlaylist: (Int, Int, String) -> Unit = { _, _, _ -> },
    onOpenComments: (Int, Int) -> Unit = { _, _ -> },
    onOpenMusic: (Int, String) -> Unit = { _, _ -> },
    onOpenGraffiti: () -> Unit = {},
    resultGraffiti: android.net.Uri? = null,
    viewModel: BoardViewModel = viewModel(factory = BoardViewModel.factory(groupId, topicId, vidGuess)),
    musicActionsViewModel: MusicActionsViewModel = viewModel(factory = MusicActionsViewModel.factory()),
    playerViewModel: PlayerViewModel = viewModel(factory = PlayerViewModel.factory()),
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val musicActionsState by musicActionsViewModel.trackStates.collectAsState()
    val downloadedTracks by musicActionsViewModel.downloadedTracks.collectAsState()
    val currentTrack by playerViewModel.currentTrack.collectAsState()
    var showMusicPicker by remember { mutableStateOf(false) }
    var showVideoPicker by remember { mutableStateOf(false) }
    var showDocsPicker by remember { mutableStateOf(false) }
    var reportingComment by remember { mutableStateOf<TopicComment?>(null) }
    var viewerInitialIndex by remember { mutableIntStateOf(-1) }
    var activeCommentForViewer by remember { mutableStateOf<TopicComment?>(null) }
    var likersTarget by remember { mutableStateOf<LikersTarget?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.addAttachment(it, AttachmentType.PHOTO) }
    }

    var lastConsumedGraffiti by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(resultGraffiti) {
        if (resultGraffiti != null && resultGraffiti.toString() != lastConsumedGraffiti) {
            lastConsumedGraffiti = resultGraffiti.toString()
            viewModel.addAttachment(resultGraffiti, AttachmentType.GRAFFITI, name = "graffiti_${System.currentTimeMillis()}.png")
        }
    }

    val shouldLoadMore = remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisibleItem > totalItems - 5 && totalItems > 0
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value) {
            viewModel.loadMore()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.scrollToBottom.collect {
            listState.animateScrollToItem(state.comments.size)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadComments(refresh = true) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isResolvingVid -> LoadingBox(modifier = Modifier.fillMaxSize())
                state.isLoading && state.comments.isEmpty() -> LoadingBox(modifier = Modifier.fillMaxSize())
                state.error != null && state.comments.isEmpty() -> ErrorText(
                    message = state.error!!,
                    modifier = Modifier.fillMaxSize(),
                    onRetry = { viewModel.loadComments() }
                )
                state.comments.isEmpty() -> EmptyState(
                    message = matchaStringResource(R.string.topic_no_comments),
                    modifier = Modifier.fillMaxSize()
                )
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(state.threadedComments, key = { it.item.id }) { threadedItem ->
                            val comment = threadedItem.item
                            CommentItem(
                                comment = comment,
                                level = threadedItem.level,
                                isLastInThread = threadedItem.isLastInThread,
                                hasNextInThread = threadedItem.hasNextInThread,
                                onAuthorClick = { onOpenProfile(comment.fromId) },
                                onMentionClick = { onOpenProfile(it) },
                                onProfileClick = { onOpenProfile(it) },
                                onWallClick = onOpenComments,
                                onMusicClick = { onOpenMusic(it, "") },
                                onPlaylistClick = { oId, pId -> onOpenPlaylist(oId, pId, "") },
                                onReplyClick = { viewModel.replyTo(comment) },
                                onReportClick = { reportingComment = comment },
                                onLikeClick = { viewModel.toggleLike(comment) },
                                onLikeLongClick = { likersTarget = LikersTarget("topic_comment", -groupId, comment.id, comment.likeCount) },
                                onAudioClick = { tracks, index -> playerViewModel.play(tracks, index, PlaylistSource.LocalAudio(tracks)) },
                                onAudioToggleAdded = { musicActionsViewModel.toggleTrackAdded(it) },
                                onDownload = { musicActionsViewModel.downloadTrack(it) },
                                onShare = { /* Handle share */ },
                                onAddToQueue = { musicActionsViewModel.addToQueue(it) },
                                onPlayNext = { musicActionsViewModel.playNext(it) },
                                currentTrack = currentTrack,
                                isDownloaded = { id, ownerId -> musicActionsViewModel.isDownloaded(id, ownerId) },
                                getTrackState = { musicActionsViewModel.getTrack(it) },
                                onDocumentDownload = { downloadDocument(it) },
                                onPollVote = { answers -> viewModel.votePoll(comment, answers) },
                                onImageClick = {
                                    activeCommentForViewer = comment
                                    viewerInitialIndex = it
                                }
                            )
                            if (threadedItem.level == 0 && !threadedItem.hasNextInThread || (threadedItem.level == 1 && threadedItem.isLastInThread)) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            }
                        }
                        if (state.isLoadingMore) {
                            item {
                                LoadingBox(modifier = Modifier.padding(16.dp))
                            }
                        }
                    }
                }
            }
        }

        CommentInput(
            text = state.inputText,
            isSending = state.isSending,
            isAdmin = state.isAdmin,
            fromGroup = state.fromGroup,
            isDeveloperMode = state.isDeveloperMode,
            pendingAttachments = state.pendingAttachments,
            replyingTo = state.replyingTo,
            onCancelReply = viewModel::cancelReply,
            onTextChange = viewModel::updateInput,
            onFromGroupChange = viewModel::setFromGroup,
            onRemoveAttachment = viewModel::removeAttachment,
            onAddPhoto = { photoPicker.launch("image/*") },
            onAddGraffiti = onOpenGraffiti,
            onAddVideo = { showVideoPicker = true },
            onAddAudio = { showMusicPicker = true },
            onAddDoc = { showDocsPicker = true },
            onSend = { viewModel.postComment(state.inputText) }
        )
    }

    if (showMusicPicker) {
        MusicPickerBottomSheet(
            onDismiss = { showMusicPicker = false },
            onTrackSelect = { track ->
                viewModel.addExistingAttachment(
                    attachmentString = "audio${track.ownerId}_${track.id}",
                    type = AttachmentType.AUDIO,
                    name = "${track.artist} - ${track.title}"
                )
                showMusicPicker = false
            }
        )
    }

    if (showVideoPicker) {
        VideoPickerBottomSheet(
            onDismiss = { showVideoPicker = false },
            onVideoSelect = { video ->
                viewModel.addExistingAttachment(
                    attachmentString = "video${video.ownerId}_${video.id}",
                    type = AttachmentType.VIDEO,
                    name = video.title
                )
                showVideoPicker = false
            }
        )
    }

    if (showDocsPicker) {
        DocsPickerBottomSheet(
            onDismiss = { showDocsPicker = false },
            onDocSelect = { doc ->
                viewModel.addExistingAttachment(
                    attachmentString = "document${doc.ownerId}_${doc.id}",
                    type = AttachmentType.DOCUMENT,
                    name = doc.title
                )
                showDocsPicker = false
            }
        )
    }

    reportingComment?.let { comment ->
        ReportDialog(
            onDismiss = { reportingComment = null },
            onConfirm = { text ->
                viewModel.report("comment", comment.ownerId, comment.id, text)
                reportingComment = null
            }
        )
    }

    likersTarget?.let { target ->
        LikersBottomSheet(
            target = target,
            onDismiss = { likersTarget = null },
            onOpenProfile = { onOpenProfile(it) }
        )
    }

    if (viewerInitialIndex != -1 && activeCommentForViewer != null) {
        val comment = activeCommentForViewer!!
        val gifDocs = comment.documents.filter { it.ext.lowercase() == "gif" || it.type == 3 || !it.previewGifUrl.isNullOrBlank() || (it.url != null && it.url.lowercase().contains("gif")) }
        val allImageUrls = comment.imageUrls + gifDocs.mapNotNull { if (it.ext.lowercase() == "gif" || (it.url != null && it.url.lowercase().contains("gif"))) it.url ?: it.previewGifUrl else it.previewGifUrl ?: it.url }

        ImageViewer(
            imageUrls = allImageUrls,
            initialIndex = viewerInitialIndex,
            onDismiss = {
                viewerInitialIndex = -1
                activeCommentForViewer = null
            }
        )
    }
}

@Composable
private fun CommentItem(
    comment: TopicComment,
    level: Int = 0,
    isLastInThread: Boolean = false,
    hasNextInThread: Boolean = false,
    onAuthorClick: () -> Unit,
    onMentionClick: (Int) -> Unit = {},
    onProfileClick: (String) -> Unit = {},
    onWallClick: (Int, Int) -> Unit = { _, _ -> },
    onMusicClick: (Int) -> Unit = {},
    onPlaylistClick: (Int, Int) -> Unit = { _, _ -> },
    onReplyClick: () -> Unit = {},
    onReportClick: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onLikeLongClick: () -> Unit = {},
    onAudioClick: (List<AudioTrack>, Int) -> Unit = { _, _ -> },
    onAudioToggleAdded: (AudioTrack) -> Unit = {},
    onDownload: (AudioTrack) -> Unit = {},
    onShare: (AudioTrack) -> Unit = {},
    onAddToQueue: (AudioTrack) -> Unit = {},
    onPlayNext: (AudioTrack) -> Unit = {},
    currentTrack: AudioTrack? = null,
    isDownloaded: (Int, Int) -> Boolean = { _, _ -> false },
    getTrackState: (AudioTrack) -> AudioTrack = { it },
    onDocumentDownload: (Document) -> Unit = {},
    onPollVote: (List<Int>) -> Unit = {},
    onImageClick: (Int) -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (level > 0) 24.dp else 0.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 2.dp.toPx()
            val avatarSizeRoot = 40.dp.toPx()
            val avatarSizeReply = 32.dp.toPx()
            val padding = 16.dp.toPx()
            val indent = 24.dp.toPx()
            
            val rootCenterX = padding + avatarSizeRoot / 2
            
            if (level == 0) {
                if (hasNextInThread) {
                    drawLine(
                        color = primaryColor.copy(alpha = 0.6f),
                        start = androidx.compose.ui.geometry.Offset(rootCenterX, padding + avatarSizeRoot),
                        end = androidx.compose.ui.geometry.Offset(rootCenterX, size.height),
                        strokeWidth = strokeWidth
                    )
                }
            } else {
                val threadLineX = rootCenterX - indent
                
                drawLine(
                    color = primaryColor.copy(alpha = 0.6f),
                    start = androidx.compose.ui.geometry.Offset(threadLineX, 0f),
                    end = androidx.compose.ui.geometry.Offset(threadLineX, if (hasNextInThread) size.height else padding + avatarSizeReply / 2),
                    strokeWidth = strokeWidth
                )
                drawLine(
                    color = primaryColor.copy(alpha = 0.6f),
                    start = androidx.compose.ui.geometry.Offset(threadLineX, padding + avatarSizeReply / 2),
                    end = androidx.compose.ui.geometry.Offset(padding, padding + avatarSizeReply / 2),
                    strokeWidth = strokeWidth
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            AsyncImage(
                model = comment.authorAvatar,
                contentDescription = null,
                modifier = Modifier
                    .size(if (level > 0) 32.dp else 40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onAuthorClick() },
                contentScale = ContentScale.Crop
            )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onAuthorClick)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTimeAgo(comment.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(matchaStringResource(R.string.action_copy_text)) },
                            onClick = {
                                showMenu = false
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(comment.text))
                            }
                        )
                        if (com.deliriousvoid.openvkmatcha.util.StringUtils.isCopyRawJsonEnabled(context)) {
                            DropdownMenuItem(
                                text = { Text(matchaStringResource(R.string.action_copy_raw_json)) },
                                leadingIcon = { Icon(Icons.Default.Code, null) },
                                onClick = {
                                    showMenu = false
                                    val jsonText = comment.rawJson ?: "{ \"id\": ${comment.id}, \"text\": \"${comment.text}\" }"
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(jsonText))
                                    android.widget.Toast.makeText(context, R.string.json_copied, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(matchaStringResource(R.string.action_report)) },
                            onClick = { showMenu = false; onReportClick() }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            
            ParsedText(
                text = comment.text,
                onMentionClick = onMentionClick,
                onProfileClick = onProfileClick,
                onWallClick = onWallClick,
                onMusicClick = onMusicClick,
                onPlaylistClick = onPlaylistClick,
                style = MaterialTheme.typography.bodyMedium
            )
            
            CommentAttachmentsList(
                imageUrls = comment.imageUrls,
                videos = comment.videos,
                audios = comment.audios,
                documents = comment.documents,
                poll = comment.poll,
                sticker = comment.sticker,
                onAudioClick = onAudioClick,
                onAudioToggleAdded = onAudioToggleAdded,
                onAudioDownload = onDownload,
                onAudioShare = onShare,
                onAudioAddToQueue = onAddToQueue,
                onAudioPlayNext = onPlayNext,
                currentTrack = currentTrack,
                isDownloaded = isDownloaded,
                getTrackState = getTrackState,
                onDocumentDownload = onDocumentDownload,
                onPollVote = onPollVote,
                onImageClick = onImageClick
            )

            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.combinedClickable(
                        onClick = { onLikeClick() },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLikeLongClick()
                        }
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (comment.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (comment.isLiked) LocalExtraColors.current.like else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    if (comment.likeCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = comment.likeCount.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = matchaStringResource(R.string.reply),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onReplyClick() }
                )
            }
        }
    }
}
}

@Composable
private fun CommentInput(
    text: String,
    isSending: Boolean,
    isAdmin: Boolean = false,
    fromGroup: Boolean = false,
    isDeveloperMode: Boolean = false,
    pendingAttachments: List<PendingAttachment> = emptyList(),
    replyingTo: TopicComment? = null,
    onCancelReply: () -> Unit = {},
    onTextChange: (String) -> Unit,
    onFromGroupChange: (Boolean) -> Unit = {},
    onRemoveAttachment: (PendingAttachment) -> Unit,
    onAddPhoto: () -> Unit,
    onAddGraffiti: () -> Unit = {},
    onAddVideo: () -> Unit,
    onAddAudio: () -> Unit,
    onAddDoc: () -> Unit,
    onSend: () -> Unit
) {
    var showAttachMenu by remember { mutableStateOf(false) }
    var textFieldValue by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }

    LaunchedEffect(text) {
        if (text != textFieldValue.text) {
            textFieldValue = textFieldValue.copy(
                text = text,
                selection = TextRange(text.length)
            )
        }
    }

    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            if (isAdmin) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFromGroupChange(!fromGroup) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = fromGroup,
                        onCheckedChange = { onFromGroupChange(it) },
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        matchaStringResource(R.string.post_from_group),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (replyingTo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = matchaStringResource(R.string.reply_to_user, replyingTo.authorName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    IconButton(onClick = onCancelReply, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            if (pendingAttachments.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    items(pendingAttachments) { attachment ->
                        PendingAttachmentItem(
                            attachment = attachment,
                            onRemove = { onRemoveAttachment(attachment) }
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
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = {
                        textFieldValue = it
                        if (text != it.text) {
                            onTextChange(it.text)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(matchaStringResource(R.string.enter_message)) },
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
                        onClick = { showAttachMenu = true },
                        enabled = pendingAttachments.size < 10 && !isSending
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = matchaStringResource(R.string.attach)
                        )
                    }

                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(matchaStringResource(R.string.attachment_photo)) },
                            leadingIcon = { Icon(Icons.Default.Photo, null) },
                            onClick = { showAttachMenu = false; onAddPhoto() }
                        )
                        DropdownMenuItem(
                            text = { Text(matchaStringResource(R.string.graffiti)) },
                            leadingIcon = { Icon(Icons.Default.Gesture, null) },
                            onClick = { showAttachMenu = false; onAddGraffiti() }
                        )
                        if (isDeveloperMode) {
                            DropdownMenuItem(
                                text = { Text(matchaStringResource(R.string.attachment_video)) },
                                leadingIcon = { Icon(Icons.Default.Videocam, null) },
                                onClick = { showAttachMenu = false; onAddVideo() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(matchaStringResource(R.string.attachment_audio)) },
                            leadingIcon = { Icon(Icons.Default.MusicNote, null) },
                            onClick = { showAttachMenu = false; onAddAudio() }
                        )
                        if (isDeveloperMode) {
                            DropdownMenuItem(
                                text = { Text(matchaStringResource(R.string.attachment_document)) },
                                leadingIcon = { Icon(Icons.Default.Description, null) },
                                onClick = { showAttachMenu = false; onAddDoc() }
                            )
                        }
                    }
                }
                
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp).padding(8.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(
                        onClick = onSend,
                        enabled = text.isNotBlank() || pendingAttachments.isNotEmpty(),
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = matchaStringResource(R.string.action_send)
                        )
                    }
                }
            }
        }
    }
}
