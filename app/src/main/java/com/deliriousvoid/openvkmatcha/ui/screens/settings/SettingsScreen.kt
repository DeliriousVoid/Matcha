package com.deliriousvoid.openvkmatcha.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import com.deliriousvoid.openvkmatcha.ui.viewmodel.VersionDistortionMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.deliriousvoid.openvkmatcha.BuildConfig
import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.components.SettingsActionItem
import com.deliriousvoid.openvkmatcha.ui.components.SettingsCategoryCard
import com.deliriousvoid.openvkmatcha.ui.components.SettingsCategoryHeader
import com.deliriousvoid.openvkmatcha.ui.components.SettingsIcon
import com.deliriousvoid.openvkmatcha.ui.components.SettingsRadioItem
import com.deliriousvoid.openvkmatcha.ui.components.SettingsSliderItem
import com.deliriousvoid.openvkmatcha.ui.components.SettingsSwitchItem
import com.deliriousvoid.openvkmatcha.ui.theme.AccentColor
import com.deliriousvoid.openvkmatcha.ui.theme.AppTheme
import com.deliriousvoid.openvkmatcha.ui.theme.CustomAccent
import com.deliriousvoid.openvkmatcha.ui.theme.CustomTheme
import com.deliriousvoid.openvkmatcha.ui.theme.LocalOpaqueColorScheme
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.viewmodel.NsfwHidingStyle
import com.deliriousvoid.openvkmatcha.ui.viewmodel.NsfwVisibility
import com.deliriousvoid.openvkmatcha.ui.viewmodel.SettingsViewModel
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onNavigateToGeneral: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToMusic: () -> Unit,
    onNavigateToChats: () -> Unit,
    onNavigateToMatcha: () -> Unit,
    onNavigateToDeveloper: () -> Unit,
    onNavigateToAccounts: () -> Unit,
    onNavigateToIgnored: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val app = OpenVKMatchaApp.instance
    val isDeveloperMode by viewModel.developerModeActive.collectAsState()
    val currentAccount by viewModel.currentAccount.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshCurrentAccount()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        com.deliriousvoid.openvkmatcha.ui.components.SettingsUserCard(
            account = currentAccount,
            onNavigateToAccounts = onNavigateToAccounts,
            onNavigateToIgnored = onNavigateToIgnored
        )

        Spacer(modifier = Modifier.height(16.dp))

        SettingsCategoryCard(
            title = matchaStringResource(R.string.title_settings_general),
            subtitle = matchaStringResource(R.string.settings_general_desc),
            icon = SettingsIcon.Vector(Icons.Default.Settings),
            onClick = onNavigateToGeneral
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingsCategoryCard(
            title = matchaStringResource(R.string.title_settings_appearance),
            subtitle = matchaStringResource(R.string.settings_appearance_desc),
            icon = SettingsIcon.Vector(Icons.Default.Brush),
            onClick = onNavigateToAppearance
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingsCategoryCard(
            title = matchaStringResource(R.string.title_settings_music),
            subtitle = matchaStringResource(R.string.settings_music_desc),
            icon = SettingsIcon.Vector(Icons.Default.MusicNote),
            onClick = onNavigateToMusic
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingsCategoryCard(
            title = matchaStringResource(R.string.title_settings_chats),
            subtitle = matchaStringResource(R.string.settings_chats_desc),
            icon = SettingsIcon.Vector(Icons.Default.ChatBubble),
            onClick = onNavigateToChats
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingsCategoryCard(
            title = matchaStringResource(R.string.settings_category_matcha),
            subtitle = matchaStringResource(R.string.settings_category_matcha_desc, BuildConfig.VERSION_NAME),
            icon = SettingsIcon.Resource(R.drawable.ic_matcha_logo),
            onClick = onNavigateToMatcha
        )

        if (isDeveloperMode) {
            Spacer(modifier = Modifier.height(12.dp))

            SettingsCategoryCard(
                title = matchaStringResource(R.string.title_settings_developer),
                subtitle = matchaStringResource(R.string.settings_developer_desc),
                icon = SettingsIcon.Vector(Icons.Default.Code),
                onClick = onNavigateToDeveloper
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                app.authRepository.logout()
                onLogout()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
            ),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(matchaStringResource(R.string.logout))
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToAboutInstance: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val app = OpenVKMatchaApp.instance
    val cacheSize by viewModel.cacheSize.collectAsState()
    val invisibility by viewModel.invisibility.collectAsState()
    val pauseVideoOnScroll by viewModel.pauseVideoOnScroll.collectAsState()
    val doubleTapToLike by viewModel.doubleTapToLike.collectAsState()
    val doubleTapTimeout by viewModel.doubleTapTimeout.collectAsState()
    val nsfwVisibility by viewModel.nsfwVisibility.collectAsState()
    val nsfwHidingStyle by viewModel.nsfwHidingStyle.collectAsState()
    val serverNsfwTolerance by viewModel.serverNsfwTolerance.collectAsState()
    val devEasterEggClicks by viewModel.devEasterEggClicks.collectAsState()
    val isDevCounterVisible by viewModel.isDevCounterVisible.collectAsState()
    val devVersionDistortionMode by viewModel.devVersionDistortionMode.collectAsState()
    val context = LocalContext.current

    DisposableEffect(Unit) {
        viewModel.resetDevEasterEgg()
        onDispose {
            viewModel.resetDevEasterEgg()
        }
    }

    val distortedVersionText by produceState(
        initialValue = BuildConfig.VERSION_NAME,
        key1 = devVersionDistortionMode,
        key2 = devEasterEggClicks
    ) {
        if (devVersionDistortionMode == VersionDistortionMode.NONE) {
            value = BuildConfig.VERSION_NAME
        } else if (devEasterEggClicks >= 999) {
            val length = BuildConfig.VERSION_NAME.length.coerceAtLeast(6)
            val chars = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
            if (value == BuildConfig.VERSION_NAME) {
                value = (1..length).map { chars.random() }.joinToString("")
            }
        } else {
            val length = BuildConfig.VERSION_NAME.length.coerceAtLeast(6)
            val chars = if (devVersionDistortionMode == VersionDistortionMode.DIGITS) {
                "0123456789"
            } else {
                "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
            }
            while (isActive) {
                value = (1..length).map { chars.random() }.joinToString("")
                delay(50)
            }
        }
    }

    LaunchedEffect(Unit) {
        var currentToast: Toast? = null
        viewModel.developerHint.collect { message ->
            currentToast?.cancel()
            currentToast = Toast.makeText(context, message, Toast.LENGTH_SHORT).apply { show() }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToAboutInstance.collect {
            onNavigateToAboutInstance()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        SettingsCategoryHeader(title = matchaStringResource(R.string.online_mode))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.invisibility),
            subtitle = matchaStringResource(R.string.invisibility_desc),
            checked = invisibility,
            onCheckedChange = { viewModel.setInvisibility(it) }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.title_settings_general))
        SettingsActionItem(
            title = matchaStringResource(R.string.clear_cache),
            value = cacheSize,
            icon = Icons.Default.Storage,
            onClick = { viewModel.clearCache() }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.video_category))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.pause_on_scroll),
            subtitle = matchaStringResource(R.string.pause_on_scroll_desc),
            checked = pauseVideoOnScroll,
            onCheckedChange = { viewModel.setPauseVideoOnScroll(it) }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.settings_category_feed))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.settings_double_tap_like),
            subtitle = matchaStringResource(R.string.settings_double_tap_like_desc),
            checked = doubleTapToLike,
            onCheckedChange = { viewModel.setDoubleTapToLike(it) }
        )

        if (doubleTapToLike) {
            val snappedTimeout = ((doubleTapTimeout.toFloat() / 25f).roundToInt() * 25).toFloat().coerceIn(75f, 150f)
            SettingsSliderItem(
                title = matchaStringResource(
                    R.string.settings_double_tap_timeout,
                    snappedTimeout.toLong()
                ),
                value = snappedTimeout,
                onValueChange = {
                    val rounded = ((it / 25f).roundToInt() * 25).toLong()
                    viewModel.setDoubleTapTimeout(rounded)
                },
                valueRange = 75f..150f,
                steps = 2
            )
        }

        SettingsCategoryHeader(title = matchaStringResource(R.string.settings_nsfw_title_18))
        NsfwSettingsCard(
            nsfwVisibility = nsfwVisibility,
            nsfwHidingStyle = nsfwHidingStyle,
            serverNsfwTolerance = serverNsfwTolerance,
            onVisibilityChange = { viewModel.setNsfwVisibility(it) },
            onHidingStyleChange = { viewModel.setNsfwHidingStyle(it) }
        )

        val toleranceDesc = when (serverNsfwTolerance) {
            0 -> matchaStringResource(R.string.settings_nsfw_server_tolerance_0)
            2 -> matchaStringResource(R.string.settings_nsfw_server_tolerance_2)
            else -> matchaStringResource(R.string.settings_nsfw_server_tolerance_1)
        }
        val syncSuccessMsg = matchaStringResource(R.string.settings_nsfw_sync_success)
        SettingsActionItem(
            title = matchaStringResource(R.string.settings_nsfw_sync),
            subtitle = matchaStringResource(R.string.settings_nsfw_server_tolerance_hint, toleranceDesc),
            icon = Icons.Default.Sync,
            onClick = {
                viewModel.syncOvkSettings(forceOverrideLocal = true)
                Toast.makeText(context, syncSuccessMsg, Toast.LENGTH_SHORT).show()
            }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.info))
        SettingsActionItem(
            title = matchaStringResource(R.string.instance),
            subtitle = app.api.baseUrl,
            onClick = { viewModel.onInstanceClick() }
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsActionItem(
                title = matchaStringResource(R.string.version),
                subtitle = distortedVersionText,
                onClick = { viewModel.onVersionClick() }
            )
            AnimatedVisibility(
                visible = isDevCounterVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
            ) {
                Text(
                    text = matchaStringResource(R.string.meaningless_clicks_counter, devEasterEggClicks),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToNavigationSettings: () -> Unit,
    onNavigateToAppIconSettings: () -> Unit,
    onNavigateToLanguageSettings: () -> Unit,
    onNavigateToThemeEditor: (String?) -> Unit,
    onNavigateToAccentEditor: (String?) -> Unit,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val currentTheme by viewModel.theme.collectAsState()
    val customThemes by viewModel.customThemes.collectAsState()
    val selectedCustomThemeId by viewModel.selectedCustomThemeId.collectAsState()
    
    val currentAccent by viewModel.accent.collectAsState()
    val customAccents by viewModel.customAccents.collectAsState()
    val selectedCustomAccentId by viewModel.selectedCustomAccentId.collectAsState()
    
    val navBarLabelsVisible by viewModel.navBarLabelsVisible.collectAsState()
    
    val isDark = when (currentTheme) {
        AppTheme.AMOLED -> true
        AppTheme.LIGHT -> false
        AppTheme.CUSTOM -> customThemes.find { it.id == selectedCustomThemeId }?.isDark ?: true
    }
    
    val context = LocalContext.current
    val shareTitle = matchaStringResource(R.string.action_share)

    val themeImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            viewModel.importTheme(it)
        }
    }
    
    val accentImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            viewModel.importAccent(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = matchaStringResource(R.string.theme),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = matchaStringResource(R.string.beta),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            MaterialTheme.shapes.small
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            IconButton(onClick = { themeImportLauncher.launch("*/*") }) {
                Icon(Icons.Default.FileOpen, contentDescription = null)
            }
        }
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemeButton(
                label = matchaStringResource(R.string.theme_amoled),
                selected = currentTheme == AppTheme.AMOLED,
                onClick = { viewModel.setTheme(AppTheme.AMOLED) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            ThemeButton(
                label = matchaStringResource(R.string.theme_light),
                selected = currentTheme == AppTheme.LIGHT,
                onClick = { viewModel.setTheme(AppTheme.LIGHT) }
            )
            
            customThemes.forEach { theme ->
                Spacer(modifier = Modifier.width(8.dp))
                CustomThemeItem(
                    theme = theme,
                    selected = currentTheme == AppTheme.CUSTOM && selectedCustomThemeId == theme.id,
                    onClick = { viewModel.setTheme(AppTheme.CUSTOM, theme.id) },
                    onEdit = { onNavigateToThemeEditor(theme.id) },
                    onDelete = {
                        viewModel.deleteTheme(theme.id)
                    },
                    onShare = {
                        viewModel.exportTheme(theme.id) { file ->
                            file?.let { shareFile(context, it, shareTitle) }
                        }
                    }
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { onNavigateToThemeEditor(null) },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = matchaStringResource(R.string.accent),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
            IconButton(onClick = { accentImportLauncher.launch("*/*") }) {
                Icon(Icons.Default.FileOpen, contentDescription = null)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccentButton(
                label = matchaStringResource(R.string.blue),
                color = Color(0xFF0077FF),
                selected = currentAccent == AccentColor.BLUE,
                onClick = { viewModel.setAccent(AccentColor.BLUE) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            AccentButton(
                label = matchaStringResource(R.string.green),
                color = Color(0xFF4BB34B),
                selected = currentAccent == AccentColor.GREEN,
                onClick = { viewModel.setAccent(AccentColor.GREEN) }
            )
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val monetColor = if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
                Spacer(modifier = Modifier.width(8.dp))
                AccentButton(
                    label = matchaStringResource(R.string.monet),
                    color = monetColor,
                    selected = currentAccent == AccentColor.MONET,
                    onClick = { viewModel.setAccent(AccentColor.MONET) }
                )
            }
            
            customAccents.forEach { accent ->
                Spacer(modifier = Modifier.width(8.dp))
                CustomAccentItem(
                    accent = accent,
                    selected = currentAccent == AccentColor.CUSTOM && selectedCustomAccentId == accent.id,
                    onClick = { viewModel.setAccent(AccentColor.CUSTOM, accent.id) },
                    onEdit = { onNavigateToAccentEditor(accent.id) },
                    onDelete = {
                        viewModel.deleteAccent(accent.id)
                    },
                    onShare = {
                        viewModel.exportAccent(accent.id) { file ->
                            file?.let { shareFile(context, it, shareTitle) }
                        }
                    }
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { onNavigateToAccentEditor(null) },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }

        SettingsCategoryHeader(title = matchaStringResource(R.string.navigation))
        SettingsActionItem(
            title = matchaStringResource(R.string.nav_buttons_setup),
            icon = Icons.Default.Settings,
            onClick = onNavigateToNavigationSettings
        )
        SettingsActionItem(
            title = matchaStringResource(R.string.app_icon),
            icon = Icons.Default.Brush,
            onClick = onNavigateToAppIconSettings
        )
        SettingsActionItem(
            title = matchaStringResource(R.string.language),
            icon = Icons.Default.Translate,
            onClick = onNavigateToLanguageSettings
        )
        SettingsSwitchItem(
            title = matchaStringResource(R.string.show_nav_labels),
            checked = navBarLabelsVisible,
            onCheckedChange = { viewModel.setNavBarLabelsVisible(it) }
        )
    }
}

@Composable
private fun CustomThemeItem(
    theme: CustomTheme,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val isCompact = theme.author.isBlank()
    
    Box {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 8.dp,
                    top = if (isCompact) 8.dp else 4.dp,
                    bottom = if (isCompact) 8.dp else 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = theme.name,
                        style = if (isCompact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge
                    )
                    if (!isCompact) {
                        Text(text = theme.author, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = (if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.6f)
                    )
                }
            }
        }
        
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(matchaStringResource(R.string.action_edit)) },
                onClick = { showMenu = false; onEdit() },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text(matchaStringResource(R.string.action_share)) },
                onClick = { showMenu = false; onShare() },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text(matchaStringResource(R.string.action_delete)) },
                onClick = { showMenu = false; onDelete() },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                colors = MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error
                )
            )
        }
    }
}

@Composable
private fun CustomAccentItem(
    accent: CustomAccent,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val isCompact = accent.author.isBlank()
    
    Box {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 8.dp,
                    top = if (isCompact) 8.dp else 4.dp,
                    bottom = if (isCompact) 8.dp else 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(12.dp).background(Color(accent.primary), CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = accent.name,
                        style = if (isCompact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge
                    )
                    if (!isCompact) {
                        Text(text = accent.author, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = (if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.6f)
                    )
                }
            }
        }
        
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(matchaStringResource(R.string.action_edit)) },
                onClick = { showMenu = false; onEdit() },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text(matchaStringResource(R.string.action_share)) },
                onClick = { showMenu = false; onShare() },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text(matchaStringResource(R.string.action_delete)) },
                onClick = { showMenu = false; onDelete() },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                colors = MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error
                )
            )
        }
    }
}

private fun shareFile(context: Context, file: File, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "*/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

@Composable
fun MusicSettingsScreen(
    viewModel: SettingsViewModel,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val autoDownload by viewModel.autoDownload.collectAsState()
    val offlineMode by viewModel.offlineMode.collectAsState()
    val lbEnabled by viewModel.listenBrainzEnabled.collectAsState()
    val lbToken by viewModel.listenBrainzToken.collectAsState()
    val hidePlayedTracks by viewModel.hidePlayedTracks.collectAsState()
    val openPlayerOnStart by viewModel.openPlayerOnStart.collectAsState()
    val autoHidePlayer by viewModel.autoHidePlayer.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        SettingsCategoryHeader(title = matchaStringResource(R.string.mode))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.offline_mode),
            subtitle = matchaStringResource(R.string.offline_mode_desc),
            checked = offlineMode,
            onCheckedChange = { viewModel.setOfflineMode(it) }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.player))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.settings_open_player_on_start),
            subtitle = matchaStringResource(R.string.settings_open_player_on_start_desc),
            checked = openPlayerOnStart,
            onCheckedChange = { viewModel.setOpenPlayerOnStart(it) }
        )
        SettingsSwitchItem(
            title = matchaStringResource(R.string.settings_auto_hide_player),
            subtitle = matchaStringResource(R.string.settings_auto_hide_player_desc),
            checked = autoHidePlayer,
            onCheckedChange = { viewModel.setAutoHidePlayer(it) }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.queue))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.hide_played_tracks),
            subtitle = matchaStringResource(R.string.hide_played_tracks_desc),
            checked = hidePlayedTracks,
            onCheckedChange = { viewModel.setHidePlayedTracks(it) }
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.download_category))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.auto_download),
            checked = autoDownload,
            onCheckedChange = { viewModel.setAutoDownload(it) }
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
        
        SettingsCategoryHeader(title = "ListenBrainz")
        SettingsSwitchItem(
            title = matchaStringResource(R.string.listenbrainz_scrobbling),
            checked = lbEnabled,
            onCheckedChange = { viewModel.setListenBrainzEnabled(it) }
        )
        if (lbEnabled) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = lbToken,
                    onValueChange = { viewModel.setListenBrainzToken(it) },
                    label = { Text("User Token") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Text(
                    text = matchaStringResource(R.string.listenbrainz_token_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
        }
    }
}

@Composable
fun DeveloperSettingsScreen(
    viewModel: SettingsViewModel,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val currentClientName by viewModel.clientName.collectAsState()
    val experimentalFeatures by viewModel.experimentalFeatures.collectAsState()
    val copyRawJson by viewModel.copyRawJson.collectAsState()
    val backgroundNotifications by viewModel.backgroundNotifications.collectAsState()
    
    val context = LocalContext.current
    val opaqueColorScheme = LocalOpaqueColorScheme.current
    var showDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var showLoginHint by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setBackgroundNotifications(true)
        } else {
            Toast.makeText(context, R.string.error_notifications_permission, Toast.LENGTH_SHORT).show()
        }
    }

    val predefinedNames = listOf(
        "openvk_native",
        "openvk_flux_android",
        "openvk_ios",
        "vk4me",
        "windows_phone",
        "Matcha"
    )

    LaunchedEffect(Unit) {
        viewModel.showLoginHint.collect {
            showLoginHint = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        SettingsCategoryHeader(title = matchaStringResource(R.string.title_settings_developer))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.experimental_features),
            subtitle = matchaStringResource(R.string.experimental_features_desc),
            checked = experimentalFeatures,
            onCheckedChange = { viewModel.setExperimentalFeatures(it) }
        )
        SettingsSwitchItem(
            title = matchaStringResource(R.string.copy_raw_json),
            subtitle = matchaStringResource(R.string.copy_raw_json_desc),
            checked = copyRawJson,
            onCheckedChange = { viewModel.setCopyRawJson(it) }
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.settings_background_notifications))
        SettingsSwitchItem(
            title = matchaStringResource(R.string.settings_background_notifications),
            subtitle = matchaStringResource(R.string.settings_background_notifications_desc),
            checked = backgroundNotifications,
            onCheckedChange = { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    
                    if (hasPermission) {
                        viewModel.setBackgroundNotifications(true)
                    } else {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    viewModel.setBackgroundNotifications(enabled)
                }
            }
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.client_name_label))
        Text(
            text = matchaStringResource(R.string.client_name_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        predefinedNames.forEach { name ->
            SettingsRadioItem(
                title = name,
                selected = currentClientName == name,
                onClick = { viewModel.setClientName(name) }
            )
        }

        val isCustom = !predefinedNames.contains(currentClientName)
        SettingsRadioItem(
            title = matchaStringResource(R.string.custom_name),
            subtitle = if (isCustom) currentClientName else null,
            selected = isCustom,
            onClick = {
                customName = if (isCustom) currentClientName else ""
                showDialog = true
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        SettingsCategoryHeader(title = matchaStringResource(R.string.settings_trigger_crash))
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Text(
                text = matchaStringResource(R.string.settings_trigger_crash_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Button(
                onClick = { viewModel.triggerCrash() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(Icons.Default.BugReport, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(matchaStringResource(R.string.settings_trigger_crash))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = matchaStringResource(R.string.token_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Button(
                onClick = {
                    viewModel.accessToken?.let {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("access_token", it))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(matchaStringResource(R.string.copy_access_token))
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = opaqueColorScheme.surface,
            title = { Text(matchaStringResource(R.string.custom_client_name)) },
            text = {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text(matchaStringResource(R.string.client_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (customName.isNotBlank()) {
                        viewModel.setClientName(customName)
                        showDialog = false
                    }
                }) {
                    Text(matchaStringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(matchaStringResource(R.string.cancel))
                }
            }
        )
    }

    if (showLoginHint) {
        AlertDialog(
            onDismissRequest = { showLoginHint = false },
            containerColor = opaqueColorScheme.surface,
            title = { Text(matchaStringResource(R.string.dialog_attention)) },
            text = { Text(matchaStringResource(R.string.login_hint_text)) },
            confirmButton = {
                TextButton(onClick = { showLoginHint = false }) {
                    Text(matchaStringResource(R.string.action_ok))
                }
            }
        )
    }
}

@Composable
private fun ThemeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(label)
    }
}

@Composable
private fun AccentButton(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label)
        }
    }
}

@Composable
fun NsfwSettingsCard(
    nsfwVisibility: NsfwVisibility,
    nsfwHidingStyle: NsfwHidingStyle,
    @Suppress("UNUSED_PARAMETER") serverNsfwTolerance: Int = 1,
    onVisibilityChange: (NsfwVisibility) -> Unit,
    onHidingStyleChange: (NsfwHidingStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "XXX",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = matchaStringResource(R.string.settings_nsfw_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val descText = matchaStringResource(R.string.settings_nsfw_card_desc)
                    val annotatedDesc = remember(descText) {
                        buildAnnotatedString {
                            val targetWord = "boobs"
                            val startIndex = descText.indexOf(targetWord, ignoreCase = true)
                            if (startIndex != -1) {
                                append(descText.substring(0, startIndex))
                                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                                append(descText.substring(startIndex, startIndex + targetWord.length))
                                pop()
                                append(descText.substring(startIndex + targetWord.length))
                            } else {
                                append(descText)
                            }
                        }
                    }
                    Text(
                        text = annotatedDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val hideSelected = nsfwVisibility == NsfwVisibility.HIDE
                val showSelected = nsfwVisibility == NsfwVisibility.SHOW

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (hideSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { onVisibilityChange(NsfwVisibility.HIDE) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = matchaStringResource(R.string.settings_nsfw_visibility_hide),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (hideSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (hideSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (showSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { onVisibilityChange(NsfwVisibility.SHOW) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = matchaStringResource(R.string.settings_nsfw_visibility_show),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (showSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (showSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(724f / 540f),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        nsfwVisibility == NsfwVisibility.HIDE -> {
                            MockPostPreviewContent(
                                modifier = Modifier.fillMaxSize(),
                                alpha = 0.35f
                            )
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                modifier = Modifier.size(68.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        nsfwHidingStyle == NsfwHidingStyle.BLUR -> {
                            MockPostPreviewContent(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(14.dp),
                                alpha = 0.45f
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(46.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.63f)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.35f)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                        nsfwHidingStyle == NsfwHidingStyle.FILL -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(46.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.63f)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.35f)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                        else -> {
                            MockPostPreviewContent(
                                modifier = Modifier.fillMaxSize(),
                                alpha = 0.85f
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(12.dp))

            val isMethodActive = nsfwVisibility == NsfwVisibility.SHOW

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isMethodActive) 1f else 0.38f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = matchaStringResource(R.string.settings_nsfw_method),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val blurSelected = isMethodActive && nsfwHidingStyle == NsfwHidingStyle.BLUR
                    val fillSelected = isMethodActive && nsfwHidingStyle == NsfwHidingStyle.FILL
                    val noneSelected = isMethodActive && nsfwHidingStyle == NsfwHidingStyle.NONE

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (blurSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable(enabled = isMethodActive) {
                                onHidingStyleChange(NsfwHidingStyle.BLUR)
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = matchaStringResource(R.string.settings_nsfw_hiding_style_blur),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (blurSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (blurSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (fillSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable(enabled = isMethodActive) {
                                onHidingStyleChange(NsfwHidingStyle.FILL)
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = matchaStringResource(R.string.settings_nsfw_hiding_style_fill),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (fillSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (fillSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (noneSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable(enabled = isMethodActive) {
                                onHidingStyleChange(NsfwHidingStyle.NONE)
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = matchaStringResource(R.string.settings_nsfw_method_none),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (noneSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (noneSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockPostPreviewContent(
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Author row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
                contentAlignment = Alignment.Center
            ) {}
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                )
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha * 0.5f))
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Post text lines
        Box(
            modifier = Modifier
                .fillMaxWidth(0.63f)
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.40f)
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Post media image box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
        )
    }
}
