package com.deliriousvoid.openvkmatcha.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.deliriousvoid.openvkmatcha.data.model.PlaylistSource
import com.deliriousvoid.openvkmatcha.data.model.Video
import com.deliriousvoid.openvkmatcha.ui.screens.board.TopicCommentsScreen
import com.deliriousvoid.openvkmatcha.ui.screens.board.TopicsScreen
import com.deliriousvoid.openvkmatcha.ui.screens.comments.CommentsScreen
import com.deliriousvoid.openvkmatcha.ui.screens.explore.*
import com.deliriousvoid.openvkmatcha.ui.screens.login.LoginScreen
import com.deliriousvoid.openvkmatcha.ui.screens.login.TwoFactorScreen
import com.deliriousvoid.openvkmatcha.ui.screens.main.MainScreen
import com.deliriousvoid.openvkmatcha.ui.screens.map.MapPickerScreen
import com.deliriousvoid.openvkmatcha.ui.screens.messages.*
import com.deliriousvoid.openvkmatcha.ui.screens.music.ListenBrainzPlaylistScreen
import com.deliriousvoid.openvkmatcha.ui.screens.music.MusicScreen
import com.deliriousvoid.openvkmatcha.ui.screens.music.PlaylistDetailsScreen
import com.deliriousvoid.openvkmatcha.ui.screens.music.UploadAudioScreen
import com.deliriousvoid.openvkmatcha.ui.screens.notifications.NotificationsScreen
import com.deliriousvoid.openvkmatcha.ui.screens.profile.*
import com.deliriousvoid.openvkmatcha.ui.screens.qr.QRDisplayScreen
import com.deliriousvoid.openvkmatcha.ui.screens.qr.QRScannerScreen
import com.deliriousvoid.openvkmatcha.ui.screens.search.GlobalSearchScreen
import com.deliriousvoid.openvkmatcha.ui.screens.settings.*
import com.deliriousvoid.openvkmatcha.ui.screens.splash.SplashScreen
import com.deliriousvoid.openvkmatcha.ui.screens.webview.WebViewScreen
import com.deliriousvoid.openvkmatcha.ui.util.LinkHandler
import com.deliriousvoid.openvkmatcha.ui.viewmodel.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deliriousvoid.openvkmatcha.ui.components.MiniPlayer
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.SearchCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    musicViewModel: MusicViewModel,
    feedViewModel: FeedViewModel,
    messagesViewModel: MessagesViewModel? = null,
    playerViewModel: PlayerViewModel,
    notificationsViewModel: NotificationsViewModel,
    settingsViewModel: SettingsViewModel,
    currentUserId: Int?,
    isOfflineMode: Boolean,
    selectedTab: MainTab,
    onTabChange: (MainTab) -> Unit,
    showCreatePlaylistDialog: Boolean,
    onShowCreatePlaylistDialogChange: (Boolean) -> Unit,
    onOpenVideo: (Video) -> Unit,
    coroutineScope: CoroutineScope,
    @Suppress("DEPRECATION")
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
) {
    val sharedMessagesViewModel: MessagesViewModel = messagesViewModel ?: viewModel(factory = MessagesViewModel.factory())

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = modifier.fillMaxSize(),
        enterTransition = { androidx.compose.animation.slideInHorizontally(initialOffsetX = { it }, animationSpec = androidx.compose.animation.core.tween(280)) + androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(280)) },
        exitTransition = { androidx.compose.animation.slideOutHorizontally(targetOffsetX = { -it / 3 }, animationSpec = androidx.compose.animation.core.tween(280)) + androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(280)) },
        popEnterTransition = {
            if (initialState.destination.route?.startsWith("chat/") == true || initialState.destination.route == Routes.CHAT) {
                androidx.compose.animation.EnterTransition.None
            } else {
                androidx.compose.animation.slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = androidx.compose.animation.core.tween(280)
                ) + androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(280))
            }
        },
        popExitTransition = { androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it }, animationSpec = androidx.compose.animation.core.tween(280)) + androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(280)) }
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Routes.loginRoute(false)) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
                onNavigateToMain = {
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.LOGIN,
            arguments = listOf(
                navArgument("canGoBack") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStackEntry ->
            val canGoBack = backStackEntry.arguments?.getBoolean("canGoBack") ?: false
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateTo2FA = { username, password, instance ->
                    navController.navigate(Routes.twoFactorRoute(username, password, instance))
                },
                onBack = if (canGoBack) { { navController.popBackStack() } } else null
            )
        }

        composable(
            route = Routes.TWO_FACTOR,
            arguments = listOf(
                navArgument("username") { type = NavType.StringType },
                navArgument("password") { type = NavType.StringType },
                navArgument("instance") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            val password = backStackEntry.arguments?.getString("password") ?: ""
            val instance = backStackEntry.arguments?.getString("instance") ?: ""
            TwoFactorScreen(
                username = username,
                password = password,
                instance = instance,
                onSuccess = {
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SEARCH) {
            val searchViewModel: GlobalSearchViewModel = viewModel(factory = GlobalSearchViewModel.factory())
            val downloadedTracksSet by musicViewModel.downloadedTracks.collectAsState()
            val currentTrack by playerViewModel.currentTrack.collectAsState()

            GlobalSearchScreen(
                onOpenProfile = { id -> navController.navigate(Routes.profileRoute(id)) },
                onOpenPlaylist = { ownerId, playlistId, title ->
                    navController.navigate(Routes.playlistRoute(ownerId, playlistId, title))
                },
                onPlayTrack = { tracks, index ->
                    val query = searchViewModel.uiState.value.searchQuery
                    playerViewModel.play(tracks, index, PlaylistSource.SearchAudio(query))
                },
                onToggleTrackAdded = { track -> searchViewModel.toggleTrackAdded(track) },
                onDownloadTrack = { track -> musicViewModel.downloadTrack(track) },
                onShareTrack = { track ->
                    val url = track.remoteUrl ?: track.url ?: ""
                    if (url.isNotEmpty()) clipboardManager.setText(AnnotatedString(url))
                },
                onAddToQueue = { track -> playerViewModel.playerManager.addToQueue(track) },
                onPlayNext = { track -> playerViewModel.playerManager.playNext(track) },
                currentTrackStableId = currentTrack?.stableId,
                downloadedTracks = downloadedTracksSet,
                viewModel = searchViewModel
            )
        }

        composable(Routes.MUSIC_SEARCH) {
            val searchViewModel: GlobalSearchViewModel = viewModel(factory = GlobalSearchViewModel.factory())
            val downloadedTracksSet by musicViewModel.downloadedTracks.collectAsState()
            val currentTrack by playerViewModel.currentTrack.collectAsState()

            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (AppEvents.searchCategory.value != SearchCategory.MUSIC && 
                    AppEvents.searchCategory.value != SearchCategory.MY_MUSIC &&
                    AppEvents.searchCategory.value != SearchCategory.DOWNLOADED &&
                    AppEvents.searchCategory.value != SearchCategory.PLAYLISTS) {
                    AppEvents.setSearchCategory(SearchCategory.MUSIC)
                }
            }

            GlobalSearchScreen(
                onOpenProfile = { id -> navController.navigate(Routes.profileRoute(id)) },
                onOpenPlaylist = { ownerId, playlistId, title ->
                    navController.navigate(Routes.playlistRoute(ownerId, playlistId, title))
                },
                onPlayTrack = { tracks, index ->
                    val query = searchViewModel.uiState.value.searchQuery
                    playerViewModel.play(tracks, index, PlaylistSource.SearchAudio(query))
                },
                onToggleTrackAdded = { track -> searchViewModel.toggleTrackAdded(track) },
                onDownloadTrack = { track -> musicViewModel.downloadTrack(track) },
                onShareTrack = { track ->
                    val url = track.remoteUrl ?: track.url ?: ""
                    if (url.isNotEmpty()) clipboardManager.setText(AnnotatedString(url))
                },
                onAddToQueue = { track -> playerViewModel.playerManager.addToQueue(track) },
                onPlayNext = { track -> playerViewModel.playerManager.playNext(track) },
                currentTrackStableId = currentTrack?.stableId,
                downloadedTracks = downloadedTracksSet,
                viewModel = searchViewModel
            )
        }

        composable(
            route = Routes.MAIN,
            popEnterTransition = {
                if (initialState.destination.route?.startsWith("chat/") == true || initialState.destination.route == Routes.CHAT) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    androidx.compose.animation.slideInHorizontally(
                        initialOffsetX = { -it / 3 },
                        animationSpec = androidx.compose.animation.core.tween(280)
                    ) + androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(280))
                }
            }
        ) {
            MainScreen(
                selectedTab = selectedTab,
                onTabChange = onTabChange,
                musicViewModel = musicViewModel,
                feedViewModel = feedViewModel,
                messagesViewModel = sharedMessagesViewModel,
                isOfflineMode = isOfflineMode,
                onOpenArchive = { navController.navigate(Routes.ARCHIVE) },
                onOpenChat = { peerId: Int, title: String ->
                    navController.navigate(Routes.chatRoute(peerId, title))
                },
                onCreateChat = {
                    navController.navigate(Routes.createChatRoute())
                },
                onOpenPlaylist = { ownerId: Int, playlistId: Int, title: String ->
                    navController.navigate(Routes.playlistRoute(ownerId, playlistId, title))
                },
                onOpenListenBrainzPlaylist = { mbid, title, thumbUrl ->
                    navController.navigate(Routes.listenBrainzPlaylistRoute(mbid, title, thumbUrl))
                },
                onOpenProfile = { target: Any ->
                    navController.navigate(Routes.profileRoute(target))
                },
                onOpenComments = { ownerId: Int, postId: Int ->
                    navController.navigate(Routes.commentsRoute(ownerId, postId))
                },
                onOpenFriends = { id: Int, name: String ->
                    navController.navigate(Routes.friendsRoute(id, name))
                },
                onOpenGroups = { id: Int, name: String ->
                    navController.navigate(Routes.groupsRoute(id, name))
                },
                onOpenMusic = { id: Int, name: String ->
                    navController.navigate(Routes.userMusicRoute(id, name))
                },
                onOpenGifts = { id: Int, name: String ->
                    navController.navigate(Routes.giftsRoute(id, name))
                },
                onOpenTopics = { id: Int, name: String ->
                    navController.navigate(Routes.topicsRoute(id, name))
                },
                onOpenFollowers = { id: Int, isGroup: Boolean, name: String ->
                    if (!isGroup) {
                        navController.navigate(Routes.friendsRoute(id, name, initialTab = 2))
                    } else {
                        navController.navigate(Routes.followersRoute(id, true, name))
                    }
                },
                onOpenPhotos = { id: Int, name: String ->
                    navController.navigate(Routes.photoAlbumsRoute(id, name))
                },
                onOpenEditProfile = {
                    navController.navigate(Routes.EDIT_PROFILE)
                },
                onOpenEditGroup = { groupId ->
                    navController.navigate(Routes.editGroupRoute(groupId))
                },
                onOpenCreatePost = { ownerId ->
                    navController.navigate(Routes.createPostRoute(ownerId))
                },
                onOpenWebView = { url, title ->
                    navController.navigate(Routes.webviewRoute(url, title))
                },
                onOpenVideos = { userId ->
                    navController.navigate(Routes.videosRoute(userId))
                },
                onOpenDocs = { userId ->
                    navController.navigate(Routes.documentsRoute(userId))
                },
                onOpenNotes = { userId ->
                    navController.navigate(Routes.notesRoute(userId))
                },
                onOpenNoteDetails = { ownerId, noteId ->
                    navController.navigate(Routes.noteDetailsRoute(ownerId, noteId))
                },
                onCreateNote = { ownerId ->
                    navController.navigate(Routes.createEditNoteRoute(ownerId))
                },
                onOpenEvents = { userId ->
                    navController.navigate(Routes.eventsRoute(userId))
                },
                onOpenTransfer = {
                    navController.navigate(Routes.TRANSFER)
                },
                onSendGift = { targetUserId ->
                    navController.navigate(Routes.sendGiftRoute(targetUserId))
                },
                currentUserId = currentUserId
            )

            if (showCreatePlaylistDialog) {
                com.deliriousvoid.openvkmatcha.ui.components.EditPlaylistDialog(
                    onDismiss = { onShowCreatePlaylistDialogChange(false) },
                    onConfirm = { title, desc ->
                        musicViewModel.createPlaylist(title, desc)
                        onShowCreatePlaylistDialogChange(false)
                    }
                )
            }
        }

        composable(
            route = Routes.ARCHIVE,
            popEnterTransition = {
                if (initialState.destination.route?.startsWith("chat/") == true || initialState.destination.route == Routes.CHAT) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    androidx.compose.animation.slideInHorizontally(
                        initialOffsetX = { -it / 3 },
                        animationSpec = androidx.compose.animation.core.tween(280)
                    ) + androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(280))
                }
            }
        ) {
            ArchivedChatsScreen(
                onConversationClick = { peerId: Int, title: String ->
                    navController.navigate(Routes.chatRoute(peerId, title))
                },
                onBack = { navController.popBackStack() },
                viewModel = sharedMessagesViewModel
            )
        }

        composable(Routes.TRANSFER) {
            val tViewModel: TransferViewModel =
                viewModel(factory = TransferViewModel.factory(currentUserId ?: 0))
            TransferScreen(
                viewModel = tViewModel,
                onBack = { navController.popBackStack() },
                onSuccess = {
                    navController.popBackStack()
                    coroutineScope.launch {
                        AppEvents.emitRefreshProfile() // Refresh balance after success
                    }
                }
            )
        }

        composable(
            route = Routes.VIDEOS,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val vViewModel: VideosViewModel =
                viewModel(factory = VideosViewModel.factory(userId))
            VideosScreen(
                viewModel = vViewModel,
                onBack = { navController.popBackStack() },
                onOpenVideo = onOpenVideo,
                onOpenWebView = { url, title ->
                    navController.navigate(Routes.webviewRoute(url, title))
                }
            )
        }

        composable(
            route = Routes.DOCUMENTS,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val dViewModel: DocsViewModel =
                viewModel(factory = DocsViewModel.factory(userId))
            DocumentsScreen(
                viewModel = dViewModel,
                onBack = { navController.popBackStack() },
                onOpenWebView = { url, title ->
                    navController.navigate(Routes.webviewRoute(url, title))
                }
            )
        }

        composable(
            route = Routes.NOTES,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val nViewModel: NotesViewModel =
                viewModel(factory = NotesViewModel.factory(userId))
            NotesScreen(
                viewModel = nViewModel,
                onBack = { navController.popBackStack() },
                onOpenNote = { note ->
                    navController.navigate(Routes.noteDetailsRoute(note.ownerId, note.id))
                },
                onCreateNote = {
                    navController.navigate(Routes.createEditNoteRoute())
                },
                route = Routes.NOTES
            )
        }

        composable(
            route = Routes.NOTE_DETAILS,
            arguments = listOf(
                navArgument("ownerId") { type = NavType.IntType },
                navArgument("noteId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val ownerId = backStackEntry.arguments?.getInt("ownerId") ?: 0
            val noteId = backStackEntry.arguments?.getInt("noteId") ?: 0
            val ndViewModel: NoteDetailsViewModel =
                viewModel(factory = NoteDetailsViewModel.factory(ownerId, noteId))
            NoteDetailsScreen(
                viewModel = ndViewModel,
                onBack = { navController.popBackStack() },
                onEditNote = { note ->
                    navController.navigate(Routes.createEditNoteRoute(note.ownerId, note.id))
                },
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                },
                currentUserId = currentUserId ?: 0
            )
        }

        composable(
            route = Routes.CREATE_EDIT_NOTE,
            arguments = listOf(
                navArgument("ownerId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("noteId") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            val ownerId = backStackEntry.arguments?.getString("ownerId")?.toIntOrNull()
            val noteId = backStackEntry.arguments?.getString("noteId")?.toIntOrNull()
            val ceViewModel: CreateEditNoteViewModel =
                viewModel(factory = CreateEditNoteViewModel.factory(ownerId, noteId))
            CreateEditNoteScreen(
                viewModel = ceViewModel,
                onBack = { navController.popBackStack() },
                onSaved = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Routes.EVENTS,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val eViewModel: EventsViewModel =
                viewModel(factory = EventsViewModel.factory(userId))
            EventsScreen(
                viewModel = eViewModel,
                onBack = { navController.popBackStack() },
                onOpenEvent = { eventId ->
                    navController.navigate(Routes.profileRoute(eventId))
                }
            )
        }

        composable(
            route = Routes.WEBVIEW,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val url = backStackEntry.arguments?.getString("url") ?: ""
            val title = backStackEntry.arguments?.getString("title") ?: ""
            WebViewScreen(
                url = url,
                title = title,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.CREATE_POST,
            arguments = listOf(navArgument("ownerId") { type = NavType.IntType })
        ) { backStackEntry ->
            val ownerId = backStackEntry.arguments?.getInt("ownerId") ?: 0
            val locationResult = backStackEntry.savedStateHandle
                .getStateFlow<Triple<Double, Double, String?>?>("location", null)
                .collectAsState()
            val graffitiResult = backStackEntry.savedStateHandle
                .getStateFlow<Uri?>("graffiti", null)
                .collectAsState()

            CreatePostScreen(
                ownerId = ownerId,
                onBack = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() },
                onOpenMap = { lat, lon ->
                    val route = if ((lat != null) && (lon != null)) {
                        "map_picker?lat=$lat&lon=$lon"
                    } else {
                        "map_picker"
                    }
                    navController.navigate(route)
                },
                onOpenGraffiti = {
                    navController.navigate(Routes.GRAFFITI)
                },
                resultLocation = locationResult.value,
                resultGraffiti = graffitiResult.value
            )
        }

        composable(
            route = Routes.MAP_PICKER,
            arguments = listOf(
                navArgument("lat") { type = NavType.StringType; nullable = true },
                navArgument("lon") { type = NavType.StringType; nullable = true }
            )
        ) { backStackEntry ->
            val lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull()
            val lon = backStackEntry.arguments?.getString("lon")?.toDoubleOrNull()
            MapPickerScreen(
                initialLat = lat,
                initialLon = lon,
                onBack = { navController.popBackStack() },
                onConfirm = { latitude, longitude, address ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("location", Triple(latitude, longitude, address))
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                },
                onOpenPost = { ownerId, postId ->
                    navController.navigate(Routes.commentsRoute(ownerId, postId))
                },
                viewModel = notificationsViewModel
            )
        }

        composable(
            route = Routes.COMMENTS,
            arguments = listOf(
                navArgument("ownerId") { type = NavType.IntType },
                navArgument("postId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val ownerId = backStackEntry.arguments?.getInt("ownerId") ?: 0
            val postId = backStackEntry.arguments?.getInt("postId") ?: 0
            val graffitiResult = backStackEntry.savedStateHandle
                .getStateFlow<Uri?>("graffiti", null)
                .collectAsState()
            CommentsScreen(
                ownerId = ownerId,
                postId = postId,
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                },
                onOpenComments = { oId, pId ->
                    navController.navigate(Routes.commentsRoute(oId, pId))
                },
                onOpenPlaylist = { oId, pId, title ->
                    navController.navigate(Routes.playlistRoute(oId, pId, title))
                },
                onOpenMusic = { targetId, name ->
                    navController.navigate(Routes.userMusicRoute(targetId, name))
                },
                onOpenGraffiti = {
                    navController.navigate(Routes.GRAFFITI)
                },
                resultGraffiti = graffitiResult.value
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateToGeneral = { navController.navigate(Routes.SETTINGS_GENERAL) },
                onNavigateToAppearance = { navController.navigate(Routes.SETTINGS_APPEARANCE) },
                onNavigateToMusic = { navController.navigate(Routes.SETTINGS_MUSIC) },
                onNavigateToChats = { navController.navigate(Routes.SETTINGS_CHATS) },
                onNavigateToMatcha = { navController.navigate(Routes.SETTINGS_MATCHA) },
                onNavigateToDeveloper = { navController.navigate(Routes.SETTINGS_DEVELOPER) },
                onNavigateToAccounts = { navController.navigate(Routes.SETTINGS_ACCOUNTS) },
                onNavigateToIgnored = { navController.navigate(Routes.SETTINGS_IGNORED) },
                onBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(Routes.loginRoute(false)) {
                        popUpTo(Routes.MAIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.SETTINGS_ACCOUNTS) {
            AccountManagementScreen(
                onAddAccount = {
                    navController.navigate(Routes.loginRoute(true))
                },
                onAccountSwitched = {
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.MAIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.SETTINGS_GENERAL) {
            GeneralSettingsScreen(
                viewModel = settingsViewModel,
                onNavigateToAboutInstance = { navController.navigate(Routes.SETTINGS_ABOUT_INSTANCE) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_ABOUT_INSTANCE) {
            AboutInstanceScreen(
                onBack = { navController.popBackStack() },
                onOpenProfile = { id -> navController.navigate(Routes.profileRoute(id)) }
            )
        }

        composable(Routes.SETTINGS_APPEARANCE) {
            AppearanceSettingsScreen(
                viewModel = settingsViewModel,
                onNavigateToNavigationSettings = { navController.navigate(Routes.SETTINGS_NAVIGATION) },
                onNavigateToAppIconSettings = { navController.navigate(Routes.SETTINGS_APP_ICON) },
                onNavigateToLanguageSettings = { navController.navigate(Routes.SETTINGS_LANGUAGE) },
                onNavigateToThemeEditor = { id -> navController.navigate(Routes.themeEditorRoute(id)) },
                onNavigateToAccentEditor = { id -> navController.navigate(Routes.accentEditorRoute(id)) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.SETTINGS_THEME_EDITOR,
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            ThemeEditorScreen(
                themeId = id,
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.SETTINGS_ACCENT_EDITOR,
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            AccentEditorScreen(
                accentId = id,
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_LANGUAGE) {
            LanguageSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_MUSIC) {
            MusicSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_DEVELOPER) {
            DeveloperSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_MATCHA) {
            MatchaSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_NAVIGATION) {
            NavigationSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_APP_ICON) {
            AppIconSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_CHATS) {
            ChatsSettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS_IGNORED) {
            IgnoredSourcesScreen(
                onOpenProfile = { target: Any ->
                    navController.navigate(Routes.profileRoute(target))
                }
            )
        }

        composable(
            route = Routes.CHAT,
            arguments = listOf(
                navArgument("peerId") { type = NavType.IntType },
                navArgument("title") { type = NavType.StringType; nullable = true; defaultValue = "" }
            ),
            popEnterTransition = { androidx.compose.animation.EnterTransition.None },
            popExitTransition = { androidx.compose.animation.ExitTransition.None }
        ) { backStackEntry ->
            val peerId = backStackEntry.arguments?.getInt("peerId") ?: 0
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val graffitiResult = backStackEntry.savedStateHandle
                .getStateFlow<Uri?>("graffiti", null)
                .collectAsState()

            val prevEntry = androidx.compose.runtime.remember(backStackEntry) {
                val stack = navController.currentBackStack.value
                val chatIndex = stack.indexOfLast { it.id == backStackEntry.id }
                if (chatIndex > 0) {
                    stack.subList(0, chatIndex).lastOrNull { it.destination !is androidx.navigation.NavGraph }
                } else {
                    navController.previousBackStackEntry
                }
            }
            val prevRoute = androidx.compose.runtime.remember(prevEntry) { prevEntry?.destination?.route }
            val currentBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = currentBackStackEntry?.destination?.route

            ChatScreen(
                peerId = peerId,
                title = title,
                onBack = { navController.popBackStack() },
                backgroundContent = {
                    ChatBackgroundScreen(
                        currentRoute = currentRoute,
                        prevRoute = prevRoute,
                        prevEntry = prevEntry,
                        selectedTab = selectedTab,
                        onTabChange = onTabChange,
                        musicViewModel = musicViewModel,
                        feedViewModel = feedViewModel,
                        messagesViewModel = sharedMessagesViewModel,
                        playerViewModel = playerViewModel,
                        notificationsViewModel = notificationsViewModel,
                        settingsViewModel = settingsViewModel,
                        currentUserId = currentUserId,
                        isOfflineMode = isOfflineMode
                    )
                },
                messagesViewModel = sharedMessagesViewModel,
                settingsViewModel = settingsViewModel,
                notificationsViewModel = notificationsViewModel,
                onOpenProfile = { target -> navController.navigate(Routes.profileRoute(target)) },
                onOpenChatInfo = { pId -> navController.navigate(Routes.chatInfoRoute(pId)) },
                onOpenPost = { ownerId, postId -> navController.navigate(Routes.commentsRoute(ownerId, postId)) },
                onOpenMusic = { id -> navController.navigate(Routes.userMusicRoute(id, "")) },
                onOpenPlaylist = { ownerId, playlistId -> navController.navigate(Routes.playlistRoute(ownerId, playlistId, "")) },
                onOpenChat = { targetPeerId, targetTitle -> navController.navigate(Routes.chatRoute(targetPeerId, targetTitle)) },
                onSendGift = { targetUserId -> navController.navigate(Routes.sendGiftRoute(targetUserId)) },
                onOpenExplore = {
                    onTabChange(MainTab.Explore)
                    if (!navController.popBackStack(Routes.MAIN, false)) {
                        navController.navigate(Routes.MAIN)
                    }
                },
                onOpenGraffiti = {
                    navController.navigate(Routes.GRAFFITI)
                },
                resultGraffiti = graffitiResult.value
            )
        }

        composable(
            route = Routes.CHAT_INFO,
            arguments = listOf(navArgument("peerId") { type = NavType.IntType })
        ) { backStackEntry ->
            val peerId = backStackEntry.arguments?.getInt("peerId") ?: 0
            ChatInfoScreen(
                peerId = peerId,
                onBack = { navController.popBackStack() },
                onOpenProfile = { id -> navController.navigate(Routes.profileRoute(id)) },
                onSendGift = { id -> navController.navigate(Routes.sendGiftRoute(id)) }
            )
        }

        composable(Routes.CREATE_CHAT) {
            CreateChatScreen(
                onBack = { navController.popBackStack() },
                onChatCreated = { peerId, title ->
                    navController.navigate(Routes.chatRoute(peerId, title)) {
                        popUpTo(Routes.CREATE_CHAT) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.JOIN_CHAT,
            arguments = listOf(
                navArgument("link") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val link = backStackEntry.arguments?.getString("link") ?: ""
            JoinChatScreen(
                link = link,
                onBack = { navController.popBackStack() },
                onChatJoined = { peerId ->
                    navController.navigate(Routes.chatRoute(peerId, "")) {
                        popUpTo(Routes.JOIN_CHAT) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.PLAYLIST_DETAILS,
            arguments = listOf(
                navArgument("ownerId") { type = NavType.IntType },
                navArgument("playlistId") { type = NavType.IntType },
                navArgument("title") { type = NavType.StringType; nullable = true; defaultValue = "" }
            )
        ) { backStackEntry ->
            val ownerId = backStackEntry.arguments?.getInt("ownerId") ?: 0
            val playlistId = backStackEntry.arguments?.getInt("playlistId") ?: 0
            val title = backStackEntry.arguments?.getString("title") ?: ""
            PlaylistDetailsScreen(
                ownerId = ownerId,
                playlistId = playlistId,
                title = title,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.LISTENBRAINZ_PLAYLIST,
            arguments = listOf(
                navArgument("mbid") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; nullable = true; defaultValue = "" },
                navArgument("thumbUrl") { type = NavType.StringType; nullable = true; defaultValue = "" }
            )
        ) { backStackEntry ->
            val mbid = backStackEntry.arguments?.getString("mbid") ?: ""
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val thumbUrl = backStackEntry.arguments?.getString("thumbUrl")?.takeIf { it.isNotEmpty() }
            ListenBrainzPlaylistScreen(
                mbid = mbid,
                title = title,
                thumbUrl = thumbUrl
            )
        }

        composable(
            route = Routes.PROFILE,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id") ?: ""
            ProfileScreen(
                userIdOrName = id,
                onOpenProfile = { target: Any ->
                    navController.navigate(Routes.profileRoute(target))
                },
                onOpenComments = { ownerId: Int, postId: Int ->
                    navController.navigate(Routes.commentsRoute(ownerId, postId))
                },
                onOpenPlaylist = { ownerId: Int, playlistId: Int, title: String ->
                    navController.navigate(Routes.playlistRoute(ownerId, playlistId, title))
                },
                onOpenFriends = { targetId: Int, name: String ->
                    navController.navigate(Routes.friendsRoute(targetId, name))
                },
                onOpenGroups = { targetId: Int, name: String ->
                    navController.navigate(Routes.groupsRoute(targetId, name))
                },
                onOpenMusic = { targetId: Int, name: String ->
                    navController.navigate(Routes.userMusicRoute(targetId, name))
                },
                onOpenGifts = { targetId: Int, name: String ->
                    navController.navigate(Routes.giftsRoute(targetId, name))
                },
                onOpenTopics = { targetId: Int, name: String ->
                    navController.navigate(Routes.topicsRoute(targetId, name))
                },
                onOpenChat = { peerId: Int, title: String ->
                    navController.navigate(Routes.chatRoute(peerId, title))
                },
                onOpenFollowers = { targetId: Int, isGroup: Boolean, name: String ->
                    if (!isGroup) {
                        navController.navigate(Routes.friendsRoute(targetId, name, initialTab = 2))
                    } else {
                        navController.navigate(Routes.followersRoute(targetId, isGroup, name))
                    }
                },
                onOpenPhotos = { targetId: Int, name: String ->
                    navController.navigate(Routes.photoAlbumsRoute(targetId, name))
                },
                onOpenEditProfile = {
                    navController.navigate(Routes.EDIT_PROFILE)
                },
                onOpenEditGroup = { groupId ->
                    navController.navigate(Routes.editGroupRoute(groupId))
                },
                onOpenCreatePost = { ownerId ->
                    navController.navigate(Routes.createPostRoute(ownerId))
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EDIT_GROUP,
            arguments = listOf(
                navArgument("groupId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getInt("groupId") ?: 0
            EditGroupScreen(
                groupId = groupId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.PHOTO_ALBUMS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val name = backStackEntry.arguments?.getString("name") ?: ""
            PhotoAlbumsScreen(
                userId = id,
                name = name,
                onBack = { navController.popBackStack() },
                onOpenAlbum = { albumId: Int?, title: String ->
                    navController.navigate(Routes.photosRoute(id, title, albumId))
                }
            )
        }

        composable(
            route = Routes.PHOTOS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("title") { type = NavType.StringType },
                navArgument("albumId") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val albumId = backStackEntry.arguments?.getString("albumId")?.toIntOrNull()
            PhotosScreen(
                userId = id,
                title = title,
                albumId = albumId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.FRIENDS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType },
                navArgument("initialTab") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val initialTab = backStackEntry.arguments?.getInt("initialTab") ?: 0
            FriendsScreen(
                userId = id,
                currentUserId = currentUserId,
                initialTab = initialTab,
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                }
            )
        }

        composable(
            route = Routes.GROUPS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            GroupsScreen(
                userId = id,
                currentUserId = currentUserId,
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                }
            )
        }

        composable(
            route = Routes.GIFTS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val name = backStackEntry.arguments?.getString("name")
            GiftsScreen(
                userId = id,
                userName = name,
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                },
                onSendGift = { userId ->
                    navController.navigate(Routes.sendGiftRoute(userId))
                }
            )
        }

        composable(
            route = Routes.SEND_GIFT,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId")?.toIntOrNull()
            SendGiftScreen(
                userId = userId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.USER_MUSIC,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            MusicScreen(
                userId = id,
                onOpenPlaylist = { ownerId, playlistId, title ->
                    navController.navigate(Routes.playlistRoute(ownerId, playlistId, title))
                }
            )
        }

        composable(
            route = Routes.FOLLOWERS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("isGroup") { type = NavType.BoolType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val isGroup = backStackEntry.arguments?.getBoolean("isGroup") ?: false
            FollowersScreen(
                id = id,
                isGroup = isGroup,
                onOpenProfile = { target ->
                    navController.navigate(Routes.profileRoute(target))
                }
            )
        }

        composable(Routes.UPLOAD_AUDIO) {
            UploadAudioScreen()
        }

        composable(
            route = Routes.TOPICS,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            val name = backStackEntry.arguments?.getString("name") ?: ""
            TopicsScreen(
                groupId = id,
                groupName = name,
                onOpenTopic = { topicId, topicTitle, vid ->
                    navController.navigate(Routes.topicCommentsRoute(id, topicId, topicTitle, vid))
                }
            )
        }

        composable(
            route = Routes.TOPIC_COMMENTS,
            arguments = listOf(
                navArgument("groupId") { type = NavType.IntType },
                navArgument("topicId") { type = NavType.IntType },
                navArgument("title") { type = NavType.StringType },
                navArgument("vid") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getInt("groupId") ?: 0
            val topicId = backStackEntry.arguments?.getInt("topicId") ?: 0
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val vid = backStackEntry.arguments?.getInt("vid")?.takeIf { it != 0 }
            val graffitiResult = backStackEntry.savedStateHandle
                .getStateFlow<Uri?>("graffiti", null)
                .collectAsState()
            TopicCommentsScreen(
                groupId = groupId,
                topicId = topicId,
                title = title,
                vidGuess = vid,
                onOpenProfile = { targetId ->
                    navController.navigate(Routes.profileRoute(targetId))
                },
                onOpenComments = { oId, pId ->
                    navController.navigate(Routes.commentsRoute(oId, pId))
                },
                onOpenPlaylist = { oId, pId, t ->
                    navController.navigate(Routes.playlistRoute(oId, pId, t))
                },
                onOpenMusic = { targetId, name ->
                    navController.navigate(Routes.userMusicRoute(targetId, name))
                },
                onOpenGraffiti = {
                    navController.navigate(Routes.GRAFFITI)
                },
                resultGraffiti = graffitiResult.value
            )
        }

        composable(
            route = Routes.QR_DISPLAY,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
                navArgument("avatarUrl") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val url = backStackEntry.arguments?.getString("url") ?: ""
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val avatarUrl = backStackEntry.arguments?.getString("avatarUrl") ?: ""
            QRDisplayScreen(
                url = url,
                title = title,
                avatarUrl = avatarUrl,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.QR_SCANNER) {
            QRScannerScreen(
                onScanResult = { result ->
                    val route = LinkHandler.getRouteForUrl(result)
                    if (route != null) {
                        navController.navigate(route) {
                            popUpTo(Routes.QR_SCANNER) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.GRAFFITI) {
            GraffitiScreen(
                onBack = { navController.popBackStack() },
                onConfirm = { uri ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("graffiti", uri)
                    navController.popBackStack()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatBackgroundScreen(
    currentRoute: String? = null,
    prevRoute: String?,
    prevEntry: androidx.navigation.NavBackStackEntry?,
    selectedTab: MainTab,
    onTabChange: (MainTab) -> Unit,
    musicViewModel: MusicViewModel,
    feedViewModel: FeedViewModel,
    messagesViewModel: MessagesViewModel,
    playerViewModel: PlayerViewModel,
    notificationsViewModel: NotificationsViewModel,
    settingsViewModel: SettingsViewModel,
    currentUserId: Int?,
    isOfflineMode: Boolean
) {
    val isCurrentRouteChat = currentRoute == null || currentRoute.startsWith("chat/") || currentRoute == Routes.CHAT
    val currentTrack by playerViewModel.currentTrack.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val playbackState by playerViewModel.playbackState.collectAsState()
    val isBuffering = playbackState == androidx.media3.common.Player.STATE_BUFFERING
    val queue by playerViewModel.queue.collectAsState()
    val currentIndex by playerViewModel.currentIndex.collectAsState()
    val repeatMode by playerViewModel.repeatMode.collectAsState()
    val artworkCache by playerViewModel.artworkCache.collectAsState()
    val notificationsState by notificationsViewModel.uiState.collectAsState()

    when {
        prevRoute == Routes.ARCHIVE -> {
            val messagesState by messagesViewModel.uiState.collectAsState()
            if (!isCurrentRouteChat) {
                ArchivedChatsScreen(
                    onConversationClick = { _, _ -> },
                    onBack = {},
                    modifier = Modifier.fillMaxSize(),
                    viewModel = messagesViewModel
                )
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        CenterAlignedTopAppBar(
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = "Архив",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val c = messagesState.archivedConversations.size
                                    val subtitle = when {
                                        c % 100 in 11..19 -> "$c чатов"
                                        c % 10 == 1 -> "$c чат"
                                        c % 10 in 2..4 -> "$c чата"
                                        else -> "$c чатов"
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        if (currentTrack != null) {
                            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                MiniPlayer(
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    isBuffering = isBuffering,
                                    queue = queue,
                                    currentIndex = currentIndex,
                                    repeatMode = repeatMode,
                                    artworkCache = artworkCache,
                                    onPlayPause = {},
                                    onToggleAdded = {},
                                    onClick = {},
                                    onLongClick = {},
                                    onSkipToQueueItem = {}
                                )
                            }
                        }
                    }
                ) { padding ->
                    ArchivedChatsScreen(
                        onConversationClick = { _, _ -> },
                        onBack = {},
                        modifier = Modifier.padding(padding),
                        viewModel = messagesViewModel
                    )
                }
            }
        }
        prevRoute?.startsWith("chat_info/") == true -> {
            val prevPeerId = prevEntry?.arguments?.getInt("peerId") ?: 0
            ChatInfoScreen(
                peerId = prevPeerId,
                onBack = {},
                onOpenProfile = {},
                onSendGift = {}
            )
        }
        prevRoute?.startsWith("chat/") == true || prevRoute == Routes.CHAT -> {
            val prevPeerId = prevEntry?.arguments?.getInt("peerId") ?: 0
            val prevTitle = prevEntry?.arguments?.getString("title") ?: ""
            ChatScreen(
                peerId = prevPeerId,
                title = prevTitle,
                onBack = {},
                messagesViewModel = messagesViewModel,
                settingsViewModel = settingsViewModel,
                notificationsViewModel = notificationsViewModel,
                backgroundContent = null
            )
        }
        prevRoute == Routes.MAIN || prevRoute == null -> {
            val mainContent: @Composable () -> Unit = {
                MainScreen(
                    selectedTab = selectedTab,
                    onTabChange = onTabChange,
                    musicViewModel = musicViewModel,
                    feedViewModel = feedViewModel,
                    messagesViewModel = messagesViewModel,
                    isOfflineMode = isOfflineMode,
                    onOpenArchive = {},
                    onOpenChat = { _, _ -> },
                    onCreateChat = {},
                    onOpenPlaylist = { _, _, _ -> },
                    onOpenListenBrainzPlaylist = { _, _, _ -> },
                    onOpenProfile = {},
                    onOpenComments = { _, _ -> },
                    onOpenFriends = { _, _ -> },
                    onOpenGroups = { _, _ -> },
                    onOpenMusic = { _, _ -> },
                    onOpenGifts = { _, _ -> },
                    onOpenTopics = { _, _ -> },
                    onOpenFollowers = { _, _, _ -> },
                    onOpenPhotos = { _, _ -> },
                    onOpenEditProfile = {},
                    onOpenEditGroup = {},
                    onOpenCreatePost = {},
                    onOpenWebView = { _, _ -> },
                    onOpenVideos = {},
                    onOpenDocs = {},
                    onOpenNotes = {},
                    onOpenNoteDetails = { _, _ -> },
                    onCreateNote = {},
                    onOpenEvents = {},
                    onOpenTransfer = {},
                    onSendGift = {},
                    currentUserId = currentUserId
                )
            }

            if (!isCurrentRouteChat) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    mainContent()
                }
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        CenterAlignedTopAppBar(
                            navigationIcon = {
                                if (selectedTab == MainTab.Music) {
                                    IconButton(onClick = {}) {
                                        Icon(Icons.Default.Search, contentDescription = "Поиск")
                                    }
                                } else if (selectedTab == MainTab.Explore && !isOfflineMode) {
                                    Row {
                                        IconButton(onClick = {}) { Icon(Icons.Default.Search, contentDescription = "Поиск") }
                                        IconButton(onClick = {}) { Icon(Icons.Default.QrCodeScanner, contentDescription = "QR") }
                                    }
                                } else if (selectedTab == MainTab.Profile) {
                                    IconButton(onClick = {}) { Icon(Icons.Default.QrCode, contentDescription = "QR") }
                                }
                            },
                            title = {
                                when (selectedTab) {
                                    MainTab.Messages -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Сообщения",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    MainTab.Home -> {
                                        val feedState by feedViewModel.uiState.collectAsState()
                                        val currentTitle = if (feedState.feedType == FeedType.GLOBAL) "Matcha" else "Подписки"
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(currentTitle, maxLines = 1)
                                            Icon(Icons.Default.ArrowDropDown, null)
                                        }
                                    }
                                    MainTab.Music -> {
                                        Text("Музыка", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    }
                                    else -> {
                                        Text(selectedTab.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    }
                                }
                            },
                            actions = {
                                val unreadCount = notificationsState.unreadCount
                                IconButton(onClick = {}) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge(
                                                    containerColor = Color.Red,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(
                                                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Уведомления")
                                    }
                                }
                                IconButton(onClick = {}) {
                                    Icon(Icons.Default.Settings, contentDescription = "Настройки")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                            Column {
                                if (currentTrack != null) {
                                    MiniPlayer(
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        isBuffering = isBuffering,
                                        queue = queue,
                                        currentIndex = currentIndex,
                                        repeatMode = repeatMode,
                                        artworkCache = artworkCache,
                                        onPlayPause = {},
                                        onToggleAdded = {},
                                        onClick = {},
                                        onLongClick = {},
                                        onSkipToQueueItem = {}
                                    )
                                }
                                NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                                    val navigationTabs by settingsViewModel.navigationTabs.collectAsState()
                                    val navBarLabelsVisible by settingsViewModel.navBarLabelsVisible.collectAsState()
                                    val showNavBarNotifications by settingsViewModel.showNavBarNotifications.collectAsState()
                                    val visibleTabs = if (isOfflineMode) listOf(MainTab.Music) else navigationTabs
                                    val rowScope = this
                                    visibleTabs.forEach { tab ->
                                        val selected = selectedTab == tab
                                        val badgeCount = if (tab == MainTab.Messages && showNavBarNotifications) notificationsState.unreadMessagesCount else 0

                                        Box(modifier = Modifier.weight(1f)) {
                                            rowScope.NavigationBarItem(
                                                selected = selected,
                                                onClick = {},
                                                icon = {
                                                    if (badgeCount > 0) {
                                                        BadgedBox(
                                                            badge = {
                                                                Badge(
                                                                    containerColor = Color.Red,
                                                                    contentColor = Color.White
                                                                ) {
                                                                    Text(
                                                                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        lineHeight = 10.sp
                                                                    )
                                                                }
                                                            }
                                                        ) {
                                                            Icon(tab.icon(selected), contentDescription = null)
                                                        }
                                                    } else {
                                                        Icon(tab.icon(selected), contentDescription = null)
                                                    }
                                                },
                                                label = if (navBarLabelsVisible) { { Text(tab.title) } } else null,
                                                alwaysShowLabel = navBarLabelsVisible,
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = Color.Transparent
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        mainContent()
                    }
                }
            }
        }
        else -> {
            if (!isCurrentRouteChat) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        CenterAlignedTopAppBar(
                            navigationIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                                }
                            },
                            title = {
                                val titleArg = prevEntry?.arguments?.getString("title") ?: ""
                                if (titleArg.isNotEmpty()) {
                                    Text(titleArg, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        if (currentTrack != null) {
                            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                MiniPlayer(
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    isBuffering = isBuffering,
                                    queue = queue,
                                    currentIndex = currentIndex,
                                    repeatMode = repeatMode,
                                    artworkCache = artworkCache,
                                    onPlayPause = {},
                                    onToggleAdded = {},
                                    onClick = {},
                                    onLongClick = {},
                                    onSkipToQueueItem = {}
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(padding)
                    )
                }
            }
        }
    }
}

