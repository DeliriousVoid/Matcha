package com.deliriousvoid.openvkmatcha.ui.viewmodel

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.data.model.GithubRelease
import com.deliriousvoid.openvkmatcha.data.repository.UpdateRepository
import com.deliriousvoid.openvkmatcha.data.security.AccountManager
import com.deliriousvoid.openvkmatcha.ui.navigation.MainTab
import com.deliriousvoid.openvkmatcha.ui.theme.AccentColor
import com.deliriousvoid.openvkmatcha.ui.theme.AppTheme
import com.deliriousvoid.openvkmatcha.ui.theme.CustomAccent
import com.deliriousvoid.openvkmatcha.ui.theme.CustomTheme
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.LanguageInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

object PrefKeys {
    const val AUTO_DOWNLOAD = "auto_download"
    const val AUTO_CHECK_UPDATES = "auto_check_updates"
    const val IGNORE_PRERELEASES = "ignore_prereleases"
    const val AUTO_HIDE_PLAYER = "auto_hide_player"
    const val OPEN_PLAYER_ON_START = "open_player_on_start"
    const val APP_ICON_VARIANT = "app_icon_variant"
    const val PAUSE_VIDEO_ON_SCROLL = "pause_video_on_scroll"
    const val DOUBLE_TAP_TO_LIKE = "double_tap_to_like"
    const val DOUBLE_TAP_TIMEOUT = "double_tap_timeout"
    const val OFFLINE_MODE = "offline_mode"
    const val BACKGROUND_NOTIFICATIONS = "background_notifications"
    const val LB_ENABLED = "lb_enabled"
    const val LB_TOKEN = "lb_token"
    const val THEME_MODE = "theme_mode"
    const val CUSTOM_THEME_ID = "custom_theme_id"
    const val ACCENT_COLOR = "accent_color"
    const val CUSTOM_ACCENT_ID = "custom_accent_id"
    const val FEED_TYPE = "feed_type"
    const val INVISIBILITY = "invisibility"
    const val DEVELOPER_MODE = "developer_mode"
    const val EXPERIMENTAL_FEATURES = "experimental_features"
    const val COPY_RAW_JSON = "copy_raw_json"
    const val NAVIGATION_TABS = "navigation_tabs"
    const val NAV_BAR_LABELS_VISIBLE = "nav_bar_labels_visible"
    const val SHOW_NAV_BAR_NOTIFICATIONS = "show_nav_bar_notifications"
    const val ENABLE_CHAT_MARKDOWN = "enable_chat_markdown"
    const val SWIPE_RIGHT_ACTION = "swipe_right_action"
    const val SWIPE_LEFT_ACTION = "swipe_left_action"
    const val NSFW_VISIBILITY = "nsfw_visibility"
    const val NSFW_HIDING_STYLE = "nsfw_hiding_style"
    const val HIDE_PLAYED_TRACKS = "hide_played_tracks"
    const val NSFW_USER_OVERRIDDEN = "nsfw_user_overridden"
    const val OVK_SHOW_RATING = "ovk_show_rating"
    const val OVK_AVATAR_STYLE = "ovk_avatar_style"
    const val OVK_NSFW_TOLERANCE = "ovk_nsfw_tolerance"
}

enum class NsfwVisibility {
    HIDE, SHOW
}

enum class NsfwHidingStyle {
    BLUR, FILL, NONE
}

enum class ChatSwipeAction(
    val titleRes: Int,
    val icon: ImageVector
) {
    NONE(R.string.chat_swipe_action_none, Icons.Default.Block),
    MUTE(R.string.chat_swipe_action_mute, Icons.AutoMirrored.Filled.VolumeOff),
    ARCHIVE(R.string.chat_swipe_action_archive, Icons.Default.Archive),
    PIN(R.string.chat_swipe_action_pin, Icons.Outlined.PushPin),
    DELETE(R.string.chat_swipe_action_delete, Icons.Default.Delete);

    val title: String @Composable get() = matchaStringResource(titleRes)
}

enum class AppIconVariant(val title: String, val componentName: String, val iconRes: Int) {
    DEFAULT("Matcha", "com.deliriousvoid.openvkmatcha.MainActivityDefault", R.mipmap.matcha),
    OLD("Matcha Old", "com.deliriousvoid.openvkmatcha.MainActivityOld", R.mipmap.matcha_old),
    VK_LEGACY("VK Legacy", "com.deliriousvoid.openvkmatcha.MainActivityVkLegacy", R.mipmap.ic_launcher_vk_legacy),
    VK_CLASSIC("VK Classic", "com.deliriousvoid.openvkmatcha.MainActivityVkClassic", R.mipmap.ic_launcher_vk_classic),
    MATCHA_CLASSIC("Matcha Classic", "com.deliriousvoid.openvkmatcha.MainActivityMatchaClassic", R.mipmap.ic_launcher_matcha_classic),
    MATCHA_AGENT("Matcha @ Агент", "com.deliriousvoid.openvkmatcha.MainActivityMatchaAgent", R.mipmap.ic_launcher_matcha_agent),
    MAXCHA("MAXcha", "com.deliriousvoid.openvkmatcha.MainActivityMaxcha", R.mipmap.ic_launcher_maxcha),
    MATCHA_RETRO("Matcha Retro", "com.deliriousvoid.openvkmatcha.MainActivityMatchaRetro", R.mipmap.ic_launcher_matcha_retro),
    MATCHA_LEGACY("Matcha Legacy", "com.deliriousvoid.openvkmatcha.MainActivityMatchaLegacy", R.mipmap.ic_launcher_matcha_legacy)
}

class SettingsViewModel(context: Context) : ViewModel() {
    private val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    
    private val _autoDownload = MutableStateFlow(prefs.getBoolean(PrefKeys.AUTO_DOWNLOAD, false))
    val autoDownload = _autoDownload.asStateFlow()

    private val _autoCheckUpdates = MutableStateFlow(prefs.getBoolean(PrefKeys.AUTO_CHECK_UPDATES, true))
    val autoCheckUpdates = _autoCheckUpdates.asStateFlow()

    private val _ignorePrereleases = MutableStateFlow(prefs.getBoolean(PrefKeys.IGNORE_PRERELEASES, true))
    val ignorePrereleases = _ignorePrereleases.asStateFlow()

    private val _latestRelease = MutableStateFlow<GithubRelease?>(null)
    val latestRelease = _latestRelease.asStateFlow()

    private val _updateChecking = MutableStateFlow(false)
    val updateChecking = _updateChecking.asStateFlow()

    private val _updateAvailable = MutableStateFlow(false)
    val updateAvailable = _updateAvailable.asStateFlow()

    private val _autoHidePlayer = MutableStateFlow(prefs.getBoolean(PrefKeys.AUTO_HIDE_PLAYER, false))
    val autoHidePlayer = _autoHidePlayer.asStateFlow()

    private val _openPlayerOnStart = MutableStateFlow(prefs.getBoolean(PrefKeys.OPEN_PLAYER_ON_START, false))
    val openPlayerOnStart = _openPlayerOnStart.asStateFlow()

    private val _currentIcon = MutableStateFlow(
        try {
            AppIconVariant.valueOf(prefs.getString(PrefKeys.APP_ICON_VARIANT, AppIconVariant.DEFAULT.name) ?: AppIconVariant.DEFAULT.name)
        } catch (e: Exception) {
            AppIconVariant.DEFAULT
        }
    )
    val currentIcon = _currentIcon.asStateFlow()

    private val _pauseVideoOnScroll = MutableStateFlow(prefs.getBoolean(PrefKeys.PAUSE_VIDEO_ON_SCROLL, true))
    val pauseVideoOnScroll = _pauseVideoOnScroll.asStateFlow()

    private val _doubleTapToLike = MutableStateFlow(prefs.getBoolean(PrefKeys.DOUBLE_TAP_TO_LIKE, false))
    val doubleTapToLike = _doubleTapToLike.asStateFlow()

    private val _doubleTapTimeout = MutableStateFlow(prefs.getLong(PrefKeys.DOUBLE_TAP_TIMEOUT, 100L))
    val doubleTapTimeout = _doubleTapTimeout.asStateFlow()

    private val _offlineMode = MutableStateFlow(prefs.getBoolean(PrefKeys.OFFLINE_MODE, false))
    val offlineMode = _offlineMode.asStateFlow()

    private val _backgroundNotifications = MutableStateFlow(prefs.getBoolean(PrefKeys.BACKGROUND_NOTIFICATIONS, false))
    val backgroundNotifications = _backgroundNotifications.asStateFlow()

    private val _listenBrainzEnabled = MutableStateFlow(prefs.getBoolean(PrefKeys.LB_ENABLED, false))
    val listenBrainzEnabled = _listenBrainzEnabled.asStateFlow()

    private val _listenBrainzToken = MutableStateFlow(prefs.getString(PrefKeys.LB_TOKEN, "")?.trim() ?: "")
    val listenBrainzToken = _listenBrainzToken.asStateFlow()

    private val _theme = MutableStateFlow(
        try {
            AppTheme.valueOf(prefs.getString(PrefKeys.THEME_MODE, AppTheme.AMOLED.name) ?: AppTheme.AMOLED.name)
        } catch (e: Exception) {
            AppTheme.AMOLED
        }
    )
    val theme = _theme.asStateFlow()

    private val _customThemes = MutableStateFlow<List<CustomTheme>>(emptyList())
    val customThemes = _customThemes.asStateFlow()

    private val _selectedCustomThemeId = MutableStateFlow(prefs.getString(PrefKeys.CUSTOM_THEME_ID, null))
    val selectedCustomThemeId = _selectedCustomThemeId.asStateFlow()

    val currentCustomTheme = combine(customThemes, selectedCustomThemeId) { themes, id ->
        themes.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _accent = MutableStateFlow(
        try {
            AccentColor.valueOf(prefs.getString(PrefKeys.ACCENT_COLOR, AccentColor.GREEN.name) ?: AccentColor.GREEN.name)
        } catch (e: Exception) {
            AccentColor.GREEN
        }
    )
    val accent = _accent.asStateFlow()

    private val _customAccents = MutableStateFlow<List<CustomAccent>>(emptyList())
    val customAccents = _customAccents.asStateFlow()

    private val _selectedCustomAccentId = MutableStateFlow(prefs.getString(PrefKeys.CUSTOM_ACCENT_ID, null))
    val selectedCustomAccentId = _selectedCustomAccentId.asStateFlow()

    val currentCustomAccent = combine(customAccents, selectedCustomAccentId) { accents, id ->
        accents.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _feedType = MutableStateFlow(
        try {
            FeedType.valueOf(prefs.getString(PrefKeys.FEED_TYPE, FeedType.GLOBAL.name) ?: FeedType.GLOBAL.name)
        } catch (e: Exception) {
            FeedType.GLOBAL
        }
    )
    val feedType = _feedType.asStateFlow()

    private val _cacheSize = MutableStateFlow("0 B")
    val cacheSize = _cacheSize.asStateFlow()

    private val _clientName = MutableStateFlow(com.deliriousvoid.openvkmatcha.Constants.CLIENT_NAME)
    val clientName = _clientName.asStateFlow()

    private val _invisibility = MutableStateFlow(prefs.getBoolean(PrefKeys.INVISIBILITY, false))
    val invisibility = _invisibility.asStateFlow()

    private val _showLoginHint = MutableSharedFlow<Unit>()
    val showLoginHint = _showLoginHint.asSharedFlow()

    private val _developerModeActive = MutableStateFlow(prefs.getBoolean(PrefKeys.DEVELOPER_MODE, false))
    val developerModeActive = _developerModeActive.asStateFlow()

    private val _experimentalFeatures = MutableStateFlow(prefs.getBoolean(PrefKeys.EXPERIMENTAL_FEATURES, false))
    val experimentalFeatures = _experimentalFeatures.asStateFlow()

    private val _copyRawJson = MutableStateFlow(prefs.getBoolean(PrefKeys.COPY_RAW_JSON, false))
    val copyRawJson = _copyRawJson.asStateFlow()

    private val _navigationTabs = MutableStateFlow<List<MainTab>>(
        prefs.getString(PrefKeys.NAVIGATION_TABS, null)?.split(",")?.mapNotNull {
            try { MainTab.valueOf(it) } catch (e: Exception) { null }
        } ?: listOf(MainTab.Home, MainTab.Explore, MainTab.Messages, MainTab.Music, MainTab.Profile)
    )
    val navigationTabs = _navigationTabs.asStateFlow()

    private val _navBarLabelsVisible = MutableStateFlow(prefs.getBoolean(PrefKeys.NAV_BAR_LABELS_VISIBLE, true))
    val navBarLabelsVisible = _navBarLabelsVisible.asStateFlow()

    private val _showNavBarNotifications = MutableStateFlow(prefs.getBoolean(PrefKeys.SHOW_NAV_BAR_NOTIFICATIONS, true))
    val showNavBarNotifications = _showNavBarNotifications.asStateFlow()

    private val _enableChatMarkdown = MutableStateFlow(prefs.getBoolean(PrefKeys.ENABLE_CHAT_MARKDOWN, true))
    val enableChatMarkdown = _enableChatMarkdown.asStateFlow()

    private val _swipeRightAction = MutableStateFlow(
        try {
            ChatSwipeAction.valueOf(prefs.getString(PrefKeys.SWIPE_RIGHT_ACTION, ChatSwipeAction.NONE.name) ?: ChatSwipeAction.NONE.name)
        } catch (e: Exception) {
            ChatSwipeAction.NONE
        }
    )
    val swipeRightAction = _swipeRightAction.asStateFlow()

    private val _swipeLeftAction = MutableStateFlow(
        try {
            ChatSwipeAction.valueOf(prefs.getString(PrefKeys.SWIPE_LEFT_ACTION, ChatSwipeAction.NONE.name) ?: ChatSwipeAction.NONE.name)
        } catch (e: Exception) {
            ChatSwipeAction.NONE
        }
    )
    val swipeLeftAction = _swipeLeftAction.asStateFlow()

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            PrefKeys.SHOW_NAV_BAR_NOTIFICATIONS -> {
                _showNavBarNotifications.value = prefs.getBoolean(PrefKeys.SHOW_NAV_BAR_NOTIFICATIONS, true)
            }
            PrefKeys.ENABLE_CHAT_MARKDOWN -> {
                _enableChatMarkdown.value = prefs.getBoolean(PrefKeys.ENABLE_CHAT_MARKDOWN, true)
            }
            PrefKeys.SWIPE_RIGHT_ACTION -> {
                _swipeRightAction.value = try {
                    ChatSwipeAction.valueOf(prefs.getString(PrefKeys.SWIPE_RIGHT_ACTION, ChatSwipeAction.NONE.name) ?: ChatSwipeAction.NONE.name)
                } catch (e: Exception) { ChatSwipeAction.NONE }
            }
            PrefKeys.SWIPE_LEFT_ACTION -> {
                _swipeLeftAction.value = try {
                    ChatSwipeAction.valueOf(prefs.getString(PrefKeys.SWIPE_LEFT_ACTION, ChatSwipeAction.NONE.name) ?: ChatSwipeAction.NONE.name)
                } catch (e: Exception) { ChatSwipeAction.NONE }
            }
            PrefKeys.OFFLINE_MODE -> {
                _offlineMode.value = prefs.getBoolean(PrefKeys.OFFLINE_MODE, false)
            }
            PrefKeys.AUTO_DOWNLOAD -> {
                _autoDownload.value = prefs.getBoolean(PrefKeys.AUTO_DOWNLOAD, false)
            }
            PrefKeys.AUTO_HIDE_PLAYER -> {
                _autoHidePlayer.value = prefs.getBoolean(PrefKeys.AUTO_HIDE_PLAYER, false)
            }
            PrefKeys.OPEN_PLAYER_ON_START -> {
                _openPlayerOnStart.value = prefs.getBoolean(PrefKeys.OPEN_PLAYER_ON_START, false)
            }
            PrefKeys.PAUSE_VIDEO_ON_SCROLL -> {
                _pauseVideoOnScroll.value = prefs.getBoolean(PrefKeys.PAUSE_VIDEO_ON_SCROLL, true)
            }
            PrefKeys.DOUBLE_TAP_TO_LIKE -> {
                _doubleTapToLike.value = prefs.getBoolean(PrefKeys.DOUBLE_TAP_TO_LIKE, false)
            }
            PrefKeys.DOUBLE_TAP_TIMEOUT -> {
                _doubleTapTimeout.value = prefs.getLong(PrefKeys.DOUBLE_TAP_TIMEOUT, 100L)
            }
            PrefKeys.INVISIBILITY -> {
                _invisibility.value = prefs.getBoolean(PrefKeys.INVISIBILITY, false)
            }
            PrefKeys.EXPERIMENTAL_FEATURES -> {
                _experimentalFeatures.value = prefs.getBoolean(PrefKeys.EXPERIMENTAL_FEATURES, false)
            }
            PrefKeys.COPY_RAW_JSON -> {
                _copyRawJson.value = prefs.getBoolean(PrefKeys.COPY_RAW_JSON, false)
            }
            PrefKeys.NAV_BAR_LABELS_VISIBLE -> {
                _navBarLabelsVisible.value = prefs.getBoolean(PrefKeys.NAV_BAR_LABELS_VISIBLE, true)
            }
            PrefKeys.NSFW_VISIBILITY -> {
                _nsfwVisibility.value = try {
                    NsfwVisibility.valueOf(prefs.getString(PrefKeys.NSFW_VISIBILITY, NsfwVisibility.HIDE.name) ?: NsfwVisibility.HIDE.name)
                } catch (e: Exception) { NsfwVisibility.HIDE }
            }
            PrefKeys.NSFW_HIDING_STYLE -> {
                _nsfwHidingStyle.value = try {
                    NsfwHidingStyle.valueOf(prefs.getString(PrefKeys.NSFW_HIDING_STYLE, NsfwHidingStyle.BLUR.name) ?: NsfwHidingStyle.BLUR.name)
                } catch (e: Exception) { NsfwHidingStyle.BLUR }
            }
            PrefKeys.HIDE_PLAYED_TRACKS -> {
                _hidePlayedTracks.value = prefs.getBoolean(PrefKeys.HIDE_PLAYED_TRACKS, true)
            }
            PrefKeys.LB_ENABLED -> {
                _listenBrainzEnabled.value = prefs.getBoolean(PrefKeys.LB_ENABLED, false)
            }
            PrefKeys.LB_TOKEN -> {
                _listenBrainzToken.value = prefs.getString(PrefKeys.LB_TOKEN, "")?.trim() ?: ""
            }
            PrefKeys.FEED_TYPE -> {
                _feedType.value = try {
                    FeedType.valueOf(prefs.getString(PrefKeys.FEED_TYPE, FeedType.GLOBAL.name) ?: FeedType.GLOBAL.name)
                } catch (e: Exception) { FeedType.GLOBAL }
            }
            PrefKeys.OVK_SHOW_RATING -> {
                _showRating.value = prefs.getBoolean(PrefKeys.OVK_SHOW_RATING, false)
            }
            PrefKeys.OVK_AVATAR_STYLE -> {
                _avatarStyle.value = prefs.getInt(PrefKeys.OVK_AVATAR_STYLE, 0)
            }
            PrefKeys.OVK_NSFW_TOLERANCE -> {
                _serverNsfwTolerance.value = prefs.getInt(PrefKeys.OVK_NSFW_TOLERANCE, 1)
            }
        }
    }

    private val _currentAccount = MutableStateFlow(OpenVKMatchaApp.instance.accountManager.getCurrentAccount())
    val currentAccount = _currentAccount.asStateFlow()

    private val _showRating = MutableStateFlow(prefs.getBoolean(PrefKeys.OVK_SHOW_RATING, false))
    val showRating: StateFlow<Boolean> = _showRating.asStateFlow()

    private val _avatarStyle = MutableStateFlow(prefs.getInt(PrefKeys.OVK_AVATAR_STYLE, 0))
    val avatarStyle: StateFlow<Int> = _avatarStyle.asStateFlow()

    private val _serverNsfwTolerance = MutableStateFlow(prefs.getInt(PrefKeys.OVK_NSFW_TOLERANCE, 1))
    val serverNsfwTolerance: StateFlow<Int> = _serverNsfwTolerance.asStateFlow()

    fun refreshCurrentAccount() {
        _currentAccount.value = OpenVKMatchaApp.instance.accountManager.getCurrentAccount()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        viewModelScope.launch {
            AppEvents.accountChanged.collect {
                refreshCurrentAccount()
                syncOvkSettings(forceOverrideLocal = true)
            }
        }
        viewModelScope.launch {
            AppEvents.refreshProfile.collect {
                refreshCurrentAccount()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
    }

    private val _nsfwVisibility = MutableStateFlow(
        try {
            NsfwVisibility.valueOf(prefs.getString(PrefKeys.NSFW_VISIBILITY, NsfwVisibility.HIDE.name) ?: NsfwVisibility.HIDE.name)
        } catch (e: Exception) {
            NsfwVisibility.HIDE
        }
    )
    val nsfwVisibility = _nsfwVisibility.asStateFlow()

    private val _nsfwHidingStyle = MutableStateFlow(
        try {
            NsfwHidingStyle.valueOf(prefs.getString(PrefKeys.NSFW_HIDING_STYLE, NsfwHidingStyle.BLUR.name) ?: NsfwHidingStyle.BLUR.name)
        } catch (e: Exception) {
            NsfwHidingStyle.BLUR
        }
    )
    val nsfwHidingStyle = _nsfwHidingStyle.asStateFlow()

    private val _hidePlayedTracks = MutableStateFlow(prefs.getBoolean(PrefKeys.HIDE_PLAYED_TRACKS, true))
    val hidePlayedTracks = _hidePlayedTracks.asStateFlow()

    private val _availableLanguages = MutableStateFlow<List<LanguageInfo>>(emptyList())
    val availableLanguages = _availableLanguages.asStateFlow()

    private val _currentLanguageId = MutableStateFlow(OpenVKMatchaApp.instance.languageManager.currentLanguageId)
    val currentLanguageId = _currentLanguageId.asStateFlow()

    private val _developerHint = MutableSharedFlow<String>()
    val developerHint = _developerHint.asSharedFlow()

    private val _devEasterEggClicks = MutableStateFlow(0)
    val devEasterEggClicks = _devEasterEggClicks.asStateFlow()

    private val _isDevCounterVisible = MutableStateFlow(false)
    val isDevCounterVisible = _isDevCounterVisible.asStateFlow()

    private val _devVersionDistortionMode = MutableStateFlow(VersionDistortionMode.NONE)
    val devVersionDistortionMode = _devVersionDistortionMode.asStateFlow()

    fun resetDevEasterEgg() {
        _devEasterEggClicks.value = 0
        _isDevCounterVisible.value = false
        _devVersionDistortionMode.value = VersionDistortionMode.NONE
    }

    private val _navigateToAboutInstance = MutableSharedFlow<Unit>()
    val navigateToAboutInstance = _navigateToAboutInstance.asSharedFlow()

    private var versionClicks = 0
    private var lastClickTime = 0L

    val accessToken: String? get() = OpenVKMatchaApp.instance.tokenManager.getToken()

    init {
        updateCacheSize()
        viewModelScope.launch(Dispatchers.IO) {
            val name = OpenVKMatchaApp.instance.tokenManager.getClientName()
            _clientName.value = name
            loadLanguages()
            loadThemes()
            loadAccents()
            if (_autoCheckUpdates.value) {
                checkUpdates(isManual = false)
            }
        }
        syncOvkSettings(forceOverrideLocal = false)
    }

    fun loadLanguages() {
        _availableLanguages.value = OpenVKMatchaApp.instance.languageManager.getAvailableLanguages()
        _currentLanguageId.value = OpenVKMatchaApp.instance.languageManager.currentLanguageId
    }

    fun loadThemes() {
        viewModelScope.launch(Dispatchers.IO) {
            _customThemes.value = OpenVKMatchaApp.instance.themeManager.getThemes()
        }
    }

    fun loadAccents() {
        viewModelScope.launch(Dispatchers.IO) {
            _customAccents.value = OpenVKMatchaApp.instance.themeManager.getAccents()
        }
    }

    fun saveAccent(accent: CustomAccent, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            OpenVKMatchaApp.instance.themeManager.saveAccent(accent)
            loadAccents()
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun deleteAccent(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            OpenVKMatchaApp.instance.themeManager.deleteAccent(id)
            loadAccents()
        }
    }

    fun saveTheme(theme: CustomTheme, bitmap: android.graphics.Bitmap? = null, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            OpenVKMatchaApp.instance.themeManager.saveTheme(theme, bitmap)
            loadThemes()
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun deleteTheme(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            OpenVKMatchaApp.instance.themeManager.deleteTheme(id)
            loadThemes()
        }
    }

    fun importTheme(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = OpenVKMatchaApp.instance.themeManager.importTheme(uri)
            if (result.isSuccess) {
                loadThemes()
            } else {
                _developerHint.emit(result.exceptionOrNull()?.message ?: "Theme import failed")
            }
        }
    }

    fun importAccent(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = OpenVKMatchaApp.instance.themeManager.importAccent(uri)
            if (result.isSuccess) {
                loadAccents()
            } else {
                _developerHint.emit(result.exceptionOrNull()?.message ?: "Accent import failed")
            }
        }
    }

    fun exportTheme(id: String, onComplete: (File?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = OpenVKMatchaApp.instance.themeManager.exportTheme(id)
            withContext(Dispatchers.Main) {
                onComplete(file)
            }
        }
    }

    fun exportAccent(id: String, onComplete: (File?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = OpenVKMatchaApp.instance.themeManager.exportAccent(id)
            withContext(Dispatchers.Main) {
                onComplete(file)
            }
        }
    }

    fun setLanguage(id: String) {
        OpenVKMatchaApp.instance.languageManager.loadLanguage(id)
        _currentLanguageId.value = id
    }

    fun importLanguage(uri: android.net.Uri) {
        viewModelScope.launch {
            val result = OpenVKMatchaApp.instance.languageManager.importLanguage(uri)
            if (result.isSuccess) {
                loadLanguages()
                _developerHint.emit(OpenVKMatchaApp.instance.languageManager.getStringOrDefault(R.string.language_import_success))
            } else {
                _developerHint.emit(OpenVKMatchaApp.instance.languageManager.getStringOrDefault(R.string.language_import_error, result.exceptionOrNull()?.message ?: ""))
            }
        }
    }

    fun deleteLanguage(id: String) {
        OpenVKMatchaApp.instance.languageManager.deleteLanguage(id)
        loadLanguages()
    }

    fun getLanguageFile(id: String): File? {
        return OpenVKMatchaApp.instance.languageManager.getLanguageFile(id)
    }

    fun onVersionClick() {
        val now = System.currentTimeMillis()
        if (now - lastClickTime > 2000) {
            versionClicks = 0
        }
        lastClickTime = now
        versionClicks++

        viewModelScope.launch {
            if (_developerModeActive.value) {
                val currentEggClicks = _devEasterEggClicks.value
                if (currentEggClicks >= 999) {
                    return@launch
                }

                val nextEggClicks = currentEggClicks + 1
                _devEasterEggClicks.value = nextEggClicks

                if (nextEggClicks >= 20) {
                    _isDevCounterVisible.value = true
                }

                if (nextEggClicks in 500..599) {
                    _devVersionDistortionMode.value = VersionDistortionMode.DIGITS
                } else if (nextEggClicks >= 600) {
                    _devVersionDistortionMode.value = VersionDistortionMode.ALPHANUMERIC
                }

                val phrase = when (nextEggClicks) {
                    1 -> "Вы уже разработчик"
                    2 -> "Больше кликать НЕ НАДО"
                    3 -> "NOOB ALERT!"
                    4 -> "Лучше бы вы с таким энтизиазмом issue писали"
                    5 -> "Режим супер-разработчика ещё не придумали"
                    6 -> "Может траву лучше потрогаете?"
                    7 -> "Ваш указательный палец заслуживает отпуска"
                    8 -> "Мы отправили лог ваших нажатий психотерапевту"
                    9 -> "Секретного коровьего уровня здесь нет"
                    10 -> "Я просто текст, я не могу дать вам больше прав!"
                    11 -> "Если нажать еще 100 раз, ничего не произойдет. Проверим?"
                    12 -> "Я люблю сендвичи с сыром"
                    13 -> "У самурая нет цели. Только тапы по экрану"
                    14 -> "Ваш клик очень важен для нас. Оставайтесь на линии"
                    15 -> "Безумие - это точное повторение одного и того же действия..."
                    16 -> "Разработчик просил передать, что вы молодец, но пора остановиться"
                    17 -> "Если вы моргнете 3 раза, мы поймем, что вас держат в заложниках"
                    18 -> "Не пора ли.. остановится?"
                    19 -> "А знаешь, если тебе так нравится.."
                    20 -> "То пожалуйста, держи"
                    21 -> "Можешь наслаждаться"
                    100 -> "Ого ты всё ещё продолжаешь.."
                    150 -> "А ты не собираешься останавливаться..."
                    200 -> "Я спрятал для тебя кое-что на 1000-м клике"
                    300 -> "Не останавливайся!"
                    400 -> "Это правда заслуживает награды"
                    500 -> "Осталось ещё столько же, давай"
                    999 -> "Видимо счётчик сломался, ничего не поделать)"
                    else -> null
                }

                phrase?.let { _developerHint.emit(it) }
                return@launch
            }

            val lm = OpenVKMatchaApp.instance.languageManager
            when (versionClicks) {
                2 -> _developerHint.emit(lm.getStringOrDefault(R.string.settings_developer_clicks_left, 3))
                3 -> _developerHint.emit(lm.getStringOrDefault(R.string.settings_developer_clicks_left, 2))
                4 -> _developerHint.emit(lm.getStringOrDefault(R.string.settings_developer_clicks_last))
                5 -> {
                    _developerModeActive.value = true
                    prefs.edit().putBoolean(PrefKeys.DEVELOPER_MODE, true).apply()
                    _developerHint.emit(lm.getStringOrDefault(R.string.settings_developer_success))
                }
            }
        }
    }

    fun onInstanceClick() {
        viewModelScope.launch {
            _navigateToAboutInstance.emit(Unit)
        }
    }

    fun setExperimentalFeatures(enabled: Boolean) {
        _experimentalFeatures.value = enabled
        prefs.edit().putBoolean(PrefKeys.EXPERIMENTAL_FEATURES, enabled).apply()
    }

    fun setCopyRawJson(enabled: Boolean) {
        _copyRawJson.value = enabled
        prefs.edit().putBoolean(PrefKeys.COPY_RAW_JSON, enabled).apply()
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        _autoCheckUpdates.value = enabled
        prefs.edit().putBoolean(PrefKeys.AUTO_CHECK_UPDATES, enabled).apply()
    }

    fun setIgnorePrereleases(enabled: Boolean) {
        _ignorePrereleases.value = enabled
        prefs.edit().putBoolean(PrefKeys.IGNORE_PRERELEASES, enabled).apply()
    }

    fun checkUpdates(isManual: Boolean = true) {
        viewModelScope.launch {
            _updateChecking.value = true
            val result = OpenVKMatchaApp.instance.updateRepository.getLatestRelease(_ignorePrereleases.value)
            _updateChecking.value = false
            
            result.onSuccess { release ->
                _latestRelease.value = release
                if (release != null) {
                    val available = OpenVKMatchaApp.instance.updateRepository.isUpdateAvailable(release.tagName)
                    _updateAvailable.value = available
                    if (isManual && !available) {
                        _developerHint.emit(OpenVKMatchaApp.instance.languageManager.getStringOrDefault(R.string.settings_matcha_no_updates))
                    }
                }
            }.onFailure { e ->
                if (isManual) {
                    _developerHint.emit(OpenVKMatchaApp.instance.languageManager.getStringOrDefault(R.string.settings_matcha_error) + ": ${e.message}")
                }
            }
        }
    }

    fun downloadUpdate(release: GithubRelease) {
        val apkAsset = release.assets.find { it.name.endsWith(".apk") } ?: release.assets.firstOrNull()
        apkAsset?.let { asset ->
            OpenVKMatchaApp.instance.downloadRepository.downloadFile(
                asset.browserDownloadUrl,
                asset.name,
                "apk"
            )
        }
    }

    fun triggerCrash() {
        throw RuntimeException("Debug crash triggered from developer settings")
    }

    fun setClientName(name: String) {
        _clientName.value = name
        OpenVKMatchaApp.instance.tokenManager.saveClientName(name)
        viewModelScope.launch {
            _showLoginHint.emit(Unit)
        }
    }

    fun setInvisibility(enabled: Boolean) {
        _invisibility.value = enabled
        prefs.edit().putBoolean(PrefKeys.INVISIBILITY, enabled).apply()
    }

    fun setAutoDownload(enabled: Boolean) {
        _autoDownload.value = enabled
        prefs.edit().putBoolean(PrefKeys.AUTO_DOWNLOAD, enabled).apply()
    }

    fun setAutoHidePlayer(enabled: Boolean) {
        _autoHidePlayer.value = enabled
        prefs.edit().putBoolean(PrefKeys.AUTO_HIDE_PLAYER, enabled).apply()
    }

    fun setOpenPlayerOnStart(enabled: Boolean) {
        _openPlayerOnStart.value = enabled
        prefs.edit().putBoolean(PrefKeys.OPEN_PLAYER_ON_START, enabled).apply()
    }

    fun setPauseVideoOnScroll(enabled: Boolean) {
        _pauseVideoOnScroll.value = enabled
        prefs.edit().putBoolean(PrefKeys.PAUSE_VIDEO_ON_SCROLL, enabled).apply()
    }

    fun setDoubleTapToLike(enabled: Boolean) {
        _doubleTapToLike.value = enabled
        prefs.edit().putBoolean(PrefKeys.DOUBLE_TAP_TO_LIKE, enabled).apply()
    }

    fun setDoubleTapTimeout(timeout: Long) {
        _doubleTapTimeout.value = timeout
        prefs.edit().putLong(PrefKeys.DOUBLE_TAP_TIMEOUT, timeout).apply()
    }

    fun setOfflineMode(enabled: Boolean) {
        _offlineMode.value = enabled
        prefs.edit().putBoolean(PrefKeys.OFFLINE_MODE, enabled).apply()
    }

    fun setBackgroundNotifications(enabled: Boolean) {
        _backgroundNotifications.value = enabled
        prefs.edit().putBoolean(PrefKeys.BACKGROUND_NOTIFICATIONS, enabled).apply()
        if (enabled) {
            com.deliriousvoid.openvkmatcha.services.LongPollService.start(appContext)
        } else {
            com.deliriousvoid.openvkmatcha.services.LongPollService.stop(appContext)
        }
    }

    fun setListenBrainzEnabled(enabled: Boolean) {
        _listenBrainzEnabled.value = enabled
        prefs.edit().putBoolean(PrefKeys.LB_ENABLED, enabled).apply()
    }

    fun setSwipeRightAction(action: ChatSwipeAction) {
        _swipeRightAction.value = action
        prefs.edit().putString(PrefKeys.SWIPE_RIGHT_ACTION, action.name).apply()
    }

    fun setSwipeLeftAction(action: ChatSwipeAction) {
        _swipeLeftAction.value = action
        prefs.edit().putString(PrefKeys.SWIPE_LEFT_ACTION, action.name).apply()
    }

    fun setListenBrainzToken(token: String) {
        val trimmed = token.trim()
        _listenBrainzToken.value = trimmed
        prefs.edit().putString(PrefKeys.LB_TOKEN, trimmed).apply()
    }

    fun setTheme(theme: AppTheme, customThemeId: String? = null) {
        _theme.value = theme
        _selectedCustomThemeId.value = customThemeId
        prefs.edit().putString(PrefKeys.THEME_MODE, theme.name)
            .putString(PrefKeys.CUSTOM_THEME_ID, customThemeId)
            .apply()
    }

    fun setAccent(accent: AccentColor, customAccentId: String? = null) {
        _accent.value = accent
        _selectedCustomAccentId.value = customAccentId
        prefs.edit().putString(PrefKeys.ACCENT_COLOR, accent.name)
            .putString(PrefKeys.CUSTOM_ACCENT_ID, customAccentId)
            .apply()
    }

    fun setAppIcon(variant: AppIconVariant) {
        if (_currentIcon.value == variant) return
        
        val pm = appContext.packageManager
        
        // Disable current
        pm.setComponentEnabledSetting(
            ComponentName(appContext, _currentIcon.value.componentName),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
        
        // Enable new
        pm.setComponentEnabledSetting(
            ComponentName(appContext, variant.componentName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        
        _currentIcon.value = variant
        prefs.edit().putString(PrefKeys.APP_ICON_VARIANT, variant.name).apply()
    }

    fun setFeedType(type: FeedType) {
        _feedType.value = type
        prefs.edit().putString(PrefKeys.FEED_TYPE, type.name).apply()
    }

    fun setNavigationTabs(tabs: List<MainTab>) {
        if (tabs.size in 3..5) {
            _navigationTabs.value = tabs
            prefs.edit().putString(PrefKeys.NAVIGATION_TABS, tabs.joinToString(",") { it.name }).apply()
        }
    }

    fun moveNavigationTab(from: Int, to: Int) {
        val current = _navigationTabs.value.toMutableList()
        if (from in current.indices && to in current.indices) {
            val item = current.removeAt(from)
            current.add(to, item)
            setNavigationTabs(current)
        }
    }

    fun setNavBarLabelsVisible(visible: Boolean) {
        _navBarLabelsVisible.value = visible
        prefs.edit().putBoolean(PrefKeys.NAV_BAR_LABELS_VISIBLE, visible).apply()
    }

    fun setShowNavBarNotifications(enabled: Boolean) {
        _showNavBarNotifications.value = enabled
        prefs.edit().putBoolean(PrefKeys.SHOW_NAV_BAR_NOTIFICATIONS, enabled).apply()
    }

    fun setEnableChatMarkdown(enabled: Boolean) {
        _enableChatMarkdown.value = enabled
        prefs.edit().putBoolean(PrefKeys.ENABLE_CHAT_MARKDOWN, enabled).apply()
    }

    fun setNsfwVisibility(visibility: NsfwVisibility) {
        _nsfwVisibility.value = visibility
        prefs.edit()
            .putString(PrefKeys.NSFW_VISIBILITY, visibility.name)
            .putBoolean(PrefKeys.NSFW_USER_OVERRIDDEN, true)
            .apply()
    }

    fun syncOvkSettings(forceOverrideLocal: Boolean = false) {
        if (_offlineMode.value || !OpenVKMatchaApp.instance.api.hasToken()) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            OpenVKMatchaApp.instance.profileRepository.getOvkSettings().onSuccess { ovk ->
                prefs.edit().apply {
                    putBoolean(PrefKeys.OVK_SHOW_RATING, ovk.showRating)
                    putInt(PrefKeys.OVK_AVATAR_STYLE, ovk.avatarStyle)
                    putInt(PrefKeys.OVK_NSFW_TOLERANCE, ovk.nsfwTolerance)

                    val isOverridden = prefs.getBoolean(PrefKeys.NSFW_USER_OVERRIDDEN, false)
                    if (forceOverrideLocal || !isOverridden) {
                        val (mappedVisibility, mappedStyle) = when (ovk.nsfwTolerance) {
                            0 -> Pair(NsfwVisibility.HIDE, NsfwHidingStyle.BLUR)
                            2 -> Pair(NsfwVisibility.SHOW, NsfwHidingStyle.NONE)
                            else -> Pair(NsfwVisibility.SHOW, NsfwHidingStyle.BLUR)
                        }
                        putString(PrefKeys.NSFW_VISIBILITY, mappedVisibility.name)
                        putString(PrefKeys.NSFW_HIDING_STYLE, mappedStyle.name)
                        _nsfwVisibility.value = mappedVisibility
                        _nsfwHidingStyle.value = mappedStyle
                        if (forceOverrideLocal) {
                            putBoolean(PrefKeys.NSFW_USER_OVERRIDDEN, false)
                        }
                    }
                }.apply()
                _showRating.value = ovk.showRating
                _avatarStyle.value = ovk.avatarStyle
                _serverNsfwTolerance.value = ovk.nsfwTolerance
            }
        }
    }

    fun setNsfwHidingStyle(style: NsfwHidingStyle) {
        _nsfwHidingStyle.value = style
        prefs.edit()
            .putString(PrefKeys.NSFW_HIDING_STYLE, style.name)
            .putBoolean(PrefKeys.NSFW_USER_OVERRIDDEN, true)
            .apply()
    }

    fun setHidePlayedTracks(enabled: Boolean) {
        _hidePlayedTracks.value = enabled
        prefs.edit().putBoolean(PrefKeys.HIDE_PLAYED_TRACKS, enabled).apply()
    }

    fun updateCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val size = getDirSize(appContext.cacheDir) + getDirSize(appContext.externalCacheDir)
            _cacheSize.value = formatSize(size)
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            appContext.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            appContext.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            updateCacheSize()
        }
    }

    private fun getDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0
        var size: Long = 0
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) getDirSize(file) else file.length()
        }
        return size
    }

    private fun formatSize(size: Long): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format("%.2f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }


    companion object {
        fun factory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(OpenVKMatchaApp.instance) as T
            }
        }
    }
}

enum class VersionDistortionMode {
    NONE,
    DIGITS,
    ALPHANUMERIC
}
