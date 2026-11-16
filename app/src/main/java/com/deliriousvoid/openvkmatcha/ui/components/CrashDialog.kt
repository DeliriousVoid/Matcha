package com.deliriousvoid.openvkmatcha.ui.components

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.theme.AppTheme
import com.deliriousvoid.openvkmatcha.ui.theme.LocalAppTheme
import com.deliriousvoid.openvkmatcha.ui.theme.LocalCustomTheme
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import kotlinx.coroutines.launch

private val SheetBackground = Color(0xFF1E201A)
private val AccentGreen = Color(0xFFB1D18A)
private val DarkGreenText = Color(0xFF1F3701)
private val DarkGreenButton = Color(0xFF354E16)
private val SubtitleColor = Color(0xFFE2E3D8)
private val SystemBarColor = Color(0xFFB1D18A).copy(alpha = 0.3f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrashDialog(
    logs: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    val funnyMessages = remember {
        listOf(
            R.string.crash_message_1,
            R.string.crash_message_2,
            R.string.crash_message_3,
            R.string.crash_message_4,
            R.string.crash_message_5,
            R.string.crash_message_6,
            R.string.crash_message_7
        )
    }

    val randomMessage = remember { funnyMessages.random() }

    val appTheme = LocalAppTheme.current
    val customTheme = LocalCustomTheme.current
    val hasWallpaper = appTheme == AppTheme.CUSTOM && customTheme?.backgroundImagePath != null

    val logsCopiedMessage = stringResource(id = R.string.crash_logs_copied)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (hasWallpaper) Color.Transparent else SheetBackground,
        dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hasWallpaper) {
                        Modifier
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(SheetBackground.copy(alpha = 0.85f))
                    } else Modifier
                )
        ) {
            if (customTheme != null && customTheme.backgroundImagePath != null && appTheme == AppTheme.CUSTOM) {
                Image(
                    painter = rememberAsyncImagePainter(customTheme.backgroundImagePath),
                    contentDescription = null,
                    modifier = Modifier
                        .matchParentSize()
                        .blur(customTheme.backgroundBlur.dp)
                        .drawWithContent {
                            drawContent()
                            drawRect(SheetBackground.copy(alpha = customTheme.backgroundDim.coerceAtLeast(0.7f)))
                        },
                    contentScale = ContentScale.Crop
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
            ) {
                // Drag handle (system-bar.svg)
                Box(
                    modifier = Modifier
                        .padding(top = 16.dp, bottom = 20.dp)
                        .align(Alignment.CenterHorizontally)
                        .width(44.dp)
                        .height(5.dp)
                        .background(
                            color = SystemBarColor,
                            shape = RoundedCornerShape(2.5.dp)
                        )
                )

                // Title: "Whoops!"
                Text(
                    text = matchaStringResource(id = R.string.crash_title),
                    color = AccentGreen,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Subtitle
                Text(
                    text = matchaStringResource(id = randomMessage),
                    color = SubtitleColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Primary button: "Скопировать логи"
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentGreen,
                        contentColor = DarkGreenText
                    ),
                    onClick = {
                        val textToCopy = logs ?: "No logs available"
                        clipboardManager.setText(AnnotatedString(textToCopy))
                        Toast.makeText(
                            context,
                            logsCopiedMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(
                        text = matchaStringResource(id = R.string.crash_copy_logs),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Secondary button: "Закрыть"
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkGreenButton,
                        contentColor = AccentGreen
                    ),
                    onClick = {
                        coroutineScope.launch {
                            sheetState.hide()
                        }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                onDismiss()
                            }
                        }
                    }
                ) {
                    Text(
                        text = matchaStringResource(id = R.string.crash_close),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun CrashBottomSheetPreview() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(SheetBackground)
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(top = 16.dp, bottom = 20.dp)
                    .align(Alignment.CenterHorizontally)
                    .width(44.dp)
                    .height(5.dp)
                    .background(
                        color = SystemBarColor,
                        shape = RoundedCornerShape(2.5.dp)
                    )
            )

            Text(
                text = "Whoops!",
                color = AccentGreen,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Приложение аварийно завершило работу.\nВызываем отряд фиксиков для починки",
                color = SubtitleColor,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentGreen,
                    contentColor = DarkGreenText
                ),
                onClick = {}
            ) {
                Text(
                    text = "Скопировать логи",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkGreenButton,
                    contentColor = AccentGreen
                ),
                onClick = {}
            ) {
                Text(
                    text = "Закрыть",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
