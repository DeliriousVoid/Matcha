package com.deliriousvoid.openvkmatcha.ui.screens.profile

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.toColorInt
import coil.compose.AsyncImage
import com.deliriousvoid.openvkmatcha.R
import com.deliriousvoid.openvkmatcha.ui.util.matchaStringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class DrawingTool {
    PEN,
    MARKER,
    ERASER
}

data class DrawingLine(
    val points: List<Offset>,
    val strokeWidthRatio: Float,
    val color: Color,
    val alpha: Float,
    val tool: DrawingTool
) {
    fun toBundle(): Bundle {
        val bundle = Bundle()
        val floatList = FloatArray(points.size * 2)
        for (i in points.indices) {
            floatList[i * 2] = points[i].x
            floatList[i * 2 + 1] = points[i].y
        }
        bundle.putFloatArray("points", floatList)
        bundle.putFloat("strokeWidthRatio", strokeWidthRatio)
        bundle.putInt("color", color.toArgb())
        bundle.putFloat("alpha", alpha)
        bundle.putString("tool", tool.name)
        return bundle
    }

    companion object {
        fun fromBundle(bundle: Bundle): DrawingLine? {
            val floatArray = bundle.getFloatArray("points") ?: return null
            val points = ArrayList<Offset>(floatArray.size / 2)
            for (i in 0 until floatArray.size - 1 step 2) {
                points.add(Offset(floatArray[i], floatArray[i + 1]))
            }
            val strokeWidthRatio = bundle.getFloat("strokeWidthRatio", 0.018f)
            val color = Color(bundle.getInt("color", android.graphics.Color.BLACK))
            val alpha = bundle.getFloat("alpha", 1f)
            val toolStr = bundle.getString("tool") ?: DrawingTool.PEN.name
            val tool = runCatching { DrawingTool.valueOf(toolStr) }.getOrDefault(DrawingTool.PEN)
            return DrawingLine(points, strokeWidthRatio, color, alpha, tool)
        }
    }
}

data class ImageInfo(val width: Int, val height: Int, val rotation: Int)

fun getImageInfo(context: Context, uri: Uri): ImageInfo? {
    return runCatching {
        var rotation = 0
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            rotation = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
        val rawWidth = options.outWidth
        val rawHeight = options.outHeight
        if (rawWidth > 0 && rawHeight > 0) {
            val (w, h) = if (rotation == 90 || rotation == 270) {
                rawHeight to rawWidth
            } else {
                rawWidth to rawHeight
            }
            ImageInfo(w, h, rotation)
        } else null
    }.getOrNull()
}

@Stable
class GraffitiState(
    initialLines: List<DrawingLine> = emptyList(),
    initialRedoStack: List<DrawingLine> = emptyList(),
    initialTool: DrawingTool = DrawingTool.PEN,
    initialColor: Color = Color.Black,
    initialStrokeWidthRatio: Float = 0.018f,
    initialMarkerAlpha: Float = 0.45f,
    initialBackgroundImageUri: Uri? = null,
    initialBgImageWidth: Int = 0,
    initialBgImageHeight: Int = 0,
    initialBgRotation: Int = 0
) {
    val lines = mutableStateListOf<DrawingLine>().apply { addAll(initialLines) }
    val redoStack = mutableStateListOf<DrawingLine>().apply { addAll(initialRedoStack) }
    var selectedTool by mutableStateOf(initialTool)
    var currentColor by mutableStateOf(initialColor)
    var strokeWidthRatio by mutableFloatStateOf(initialStrokeWidthRatio)
    var markerAlpha by mutableFloatStateOf(initialMarkerAlpha)
    var backgroundImageUri by mutableStateOf(initialBackgroundImageUri)
    var bgImageWidth by mutableIntStateOf(initialBgImageWidth)
    var bgImageHeight by mutableIntStateOf(initialBgImageHeight)
    var bgRotation by mutableIntStateOf(initialBgRotation)

    val aspectRatio: Float
        get() = if (bgImageWidth > 0 && bgImageHeight > 0) {
            bgImageWidth.toFloat() / bgImageHeight.toFloat()
        } else {
            1f
        }

    fun setBackground(uri: Uri?, width: Int = 0, height: Int = 0, rotation: Int = 0) {
        backgroundImageUri = uri
        bgImageWidth = width
        bgImageHeight = height
        bgRotation = rotation
    }

    val canUndo: Boolean get() = lines.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun addLine(line: DrawingLine) {
        lines.add(line)
        redoStack.clear()
    }

    fun undo() {
        if (lines.isNotEmpty()) {
            val last = lines.removeAt(lines.lastIndex)
            redoStack.add(last)
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val last = redoStack.removeAt(redoStack.lastIndex)
            lines.add(last)
        }
    }

    fun clear(clearBackground: Boolean = false) {
        lines.clear()
        redoStack.clear()
        if (clearBackground) {
            setBackground(null, 0, 0, 0)
        }
    }

    companion object {
        val Saver: Saver<GraffitiState, Any> = Saver(
            save = { state ->
                val bundle = Bundle()
                val linesBundles = ArrayList<Bundle>(state.lines.size)
                for (l in state.lines) {
                    linesBundles.add(l.toBundle())
                }
                bundle.putParcelableArrayList("lines", linesBundles)

                val redoBundles = ArrayList<Bundle>(state.redoStack.size)
                for (l in state.redoStack) {
                    redoBundles.add(l.toBundle())
                }
                bundle.putParcelableArrayList("redoStack", redoBundles)

                bundle.putString("tool", state.selectedTool.name)
                bundle.putInt("color", state.currentColor.toArgb())
                bundle.putFloat("strokeWidthRatio", state.strokeWidthRatio)
                bundle.putFloat("markerAlpha", state.markerAlpha)
                bundle.putString("bgUri", state.backgroundImageUri?.toString())
                bundle.putInt("bgWidth", state.bgImageWidth)
                bundle.putInt("bgHeight", state.bgImageHeight)
                bundle.putInt("bgRotation", state.bgRotation)
                bundle
            },
            restore = { value ->
                val bundle = value as? Bundle ?: return@Saver null
                val linesBundles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bundle.getParcelableArrayList("lines", Bundle::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    bundle.getParcelableArrayList("lines")
                } ?: arrayListOf()

                val redoBundles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bundle.getParcelableArrayList("redoStack", Bundle::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    bundle.getParcelableArrayList("redoStack")
                } ?: arrayListOf()

                val lines = linesBundles.mapNotNull { DrawingLine.fromBundle(it) }
                val redoStack = redoBundles.mapNotNull { DrawingLine.fromBundle(it) }
                val tool = runCatching { DrawingTool.valueOf(bundle.getString("tool") ?: "") }.getOrDefault(DrawingTool.PEN)
                val color = Color(bundle.getInt("color", android.graphics.Color.BLACK))
                val strokeWidthRatio = bundle.getFloat("strokeWidthRatio", 0.018f)
                val markerAlpha = bundle.getFloat("markerAlpha", 0.45f)
                val bgUri = bundle.getString("bgUri")?.let { Uri.parse(it) }
                val bgWidth = bundle.getInt("bgWidth", 0)
                val bgHeight = bundle.getInt("bgHeight", 0)
                val bgRotation = bundle.getInt("bgRotation", 0)
                GraffitiState(
                    initialLines = lines,
                    initialRedoStack = redoStack,
                    initialTool = tool,
                    initialColor = color,
                    initialStrokeWidthRatio = strokeWidthRatio,
                    initialMarkerAlpha = markerAlpha,
                    initialBackgroundImageUri = bgUri,
                    initialBgImageWidth = bgWidth,
                    initialBgImageHeight = bgHeight,
                    initialBgRotation = bgRotation
                )
            }
        )
    }
}

private class CachedPathLine(
    val line: DrawingLine,
    val path: Path,
    val strokeWidth: Float
)

private fun buildComposePath(points: List<Offset>, width: Float, height: Float): Path {
    val path = Path()
    if (points.isEmpty()) return path
    val p0X = points[0].x * width
    val p0Y = points[0].y * height
    path.moveTo(p0X, p0Y)
    if (points.size == 1) {
        path.lineTo(p0X, p0Y)
        return path
    }
    if (points.size == 2) {
        val p1X = points[1].x * width
        val p1Y = points[1].y * height
        path.lineTo(p1X, p1Y)
        return path
    }
    for (i in 1 until points.size - 1) {
        val pCurrX = points[i].x * width
        val pCurrY = points[i].y * height
        val pNextX = points[i + 1].x * width
        val pNextY = points[i + 1].y * height
        val midX = (pCurrX + pNextX) / 2f
        val midY = (pCurrY + pNextY) / 2f
        path.quadraticTo(pCurrX, pCurrY, midX, midY)
    }
    val pLastX = points.last().x * width
    val pLastY = points.last().y * height
    path.lineTo(pLastX, pLastY)
    return path
}

private fun buildAndroidPath(points: List<Offset>, width: Float, height: Float): android.graphics.Path {
    val path = android.graphics.Path()
    if (points.isEmpty()) return path
    val p0X = points[0].x * width
    val p0Y = points[0].y * height
    path.moveTo(p0X, p0Y)
    if (points.size == 1) {
        path.lineTo(p0X, p0Y)
        return path
    }
    if (points.size == 2) {
        val p1X = points[1].x * width
        val p1Y = points[1].y * height
        path.lineTo(p1X, p1Y)
        return path
    }
    for (i in 1 until points.size - 1) {
        val pCurrX = points[i].x * width
        val pCurrY = points[i].y * height
        val pNextX = points[i + 1].x * width
        val pNextY = points[i + 1].y * height
        val midX = (pCurrX + pNextX) / 2f
        val midY = (pCurrY + pNextY) / 2f
        path.quadTo(pCurrX, pCurrY, midX, midY)
    }
    val pLastX = points.last().x * width
    val pLastY = points.last().y * height
    path.lineTo(pLastX, pLastY)
    return path
}

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraffitiScreen(
    onBack: () -> Unit,
    onConfirm: (Uri) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val state = rememberSaveable(saver = GraffitiState.Saver) { GraffitiState() }
    val currentLinePoints = remember { mutableStateListOf<Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    var showColorPicker by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    val recentColors = rememberSaveable(
        saver = Saver(
            save = { colors -> colors.map { it.toArgb() }.toIntArray() },
            restore = { arr ->
                val list = mutableStateListOf<Color>()
                (arr as IntArray).forEach { list.add(Color(it)) }
                list
            }
        )
    ) { mutableStateListOf<Color>() }

    val strokeSliderInteractionSource = remember { MutableInteractionSource() }
    val isSliderDragging by strokeSliderInteractionSource.collectIsDraggedAsState()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val info = getImageInfo(context, uri)
            if (info != null) {
                state.setBackground(uri, info.width, info.height, info.rotation)
            } else {
                state.setBackground(uri, 0, 0, 0)
            }
        }
    }
    var showBgMenu by remember { mutableStateOf(false) }

    // Unlock orientation while on this screen
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        onDispose {
            activity?.requestedOrientation = originalOrientation
        }
    }

    val handleBack = {
        if (state.lines.isNotEmpty() || state.backgroundImageUri != null) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = !isExporting) {
        handleBack()
    }

    // Cache Paths for completed lines to avoid allocations per frame
    val cachedLines = remember(state.lines.toList(), canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            emptyList()
        } else {
            val width = canvasSize.width.toFloat()
            val height = canvasSize.height.toFloat()
            state.lines.map { line ->
                CachedPathLine(
                    line = line,
                    path = buildComposePath(line.points, width, height),
                    strokeWidth = line.strokeWidthRatio * width
                )
            }
        }
    }

    val defaultColors = remember {
        listOf(
            Color.Black, Color.Red, Color.Green, Color.Blue,
            Color.Yellow, Color.Cyan, Color.Magenta, Color.Gray,
            Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800), Color(0xFF9C27B0)
        )
    }

    val onSaveGraffiti: () -> Unit = {
        if (!isExporting && (state.lines.isNotEmpty() || state.backgroundImageUri != null)) {
            isExporting = true
            coroutineScope.launch {
                val linesSnapshot = state.lines.toList()
                val bgUri = state.backgroundImageUri
                val bgWidth = state.bgImageWidth
                val bgHeight = state.bgImageHeight
                val bgRotation = state.bgRotation
                val resultUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val (targetWidth, targetHeight) = if (bgWidth > 0 && bgHeight > 0) {
                            val maxDim = 1920
                            if (bgWidth >= bgHeight) {
                                val tw = minOf(bgWidth, maxDim)
                                val th = (tw.toFloat() * bgHeight / bgWidth).toInt().coerceAtLeast(1)
                                tw to th
                            } else {
                                val th = minOf(bgHeight, maxDim)
                                val tw = (th.toFloat() * bgWidth / bgHeight).toInt().coerceAtLeast(1)
                                tw to th
                            }
                        } else {
                            1080 to 1080
                        }
                        val targetWidthF = targetWidth.toFloat()
                        val targetHeightF = targetHeight.toFloat()

                        val drawingBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val drawingCanvas = android.graphics.Canvas(drawingBitmap)

                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                        }
                        val clearXfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)

                        for (line in linesSnapshot) {
                            val isEraser = line.tool == DrawingTool.ERASER
                            val strokeWidth = line.strokeWidthRatio * targetWidthF

                            if (isEraser) {
                                paint.xfermode = clearXfermode
                                paint.color = android.graphics.Color.TRANSPARENT
                            } else {
                                paint.xfermode = null
                                val alpha = if (line.tool == DrawingTool.MARKER) line.alpha else 1f
                                paint.color = line.color.copy(alpha = alpha).toArgb()
                            }

                            if (line.points.size == 1) {
                                paint.style = android.graphics.Paint.Style.FILL
                                val p = line.points[0]
                                drawingCanvas.drawCircle(p.x * targetWidthF, p.y * targetHeightF, strokeWidth / 2f, paint)
                            } else {
                                paint.style = android.graphics.Paint.Style.STROKE
                                paint.strokeWidth = strokeWidth
                                val path = buildAndroidPath(line.points, targetWidthF, targetHeightF)
                                drawingCanvas.drawPath(path, paint)
                            }
                        }

                        val finalBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val finalCanvas = android.graphics.Canvas(finalBitmap)
                        finalCanvas.drawColor(android.graphics.Color.WHITE)

                        if (bgUri != null) {
                            context.contentResolver.openInputStream(bgUri)?.use { stream ->
                                val rawBgBitmap = BitmapFactory.decodeStream(stream)
                                if (rawBgBitmap != null) {
                                    val orientedBitmap = if (bgRotation != 0) {
                                        val matrix = Matrix().apply { postRotate(bgRotation.toFloat()) }
                                        val rotated = Bitmap.createBitmap(
                                            rawBgBitmap, 0, 0,
                                            rawBgBitmap.width, rawBgBitmap.height,
                                            matrix, true
                                        )
                                        if (rotated != rawBgBitmap) {
                                            rawBgBitmap.recycle()
                                        }
                                        rotated
                                    } else {
                                        rawBgBitmap
                                    }

                                    val destRect = android.graphics.Rect(0, 0, targetWidth, targetHeight)
                                    finalCanvas.drawBitmap(orientedBitmap, null, destRect, null)
                                    orientedBitmap.recycle()
                                }
                            }
                        }

                        finalCanvas.drawBitmap(drawingBitmap, 0f, 0f, null)
                        drawingBitmap.recycle()

                        val file = File(context.cacheDir, "graffiti_${System.currentTimeMillis()}.png")
                        FileOutputStream(file).use { out ->
                            finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        finalBitmap.recycle()

                        Uri.fromFile(file)
                    }.getOrNull()
                }

                isExporting = false
                if (resultUri != null) {
                    onConfirm(resultUri)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (!isLandscape) {
                        Text(matchaStringResource(R.string.graffiti_title))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = handleBack, enabled = !isExporting) {
                        Icon(Icons.Default.Close, matchaStringResource(R.string.cancel))
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = {
                                if (state.backgroundImageUri == null) {
                                    imagePickerLauncher.launch("image/*")
                                } else {
                                    showBgMenu = true
                                }
                            },
                            enabled = !isExporting
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = matchaStringResource(R.string.graffiti_background),
                                tint = if (state.backgroundImageUri != null) MaterialTheme.colorScheme.primary else LocalContentColor.current
                            )
                        }

                        DropdownMenu(
                            expanded = showBgMenu,
                            onDismissRequest = { showBgMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(matchaStringResource(R.string.graffiti_background_pick)) },
                                leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, null) },
                                onClick = {
                                    showBgMenu = false
                                    imagePickerLauncher.launch("image/*")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(matchaStringResource(R.string.graffiti_background_remove)) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showBgMenu = false
                                    state.setBackground(null, 0, 0, 0)
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = { state.undo() },
                        enabled = state.canUndo && !isExporting
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, matchaStringResource(R.string.graffiti_undo))
                    }
                    IconButton(
                        onClick = { state.redo() },
                        enabled = state.canRedo && !isExporting
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, matchaStringResource(R.string.graffiti_redo))
                    }
                    IconButton(
                        onClick = { showClearDialog = true },
                        enabled = (state.lines.isNotEmpty() || state.backgroundImageUri != null) && !isExporting
                    ) {
                        Icon(Icons.Default.Delete, matchaStringResource(R.string.desc_clear))
                    }
                    if (isExporting) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        }
                    } else {
                        IconButton(
                            onClick = onSaveGraffiti,
                            enabled = state.lines.isNotEmpty() || state.backgroundImageUri != null
                        ) {
                            Icon(Icons.Default.Check, matchaStringResource(R.string.action_save))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                )
            )
        },
        bottomBar = {
            if (!isLandscape) {
                GraffitiToolbar(
                    state = state,
                    isVertical = false,
                    recentColors = recentColors,
                    defaultColors = defaultColors,
                    onOpenColorPicker = { showColorPicker = true },
                    strokeSliderInteractionSource = strokeSliderInteractionSource
                )
            }
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            if (isLandscape) {
                GraffitiToolbar(
                    state = state,
                    isVertical = true,
                    recentColors = recentColors,
                    defaultColors = defaultColors,
                    onOpenColorPicker = { showColorPicker = true },
                    strokeSliderInteractionSource = strokeSliderInteractionSource
                )
            }

            GraffitiCanvasContainer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                state = state,
                cachedLines = cachedLines,
                currentLinePoints = currentLinePoints,
                canvasSize = canvasSize,
                onCanvasSizeChanged = { canvasSize = it },
                isSliderDragging = isSliderDragging
            )
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialColor = state.currentColor,
            onDismiss = { showColorPicker = false },
            onColorSelected = { color ->
                state.currentColor = color
                recentColors.remove(color)
                recentColors.add(0, color)
                if (recentColors.size > 8) {
                    recentColors.removeAt(recentColors.size - 1)
                }
                showColorPicker = false
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(matchaStringResource(R.string.graffiti_clear_title)) },
            text = { Text(matchaStringResource(R.string.graffiti_clear_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.clear(clearBackground = true)
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(matchaStringResource(R.string.desc_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(matchaStringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(matchaStringResource(R.string.graffiti_discard_title)) },
            text = { Text(matchaStringResource(R.string.graffiti_discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(matchaStringResource(R.string.graffiti_discard_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(matchaStringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun GraffitiCanvasContainer(
    modifier: Modifier = Modifier,
    state: GraffitiState,
    cachedLines: List<CachedPathLine>,
    currentLinePoints: MutableList<Offset>,
    canvasSize: IntSize,
    onCanvasSizeChanged: (IntSize) -> Unit,
    isSliderDragging: Boolean
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val targetAspect = state.aspectRatio
        val containerAspect = if (maxHeight.value > 0f) maxWidth / maxHeight else 1f

        val boxModifier = if (targetAspect > containerAspect) {
            Modifier
                .fillMaxWidth()
                .aspectRatio(targetAspect)
        } else {
            Modifier
                .fillMaxHeight()
                .aspectRatio(targetAspect)
        }

        Box(
            modifier = boxModifier
                .background(Color.White)
                .onSizeChanged(onCanvasSizeChanged)
                .pointerInput(canvasSize) {
                    if (canvasSize.width <= 0 || canvasSize.height <= 0) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val width = canvasSize.width.toFloat()
                        val height = canvasSize.height.toFloat()

                        currentLinePoints.clear()
                        val startX = (down.position.x / width).coerceIn(0f, 1f)
                        val startY = (down.position.y / height).coerceIn(0f, 1f)
                        val startOffset = Offset(startX, startY)
                        currentLinePoints.add(startOffset)

                        var isCancelled = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || change.isConsumed) {
                                isCancelled = true
                                break
                            }
                            if (change.changedToUp()) {
                                change.consume()
                                break
                            }
                            change.consume()
                            val currentOffset = Offset(
                                (change.position.x / width).coerceIn(0f, 1f),
                                (change.position.y / height).coerceIn(0f, 1f)
                            )
                            val lastOffset = currentLinePoints.last()
                            val dx = (currentOffset.x - lastOffset.x) * width
                            val dy = (currentOffset.y - lastOffset.y) * height
                            if (dx * dx + dy * dy >= 4f) {
                                currentLinePoints.add(currentOffset)
                            }
                        }

                        if (!isCancelled && currentLinePoints.isNotEmpty()) {
                            val alpha = if (state.selectedTool == DrawingTool.MARKER) state.markerAlpha else 1f
                            state.addLine(
                                DrawingLine(
                                    points = currentLinePoints.toList(),
                                    strokeWidthRatio = state.strokeWidthRatio,
                                    color = state.currentColor,
                                    alpha = alpha,
                                    tool = state.selectedTool
                                )
                            )
                        }
                        currentLinePoints.clear()
                    }
                }
        ) {
            if (state.backgroundImageUri != null) {
                AsyncImage(
                    model = state.backgroundImageUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
            ) {
                val drawWidth = size.width
                val drawHeight = size.height

                // 1. Draw cached finished lines
                cachedLines.forEach { cached ->
                    val isEraser = cached.line.tool == DrawingTool.ERASER
                    val drawColor = when (cached.line.tool) {
                        DrawingTool.ERASER -> Color.Transparent
                        DrawingTool.MARKER -> cached.line.color.copy(alpha = cached.line.alpha)
                        DrawingTool.PEN -> cached.line.color
                    }
                    val blendMode = if (isEraser) BlendMode.Clear else BlendMode.SrcOver

                    if (cached.line.points.size == 1) {
                        val p = cached.line.points[0]
                        drawCircle(
                            color = if (isEraser) Color.Black else drawColor,
                            radius = cached.strokeWidth / 2f,
                            center = Offset(p.x * drawWidth, p.y * drawHeight),
                            blendMode = blendMode
                        )
                    } else {
                        drawPath(
                            path = cached.path,
                            color = if (isEraser) Color.Black else drawColor,
                            style = Stroke(
                                width = cached.strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            ),
                            blendMode = blendMode
                        )
                    }
                }

                // 2. Draw current active line
                if (currentLinePoints.isNotEmpty()) {
                    val isEraser = state.selectedTool == DrawingTool.ERASER
                    val activeStrokeWidth = state.strokeWidthRatio * drawWidth
                    val activeAlpha = if (state.selectedTool == DrawingTool.MARKER) state.markerAlpha else 1f
                    val activeColor = state.currentColor.copy(alpha = activeAlpha)
                    val blendMode = if (isEraser) BlendMode.Clear else BlendMode.SrcOver

                    if (currentLinePoints.size == 1) {
                        val p = currentLinePoints[0]
                        drawCircle(
                            color = if (isEraser) Color.Black else activeColor,
                            radius = activeStrokeWidth / 2f,
                            center = Offset(p.x * drawWidth, p.y * drawHeight),
                            blendMode = blendMode
                        )
                    } else {
                        val activePath = buildComposePath(currentLinePoints, drawWidth, drawHeight)
                        drawPath(
                            path = activePath,
                            color = if (isEraser) Color.Black else activeColor,
                            style = Stroke(
                                width = activeStrokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            ),
                            blendMode = blendMode
                        )
                    }
                }
            }

            // Stroke size preview circle
            val density = LocalDensity.current
            AnimatedVisibility(
                visible = isSliderDragging && canvasSize.width > 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                val previewPx = (state.strokeWidthRatio * canvasSize.width.toFloat()).coerceAtLeast(4f)
                val previewDp = with(density) { previewPx.toDp() }
                val isEraser = state.selectedTool == DrawingTool.ERASER
                val alpha = if (state.selectedTool == DrawingTool.MARKER) state.markerAlpha else 1f

                Box(
                    modifier = Modifier
                        .size(previewDp)
                        .then(
                            if (isEraser) {
                                Modifier
                                    .border(2.dp, Color.Gray, CircleShape)
                                    .background(Color.LightGray.copy(alpha = 0.5f), CircleShape)
                            } else {
                                Modifier.background(state.currentColor.copy(alpha = alpha), CircleShape)
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun GraffitiToolbar(
    state: GraffitiState,
    isVertical: Boolean,
    recentColors: List<Color>,
    defaultColors: List<Color>,
    onOpenColorPicker: () -> Unit,
    strokeSliderInteractionSource: MutableInteractionSource
) {
    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        modifier = if (isVertical) Modifier.fillMaxHeight().width(240.dp) else Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .then(if (isVertical) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(if (isVertical) PaddingValues(12.dp) else PaddingValues(horizontal = 16.dp, vertical = 8.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tool selector: PEN, MARKER, ERASER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedTool == DrawingTool.PEN,
                    onClick = { state.selectedTool = DrawingTool.PEN },
                    label = { Text(matchaStringResource(R.string.graffiti_tool_pen)) },
                    leadingIcon = { Icon(Icons.Default.Brush, null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = state.selectedTool == DrawingTool.MARKER,
                    onClick = { state.selectedTool = DrawingTool.MARKER },
                    label = { Text(matchaStringResource(R.string.graffiti_tool_marker)) },
                    leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = state.selectedTool == DrawingTool.ERASER,
                    onClick = { state.selectedTool = DrawingTool.ERASER },
                    label = { Text(matchaStringResource(R.string.graffiti_tool_eraser)) },
                    leadingIcon = { Icon(Icons.Default.AutoFixNormal, null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Stroke width slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    matchaStringResource(R.string.graffiti_thickness),
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = state.strokeWidthRatio,
                    onValueChange = { state.strokeWidthRatio = it },
                    valueRange = 0.004f..0.08f,
                    interactionSource = strokeSliderInteractionSource,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
            }

            // Marker opacity slider
            if (state.selectedTool == DrawingTool.MARKER) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        matchaStringResource(R.string.graffiti_opacity),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = state.markerAlpha,
                        onValueChange = { state.markerAlpha = it },
                        valueRange = 0.1f..0.9f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }

            // Color palette (hidden when eraser is selected)
            if (state.selectedTool != DrawingTool.ERASER) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        IconButton(
                            onClick = onOpenColorPicker,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(Icons.Default.Palette, null, modifier = Modifier.size(20.dp))
                        }
                    }

                    items(recentColors) { color ->
                        ColorSlot(
                            color = color,
                            isSelected = state.currentColor == color,
                            onClick = { state.currentColor = color }
                        )
                    }

                    if (recentColors.isNotEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                    }

                    items(defaultColors) { color ->
                        ColorSlot(
                            color = color,
                            isSelected = state.currentColor == color,
                            onClick = { state.currentColor = color }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorSlot(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                shape = CircleShape
            )
            .clickable { onClick() }
    )
}

private fun colorToHex(color: Color): String {
    val r = (color.red * 255).toInt().coerceIn(0, 255)
    val g = (color.green * 255).toInt().coerceIn(0, 255)
    val b = (color.blue * 255).toInt().coerceIn(0, 255)
    return String.format("%02X%02X%02X", r, g, b)
}

private fun parseHexToColor(hex: String): Color? {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    return try {
        val colorInt = "#$cleaned".toColorInt()
        Color(colorInt)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ColorPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onColorSelected: (Color) -> Unit
) {
    var red by remember { mutableFloatStateOf(initialColor.red * 255f) }
    var green by remember { mutableFloatStateOf(initialColor.green * 255f) }
    var blue by remember { mutableFloatStateOf(initialColor.blue * 255f) }
    var hexText by remember { mutableStateOf(colorToHex(initialColor)) }

    val currentColor = Color(
        red = (red / 255f).coerceIn(0f, 1f),
        green = (green / 255f).coerceIn(0f, 1f),
        blue = (blue / 255f).coerceIn(0f, 1f)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(matchaStringResource(R.string.color_picker_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Color comparison preview: Initial vs Current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(initialColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            matchaStringResource(R.string.graffiti_color_current),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (initialColor.luminance() > 0.5f) Color.Black else Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(currentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            matchaStringResource(R.string.graffiti_color_new),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (currentColor.luminance() > 0.5f) Color.Black else Color.White
                        )
                    }
                }

                // HEX field
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        val filtered = input.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                        hexText = filtered
                        val parsed = parseHexToColor(filtered)
                        if (parsed != null) {
                            red = parsed.red * 255f
                            green = parsed.green * 255f
                            blue = parsed.blue * 255f
                        }
                    },
                    label = { Text(matchaStringResource(R.string.graffiti_color_hex)) },
                    prefix = { Text("#") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // RGB sliders
                ColorSlider(
                    label = matchaStringResource(R.string.color_red),
                    value = red,
                    onValueChange = {
                        red = it
                        hexText = colorToHex(Color(red / 255f, green / 255f, blue / 255f))
                    },
                    color = Color.Red
                )
                ColorSlider(
                    label = matchaStringResource(R.string.color_green),
                    value = green,
                    onValueChange = {
                        green = it
                        hexText = colorToHex(Color(red / 255f, green / 255f, blue / 255f))
                    },
                    color = Color.Green
                )
                ColorSlider(
                    label = matchaStringResource(R.string.color_blue),
                    value = blue,
                    onValueChange = {
                        blue = it
                        hexText = colorToHex(Color(red / 255f, green / 255f, blue / 255f))
                    },
                    color = Color.Blue
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onColorSelected(currentColor) }) {
                Text(matchaStringResource(R.string.action_select))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(matchaStringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun ColorSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value.toInt().toString(), style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color
            )
        )
    }
}
