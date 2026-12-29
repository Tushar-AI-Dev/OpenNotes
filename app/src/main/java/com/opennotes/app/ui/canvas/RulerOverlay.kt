package com.opennotes.app.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class RulerState(
    val centerX: Float = 600f,
    val centerY: Float = 800f,
    val angleDegrees: Float = 0f,
    val length: Float = 760f
)

private const val RULER_HEIGHT_PX = 92f

/**
 * Projects `(x, y)` onto the top edge of [ruler] if within [snapThreshold] in page coordinates.
 * Returns null if the point is too far from the straightedge.
 */
fun snapPointToRuler(
    x: Float,
    y: Float,
    ruler: RulerState,
    snapThreshold: Float = 42f
): Offset? {
    val rad = ruler.angleDegrees * PI / 180.0
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    // Normal pointing "up" from center toward the top ruling edge
    val nx = -uy
    val ny = ux

    val topEdgeOffset = -RULER_HEIGHT_PX * 0.5f
    val edgeOriginX = ruler.centerX + nx * topEdgeOffset
    val edgeOriginY = ruler.centerY + ny * topEdgeOffset

    val dx = x - edgeOriginX
    val dy = y - edgeOriginY
    val along = dx * ux + dy * uy
    val perp = dx * nx + dy * ny

    val halfLen = ruler.length * 0.5f + 24f
    if (abs(along) <= halfLen && abs(perp) <= snapThreshold) {
        return Offset(edgeOriginX + ux * along, edgeOriginY + uy * along)
    }

    // Also allow snapping along the bottom edge
    val botEdgeOffset = RULER_HEIGHT_PX * 0.5f
    val botOriginX = ruler.centerX + nx * botEdgeOffset
    val botOriginY = ruler.centerY + ny * botEdgeOffset
    val bdx = x - botOriginX
    val bdy = y - botOriginY
    val bAlong = bdx * ux + bdy * uy
    val bPerp = bdx * nx + bdy * ny
    if (abs(bAlong) <= halfLen && abs(bPerp) <= snapThreshold) {
        return Offset(botOriginX + ux * bAlong, botOriginY + uy * bAlong)
    }

    return null
}

/**
 * Sleek frosted minimal straightedge overlay positioned in logical page coordinates (`1200×1600`).
 * Supports dragging to reposition, a right-edge handle to rotate, angle readout, and close button.
 */
@Composable
fun RulerOverlay(
    ruler: RulerState,
    onRulerChange: (RulerState) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val currentRuler by rememberUpdatedState(ruler)
    val widthDp = with(density) { ruler.length.toDp() }
    val heightDp = with(density) { RULER_HEIGHT_PX.toDp() }

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    (ruler.centerX - ruler.length * 0.5f).roundToInt(),
                    (ruler.centerY - RULER_HEIGHT_PX * 0.5f).roundToInt()
                )
            }
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                rotationZ = ruler.angleDegrees
                transformOrigin = TransformOrigin.Center
            }
            .shadow(8.dp, RoundedCornerShape(10.dp))
            .background(Color(0xE8F6F5F1), RoundedCornerShape(10.dp))
            .border(1.2.dp, Color(0x883B5BDB), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val r = currentRuler
                    val rad = r.angleDegrees * PI / 180.0
                    val wx = dragAmount.x * cos(rad).toFloat() - dragAmount.y * sin(rad).toFloat()
                    val wy = dragAmount.x * sin(rad).toFloat() + dragAmount.y * cos(rad).toFloat()
                    onRulerChange(
                        r.copy(
                            centerX = (r.centerX + wx).coerceIn(80f, PAGE_WIDTH - 80f),
                            centerY = (r.centerY + wy).coerceIn(80f, PAGE_HEIGHT - 80f)
                        )
                    )
                }
            }
    ) {
        // Millimeter/centimeter tick marks along top and bottom edges
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tickStep = 16f
            var x = 24f
            var idx = 0
            while (x < w - 24f) {
                val isMajor = idx % 5 == 0
                val isMid = idx % 5 != 0 && idx % 2 == 0
                val len = when {
                    isMajor -> h * 0.28f
                    isMid -> h * 0.16f
                    else -> h * 0.10f
                }
                val tickColor = if (isMajor) Color(0xFF1C1C1F) else Color(0x886B6A67)
                val tickW = if (isMajor) 1.8f else 1.1f
                drawLine(tickColor, Offset(x, 0f), Offset(x, len), strokeWidth = tickW)
                drawLine(tickColor, Offset(x, h), Offset(x, h - len * 0.7f), strokeWidth = tickW)
                x += tickStep
                idx++
            }
        }

        // Center live angle badge + reset + close controls
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xEEFFFFFF),
                shadowElevation = 2.dp
            ) {
                val normAngle = ((ruler.angleDegrees % 360f) + 360f) % 360f
                val displayAngle = if (normAngle > 180f) normAngle - 360f else normAngle
                Text(
                    text = String.format(Locale.US, "%.1f°", displayAngle),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF1C1C1F),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // Quick 0° reset
            Surface(
                shape = CircleShape,
                color = Color(0xEEFFFFFF),
                shadowElevation = 2.dp,
                modifier = Modifier.size(30.dp)
            ) {
                IconButton(
                    onClick = { onRulerChange(currentRuler.copy(angleDegrees = 0f)) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset ruler angle",
                        tint = Color(0xFF3B5BDB),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Close button
            Surface(
                shape = CircleShape,
                color = Color(0xEEFFFFFF),
                shadowElevation = 2.dp,
                modifier = Modifier.size(30.dp)
            ) {
                IconButton(onClick = onClose, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close ruler",
                        tint = Color(0xFF6B6A67),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Right-end rotation knob
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(28.dp)
                .background(Color(0xFF3B5BDB), CircleShape)
                .border(2.dp, Color.White, CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val r = currentRuler
                        val rad = r.angleDegrees * PI / 180.0
                        val deltaPerp = -dragAmount.x * sin(rad).toFloat() + dragAmount.y * cos(rad).toFloat()
                        val dAngle = (atan2(deltaPerp, r.length * 0.5f) * 180.0 / PI).toFloat()
                        onRulerChange(r.copy(angleDegrees = r.angleDegrees + dAngle))
                    }
                }
        )
    }
}
