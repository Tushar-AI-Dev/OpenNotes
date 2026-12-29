package com.opennotes.app.ui.canvas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opennotes.app.model.DEFAULT_LAYER_ID
import com.opennotes.app.model.ImageElement
import com.opennotes.app.model.Layer
import com.opennotes.app.model.NotePage
import com.opennotes.app.model.PageLink
import com.opennotes.app.model.ShapeElement
import com.opennotes.app.model.StickerElement
import com.opennotes.app.model.StickyNote
import com.opennotes.app.model.Stroke
import com.opennotes.app.model.StrokePoint
import com.opennotes.app.model.TapeElement
import com.opennotes.app.model.TextElement
import com.opennotes.app.model.ToolConfig
import com.opennotes.app.model.ToolType
import com.opennotes.app.ui.theme.parseHexColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private data class LaserPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

private const val LASER_FADE_MS = 1500L
private const val AUTO_SHAPE_HOLD_MS = 650L

@Composable
fun NoteCanvas(
    page: NotePage,
    toolConfig: ToolConfig,
    pdfBackgroundBitmap: Bitmap?,
    modifier: Modifier = Modifier,
    rulerState: RulerState? = null,
    onRulerStateChange: (RulerState) -> Unit = {},
    onRulerClose: () -> Unit = {},
    zoomBoxRect: Rect? = null,
    onZoomBoxRectChange: (Rect) -> Unit = {},
    onStrokeAdded: (Stroke) -> Unit,
    onStrokeRemoved: (String) -> Unit,
    onStrokesReplaced: (removedIds: List<String>, added: List<Stroke>) -> Unit,
    onShapeAdded: (ShapeElement) -> Unit,
    onTextBoxTap: (x: Float, y: Float) -> Unit,
    onTextBoxUpdated: (TextElement) -> Unit,
    onTextBoxDeleted: (String) -> Unit,
    onStickyNoteTap: (x: Float, y: Float) -> Unit,
    onStickyNoteUpdated: (StickyNote) -> Unit,
    onStickyNoteDeleted: (String) -> Unit,
    onImageTap: (x: Float, y: Float) -> Unit,
    onImageUpdated: (ImageElement) -> Unit,
    onImageDeleted: (String) -> Unit,
    onTapeAdded: (TapeElement) -> Unit = {},
    onTapeToggleReveal: (String) -> Unit = {},
    onTapeDeleted: (String) -> Unit = {},
    onStickerTap: (x: Float, y: Float) -> Unit = { _, _ -> },
    onStickerUpdated: (StickerElement) -> Unit = {},
    onStickerDeleted: (String) -> Unit = {},
    onLinkTap: (x: Float, y: Float) -> Unit = { _, _ -> },
    onLinkActivate: (PageLink) -> Unit = {},
    onLinkDeleted: (String) -> Unit = {},
    onLassoOcrRequested: (List<Stroke>) -> Unit = {},
    onTwoFingerUndo: () -> Unit = {},
    onThreeFingerRedo: () -> Unit = {},
    onUndoSnapshotRequested: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    val currentPage by rememberUpdatedState(page)
    val currentToolConfig by rememberUpdatedState(toolConfig)
    val currentRulerState by rememberUpdatedState(rulerState)
    val currentOnStrokeAdded by rememberUpdatedState(onStrokeAdded)
    val currentOnStrokeRemoved by rememberUpdatedState(onStrokeRemoved)
    val currentOnStrokesReplaced by rememberUpdatedState(onStrokesReplaced)
    val currentOnShapeAdded by rememberUpdatedState(onShapeAdded)
    val currentOnTextBoxTap by rememberUpdatedState(onTextBoxTap)
    val currentOnStickyNoteTap by rememberUpdatedState(onStickyNoteTap)
    val currentOnImageTap by rememberUpdatedState(onImageTap)
    val currentOnTapeAdded by rememberUpdatedState(onTapeAdded)
    val currentOnStickerTap by rememberUpdatedState(onStickerTap)
    val currentOnLinkTap by rememberUpdatedState(onLinkTap)
    val currentOnTwoFingerUndo by rememberUpdatedState(onTwoFingerUndo)
    val currentOnThreeFingerRedo by rememberUpdatedState(onThreeFingerRedo)
    val currentOnUndoSnapshotRequested by rememberUpdatedState(onUndoSnapshotRequested)

    var userScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Active gesture previews
    var activeStrokePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var activeShapePreview by remember { mutableStateOf<ShapeElement?>(null) }
    var activeTapePreview by remember { mutableStateOf<Rect?>(null) }
    var eraserCursorPos by remember { mutableStateOf<Offset?>(null) }

    // Ephemeral laser trail
    val laserPoints = remember { mutableStateListOf<LaserPoint>() }
    var laserTick by remember { mutableStateOf(0L) }

    // Lasso state
    var lassoPolygon by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedStrokeIds by remember(page.id) { mutableStateOf<Set<String>>(emptySet()) }
    var lassoDragDelta by remember { mutableStateOf(Offset.Zero) }

    // Inline overlay edit dialogs & selection
    var editingTextElement by remember { mutableStateOf<TextElement?>(null) }
    var editingStickyNote by remember { mutableStateOf<StickyNote?>(null) }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }

    // Layer lookup helpers
    val layerMap = remember(page.layers) { page.layers.associateBy { it.id } }
    val orderedVisibleLayers = remember(page.layers) {
        if (page.layers.isEmpty()) listOf(Layer(id = DEFAULT_LAYER_ID))
        else page.layers.filter { it.isVisible }.sortedBy { it.order }
    }

    fun isLayerEditable(layerId: String): Boolean {
        val layer = layerMap[layerId] ?: return true
        return layer.isVisible && !layer.isLocked
    }

    fun layerOpacity(layerId: String): Float {
        return (layerMap[layerId]?.opacity ?: 1f).coerceIn(0f, 1f)
    }

    fun isLayerVisible(layerId: String): Boolean {
        return layerMap[layerId]?.isVisible ?: true
    }

    // Clear selection when switching away from Lasso
    LaunchedEffect(toolConfig.activeTool) {
        if (toolConfig.activeTool != ToolType.LASSO && selectedStrokeIds.isNotEmpty()) {
            selectedStrokeIds = emptySet()
            lassoPolygon = emptyList()
            lassoDragDelta = Offset.Zero
        }
        if (!toolConfig.activeTool.isEraserTool) {
            eraserCursorPos = null
        }
    }

    // Laser trail fade ticker
    LaunchedEffect(laserPoints.isNotEmpty()) {
        while (laserPoints.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserTick = now
            laserPoints.removeAll { now - it.timestampMs > LASER_FADE_MS }
            delay(32L)
        }
    }

    val pdfImageBitmap = remember(pdfBackgroundBitmap) {
        pdfBackgroundBitmap?.asImageBitmap()
    }

    val density = LocalDensity.current
    val pageWidthDp = with(density) { PAGE_WIDTH.toDp() }
    val pageHeightDp = with(density) { PAGE_HEIGHT.toDp() }

    val selectedStrokes = remember(page.strokes, selectedStrokeIds) {
        if (selectedStrokeIds.isEmpty()) emptyList()
        else page.strokes.filter { it.id in selectedStrokeIds }
    }
    val selectionBounds = remember(selectedStrokes, lassoDragDelta) {
        val base = computeStrokesBounds(selectedStrokes) ?: return@remember null
        if (lassoDragDelta == Offset.Zero) base
        else base.translate(lassoDragDelta.x, lassoDragDelta.y)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }
        val baseScale = remember(maxWPx, maxHPx) {
            if (maxWPx <= 0f || maxHPx <= 0f) 1f
            else min((maxWPx - 48f) / PAGE_WIDTH, (maxHPx - 48f) / PAGE_HEIGHT).coerceAtLeast(0.1f)
        }
        val totalScale = baseScale * userScale

        val currentTotalScale by rememberUpdatedState(totalScale)
        val currentPanOffset by rememberUpdatedState(panOffset)
        val currentSelectedBounds by rememberUpdatedState(selectionBounds)
        val currentSelectedIds by rememberUpdatedState(selectedStrokeIds)

        // Outer gesture host captures drawing, erasing, lasso, laser, tape, pan, pinch-zoom & multi-finger taps
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(page.id, baseScale) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val toolCfg = currentToolConfig
                        val activeTool = toolCfg.activeTool
                        val activeLayer = currentPage.layers.firstOrNull { it.id == currentPage.activeLayerId }
                        val activeLayerLocked = activeLayer?.isLocked == true

                        var isPanZoomMode = activeTool == ToolType.PAN
                        var dragStartedInLassoBounds = false
                        var movedDistance = 0f
                        var undoRequestedForGesture = false
                        var maxPointersSeen = 1
                        var gestureMaxMove = 0f
                        val gestureStartTime = System.currentTimeMillis()
                        var rulerSnapActive = false
                        var holdShapeJob: Job? = null
                        var snappedShape: ShapeElement? = null

                        fun toPage(screenPos: Offset): Offset {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            return Offset(
                                (screenPos.x - cx - currentPanOffset.x) / currentTotalScale + PAGE_WIDTH * 0.5f,
                                (screenPos.y - cy - currentPanOffset.y) / currentTotalScale + PAGE_HEIGHT * 0.5f
                            )
                        }

                        var startPagePos = toPage(firstDown.position)

                        // Palm rejection: ignore single non-stylus touch for drawing tools when stylusOnly is on
                        val isStylusEvent = firstDown.type == PointerType.Stylus || firstDown.type == PointerType.Eraser
                        val ignoreSingleTouchForPalm = toolCfg.stylusOnly && !isStylusEvent && activeTool != ToolType.PAN

                        if (!isPanZoomMode && !ignoreSingleTouchForPalm && !activeLayerLocked) {
                            when {
                                activeTool.isInkTool -> {
                                    // Ruler snap check at stroke start
                                    val rState = currentRulerState
                                    if (rState != null && activeTool != ToolType.HIGHLIGHTER) {
                                        val snapped = snapPointToRuler(startPagePos.x, startPagePos.y, rState)
                                        if (snapped != null) {
                                            startPagePos = snapped
                                            rulerSnapActive = true
                                        }
                                    }
                                    val p = if (firstDown.pressure > 0.01f) firstDown.pressure else 0.65f
                                    activeStrokePoints = listOf(
                                        StrokePoint(startPagePos.x, startPagePos.y, p.coerceIn(0.15f, 1.0f))
                                    )
                                }

                                activeTool.isShapeTool -> {
                                    val shapeType = activeTool.toShapeType()
                                    if (shapeType != null) {
                                        activeShapePreview = ShapeElement(
                                            shapeType = shapeType,
                                            colorArgb = toolCfg.colorArgb,
                                            width = toolCfg.strokeWidth,
                                            startX = startPagePos.x,
                                            startY = startPagePos.y,
                                            endX = startPagePos.x,
                                            endY = startPagePos.y,
                                            isFilled = toolCfg.shapeFilled,
                                            layerId = currentPage.activeLayerId
                                        )
                                    }
                                }

                                activeTool == ToolType.TAPE -> {
                                    activeTapePreview = Rect(startPagePos.x, startPagePos.y, startPagePos.x, startPagePos.y)
                                }

                                activeTool == ToolType.LASER -> {
                                    if (!toolCfg.laserTrailMode) laserPoints.clear()
                                    laserPoints.add(LaserPoint(startPagePos.x, startPagePos.y, System.currentTimeMillis()))
                                }

                                activeTool == ToolType.LASSO -> {
                                    val bounds = currentSelectedBounds
                                    if (currentSelectedIds.isNotEmpty() && bounds != null && bounds.inflate(28f).contains(startPagePos)) {
                                        dragStartedInLassoBounds = true
                                        lassoDragDelta = Offset.Zero
                                    } else {
                                        selectedStrokeIds = emptySet()
                                        lassoDragDelta = Offset.Zero
                                        lassoPolygon = listOf(startPagePos)
                                    }
                                }

                                activeTool.isEraserTool -> {
                                    eraserCursorPos = startPagePos
                                }
                            }
                        }

                        var lastScreenPos = firstDown.position
                        var lastPagePos = startPagePos

                        fun scheduleAutoShapeHold() {
                            holdShapeJob?.cancel()
                            if (!toolCfg.autoShapeSnap || snappedShape != null || rulerSnapActive) return
                            if (activeTool == ToolType.HIGHLIGHTER || !activeTool.isInkTool) return
                            holdShapeJob = scope.launch {
                                delay(AUTO_SHAPE_HOLD_MS)
                                val pts = activeStrokePoints
                                if (pts.size >= 5) {
                                    val detected = detectAutoShape(
                                        points = pts,
                                        colorArgb = toolCfg.colorArgb,
                                        width = toolCfg.strokeWidth,
                                        filled = toolCfg.shapeFilled,
                                        layerId = currentPage.activeLayerId
                                    )
                                    if (detected != null) {
                                        snappedShape = detected
                                        activeShapePreview = detected
                                        activeStrokePoints = emptyList()
                                    }
                                }
                            }
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.size > maxPointersSeen) {
                                maxPointersSeen = pressedChanges.size
                            }

                            if (pressedChanges.size >= 2 || isPanZoomMode) {
                                if (!isPanZoomMode) {
                                    isPanZoomMode = true
                                    holdShapeJob?.cancel()
                                    snappedShape = null
                                    activeStrokePoints = emptyList()
                                    activeShapePreview = null
                                    activeTapePreview = null
                                    lassoPolygon = emptyList()
                                    lassoDragDelta = Offset.Zero
                                    eraserCursorPos = null
                                }
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                gestureMaxMove += hypot(panChange.x, panChange.y)
                                if (centroid != Offset.Unspecified) {
                                    val oldScale = userScale
                                    val newScale = (userScale * zoomChange).coerceIn(0.5f, 5.0f)
                                    userScale = newScale
                                    val maxPanX = maxWPx * 0.85f * newScale
                                    val maxPanY = maxHPx * 0.85f * newScale
                                    panOffset = Offset(
                                        x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                        y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                    if (oldScale != newScale || panChange != Offset.Zero) {
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                }
                                continue
                            }

                            if (ignoreSingleTouchForPalm || activeLayerLocked) continue

                            val change = event.changes.firstOrNull { it.id == firstDown.id } ?: event.changes.firstOrNull()
                            if (change != null && change.pressed) {
                                val screenPos = change.position
                                val stepDist = hypot(screenPos.x - lastScreenPos.x, screenPos.y - lastScreenPos.y)
                                movedDistance += stepDist
                                gestureMaxMove += stepDist
                                lastScreenPos = screenPos

                                var pagePos = toPage(screenPos)
                                if (rulerSnapActive) {
                                    currentRulerState?.let { rState ->
                                        snapPointToRuler(pagePos.x, pagePos.y, rState, snapThreshold = 160f)?.let {
                                            pagePos = it
                                        }
                                    }
                                }
                                val deltaPage = pagePos - lastPagePos
                                lastPagePos = pagePos

                                when {
                                    activeTool.isInkTool -> {
                                        if (snappedShape != null) {
                                            // Allow minor wobble without breaking snapped shape
                                            if (hypot(pagePos.x - lastPagePos.x, pagePos.y - lastPagePos.y) < 12f) {
                                                change.consume()
                                                continue
                                            }
                                        } else {
                                            val p = if (change.pressure > 0.01f) change.pressure else 0.65f
                                            val pts = activeStrokePoints
                                            val last = pts.lastOrNull()
                                            if (last == null || hypot(pagePos.x - last.x, pagePos.y - last.y) >= 1.5f) {
                                                activeStrokePoints = pts + StrokePoint(pagePos.x, pagePos.y, p.coerceIn(0.15f, 1.0f))
                                                scheduleAutoShapeHold()
                                            }
                                        }
                                        change.consume()
                                    }

                                    activeTool.isShapeTool -> {
                                        activeShapePreview = activeShapePreview?.copy(endX = pagePos.x, endY = pagePos.y)
                                        change.consume()
                                    }

                                    activeTool == ToolType.TAPE -> {
                                        val left = minOf(startPagePos.x, pagePos.x)
                                        val top = minOf(startPagePos.y, pagePos.y)
                                        val right = maxOf(startPagePos.x, pagePos.x)
                                        val bottom = maxOf(startPagePos.y, pagePos.y)
                                        activeTapePreview = Rect(left, top, right, bottom)
                                        change.consume()
                                    }

                                    activeTool == ToolType.LASER -> {
                                        if (!toolCfg.laserTrailMode) laserPoints.clear()
                                        laserPoints.add(LaserPoint(pagePos.x, pagePos.y, System.currentTimeMillis()))
                                        change.consume()
                                    }

                                    activeTool == ToolType.LASSO -> {
                                        if (dragStartedInLassoBounds) {
                                            lassoDragDelta += deltaPage
                                        } else {
                                            val poly = lassoPolygon
                                            val last = poly.lastOrNull()
                                            if (last == null || hypot(pagePos.x - last.x, pagePos.y - last.y) >= 4f) {
                                                lassoPolygon = poly + pagePos
                                            }
                                        }
                                        change.consume()
                                    }

                                    activeTool == ToolType.ERASER_STROKE -> {
                                        eraserCursorPos = pagePos
                                        val radius = toolCfg.eraserWidth * 0.5f
                                        val hits = currentPage.strokes.filter { stroke ->
                                            val allowedLayer = isLayerEditable(stroke.layerId)
                                            val allowedTool = !toolCfg.eraseHighlighterOnly || stroke.tool == ToolType.HIGHLIGHTER
                                            allowedLayer && allowedTool && isPointNearStroke(pagePos.x, pagePos.y, stroke, radius)
                                        }
                                        if (hits.isNotEmpty()) {
                                            if (!undoRequestedForGesture) {
                                                currentOnUndoSnapshotRequested()
                                                undoRequestedForGesture = true
                                            }
                                            hits.forEach { currentOnStrokeRemoved(it.id) }
                                        }
                                        change.consume()
                                    }

                                    activeTool == ToolType.ERASER_PARTIAL -> {
                                        eraserCursorPos = pagePos
                                        val radius = toolCfg.eraserWidth * 0.65f
                                        val removedIds = mutableListOf<String>()
                                        val addedStrokes = mutableListOf<Stroke>()
                                        for (stroke in currentPage.strokes) {
                                            val allowedLayer = isLayerEditable(stroke.layerId)
                                            val allowedTool = !toolCfg.eraseHighlighterOnly || stroke.tool == ToolType.HIGHLIGHTER
                                            if (allowedLayer && allowedTool && isPointNearStroke(pagePos.x, pagePos.y, stroke, radius)) {
                                                val split = splitStrokeByEraser(stroke, pagePos.x, pagePos.y, radius)
                                                val unchanged = split.size == 1 && split.first().id == stroke.id
                                                if (!unchanged) {
                                                    removedIds.add(stroke.id)
                                                    addedStrokes.addAll(split)
                                                }
                                            }
                                        }
                                        if (removedIds.isNotEmpty()) {
                                            if (!undoRequestedForGesture) {
                                                currentOnUndoSnapshotRequested()
                                                undoRequestedForGesture = true
                                            }
                                            currentOnStrokesReplaced(removedIds, addedStrokes)
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        holdShapeJob?.cancel()

                        // Quick multi-finger tap gestures: 2-finger tap -> Undo, 3-finger tap -> Redo
                        val elapsed = System.currentTimeMillis() - gestureStartTime
                        if (elapsed < 320L && gestureMaxMove < 36f) {
                            if (maxPointersSeen == 2) {
                                currentOnTwoFingerUndo()
                                return@awaitEachGesture
                            } else if (maxPointersSeen >= 3) {
                                currentOnThreeFingerRedo()
                                return@awaitEachGesture
                            }
                        }

                        // Finalize single-pointer gesture on pointer up
                        if (!isPanZoomMode && !ignoreSingleTouchForPalm && !activeLayerLocked) {
                            when {
                                activeTool.isInkTool -> {
                                    val snapped = snappedShape
                                    if (snapped != null) {
                                        currentOnUndoSnapshotRequested()
                                        currentOnShapeAdded(snapped)
                                        snappedShape = null
                                        activeShapePreview = null
                                        activeStrokePoints = emptyList()
                                    } else {
                                        val pts = activeStrokePoints
                                        if (pts.isNotEmpty()) {
                                            currentOnUndoSnapshotRequested()
                                            val isHighlighter = activeTool == ToolType.HIGHLIGHTER
                                            val newStroke = Stroke(
                                                id = UUID.randomUUID().toString(),
                                                tool = activeTool,
                                                colorArgb = toolCfg.colorArgb,
                                                width = if (isHighlighter) toolCfg.highlighterWidth else toolCfg.strokeWidth,
                                                alpha = if (isHighlighter) 0.35f else 1f,
                                                points = pts,
                                                layerId = currentPage.activeLayerId
                                            )
                                            currentOnStrokeAdded(newStroke)
                                        }
                                        activeStrokePoints = emptyList()
                                    }
                                }

                                activeTool.isShapeTool -> {
                                    val preview = activeShapePreview
                                    if (preview != null && hypot(preview.endX - preview.startX, preview.endY - preview.startY) >= 6f) {
                                        currentOnUndoSnapshotRequested()
                                        currentOnShapeAdded(preview)
                                    }
                                    activeShapePreview = null
                                }

                                activeTool == ToolType.TAPE -> {
                                    val r = activeTapePreview
                                    if (r != null && (r.width >= 24f || r.height >= 18f)) {
                                        currentOnUndoSnapshotRequested()
                                        val finalW = r.width.coerceAtLeast(100f)
                                        val finalH = r.height.coerceAtLeast(36f)
                                        currentOnTapeAdded(
                                            TapeElement(
                                                x = r.left.coerceIn(0f, PAGE_WIDTH - finalW),
                                                y = r.top.coerceIn(0f, PAGE_HEIGHT - finalH),
                                                width = finalW,
                                                height = finalH,
                                                colorHex = toolCfg.tapeColorHex,
                                                isRevealed = false,
                                                layerId = currentPage.activeLayerId
                                            )
                                        )
                                    }
                                    activeTapePreview = null
                                }

                                activeTool == ToolType.LASSO -> {
                                    if (dragStartedInLassoBounds) {
                                        val dx = lassoDragDelta.x
                                        val dy = lassoDragDelta.y
                                        if (hypot(dx, dy) >= 2f && currentSelectedIds.isNotEmpty()) {
                                            val toMove = currentPage.strokes.filter { it.id in currentSelectedIds && isLayerEditable(it.layerId) }
                                            if (toMove.isNotEmpty()) {
                                                currentOnUndoSnapshotRequested()
                                                val moved = toMove.map { translateStroke(it, dx, dy) }
                                                currentOnStrokesReplaced(toMove.map { it.id }, moved)
                                            }
                                        }
                                        lassoDragDelta = Offset.Zero
                                    } else {
                                        val poly = lassoPolygon
                                        if (poly.size >= 3) {
                                            selectedStrokeIds = currentPage.strokes
                                                .filter { isLayerEditable(it.layerId) && isStrokeInsidePolygon(it, poly) }
                                                .map { it.id }
                                                .toSet()
                                        } else {
                                            selectedStrokeIds = emptySet()
                                        }
                                        lassoPolygon = emptyList()
                                    }
                                }

                                activeTool.isEraserTool -> {
                                    eraserCursorPos = null
                                }

                                activeTool == ToolType.TEXT_BOX && movedDistance < 24f -> {
                                    selectedOverlayId = null
                                    currentOnTextBoxTap(
                                        startPagePos.x.coerceIn(40f, PAGE_WIDTH - 280f),
                                        startPagePos.y.coerceIn(40f, PAGE_HEIGHT - 120f)
                                    )
                                }

                                activeTool == ToolType.STICKY_NOTE && movedDistance < 24f -> {
                                    selectedOverlayId = null
                                    currentOnStickyNoteTap(
                                        startPagePos.x.coerceIn(40f, PAGE_WIDTH - 220f),
                                        startPagePos.y.coerceIn(40f, PAGE_HEIGHT - 200f)
                                    )
                                }

                                activeTool == ToolType.IMAGE && movedDistance < 24f -> {
                                    selectedOverlayId = null
                                    currentOnImageTap(
                                        startPagePos.x.coerceIn(40f, PAGE_WIDTH - 280f),
                                        startPagePos.y.coerceIn(40f, PAGE_HEIGHT - 220f)
                                    )
                                }

                                activeTool == ToolType.LINK && movedDistance < 24f -> {
                                    selectedOverlayId = null
                                    currentOnLinkTap(
                                        startPagePos.x.coerceIn(40f, PAGE_WIDTH - 200f),
                                        startPagePos.y.coerceIn(40f, PAGE_HEIGHT - 60f)
                                    )
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Centered logical PAGE_WIDTH x PAGE_HEIGHT paper sheet
            Box(
                modifier = Modifier
                    .size(width = pageWidthDp, height = pageHeightDp)
                    .graphicsLayer {
                        scaleX = totalScale
                        scaleY = totalScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                        transformOrigin = TransformOrigin.Center
                    }
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
            ) {
                // Layer 1: Paper template + optional PDF + layer-ordered shapes/strokes + previews
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPaperTemplate(page.template, page.paperColor, PAGE_WIDTH, PAGE_HEIGHT)

                    pdfImageBitmap?.let { bmp ->
                        drawImage(
                            image = bmp,
                            dstSize = IntSize(PAGE_WIDTH.roundToInt(), PAGE_HEIGHT.roundToInt())
                        )
                    }

                    // Render shapes and strokes grouped by visible layers in order
                    for (layer in orderedVisibleLayers) {
                        val op = layer.opacity.coerceIn(0f, 1f)
                        for (shape in page.shapes) {
                            if (shape.layerId == layer.id) {
                                drawShapeOnCompose(this, shape, op)
                            }
                        }
                        for (stroke in page.strokes) {
                            if (stroke.layerId == layer.id) {
                                val rendered = if (stroke.id in selectedStrokeIds && lassoDragDelta != Offset.Zero) {
                                    translateStroke(stroke, lassoDragDelta.x, lassoDragDelta.y)
                                } else {
                                    stroke
                                }
                                drawStrokeOnCompose(this, rendered, op)
                            }
                        }
                    }

                    // Orphan fallback for elements whose layerId isn't in page.layers
                    for (shape in page.shapes) {
                        if (shape.layerId !in layerMap) drawShapeOnCompose(this, shape, 1f)
                    }
                    for (stroke in page.strokes) {
                        if (stroke.layerId !in layerMap) {
                            val rendered = if (stroke.id in selectedStrokeIds && lassoDragDelta != Offset.Zero) {
                                translateStroke(stroke, lassoDragDelta.x, lassoDragDelta.y)
                            } else stroke
                            drawStrokeOnCompose(this, rendered, 1f)
                        }
                    }

                    // Active ink stroke preview
                    if (activeStrokePoints.isNotEmpty()) {
                        val isHighlighter = toolConfig.activeTool == ToolType.HIGHLIGHTER
                        drawStrokeOnCompose(
                            this,
                            Stroke(
                                id = "preview",
                                tool = toolConfig.activeTool,
                                colorArgb = toolConfig.colorArgb,
                                width = if (isHighlighter) toolConfig.highlighterWidth else toolConfig.strokeWidth,
                                alpha = if (isHighlighter) 0.35f else 1f,
                                points = activeStrokePoints,
                                layerId = page.activeLayerId
                            )
                        )
                    }

                    // Active shape preview (including auto-shape draw-and-hold)
                    activeShapePreview?.let { drawShapeOnCompose(this, it) }

                    // Active recall tape drag preview
                    activeTapePreview?.let { r ->
                        val maskColor = parseHexColor(toolConfig.tapeColorHex, Color(0xFF94A3B8))
                        drawRoundRect(
                            color = maskColor.copy(alpha = 0.85f),
                            topLeft = r.topLeft,
                            size = r.size,
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }

                    // Zoom box focus rectangle indicator
                    zoomBoxRect?.let { zr ->
                        drawRoundRect(
                            color = Color(0x143B5BDB),
                            topLeft = zr.topLeft,
                            size = zr.size,
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = Color(0xCC3B5BDB),
                            topLeft = zr.topLeft,
                            size = zr.size,
                            cornerRadius = CornerRadius(10f, 10f),
                            style = ComposeStroke(
                                width = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        )
                    }

                    // Eraser indicator ring
                    eraserCursorPos?.let { pos ->
                        val radius = if (toolConfig.activeTool == ToolType.ERASER_PARTIAL) {
                            toolConfig.eraserWidth * 0.65f
                        } else {
                            toolConfig.eraserWidth * 0.5f
                        }
                        val ringColor = if (toolConfig.eraseHighlighterOnly) Color(0xFFF59E0B) else Color(0xFFEF4444)
                        drawCircle(color = ringColor.copy(alpha = 0.28f), radius = radius, center = pos)
                        drawCircle(color = ringColor, radius = radius, center = pos, style = ComposeStroke(width = 2.5f))
                    }

                    // Active Lasso loop
                    if (lassoPolygon.size >= 2) {
                        val path = Path().apply {
                            moveTo(lassoPolygon[0].x, lassoPolygon[0].y)
                            for (i in 1 until lassoPolygon.size) {
                                lineTo(lassoPolygon[i].x, lassoPolygon[i].y)
                            }
                        }
                        drawPath(path = path, color = Color(0x183B5BDB))
                        drawPath(
                            path = path,
                            color = Color(0xFF3B5BDB),
                            style = ComposeStroke(
                                width = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Dashed bounding box around Lasso-selected strokes
                    selectionBounds?.let { bounds ->
                        val inflated = bounds.inflate(16f)
                        drawRect(color = Color(0x123B5BDB), topLeft = inflated.topLeft, size = inflated.size)
                        drawRect(
                            color = Color(0xFF3B5BDB),
                            topLeft = inflated.topLeft,
                            size = inflated.size,
                            style = ComposeStroke(
                                width = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        )
                    }

                    // Ephemeral laser pointer trail or dot
                    val now = if (laserTick > 0L) laserTick else System.currentTimeMillis()
                    if (toolConfig.laserTrailMode && laserPoints.size >= 2) {
                        for (i in 0 until laserPoints.size - 1) {
                            val a = laserPoints[i]
                            val b = laserPoints[i + 1]
                            val age = (now - b.timestampMs).coerceAtLeast(0L)
                            val life = (1f - age.toFloat() / LASER_FADE_MS).coerceIn(0f, 1f)
                            if (life > 0f) {
                                drawLine(
                                    color = Color(0xFFEF4444).copy(alpha = life * 0.35f),
                                    start = Offset(a.x, a.y),
                                    end = Offset(b.x, b.y),
                                    strokeWidth = 18f * life + 4f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFFFFFFFF).copy(alpha = life * 0.9f),
                                    start = Offset(a.x, a.y),
                                    end = Offset(b.x, b.y),
                                    strokeWidth = 6f * life + 1.5f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                    laserPoints.lastOrNull()?.let { head ->
                        val age = (now - head.timestampMs).coerceAtLeast(0L)
                        val life = (1f - age.toFloat() / LASER_FADE_MS).coerceIn(0f, 1f)
                        if (life > 0f) {
                            drawCircle(color = Color(0xFFEF4444).copy(alpha = life * 0.45f), radius = 16f, center = Offset(head.x, head.y))
                            drawCircle(color = Color(0xFFEF4444).copy(alpha = life), radius = 7f, center = Offset(head.x, head.y))
                        }
                    }
                }

                // Layer 2: ImageElement overlays
                page.imageElements.filter { isLayerVisible(it.layerId) }.forEach { img ->
                    DraggableImageOverlay(
                        element = img,
                        opacity = layerOpacity(img.layerId),
                        editable = isLayerEditable(img.layerId),
                        isSelected = selectedOverlayId == img.id,
                        onSelect = { selectedOverlayId = img.id },
                        onUpdated = onImageUpdated,
                        onDeleted = {
                            if (selectedOverlayId == img.id) selectedOverlayId = null
                            onImageDeleted(img.id)
                        }
                    )
                }

                // Layer 3: Sticker overlays
                page.stickers.filter { isLayerVisible(it.layerId) }.forEach { sticker ->
                    DraggableStickerOverlay(
                        sticker = sticker,
                        opacity = layerOpacity(sticker.layerId),
                        editable = isLayerEditable(sticker.layerId),
                        isSelected = selectedOverlayId == sticker.id,
                        onSelect = { selectedOverlayId = sticker.id },
                        onUpdated = onStickerUpdated,
                        onDeleted = {
                            if (selectedOverlayId == sticker.id) selectedOverlayId = null
                            onStickerDeleted(sticker.id)
                        }
                    )
                }

                // Layer 4: StickyNote overlays
                page.stickyNotes.filter { isLayerVisible(it.layerId) }.forEach { note ->
                    DraggableStickyNoteOverlay(
                        note = note,
                        opacity = layerOpacity(note.layerId),
                        editable = isLayerEditable(note.layerId),
                        isSelected = selectedOverlayId == note.id,
                        onSelect = { selectedOverlayId = note.id },
                        onEdit = { editingStickyNote = note },
                        onUpdated = onStickyNoteUpdated,
                        onDeleted = {
                            if (selectedOverlayId == note.id) selectedOverlayId = null
                            onStickyNoteDeleted(note.id)
                        }
                    )
                }

                // Layer 5: TextElement overlays (with italic & interactive checklist support)
                page.textElements.filter { isLayerVisible(it.layerId) }.forEach { el ->
                    DraggableTextOverlay(
                        element = el,
                        opacity = layerOpacity(el.layerId),
                        editable = isLayerEditable(el.layerId),
                        isSelected = selectedOverlayId == el.id,
                        onSelect = { selectedOverlayId = el.id },
                        onEdit = { editingTextElement = el },
                        onUpdated = onTextBoxUpdated,
                        onDeleted = {
                            if (selectedOverlayId == el.id) selectedOverlayId = null
                            onTextBoxDeleted(el.id)
                        }
                    )
                }

                // Layer 6: Active Recall Tape overlays (tap to reveal/hide)
                page.tapes.filter { isLayerVisible(it.layerId) }.forEach { tape ->
                    TapeMaskOverlay(
                        tape = tape,
                        opacity = layerOpacity(tape.layerId),
                        editable = isLayerEditable(tape.layerId),
                        isSelected = selectedOverlayId == tape.id,
                        onToggleReveal = { onTapeToggleReveal(tape.id) },
                        onSelect = { selectedOverlayId = tape.id },
                        onDeleted = {
                            if (selectedOverlayId == tape.id) selectedOverlayId = null
                            onTapeDeleted(tape.id)
                        }
                    )
                }

                // Layer 7: Page Link pill pins
                page.links.filter { isLayerVisible(it.layerId) }.forEach { link ->
                    PageLinkPinOverlay(
                        link = link,
                        opacity = layerOpacity(link.layerId),
                        isSelected = selectedOverlayId == link.id,
                        onActivate = { onLinkActivate(link) },
                        onSelect = { selectedOverlayId = link.id },
                        onDeleted = {
                            if (selectedOverlayId == link.id) selectedOverlayId = null
                            onLinkDeleted(link.id)
                        }
                    )
                }

                // Optional Draggable ZoomBox Indicator handle on page
                zoomBoxRect?.let { zr ->
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(zr.left.roundToInt(), zr.top.roundToInt()) }
                            .size(
                                width = with(density) { zr.width.toDp() },
                                height = with(density) { zr.height.toDp() }
                            )
                            .pointerInput(zr) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val newL = (zr.left + dragAmount.x).coerceIn(0f, (PAGE_WIDTH - zr.width).coerceAtLeast(0f))
                                    val newT = (zr.top + dragAmount.y).coerceIn(0f, (PAGE_HEIGHT - zr.height).coerceAtLeast(0f))
                                    onZoomBoxRectChange(Rect(newL, newT, newL + zr.width, newT + zr.height))
                                }
                            }
                    )
                }

                // Optional Straightedge Ruler overlay
                rulerState?.let { rState ->
                    RulerOverlay(
                        ruler = rState,
                        onRulerChange = onRulerStateChange,
                        onClose = onRulerClose
                    )
                }
            }

            // Enhanced Floating Lasso Action Bar in screen space
            if (selectedStrokeIds.isNotEmpty() && selectionBounds != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp,
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${selectedStrokeIds.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val quickColors = listOf(0xFF1C1C1F, 0xFF3B5BDB, 0xFFBE4B49, 0xFF4D7C6B)
                        quickColors.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable {
                                        val selected = page.strokes.filter { it.id in selectedStrokeIds }
                                        if (selected.isNotEmpty()) {
                                            onUndoSnapshotRequested()
                                            onStrokesReplaced(selected.map { it.id }, selected.map { it.copy(colorArgb = argb) })
                                        }
                                    }
                            )
                        }

                        // Scale Down (-)
                        IconButton(
                            onClick = {
                                val selected = page.strokes.filter { it.id in selectedStrokeIds }
                                val b = computeStrokesBounds(selected) ?: return@IconButton
                                onUndoSnapshotRequested()
                                val scaled = selected.map { scaleStroke(it, b.center.x, b.center.y, 0.85f) }
                                onStrokesReplaced(selected.map { it.id }, scaled)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Scale down", modifier = Modifier.size(16.dp))
                        }

                        // Scale Up (+)
                        IconButton(
                            onClick = {
                                val selected = page.strokes.filter { it.id in selectedStrokeIds }
                                val b = computeStrokesBounds(selected) ?: return@IconButton
                                onUndoSnapshotRequested()
                                val scaled = selected.map { scaleStroke(it, b.center.x, b.center.y, 1.18f) }
                                onStrokesReplaced(selected.map { it.id }, scaled)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Scale up", modifier = Modifier.size(16.dp))
                        }

                        // Duplicate
                        IconButton(
                            onClick = {
                                val selected = page.strokes.filter { it.id in selectedStrokeIds }
                                if (selected.isNotEmpty()) {
                                    onUndoSnapshotRequested()
                                    val duped = duplicateStrokes(selected, 32f, 32f)
                                    duped.forEach { onStrokeAdded(it) }
                                    selectedStrokeIds = duped.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
                        }

                        // OCR Selection
                        IconButton(
                            onClick = {
                                val selected = page.strokes.filter { it.id in selectedStrokeIds }
                                if (selected.isNotEmpty()) {
                                    onLassoOcrRequested(selected)
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = "OCR selection", modifier = Modifier.size(16.dp))
                        }

                        // Delete
                        IconButton(
                            onClick = {
                                val ids = selectedStrokeIds.toList()
                                if (ids.isNotEmpty()) {
                                    onUndoSnapshotRequested()
                                    onStrokesReplaced(ids, emptyList())
                                }
                                selectedStrokeIds = emptySet()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete selected strokes", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }

                        // Clear Selection
                        IconButton(
                            onClick = {
                                selectedStrokeIds = emptySet()
                                lassoDragDelta = Offset.Zero
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    // Inline TextElement edit dialog
    editingTextElement?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.text) }
        AlertDialog(
            onDismissRequest = { editingTextElement = null },
            title = { Text("Edit Text") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Content") },
                    minLines = 3,
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onTextBoxUpdated(target.copy(text = text))
                        }
                        editingTextElement = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onTextBoxDeleted(target.id)
                            editingTextElement = null
                        }
                    ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { editingTextElement = null }) { Text("Cancel") }
                }
            }
        )
    }

    // Inline StickyNote edit dialog
    editingStickyNote?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.text) }
        AlertDialog(
            onDismissRequest = { editingStickyNote = null },
            title = { Text("Edit Sticky Note") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Note") },
                    minLines = 3,
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onStickyNoteUpdated(target.copy(text = text))
                        editingStickyNote = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onStickyNoteDeleted(target.id)
                            editingStickyNote = null
                        }
                    ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { editingStickyNote = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun TapeMaskOverlay(
    tape: TapeElement,
    opacity: Float,
    editable: Boolean,
    isSelected: Boolean,
    onToggleReveal: () -> Unit,
    onSelect: () -> Unit,
    onDeleted: () -> Unit
) {
    val density = LocalDensity.current
    val widthDp = with(density) { tape.width.coerceAtLeast(60f).toDp() }
    val heightDp = with(density) { tape.height.coerceAtLeast(28f).toDp() }
    val tapeColor = parseHexColor(tape.colorHex, Color(0xFF94A3B8))

    Box(
        modifier = Modifier
            .offset { IntOffset(tape.x.roundToInt(), tape.y.roundToInt()) }
            .size(width = widthDp, height = heightDp)
            .alpha(opacity)
            .clip(RoundedCornerShape(8.dp))
            .background(
                color = if (tape.isRevealed) tapeColor.copy(alpha = 0.14f) else tapeColor.copy(alpha = 0.94f)
            )
            .border(
                width = if (isSelected) 2.dp else 1.2.dp,
                color = if (isSelected) Color(0xFF3B5BDB) else if (tape.isRevealed) tapeColor.copy(alpha = 0.6f) else Color(0x44000000),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable {
                onToggleReveal()
                if (editable) onSelect()
            }
    ) {
        if (!tape.isRevealed) {
            // Diagonal minimal hatch lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 22f
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 2f
                    )
                    x += step
                }
            }
        }
        if (isSelected && editable) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(22.dp),
                shape = CircleShape,
                color = Color(0xEEFFFFFF)
            ) {
                IconButton(onClick = onDeleted, modifier = Modifier.fillMaxSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Delete tape", tint = Color(0xFFDC2626), modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun DraggableStickerOverlay(
    sticker: StickerElement,
    opacity: Float,
    editable: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdated: (StickerElement) -> Unit,
    onDeleted: () -> Unit
) {
    val density = LocalDensity.current
    var dragOffset by remember(sticker.id, sticker.x, sticker.y) { mutableStateOf(Offset.Zero) }
    var resizeDelta by remember(sticker.id, sticker.size) { mutableFloatStateOf(0f) }
    val currentSize = (sticker.size + resizeDelta).coerceIn(48f, 320f)
    val sizeDp = with(density) { currentSize.toDp() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (sticker.x + dragOffset.x).roundToInt(),
                    (sticker.y + dragOffset.y).roundToInt()
                )
            }
            .size(sizeDp)
            .alpha(opacity)
            .graphicsLayer { rotationZ = sticker.rotation }
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) Color(0xFF3B5BDB) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .then(
                if (editable) {
                    Modifier
                        .pointerInput(sticker.id) {
                            detectDragGestures(
                                onDragStart = { onSelect() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount
                                },
                                onDragEnd = {
                                    val nx = (sticker.x + dragOffset.x).coerceIn(0f, PAGE_WIDTH - sticker.size)
                                    val ny = (sticker.y + dragOffset.y).coerceIn(0f, PAGE_HEIGHT - sticker.size)
                                    dragOffset = Offset.Zero
                                    onUpdated(sticker.copy(x = nx, y = ny))
                                },
                                onDragCancel = { dragOffset = Offset.Zero }
                            )
                        }
                        .clickable { onSelect() }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSticker(sticker.stickerType, size.minDimension, Color(sticker.colorArgb.toInt()))
        }
        if (isSelected && editable) {
            // Delete badge (top-right)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp),
                shape = CircleShape,
                color = Color(0xEEFFFFFF),
                shadowElevation = 2.dp
            ) {
                IconButton(onClick = onDeleted, modifier = Modifier.fillMaxSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Delete sticker", tint = Color(0xFFDC2626), modifier = Modifier.size(13.dp))
                }
            }
            // Resize corner handle (bottom-right)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .background(Color(0xFF3B5BDB), CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .pointerInput(sticker.id) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                resizeDelta += (dragAmount.x + dragAmount.y) * 0.5f
                            },
                            onDragEnd = {
                                val finalSize = (sticker.size + resizeDelta).coerceIn(48f, 320f)
                                resizeDelta = 0f
                                onUpdated(sticker.copy(size = finalSize))
                            },
                            onDragCancel = { resizeDelta = 0f }
                        )
                    }
            )
        }
    }
}

@Composable
private fun PageLinkPinOverlay(
    link: PageLink,
    opacity: Float,
    isSelected: Boolean,
    onActivate: () -> Unit,
    onSelect: () -> Unit,
    onDeleted: () -> Unit
) {
    Surface(
        modifier = Modifier
            .offset { IntOffset(link.x.roundToInt(), link.y.roundToInt()) }
            .alpha(opacity)
            .clickable {
                onSelect()
                onActivate()
            },
        shape = RoundedCornerShape(16.dp),
        color = Color(0xEEFFFFFF),
        shadowElevation = 3.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) Color(0xFF3B5BDB) else Color(0x333B5BDB)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = Color(0xFF3B5BDB),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = link.label.ifBlank { "Link" },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1C1C1F),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Delete link",
                    tint = Color(0xFFDC2626),
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onDeleted() }
                )
            }
        }
    }
}

@Composable
private fun DraggableTextOverlay(
    element: TextElement,
    opacity: Float,
    editable: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onUpdated: (TextElement) -> Unit,
    onDeleted: () -> Unit
) {
    val density = LocalDensity.current
    var dragOffset by remember(element.id, element.x, element.y) { mutableStateOf(Offset.Zero) }
    val widthDp = with(density) { element.width.coerceAtLeast(120f).toDp() }
    val fontSize = (element.fontSizeSp * 1.15f).sp
    val textColor = Color(element.colorArgb.toInt())

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (element.x + dragOffset.x).roundToInt(),
                    (element.y + dragOffset.y).roundToInt()
                )
            }
            .width(widthDp)
            .alpha(opacity)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) Color(0xFF3B5BDB) else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .background(
                color = if (isSelected) Color(0x143B5BDB) else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .then(
                if (editable) {
                    Modifier
                        .pointerInput(element.id) {
                            detectDragGestures(
                                onDragStart = { onSelect() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount
                                },
                                onDragEnd = {
                                    val newX = (element.x + dragOffset.x).coerceIn(0f, PAGE_WIDTH - 80f)
                                    val newY = (element.y + dragOffset.y).coerceIn(0f, PAGE_HEIGHT - 40f)
                                    dragOffset = Offset.Zero
                                    onUpdated(element.copy(x = newX, y = newY))
                                },
                                onDragCancel = { dragOffset = Offset.Zero }
                            )
                        }
                        .clickable { if (isSelected) onEdit() else onSelect() }
                } else Modifier
            )
            .padding(6.dp)
    ) {
        Column {
            if (element.isChecklist) {
                val lines = element.text.lines()
                lines.forEachIndexed { idx, line ->
                    val checked = element.checkedItems.getOrElse(idx) { false }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = if (editable) {
                                { isChecked ->
                                    val nextList = MutableList(lines.size) { i ->
                                        element.checkedItems.getOrElse(i) { false }
                                    }
                                    nextList[idx] = isChecked
                                    onUpdated(element.copy(checkedItems = nextList))
                                }
                            } else null,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = line,
                            color = if (checked) textColor.copy(alpha = 0.55f) else textColor,
                            fontSize = fontSize,
                            fontWeight = if (element.isBold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (element.isItalic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                            lineHeight = fontSize * 1.25f
                        )
                    }
                }
            } else {
                Text(
                    text = element.text,
                    color = textColor,
                    fontSize = fontSize,
                    fontWeight = if (element.isBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (element.isItalic) FontStyle.Italic else FontStyle.Normal,
                    lineHeight = fontSize * 1.3f
                )
            }
            if (isSelected && editable) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit text", modifier = Modifier.size(16.dp), tint = Color(0xFF3B5BDB))
                    }
                    IconButton(onClick = onDeleted, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete text", modifier = Modifier.size(16.dp), tint = Color(0xFFDC2626))
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableStickyNoteOverlay(
    note: StickyNote,
    opacity: Float,
    editable: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onUpdated: (StickyNote) -> Unit,
    onDeleted: () -> Unit
) {
    val density = LocalDensity.current
    var dragOffset by remember(note.id, note.x, note.y) { mutableStateOf(Offset.Zero) }
    val widthDp = with(density) { note.width.coerceAtLeast(140f).toDp() }
    val heightDp = with(density) { note.height.coerceAtLeast(120f).toDp() }
    val bgColor = parseHexColor(note.colorHex, Color(0xFFFEF08A))

    Surface(
        modifier = Modifier
            .offset {
                IntOffset(
                    (note.x + dragOffset.x).roundToInt(),
                    (note.y + dragOffset.y).roundToInt()
                )
            }
            .size(width = widthDp, height = heightDp)
            .alpha(opacity)
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) Color(0xFF3B5BDB) else Color(0x33000000),
                shape = RoundedCornerShape(10.dp)
            )
            .then(
                if (editable) {
                    Modifier
                        .pointerInput(note.id) {
                            detectDragGestures(
                                onDragStart = { onSelect() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount
                                },
                                onDragEnd = {
                                    val newX = (note.x + dragOffset.x).coerceIn(0f, PAGE_WIDTH - note.width)
                                    val newY = (note.y + dragOffset.y).coerceIn(0f, PAGE_HEIGHT - note.height)
                                    dragOffset = Offset.Zero
                                    onUpdated(note.copy(x = newX, y = newY))
                                },
                                onDragCancel = { dragOffset = Offset.Zero }
                            )
                        }
                        .clickable { if (isSelected) onEdit() else onSelect() }
                } else Modifier
            ),
        color = bgColor,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            if (isSelected && editable) {
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit sticky", modifier = Modifier.size(14.dp), tint = Color(0xFF1C1C1F))
                    }
                    IconButton(onClick = onDeleted, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete sticky", modifier = Modifier.size(14.dp), tint = Color(0xFFDC2626))
                    }
                }
            }
            Text(
                text = note.text,
                color = Color(0xFF1C1C1F),
                fontSize = 15.sp,
                lineHeight = 20.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DraggableImageOverlay(
    element: ImageElement,
    opacity: Float,
    editable: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdated: (ImageElement) -> Unit,
    onDeleted: () -> Unit
) {
    val density = LocalDensity.current
    var dragOffset by remember(element.id, element.x, element.y) { mutableStateOf(Offset.Zero) }
    val widthDp = with(density) { element.width.coerceAtLeast(100f).toDp() }
    val heightDp = with(density) { element.height.coerceAtLeast(80f).toDp() }
    val bitmap = remember(element.filePath) {
        runCatching { BitmapFactory.decodeFile(element.filePath)?.asImageBitmap() }.getOrNull()
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (element.x + dragOffset.x).roundToInt(),
                    (element.y + dragOffset.y).roundToInt()
                )
            }
            .size(width = widthDp, height = heightDp)
            .alpha(opacity)
            .graphicsLayer { rotationZ = element.rotation }
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) Color(0xFF3B5BDB) else Color(0x22000000),
                shape = RoundedCornerShape(8.dp)
            )
            .then(
                if (editable) {
                    Modifier
                        .pointerInput(element.id) {
                            detectDragGestures(
                                onDragStart = { onSelect() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount
                                },
                                onDragEnd = {
                                    val newX = (element.x + dragOffset.x).coerceIn(0f, PAGE_WIDTH - element.width)
                                    val newY = (element.y + dragOffset.y).coerceIn(0f, PAGE_HEIGHT - element.height)
                                    dragOffset = Offset.Zero
                                    onUpdated(element.copy(x = newX, y = newY))
                                },
                                onDragCancel = { dragOffset = Offset.Zero }
                            )
                        }
                        .clickable { onSelect() }
                } else Modifier
            )
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Inserted image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.BrokenImage, contentDescription = "Image unavailable", tint = Color(0xFF64748B))
            }
        }
        if (isSelected && editable) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(26.dp),
                shape = CircleShape,
                color = Color(0xCCFFFFFF),
                shadowElevation = 2.dp
            ) {
                IconButton(onClick = onDeleted, modifier = Modifier.fillMaxSize()) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete image", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
