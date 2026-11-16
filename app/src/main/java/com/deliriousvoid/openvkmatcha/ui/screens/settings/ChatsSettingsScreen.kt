package com.deliriousvoid.openvkmatcha.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.deliriousvoid.openvkmatcha.ui.components.SettingsSwitchItem
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.navigation.Routes
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.viewmodel.ChatSwipeAction
import com.deliriousvoid.openvkmatcha.ui.viewmodel.SettingsViewModel
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.TopBarState

@Composable
fun ChatsSettingsScreen(
    viewModel: SettingsViewModel,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val swipeLeftAction by viewModel.swipeLeftAction.collectAsState()
    val swipeRightAction by viewModel.swipeRightAction.collectAsState()
    val showNavBarNotifications by viewModel.showNavBarNotifications.collectAsState()
    val enableChatMarkdown by viewModel.enableChatMarkdown.collectAsState()

    val titleLabel = matchaStringResource(R.string.title_settings_chats)
    DisposableEffect(Unit) {
        AppEvents.setTopBarState(
            TopBarState(
                title = titleLabel,
                route = Routes.SETTINGS_CHATS
            )
        )
        onDispose {
            AppEvents.setTopBarState(null)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSwitchItem(
            title = matchaStringResource(R.string.settings_enable_chat_markdown),
            subtitle = matchaStringResource(R.string.settings_enable_chat_markdown_desc),
            checked = enableChatMarkdown,
            onCheckedChange = { viewModel.setEnableChatMarkdown(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        SettingsSwitchItem(
            title = matchaStringResource(R.string.settings_show_nav_bar_notifications),
            subtitle = matchaStringResource(R.string.settings_show_nav_bar_notifications_desc),
            checked = showNavBarNotifications,
            onCheckedChange = { viewModel.setShowNavBarNotifications(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Spacer(modifier = Modifier.height(24.dp))

        ChatSwipeGesturePicker(
            title = matchaStringResource(R.string.settings_chat_swipe_left_title),
            description = matchaStringResource(R.string.settings_chat_swipe_left_desc),
            isLeftSwipe = true,
            selectedAction = swipeLeftAction,
            onActionSelected = { viewModel.setSwipeLeftAction(it) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Spacer(modifier = Modifier.height(24.dp))

        ChatSwipeGesturePicker(
            title = matchaStringResource(R.string.settings_chat_swipe_right_title),
            description = matchaStringResource(R.string.settings_chat_swipe_right_desc),
            isLeftSwipe = false,
            selectedAction = swipeRightAction,
            onActionSelected = { viewModel.setSwipeRightAction(it) }
        )
    }
}

@Composable
private fun ChatSwipeGesturePicker(
    title: String,
    description: String,
    isLeftSwipe: Boolean,
    selectedAction: ChatSwipeAction,
    onActionSelected: (ChatSwipeAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Side: Skeleton Preview
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    SwipePreviewSkeleton(
                        action = selectedAction,
                        isLeftSwipe = isLeftSwipe
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right Side: Wheel Selector
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    SwipeActionWheelSelector(
                        selectedAction = selectedAction,
                        onActionSelected = onActionSelected
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SwipePreviewSkeleton(
    action: ChatSwipeAction,
    isLeftSwipe: Boolean,
    modifier: Modifier = Modifier
) {
    val targetBgColor = when (action) {
        ChatSwipeAction.NONE -> MaterialTheme.colorScheme.surfaceVariant
        ChatSwipeAction.MUTE -> MaterialTheme.colorScheme.secondary
        ChatSwipeAction.ARCHIVE -> MaterialTheme.colorScheme.tertiary
        ChatSwipeAction.PIN -> MaterialTheme.colorScheme.primary
        ChatSwipeAction.DELETE -> MaterialTheme.colorScheme.error
    }

    val actionBgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(250),
        label = "ActionBgColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceDim),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isLeftSwipe) {
                // Right swipe: Action box on the left
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(actionBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = action,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.6f, animationSpec = tween(200)) + fadeIn(animationSpec = tween(200))) togetherWith
                                    (scaleOut(targetScale = 0.6f, animationSpec = tween(200)) + fadeOut(animationSpec = tween(200)))
                        },
                        label = "ActionIconRightSwipe"
                    ) { targetAction ->
                        val actionIconColor = when (targetAction) {
                            ChatSwipeAction.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                            ChatSwipeAction.MUTE -> MaterialTheme.colorScheme.onSecondary
                            ChatSwipeAction.ARCHIVE -> MaterialTheme.colorScheme.onTertiary
                            ChatSwipeAction.PIN -> MaterialTheme.colorScheme.onPrimary
                            ChatSwipeAction.DELETE -> MaterialTheme.colorScheme.onError
                        }
                        Icon(
                            imageVector = targetAction.icon,
                            contentDescription = null,
                            tint = actionIconColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
            }

            // Chat Skeleton Item
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Avatar placeholder
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Text lines skeleton
                    Column(
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                        )
                    }
                }
            }

            if (isLeftSwipe) {
                Spacer(modifier = Modifier.width(6.dp))

                // Left swipe: Action box on the right
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(actionBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = action,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.6f, animationSpec = tween(200)) + fadeIn(animationSpec = tween(200))) togetherWith
                                    (scaleOut(targetScale = 0.6f, animationSpec = tween(200)) + fadeOut(animationSpec = tween(200)))
                        },
                        label = "ActionIconLeftSwipe"
                    ) { targetAction ->
                        val actionIconColor = when (targetAction) {
                            ChatSwipeAction.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                            ChatSwipeAction.MUTE -> MaterialTheme.colorScheme.onSecondary
                            ChatSwipeAction.ARCHIVE -> MaterialTheme.colorScheme.onTertiary
                            ChatSwipeAction.PIN -> MaterialTheme.colorScheme.onPrimary
                            ChatSwipeAction.DELETE -> MaterialTheme.colorScheme.onError
                        }
                        Icon(
                            imageVector = targetAction.icon,
                            contentDescription = null,
                            tint = actionIconColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeActionWheelSelector(
    selectedAction: ChatSwipeAction,
    onActionSelected: (ChatSwipeAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = remember { ChatSwipeAction.entries }
    val currentIndex = options.indexOf(selectedAction).coerceAtLeast(0)
    val haptic = LocalHapticFeedback.current
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    var isScrollingDown by remember { mutableStateOf(true) }

    val prevIndex = (currentIndex - 1 + options.size) % options.size
    val nextIndex = (currentIndex + 1) % options.size

    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(currentIndex) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        if (dragAccumulator < -35f) {
                            isScrollingDown = true
                            onActionSelected(options[nextIndex])
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dragAccumulator = 0f
                        } else if (dragAccumulator > 35f) {
                            isScrollingDown = false
                            onActionSelected(options[prevIndex])
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dragAccumulator = 0f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Top Item (Previous - Looped)
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .fillMaxWidth()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        isScrollingDown = false
                        onActionSelected(options[prevIndex])
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = options[prevIndex],
                    transitionSpec = {
                        (slideInVertically(animationSpec = tween(200)) { height -> if (isScrollingDown) height else -height } +
                                fadeIn(animationSpec = tween(200))) togetherWith
                                (slideOutVertically(animationSpec = tween(200)) { height -> if (isScrollingDown) -height else height } +
                                        fadeOut(animationSpec = tween(200)))
                    },
                    label = "WheelTopText"
                ) { targetAction ->
                    Text(
                        text = targetAction.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top Line
            HorizontalDivider(
                color = primaryColor,
                thickness = 1.5.dp,
                modifier = Modifier.fillMaxWidth(0.9f)
            )

            // Center Item (Selected)
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = options[currentIndex],
                    transitionSpec = {
                        (slideInVertically(animationSpec = tween(200)) { height -> if (isScrollingDown) height else -height } +
                                fadeIn(animationSpec = tween(200))) togetherWith
                                (slideOutVertically(animationSpec = tween(200)) { height -> if (isScrollingDown) -height else height } +
                                        fadeOut(animationSpec = tween(200)))
                    },
                    label = "WheelCenterText"
                ) { targetAction ->
                    Text(
                        text = targetAction.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom Line
            HorizontalDivider(
                color = primaryColor,
                thickness = 1.5.dp,
                modifier = Modifier.fillMaxWidth(0.9f)
            )

            // Bottom Item (Next - Looped)
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .fillMaxWidth()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        isScrollingDown = true
                        onActionSelected(options[nextIndex])
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = options[nextIndex],
                    transitionSpec = {
                        (slideInVertically(animationSpec = tween(200)) { height -> if (isScrollingDown) height else -height } +
                                fadeIn(animationSpec = tween(200))) togetherWith
                                (slideOutVertically(animationSpec = tween(200)) { height -> if (isScrollingDown) -height else height } +
                                        fadeOut(animationSpec = tween(200)))
                    },
                    label = "WheelBottomText"
                ) { targetAction ->
                    Text(
                        text = targetAction.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
