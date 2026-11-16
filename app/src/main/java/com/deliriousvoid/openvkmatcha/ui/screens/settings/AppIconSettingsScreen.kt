package com.deliriousvoid.openvkmatcha.ui.screens.settings

import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.components.SettingsRadioItem
import com.deliriousvoid.openvkmatcha.ui.navigation.Routes
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import com.deliriousvoid.openvkmatcha.ui.viewmodel.AppIconVariant
import com.deliriousvoid.openvkmatcha.ui.viewmodel.SettingsViewModel
import com.deliriousvoid.openvkmatcha.util.AppEvents
import com.deliriousvoid.openvkmatcha.util.TopBarState

@Composable
fun AppIconSettingsScreen(
    viewModel: SettingsViewModel,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit
) {
    val currentIcon by viewModel.currentIcon.collectAsState()
    val context = LocalContext.current

    val titleLabel = matchaStringResource(R.string.app_icon)
    DisposableEffect(Unit) {
        AppEvents.setTopBarState(TopBarState(
            title = titleLabel,
            route = Routes.SETTINGS_APP_ICON
        ))
        onDispose {
            AppEvents.setTopBarState(null)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        AppIconVariant.entries.forEach { variant ->
            val iconBitmap = remember(variant.iconRes) {
                AppCompatResources.getDrawable(context, variant.iconRes)?.toBitmap()?.asImageBitmap()
            }
            SettingsRadioItem(
                title = variant.title,
                selected = currentIcon == variant,
                onClick = { viewModel.setAppIcon(variant) },
                leadingContent = {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            )
        }
    }
}
