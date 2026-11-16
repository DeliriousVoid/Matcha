package com.deliriousvoid.openvkmatcha.ui.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.components.EmptyState
import com.deliriousvoid.openvkmatcha.ui.components.ThemedPopupBackground
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.util.getAgeWord
import com.deliriousvoid.openvkmatcha.ui.theme.LocalExtraColors
import com.deliriousvoid.openvkmatcha.ui.viewmodel.ExploreViewModel
import com.deliriousvoid.openvkmatcha.ui.viewmodel.FriendBirthday

data class ExploreFeature(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val color: Color = Color.Transparent
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    onOpenFeature: (String) -> Unit,
    onOpenWebView: (String, String) -> Unit,
    onOpenProfile: (Int) -> Unit,
    onSendGift: (Int) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val greeting = viewModel.getGreeting()
    val baseUrl = com.deliriousvoid.openvkmatcha.OpenVKMatchaApp.instance.api.baseUrl
    var showFullBirthdaysBottomSheet by remember { mutableStateOf(false) }

    val openBirthdaysTrigger by com.deliriousvoid.openvkmatcha.util.AppEvents.openBirthdaysTrigger.collectAsState()
    LaunchedEffect(openBirthdaysTrigger) {
        if (openBirthdaysTrigger) {
            showFullBirthdaysBottomSheet = true
            com.deliriousvoid.openvkmatcha.util.AppEvents.consumeOpenBirthdaysTrigger()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Greeting Header
        state.user?.let { user ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .clickable { onOpenProfile(user.id) }
            ) {
                AsyncImage(
                    model = user.photo200,
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "$greeting,",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${user.firstName} ${user.lastName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        val musicTitle = matchaStringResource(R.string.explore_music)
        val videosTitle = matchaStringResource(R.string.title_videos)
        val docsTitle = matchaStringResource(R.string.title_documents)
        val friendsTitle = matchaStringResource(R.string.title_friends)
        val groupsTitle = matchaStringResource(R.string.title_groups)
        val eventsTitle = matchaStringResource(R.string.title_events)
        val notesTitle = matchaStringResource(R.string.title_notes)
        val chatsTitle = matchaStringResource(R.string.explore_chats)
        val gamesTitle = matchaStringResource(R.string.explore_games)

        // Features Grid
        val features = remember(musicTitle, videosTitle, docsTitle, friendsTitle, groupsTitle, eventsTitle, notesTitle, chatsTitle, gamesTitle) {
            listOf(
                ExploreFeature(musicTitle, Icons.Default.MusicNote, { onOpenFeature("music") }),
                ExploreFeature(videosTitle, Icons.Default.Movie, { onOpenFeature("video") }),
                ExploreFeature(docsTitle, Icons.Default.Description, { onOpenFeature("docs") }),
                ExploreFeature(friendsTitle, Icons.Default.People, { onOpenFeature("friends") }),
                ExploreFeature(groupsTitle, Icons.Default.Groups, { onOpenFeature("groups") }),
                ExploreFeature(eventsTitle, Icons.Default.Event, { onOpenFeature("events") }),
                ExploreFeature(notesTitle, Icons.AutoMirrored.Filled.StickyNote2, { onOpenFeature("notes") }),
                ExploreFeature(chatsTitle, Icons.AutoMirrored.Filled.Chat, { onOpenFeature("messages") }),
                ExploreFeature(gamesTitle, Icons.Default.VideogameAsset, { 
                    onOpenWebView("$baseUrl/search?q=&section=apps", gamesTitle) 
                })
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            features.chunked(3).forEach { rowFeatures ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowFeatures.forEach { feature ->
                        Box(modifier = Modifier.weight(1f)) {
                            FeatureItem(feature)
                        }
                    }
                    // Fill empty slots if last row has < 3 items
                    if (rowFeatures.size < 3) {
                        repeat(3 - rowFeatures.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        val topUpTitle = matchaStringResource(R.string.explore_wallet_top_up_title)
        val voucherTitle = matchaStringResource(R.string.explore_voucher)

        // Wallet Section
        WalletSection(
            balance = state.balance,
            onTopUp = { onOpenWebView("$baseUrl/settings?act=finance", topUpTitle) },
            onVoucher = { onOpenWebView("$baseUrl/settings?act=finance", voucherTitle) },
            onTransfer = { onOpenFeature("transfer") }
        )
        
        Spacer(modifier = Modifier.height(24.dp))

        // Birthdays Section (Under Wallet)
        if (state.birthdays.isNotEmpty()) {
            BirthdaysSection(
                birthdays = state.birthdays,
                onOpenProfile = onOpenProfile,
                onSendGift = onSendGift,
                onShowAll = { showFullBirthdaysBottomSheet = true }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showFullBirthdaysBottomSheet) {
        FullBirthdaysBottomSheet(
            birthdays = state.birthdays,
            onDismiss = { showFullBirthdaysBottomSheet = false },
            onOpenProfile = onOpenProfile,
            onSendGift = onSendGift
        )
    }
}

@Composable
fun BirthdaysSection(
    birthdays: List<FriendBirthday>,
    onOpenProfile: (Int) -> Unit,
    onSendGift: (Int) -> Unit,
    onShowAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Cake,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = matchaStringResource(R.string.explore_birthdays_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(onClick = onShowAll) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = matchaStringResource(R.string.explore_birthdays_show_all),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(birthdays, key = { it.user.id }) { item ->
                BirthdayItemCard(
                    item = item,
                    onOpenProfile = onOpenProfile,
                    onSendGift = onSendGift
                )
            }
        }
    }
}

@Composable
fun BirthdayItemCard(
    item: FriendBirthday,
    onOpenProfile: (Int) -> Unit,
    onSendGift: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier.width(120.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
        ) {
            // Avatar
            AsyncImage(
                model = item.user.photo200,
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable { onOpenProfile(item.user.id) },
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Name
            Text(
                text = "${item.user.firstName}\n${item.user.lastName}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp,
                modifier = Modifier
                    .height(34.dp)
                    .clickable { onOpenProfile(item.user.id) }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Birthday
            Text(
                text = item.formattedDate,
                style = MaterialTheme.typography.labelSmall,
                color = if (item.daysUntil == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (item.daysUntil == 0) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Gift Button
            IconButton(
                onClick = { onSendGift(item.user.id) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CardGiftcard,
                    contentDescription = matchaStringResource(R.string.action_send_gift),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullBirthdaysBottomSheet(
    birthdays: List<FriendBirthday>,
    onDismiss: () -> Unit,
    onOpenProfile: (Int) -> Unit,
    onSendGift: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val noParentScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return Velocity(0f, available.y)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = Color.Transparent
    ) {
        ThemedPopupBackground {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = matchaStringResource(R.string.explore_birthdays_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null)
                    }
                }

                if (birthdays.isEmpty()) {
                    EmptyState(
                        message = matchaStringResource(R.string.explore_birthdays_empty),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .nestedScroll(noParentScrollConnection),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(birthdays, key = { it.user.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = item.user.photo200,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                onDismiss()
                                                onOpenProfile(item.user.id)
                                            },
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onDismiss()
                                                onOpenProfile(item.user.id)
                                            }
                                    ) {
                                        Text(
                                            text = item.user.fullName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (item.ageNext != null) {
                                                "${item.formattedDate} • ${item.ageNext} ${getAgeWord(item.ageNext)}"
                                            } else {
                                                item.formattedDate
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (item.daysUntil == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (item.daysUntil == 0) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onDismiss()
                                            onSendGift(item.user.id)
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CardGiftcard,
                                            contentDescription = matchaStringResource(R.string.action_send_gift),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureItem(feature: ExploreFeature) {
    Surface(
        onClick = feature.onClick,
        modifier = Modifier
            .aspectRatio(1f)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = feature.title,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WalletSection(
    balance: Int,
    onTopUp: () -> Unit,
    onVoucher: () -> Unit,
    onTransfer: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = LocalExtraColors.current.wallet.copy(alpha = 0.8f)
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = matchaStringResource(R.string.explore_wallet),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                
                Text(
                    text = matchaStringResource(R.string.explore_balance_format, balance),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletButton(
                    label = matchaStringResource(R.string.explore_top_up),
                    icon = Icons.Default.Add,
                    onClick = onTopUp,
                    modifier = Modifier.weight(1f)
                )
                WalletButton(
                    label = matchaStringResource(R.string.explore_voucher),
                    icon = Icons.Default.ConfirmationNumber,
                    onClick = onVoucher,
                    modifier = Modifier.weight(1f)
                )
                WalletButton(
                    label = matchaStringResource(R.string.explore_transfer),
                    icon = Icons.AutoMirrored.Filled.Send,
                    onClick = onTransfer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun WalletButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
        }
    }
}
