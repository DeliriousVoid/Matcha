package com.deliriousvoid.openvkmatcha.ui.screens.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.components.SettingsRadioItem
import com.deliriousvoid.openvkmatcha.ui.navigation.Routes
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.viewmodel.SettingsViewModel
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.LanguageInfo
import com.deliriousvoid.openvkmatcha.util.TopBarState

@Composable
fun LanguageSettingsScreen(
    viewModel: SettingsViewModel,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val languages by viewModel.availableLanguages.collectAsState()
    val currentLanguageId by viewModel.currentLanguageId.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        var currentToast: Toast? = null
        viewModel.developerHint.collect { message ->
            currentToast?.cancel()
            currentToast = Toast.makeText(context, message, Toast.LENGTH_SHORT).apply { show() }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.importLanguage(it) }
    }

    val titleLabel = matchaStringResource(R.string.language)
    val addDesc = matchaStringResource(R.string.action_add)

    DisposableEffect(Unit) {
        AppEvents.setTopBarState(TopBarState(
            title = titleLabel,
            route = Routes.SETTINGS_LANGUAGE,
            actions = {
                IconButton(onClick = { launcher.launch("*/*") }) {
                    Icon(Icons.Default.Add, addDesc)
                }
            }
        ))
        onDispose {
            AppEvents.setTopBarState(null)
        }
    }

    val shareLanguageLabel = matchaStringResource(R.string.share_language_action)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(languages, key = { it.id }) { lang ->
            LanguageItem(
                info = lang,
                isSelected = lang.id == currentLanguageId,
                onSelect = { viewModel.setLanguage(lang.id) },
                onDelete = if (!lang.isBuiltin) { { viewModel.deleteLanguage(lang.id) } } else null,
                onDownload = {
                    val file = viewModel.getLanguageFile(lang.id)
                    if (file != null) {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/octet-stream"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, shareLanguageLabel))
                    }
                }
            )
        }
    }
}

@Composable
fun LanguageItem(
    info: LanguageInfo,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?,
    onDownload: (() -> Unit)?
) {
    SettingsRadioItem(
        title = info.name,
        subtitle = matchaStringResource(R.string.author_format, info.author),
        selected = isSelected,
        highlightSelected = true,
        onClick = onSelect,
        trailingActions = {
            if (onDownload != null) {
                IconButton(onClick = onDownload) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = matchaStringResource(R.string.action_download)
                    )
                }
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = matchaStringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    )
}
