package com.deliriousvoid.openvkmatcha.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Controller for drag-to-select functionality with edge auto-scrolling,
 * range calculation, and haptic feedback (Telegram style).
 */
class DragToSelectState<T>(
    private val lazyListState: LazyListState,
    private val getItems: () -> List<T>,
    private val getItemKey: (T) -> Int,
    private val getSelectedIds: () -> Set<Int>,
    private val onSelectionChanged: (Set<Int>) -> Unit,
    private val hapticFeedback: HapticFeedback,
    private val coroutineScope: CoroutineScope,
    private val triggerZonePx: Float,
    private val maxSpeedPx: Float,
    private val isReverseLayout: Boolean = false
) {
    var isDragging by mutableStateOf(false)
        private set

    private var anchorIndex = -1
    private var currentHitIndex = -1
    private var initialSelectedIds = setOf<Int>()
    private var isSelectingMode = true

    private var lastFingerY = 0f
    private var containerHeightPx = 0f
    private var autoScrollJob: Job? = null

    fun onContainerSizeChanged(heightPx: Float) {
        containerHeightPx = heightPx
    }

    fun onDragStart(offset: Offset) {
        val items = getItems()
        if (items.isEmpty()) return

        lastFingerY = offset.y
        val hitIndex = findHitIndex(offset.y) ?: return

        isDragging = true
        anchorIndex = hitIndex
        currentHitIndex = hitIndex

        initialSelectedIds = getSelectedIds()
        val anchorId = getItemKey(items[anchorIndex])
        isSelectingMode = !initialSelectedIds.contains(anchorId)

        // Initial selection update for anchor item
        updateSelection()

        // Haptic feedback on drag-select activation
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)

        // Check if starting position is already inside edge trigger zone
        checkAutoScroll()
    }

    fun onDrag(offset: Offset) {
        if (!isDragging) return

        lastFingerY = offset.y
        val hitIndex = findHitIndex(offset.y)

        if (hitIndex != null && hitIndex != currentHitIndex) {
            currentHitIndex = hitIndex
            updateSelection()
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        checkAutoScroll()
    }

    fun onDragEnd() {
        stopDragging()
    }

    fun onDragCancel() {
        stopDragging()
    }

    private fun stopDragging() {
        isDragging = false
        autoScrollJob?.cancel()
        autoScrollJob = null
        anchorIndex = -1
        currentHitIndex = -1
    }

    private fun updateSelection() {
        val items = getItems()
        if (anchorIndex < 0 || currentHitIndex < 0 || items.isEmpty()) return

        val start = min(anchorIndex, currentHitIndex).coerceIn(0, items.lastIndex)
        val end = max(anchorIndex, currentHitIndex).coerceIn(0, items.lastIndex)

        val rangeIds = (start..end).mapNotNull { idx ->
            items.getOrNull(idx)?.let(getItemKey)
        }.toSet()

        val newSelection = if (isSelectingMode) {
            initialSelectedIds + rangeIds
        } else {
            initialSelectedIds - rangeIds
        }

        onSelectionChanged(newSelection)
    }

    private fun findHitIndex(fingerY: Float): Int? {
        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) return null

        // In reverseLayout = true LazyColumn, layout offsets in LazyListItemInfo are measured
        // from the start of the layout (which is at the bottom of the container).
        // Therefore, we map fingerY (measured from top) to layout coordinate system.
        val effectiveFingerY = if (isReverseLayout && containerHeightPx > 0f) {
            (containerHeightPx - fingerY).coerceAtLeast(0f)
        } else {
            fingerY
        }

        // 1. Direct hit inside item bounds
        val directHit = visibleItems.find { item ->
            effectiveFingerY >= item.offset && effectiveFingerY <= (item.offset + item.size)
        }
        if (directHit != null) {
            return directHit.index
        }

        // 2. Out-of-bounds clamping
        val firstVisible = visibleItems.first()
        val lastVisible = visibleItems.last()

        if (effectiveFingerY < firstVisible.offset) {
            return firstVisible.index
        }
        if (effectiveFingerY > (lastVisible.offset + lastVisible.size)) {
            return lastVisible.index
        }

        // 3. Fallback for spacing gaps between items
        return visibleItems.minByOrNull { item ->
            val center = item.offset + item.size / 2f
            abs(effectiveFingerY - center)
        }?.index
    }

    private fun checkAutoScroll() {
        if (!isDragging || containerHeightPx <= 0f) {
            autoScrollJob?.cancel()
            autoScrollJob = null
            return
        }

        val effectiveTriggerZone = minOf(triggerZonePx, containerHeightPx * 0.25f)
        val inTopZone = lastFingerY < effectiveTriggerZone
        val inBottomZone = lastFingerY > (containerHeightPx - effectiveTriggerZone)

        if (!inTopZone && !inBottomZone) {
            autoScrollJob?.cancel()
            autoScrollJob = null
            return
        }

        if (autoScrollJob?.isActive == true) return

        autoScrollJob = coroutineScope.launch {
            while (isActive && isDragging) {
                val currentInTop = lastFingerY < effectiveTriggerZone
                val currentInBottom = lastFingerY > (containerHeightPx - effectiveTriggerZone)

                if (!currentInTop && !currentInBottom) break

                val speedRatio: Float
                val scrollDelta: Float
                val directionMultiplier = if (isReverseLayout) -1f else 1f

                if (currentInTop) {
                    val dist = (effectiveTriggerZone - lastFingerY).coerceAtLeast(0f)
                    speedRatio = (dist / effectiveTriggerZone).coerceIn(0f, 1f)
                    scrollDelta = -maxSpeedPx * speedRatio * directionMultiplier
                } else {
                    val dist = (lastFingerY - (containerHeightPx - effectiveTriggerZone)).coerceAtLeast(0f)
                    speedRatio = (dist / effectiveTriggerZone).coerceIn(0f, 1f)
                    scrollDelta = maxSpeedPx * speedRatio * directionMultiplier
                }

                if (scrollDelta != 0f) {
                    val consumed = lazyListState.scrollBy(scrollDelta)

                    // CRITICAL: Re-evaluate hit testing and range selection on EVERY frame tick of auto-scroll!
                    val hitIndex = findHitIndex(lastFingerY)
                    if (hitIndex != null && hitIndex != currentHitIndex) {
                        currentHitIndex = hitIndex
                        updateSelection()
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    if (consumed == 0f) {
                        withFrameNanos { }
                    } else {
                        withFrameNanos { }
                    }
                } else {
                    withFrameNanos { }
                }
            }
        }
    }
}

@Composable
fun <T> rememberDragToSelectState(
    lazyListState: LazyListState,
    items: List<T>,
    getItemKey: (T) -> Int,
    selectedIds: Set<Int>,
    onSelectionChanged: (Set<Int>) -> Unit,
    isReverseLayout: Boolean = false,
    triggerZoneDp: Dp = 70.dp,
    maxScrollSpeedDpPerFrame: Dp = 20.dp
): DragToSelectState<T> {
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentItems by rememberUpdatedState(items)
    val currentSelectedIds by rememberUpdatedState(selectedIds)
    val currentOnSelectionChanged by rememberUpdatedState(onSelectionChanged)

    val triggerZonePx = with(density) { triggerZoneDp.toPx() }
    val maxSpeedPx = with(density) { maxScrollSpeedDpPerFrame.toPx() }

    return remember(lazyListState, isReverseLayout) {
        DragToSelectState(
            lazyListState = lazyListState,
            getItems = { currentItems },
            getItemKey = getItemKey,
            getSelectedIds = { currentSelectedIds },
            onSelectionChanged = { currentOnSelectionChanged(it) },
            hapticFeedback = hapticFeedback,
            coroutineScope = coroutineScope,
            triggerZonePx = triggerZonePx,
            maxSpeedPx = maxSpeedPx,
            isReverseLayout = isReverseLayout
        )
    }
}

/**
 * Container wrapping a LazyColumn to enable Telegram-style Drag-To-Select gestures.
 */
@Composable
fun <T> DragToSelectContainer(
    state: DragToSelectState<T>,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .onSizeChanged { size ->
                state.onContainerSizeChanged(size.height.toFloat())
            }
            .pointerInput(state) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        state.onDragStart(offset)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        state.onDrag(change.position)
                    },
                    onDragEnd = {
                        state.onDragEnd()
                    },
                    onDragCancel = {
                        state.onDragCancel()
                    }
                )
            },
        content = content
    )
}
