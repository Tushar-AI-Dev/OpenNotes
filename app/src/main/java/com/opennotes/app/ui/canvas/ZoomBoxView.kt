package com.opennotes.app.ui.canvas

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.opennotes.app.model.NotePage
import com.opennotes.app.model.Stroke
import com.opennotes.app.model.StrokePoint
import com.opennotes.app.model.ToolConfig
import com.opennotes.app.model.ToolType
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Docked magnified writing strip for precision handwriting.
 * Maps strokes drawn inside the strip directly into logical page coordinates (`1200×1600`).
 */
@Composable
fun ZoomBoxView(
    page: NotePage,
    toolConfig: ToolConfig,
    pdfBackgroundBitmap: Bitmap?,
    boxRect: Rect,
    onBoxRectChange: (Rect) -> Unit,
    onStrokeAdded: (Stroke) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentBoxRect by rememberUpdatedState(boxRect)
    val currentToolConfig by rememberUpdatedState(toolConfig)
    val currentPage by rememberUpdatedState(page)
    val currentOnStrokeAdded by rememberUpdatedState(onStrokeAdded)

    var previewPoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    val pdfImageBitmap = remember(pdfBackgroundBitmap) { pdfBackgroundBitmap?.asImageBitmap() }

    val layerMap = remember(page.layers) { page.layers.associateBy { it.id } }
    val visibleOrderedLayers = remember(page.layers) {
        page.layers.filter { it.isVisible }.sortedBy { it.order }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Minimal header bar with navigation & close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Zoom Box",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Advance Left
                    IconButton(
                        onClick = {
                            val step = boxRect.width * 0.72f
                            val newLeft = (boxRect.left - step).coerceAtLeast(0f)
                            onBoxRectChange(Rect(newLeft, boxRect.top, newLeft + boxRect.width, boxRect.bottom))
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Move zoom box left",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Advance Right
                    IconButton(
                        onClick = {
                            val step = boxRect.width * 0.72f
                            val newLeft = (boxRect.left + step).coerceAtMost((PAGE_WIDTH - boxRect.width).coerceAtLeast(0f))
                            onBoxRectChange(Rect(newLeft, boxRect.top, newLeft + boxRect.width, boxRect.bottom))
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Move zoom box right",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Return / Next Line
                    IconButton(
                        onClick = {
                            val newTop = (boxRect.top + boxRect.height * 0.85f)
                                .coerceAtMost((PAGE_HEIGHT - boxRect.height).coerceAtLeast(0f))
                            onBoxRectChange(Rect(40f, newTop, 40f + boxRect.width, newTop + boxRect.height))
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = "Next line",
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close zoom box",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Magnified writing canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val toolCfg = currentToolConfig
                                val activeTool = toolCfg.activeTool
                                if (!activeTool.isInkTool) return@awaitEachGesture

                                val isStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                                if (toolCfg.stylusOnly && !isStylus) return@awaitEachGesture

                                val activeLayer = currentPage.layers.firstOrNull { it.id == currentPage.activeLayerId }
                                if (activeLayer?.isLocked == true) return@awaitEachGesture

                                fun viewToPage(vx: Float, vy: Float): StrokePoint {
                                    val r = currentBoxRect
                                    val sx = (size.width.toFloat()).coerceAtLeast(1f)
                                    val sy = (size.height.toFloat()).coerceAtLeast(1f)
                                    val px = r.left + (vx / sx) * r.width
                                    val py = r.top + (vy / sy) * r.height
                                    val p = if (down.pressure > 0.01f) down.pressure else 0.65f
                                    return StrokePoint(px, py, p.coerceIn(0.15f, 1.0f))
                                }

                                previewPoints = listOf(viewToPage(down.position.x, down.position.y))
                                down.consume()

                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change != null && change.pressed) {
                                        val r = currentBoxRect
                                        val sx = (size.width.toFloat()).coerceAtLeast(1f)
                                        val sy = (size.height.toFloat()).coerceAtLeast(1f)
                                        val px = r.left + (change.position.x / sx) * r.width
                                        val py = r.top + (change.position.y / sy) * r.height
                                        val pressure = if (change.pressure > 0.01f) change.pressure else 0.65f
                                        val last = previewPoints.lastOrNull()
                                        if (last == null || hypot(px - last.x, py - last.y) >= 1.2f) {
                                            previewPoints = previewPoints + StrokePoint(px, py, pressure.coerceIn(0.15f, 1.0f))
                                        }
                                        change.consume()
                                    }
                                } while (event.changes.any { it.pressed })

                                val pts = previewPoints
                                if (pts.isNotEmpty()) {
                                    val isHighlighter = activeTool == ToolType.HIGHLIGHTER
                                    val stroke = Stroke(
                                        id = UUID.randomUUID().toString(),
                                        tool = activeTool,
                                        colorArgb = toolCfg.colorArgb,
                                        width = if (isHighlighter) toolCfg.highlighterWidth else toolCfg.strokeWidth,
                                        alpha = if (isHighlighter) 0.35f else 1f,
                                        points = pts,
                                        layerId = currentPage.activeLayerId
                                    )
                                    currentOnStrokeAdded(stroke)
                                }
                                previewPoints = emptyList()
                            }
                        }
                ) {
                    val scaleX = size.width / boxRect.width.coerceAtLeast(1f)
                    val scaleY = size.height / boxRect.height.coerceAtLeast(1f)

                    withTransform({
                        scale(scaleX, scaleY, pivot = androidx.compose.ui.geometry.Offset.Zero)
                        translate(left = -boxRect.left, top = -boxRect.top)
                    }) {
                        drawPaperTemplate(page.template, page.paperColor, PAGE_WIDTH, PAGE_HEIGHT)
                        pdfImageBitmap?.let { bmp ->
                            drawImage(
                                image = bmp,
                                dstSize = IntSize(PAGE_WIDTH.roundToInt(), PAGE_HEIGHT.roundToInt())
                            )
                        }

                        // Draw visible layers in order
                        for (layer in visibleOrderedLayers) {
                            val op = layer.opacity.coerceIn(0f, 1f)
                            for (shape in page.shapes) {
                                if (shape.layerId == layer.id) {
                                    drawShapeOnCompose(this, shape, op)
                                }
                            }
                            for (stroke in page.strokes) {
                                if (stroke.layerId == layer.id) {
                                    drawStrokeOnCompose(this, stroke, op)
                                }
                            }
                        }

                        // Fallback for any element referencing a missing layer id
                        for (stroke in page.strokes) {
                            if (stroke.layerId !in layerMap) {
                                drawStrokeOnCompose(this, stroke, 1f)
                            }
                        }

                        // Active preview stroke
                        if (previewPoints.isNotEmpty()) {
                            val isHighlighter = toolConfig.activeTool == ToolType.HIGHLIGHTER
                            drawStrokeOnCompose(
                                this,
                                Stroke(
                                    id = "zoom_preview",
                                    tool = toolConfig.activeTool,
                                    colorArgb = toolConfig.colorArgb,
                                    width = if (isHighlighter) toolConfig.highlighterWidth else toolConfig.strokeWidth,
                                    alpha = if (isHighlighter) 0.35f else 1f,
                                    points = previewPoints,
                                    layerId = page.activeLayerId
                                )
                            )
                        }
                    }

                    // Subtle auto-advance hint bar along the right edge
                    drawRect(
                        color = Color(0x143B5BDB),
                        topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.85f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.15f, size.height)
                    )
                }
            }
        }
    }
}
