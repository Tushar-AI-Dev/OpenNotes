package com.opennotes.app.ui.canvas

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import com.opennotes.app.model.DEFAULT_LAYER_ID
import com.opennotes.app.model.ShapeElement
import com.opennotes.app.model.ShapeType
import com.opennotes.app.model.Stroke
import com.opennotes.app.model.StrokePoint
import com.opennotes.app.model.ToolType
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

const val PAGE_WIDTH = 1200f
const val PAGE_HEIGHT = 1600f

/**
 * Builds a smooth Compose [Path] using quadratic Bézier midpoint interpolation.
 */
fun buildSmoothStrokePath(points: List<StrokePoint>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    if (points.size == 1) {
        val p = points.first()
        path.moveTo(p.x, p.y)
        path.lineTo(p.x + 0.1f, p.y + 0.1f)
        return path
    }
    path.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size - 1) {
        val curr = points[i]
        val next = points[i + 1]
        val midX = (curr.x + next.x) * 0.5f
        val midY = (curr.y + next.y) * 0.5f
        path.quadraticTo(curr.x, curr.y, midX, midY)
    }
    val last = points.last()
    path.lineTo(last.x, last.y)
    return path
}

/**
 * Builds a smooth Android [AndroidPath] using quadratic Bézier midpoint interpolation for export.
 */
fun buildSmoothAndroidPath(points: List<StrokePoint>): AndroidPath {
    val path = AndroidPath()
    if (points.isEmpty()) return path
    if (points.size == 1) {
        val p = points.first()
        path.moveTo(p.x, p.y)
        path.lineTo(p.x + 0.1f, p.y + 0.1f)
        return path
    }
    path.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size - 1) {
        val curr = points[i]
        val next = points[i + 1]
        val midX = (curr.x + next.x) * 0.5f
        val midY = (curr.y + next.y) * 0.5f
        path.quadTo(curr.x, curr.y, midX, midY)
    }
    val last = points.last()
    path.lineTo(last.x, last.y)
    return path
}

/**
 * Renders a [Stroke] onto a Compose [DrawScope] with tool-specific styling:
 * - `FOUNTAIN_PEN`: variable pressure with tapered ends
 * - `PENCIL`: soft matte graphite texture with pressure-driven alpha and slight dual pass
 * - `BRUSH_PEN`: calligraphy variable width modulated by segment angle and pressure
 * - `HIGHLIGHTER`: wide translucent flat-cap stroke
 * - `BALLPOINT`: crisp uniform smooth stroke
 */
fun drawStrokeOnCompose(drawScope: DrawScope, stroke: Stroke, opacityMultiplier: Float = 1f) {
    val pts = stroke.points
    if (pts.isEmpty()) return
    val baseColor = Color(stroke.colorArgb.toInt())
    val op = opacityMultiplier.coerceIn(0f, 1f)

    when (stroke.tool) {
        ToolType.HIGHLIGHTER -> {
            val effectiveAlpha = (stroke.alpha * 0.35f * op).coerceIn(0.05f, 0.5f)
            val color = baseColor.copy(alpha = effectiveAlpha)
            if (pts.size == 1) {
                drawScope.drawLine(
                    color = color,
                    start = Offset(pts[0].x, pts[0].y),
                    end = Offset(pts[0].x + 0.5f, pts[0].y),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Butt
                )
            } else {
                drawScope.drawPath(
                    path = buildSmoothStrokePath(pts),
                    color = color,
                    style = ComposeStroke(
                        width = stroke.width,
                        cap = StrokeCap.Butt,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        ToolType.PENCIL -> {
            val baseAlpha = (stroke.alpha * 0.72f * op).coerceIn(0f, 1f)
            if (pts.size == 1) {
                val p = pts[0]
                val r = (stroke.width * p.pressure.coerceIn(0.25f, 1.0f)) * 0.45f
                drawScope.drawCircle(
                    color = baseColor.copy(alpha = baseAlpha),
                    radius = r.coerceAtLeast(0.8f),
                    center = Offset(p.x, p.y)
                )
                return
            }
            for (i in 0 until pts.size - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                val pressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.2f, 1.0f)
                val segAlpha = (baseAlpha * (0.45f + 0.55f * pressure)).coerceIn(0.08f, 0.85f)
                val segW = (stroke.width * (0.6f + 0.45f * pressure)).coerceAtLeast(0.9f)
                drawScope.drawLine(
                    color = baseColor.copy(alpha = segAlpha),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = segW,
                    cap = StrokeCap.Round
                )
                // Subtle graphite grain pass
                val grainShift = ((i * 7 % 5) - 2) * 0.35f
                drawScope.drawLine(
                    color = baseColor.copy(alpha = segAlpha * 0.28f),
                    start = Offset(a.x + grainShift, a.y - grainShift),
                    end = Offset(b.x - grainShift, b.y + grainShift),
                    strokeWidth = segW * 1.18f,
                    cap = StrokeCap.Round
                )
            }
        }

        ToolType.BRUSH_PEN -> {
            val color = baseColor.copy(alpha = (stroke.alpha * op).coerceIn(0f, 1f))
            if (pts.size == 1) {
                val p = pts[0]
                val r = (stroke.width * 1.25f * p.pressure.coerceIn(0.2f, 1.0f)) * 0.5f
                drawScope.drawCircle(color = color, radius = r.coerceAtLeast(1.0f), center = Offset(p.x, p.y))
                return
            }
            val n = pts.size
            for (i in 0 until n - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                val avgPressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.2f, 1.0f)
                val angle = atan2(b.y - a.y, b.x - a.x)
                // Calligraphy nib factor: thicker on down/vertical strokes, crisper on ~45° cross strokes
                val nibFactor = 0.52f + 0.78f * abs(sin(angle - 0.65f))
                val taperStart = if (i < 4) 0.45f + (i / 4f) * 0.55f else 1f
                val taperEnd = if (i > n - 6) 0.35f + ((n - 1 - i) / 5f) * 0.65f else 1f
                val segW = (stroke.width * 1.35f * avgPressure * nibFactor * min(taperStart, taperEnd)).coerceAtLeast(1.1f)
                drawScope.drawLine(
                    color = color,
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = segW,
                    cap = StrokeCap.Round
                )
            }
        }

        ToolType.FOUNTAIN_PEN -> {
            val color = baseColor.copy(alpha = (stroke.alpha * op).coerceIn(0f, 1f))
            if (pts.size == 1) {
                val p = pts[0]
                val r = (stroke.width * p.pressure.coerceIn(0.15f, 1.0f)) * 0.5f
                drawScope.drawCircle(color = color, radius = r.coerceAtLeast(0.8f), center = Offset(p.x, p.y))
                return
            }
            val n = pts.size
            for (i in 0 until n - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                val avgPressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.15f, 1.0f)
                val taperStart = if (i < 3) 0.65f + (i / 3f) * 0.35f else 1f
                val taperEnd = if (i > n - 5) 0.55f + ((n - 1 - i) / 4f) * 0.45f else 1f
                val segWidth = (stroke.width * avgPressure * min(taperStart, taperEnd)).coerceAtLeast(0.9f)
                drawScope.drawLine(
                    color = color,
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = segWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        else -> {
            val color = baseColor.copy(alpha = (stroke.alpha * op).coerceIn(0f, 1f))
            if (pts.size == 1) {
                drawScope.drawCircle(
                    color = color,
                    radius = (stroke.width * 0.5f).coerceAtLeast(0.8f),
                    center = Offset(pts[0].x, pts[0].y)
                )
            } else {
                drawScope.drawPath(
                    path = buildSmoothStrokePath(pts),
                    color = color,
                    style = ComposeStroke(
                        width = stroke.width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

/**
 * Renders a [Stroke] onto an Android [AndroidCanvas] for PDF/PNG export.
 */
fun drawStrokeOnAndroid(canvas: AndroidCanvas, stroke: Stroke, opacityMultiplier: Float = 1f) {
    val pts = stroke.points
    if (pts.isEmpty()) return
    val op = opacityMultiplier.coerceIn(0f, 1f)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = stroke.colorArgb.toInt()
        style = AndroidPaint.Style.STROKE
        strokeJoin = AndroidPaint.Join.ROUND
    }

    when (stroke.tool) {
        ToolType.HIGHLIGHTER -> {
            paint.alpha = (stroke.alpha * 0.35f * op * 255f).toInt().coerceIn(12, 128)
            paint.strokeWidth = stroke.width
            paint.strokeCap = AndroidPaint.Cap.BUTT
            if (pts.size == 1) {
                canvas.drawLine(pts[0].x, pts[0].y, pts[0].x + 0.5f, pts[0].y, paint)
            } else {
                canvas.drawPath(buildSmoothAndroidPath(pts), paint)
            }
        }

        ToolType.PENCIL -> {
            paint.strokeCap = AndroidPaint.Cap.ROUND
            val baseAlpha = stroke.alpha * 0.72f * op
            if (pts.size == 1) {
                paint.style = AndroidPaint.Style.FILL
                paint.alpha = (baseAlpha * 255f).toInt().coerceIn(0, 255)
                val r = (stroke.width * pts[0].pressure.coerceIn(0.25f, 1.0f)) * 0.45f
                canvas.drawCircle(pts[0].x, pts[0].y, r.coerceAtLeast(0.8f), paint)
                return
            }
            for (i in 0 until pts.size - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                val pressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.2f, 1.0f)
                paint.alpha = (baseAlpha * (0.45f + 0.55f * pressure) * 255f).toInt().coerceIn(12, 220)
                paint.strokeWidth = (stroke.width * (0.6f + 0.45f * pressure)).coerceAtLeast(0.9f)
                canvas.drawLine(a.x, a.y, b.x, b.y, paint)
            }
        }

        ToolType.BRUSH_PEN -> {
            paint.alpha = (stroke.alpha * op * 255f).toInt().coerceIn(0, 255)
            paint.strokeCap = AndroidPaint.Cap.ROUND
            if (pts.size == 1) {
                paint.style = AndroidPaint.Style.FILL
                val r = (stroke.width * 1.25f * pts[0].pressure.coerceIn(0.2f, 1.0f)) * 0.5f
                canvas.drawCircle(pts[0].x, pts[0].y, r.coerceAtLeast(1.0f), paint)
                return
            }
            val n = pts.size
            for (i in 0 until n - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                val avgPressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.2f, 1.0f)
                val angle = atan2(b.y - a.y, b.x - a.x)
                val nibFactor = 0.52f + 0.78f * abs(sin(angle - 0.65f))
                val taperStart = if (i < 4) 0.45f + (i / 4f) * 0.55f else 1f
                val taperEnd = if (i > n - 6) 0.35f + ((n - 1 - i) / 5f) * 0.65f else 1f
                paint.strokeWidth = (stroke.width * 1.35f * avgPressure * nibFactor * min(taperStart, taperEnd)).coerceAtLeast(1.1f)
                canvas.drawLine(a.x, a.y, b.x, b.y, paint)
            }
        }

        ToolType.FOUNTAIN_PEN -> {
            paint.alpha = (stroke.alpha * op * 255f).toInt().coerceIn(0, 255)
            paint.strokeCap = AndroidPaint.Cap.ROUND
            if (pts.size == 1) {
                paint.style = AndroidPaint.Style.FILL
                val r = (stroke.width * pts[0].pressure.coerceIn(0.15f, 1.0f)) * 0.5f
                canvas.drawCircle(pts[0].x, pts[0].y, r.coerceAtLeast(0.8f), paint)
                return
            }
            val n = pts.size
            for (i in 0 until n - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                val avgPressure = ((a.pressure + b.pressure) * 0.5f).coerceIn(0.15f, 1.0f)
                val taperStart = if (i < 3) 0.65f + (i / 3f) * 0.35f else 1f
                val taperEnd = if (i > n - 5) 0.55f + ((n - 1 - i) / 4f) * 0.45f else 1f
                paint.strokeWidth = (stroke.width * avgPressure * min(taperStart, taperEnd)).coerceAtLeast(0.9f)
                canvas.drawLine(a.x, a.y, b.x, b.y, paint)
            }
        }

        else -> {
            paint.alpha = (stroke.alpha * op * 255f).toInt().coerceIn(0, 255)
            paint.strokeWidth = stroke.width
            paint.strokeCap = AndroidPaint.Cap.ROUND
            if (pts.size == 1) {
                paint.style = AndroidPaint.Style.FILL
                canvas.drawCircle(pts[0].x, pts[0].y, (stroke.width * 0.5f).coerceAtLeast(0.8f), paint)
            } else {
                canvas.drawPath(buildSmoothAndroidPath(pts), paint)
            }
        }
    }
}

/**
 * Renders a [ShapeElement] onto a Compose [DrawScope].
 */
fun drawShapeOnCompose(drawScope: DrawScope, shape: ShapeElement, opacityMultiplier: Float = 1f) {
    val op = opacityMultiplier.coerceIn(0f, 1f)
    val color = Color(shape.colorArgb.toInt()).copy(alpha = op)
    val fillColor = Color(shape.colorArgb.toInt()).copy(alpha = 0.2f * op)
    val strokeStyle = ComposeStroke(width = shape.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val left = min(shape.startX, shape.endX)
    val top = min(shape.startY, shape.endY)
    val w = abs(shape.endX - shape.startX)
    val h = abs(shape.endY - shape.startY)

    with(drawScope) {
        when (shape.shapeType) {
            ShapeType.LINE -> {
                drawLine(color, Offset(shape.startX, shape.startY), Offset(shape.endX, shape.endY), strokeWidth = shape.width, cap = StrokeCap.Round)
            }

            ShapeType.RECT -> {
                if (shape.isFilled) drawRect(fillColor, Offset(left, top), Size(w, h), style = Fill)
                drawRect(color, Offset(left, top), Size(w, h), style = strokeStyle)
            }

            ShapeType.OVAL -> {
                if (shape.isFilled) drawOval(fillColor, Offset(left, top), Size(w, h), style = Fill)
                drawOval(color, Offset(left, top), Size(w, h), style = strokeStyle)
            }

            ShapeType.ARROW -> {
                drawLine(color, Offset(shape.startX, shape.startY), Offset(shape.endX, shape.endY), strokeWidth = shape.width, cap = StrokeCap.Round)
                val angle = atan2(shape.endY - shape.startY, shape.endX - shape.startX)
                val headLen = (shape.width * 4.5f).coerceIn(18f, 44f)
                val spread = PI / 6.0
                val x1 = shape.endX - headLen * cos(angle - spread).toFloat()
                val y1 = shape.endY - headLen * sin(angle - spread).toFloat()
                val x2 = shape.endX - headLen * cos(angle + spread).toFloat()
                val y2 = shape.endY - headLen * sin(angle + spread).toFloat()
                val headPath = Path().apply {
                    moveTo(x1, y1)
                    lineTo(shape.endX, shape.endY)
                    lineTo(x2, y2)
                }
                drawPath(headPath, color = color, style = strokeStyle)
            }

            ShapeType.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(left + w * 0.5f, top)
                    lineTo(left + w, top + h)
                    lineTo(left, top + h)
                    close()
                }
                if (shape.isFilled) drawPath(path, color = fillColor, style = Fill)
                drawPath(path, color = color, style = strokeStyle)
            }
        }
    }
}

/**
 * Renders a [ShapeElement] onto an Android [AndroidCanvas] for PDF/PNG export.
 */
fun drawShapeOnAndroid(canvas: AndroidCanvas, shape: ShapeElement, opacityMultiplier: Float = 1f) {
    val op = opacityMultiplier.coerceIn(0f, 1f)
    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = shape.colorArgb.toInt()
        alpha = (op * 255f).toInt().coerceIn(0, 255)
        style = AndroidPaint.Style.STROKE
        strokeWidth = shape.width
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = shape.colorArgb.toInt()
        alpha = (0.2f * op * 255f).toInt().coerceIn(0, 255)
        style = AndroidPaint.Style.FILL
    }
    val left = min(shape.startX, shape.endX)
    val top = min(shape.startY, shape.endY)
    val right = max(shape.startX, shape.endX)
    val bottom = max(shape.startY, shape.endY)
    val rect = RectF(left, top, right, bottom)

    when (shape.shapeType) {
        ShapeType.LINE -> canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, strokePaint)

        ShapeType.RECT -> {
            if (shape.isFilled) canvas.drawRect(rect, fillPaint)
            canvas.drawRect(rect, strokePaint)
        }

        ShapeType.OVAL -> {
            if (shape.isFilled) canvas.drawOval(rect, fillPaint)
            canvas.drawOval(rect, strokePaint)
        }

        ShapeType.ARROW -> {
            canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, strokePaint)
            val angle = atan2(shape.endY - shape.startY, shape.endX - shape.startX)
            val headLen = (shape.width * 4.5f).coerceIn(18f, 44f)
            val spread = PI / 6.0
            val x1 = shape.endX - headLen * cos(angle - spread).toFloat()
            val y1 = shape.endY - headLen * sin(angle - spread).toFloat()
            val x2 = shape.endX - headLen * cos(angle + spread).toFloat()
            val y2 = shape.endY - headLen * sin(angle + spread).toFloat()
            val path = AndroidPath().apply {
                moveTo(x1, y1)
                lineTo(shape.endX, shape.endY)
                lineTo(x2, y2)
            }
            canvas.drawPath(path, strokePaint)
        }

        ShapeType.TRIANGLE -> {
            val path = AndroidPath().apply {
                moveTo((left + right) * 0.5f, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            if (shape.isFilled) canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, strokePaint)
        }
    }
}

/**
 * Geometric recognizer for draw-and-hold auto-shape snapping.
 * Detects straight lines, ovals/circles, triangles, and rectangles.
 */
fun detectAutoShape(
    points: List<StrokePoint>,
    colorArgb: Long,
    width: Float,
    filled: Boolean = false,
    layerId: String = DEFAULT_LAYER_ID
): ShapeElement? {
    if (points.size < 4) return null

    var pathLen = 0f
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY

    for (i in points.indices) {
        val p = points[i]
        if (p.x < minX) minX = p.x
        if (p.y < minY) minY = p.y
        if (p.x > maxX) maxX = p.x
        if (p.y > maxY) maxY = p.y
        if (i > 0) {
            val prev = points[i - 1]
            pathLen += hypot(p.x - prev.x, p.y - prev.y)
        }
    }

    val bboxW = maxX - minX
    val bboxH = maxY - minY
    val diag = hypot(bboxW, bboxH)
    if (diag < 32f || pathLen < 32f) return null

    val start = points.first()
    val end = points.last()
    val endDist = hypot(end.x - start.x, end.y - start.y)

    // 1. Straight line check
    if (endDist / pathLen > 0.91f) {
        return ShapeElement(
            id = UUID.randomUUID().toString(),
            shapeType = ShapeType.LINE,
            colorArgb = colorArgb,
            width = width,
            startX = start.x,
            startY = start.y,
            endX = end.x,
            endY = end.y,
            isFilled = false,
            layerId = layerId
        )
    }

    // 2. Closed loop check
    val isClosed = endDist < diag * 0.28f && bboxW > 20f && bboxH > 20f
    if (!isClosed) return null

    // Compute normalized radial variance around bbox center for Oval vs Polygon
    val cx = (minX + maxX) * 0.5f
    val cy = (minY + maxY) * 0.5f
    val rx = (bboxW * 0.5f).coerceAtLeast(1f)
    val ry = (bboxH * 0.5f).coerceAtLeast(1f)
    val normalizedRadii = points.map { p ->
        hypot((p.x - cx) / rx, (p.y - cy) / ry)
    }
    val meanR = normalizedRadii.average().toFloat()
    val variance = normalizedRadii.map { (it - meanR) * (it - meanR) }.average().toFloat()
    val stdDev = sqrt(variance)

    if (stdDev < 0.145f) {
        return ShapeElement(
            id = UUID.randomUUID().toString(),
            shapeType = ShapeType.OVAL,
            colorArgb = colorArgb,
            width = width,
            startX = minX,
            startY = minY,
            endX = maxX,
            endY = maxY,
            isFilled = filled,
            layerId = layerId
        )
    }

    // Simplify closed polygon with Douglas-Peucker
    val simplified = simplifyPolygon(points.map { Offset(it.x, it.y) }, epsilon = diag * 0.085f)
    val vertexCount = if (simplified.size > 1 && hypot(
            simplified.first().x - simplified.last().x,
            simplified.first().y - simplified.last().y
        ) < diag * 0.15f
    ) {
        simplified.size - 1
    } else {
        simplified.size
    }

    val shapeType = when (vertexCount) {
        3 -> ShapeType.TRIANGLE
        4, 5 -> ShapeType.RECT
        else -> {
            // Fallback using shoelace area ratio vs bounding box
            val area = polygonArea(points.map { Offset(it.x, it.y) })
            val fillRatio = area / (bboxW * bboxH).coerceAtLeast(1f)
            when {
                fillRatio < 0.62f -> ShapeType.TRIANGLE
                fillRatio > 0.72f -> ShapeType.RECT
                else -> ShapeType.OVAL
            }
        }
    }

    return ShapeElement(
        id = UUID.randomUUID().toString(),
        shapeType = shapeType,
        colorArgb = colorArgb,
        width = width,
        startX = minX,
        startY = minY,
        endX = maxX,
        endY = maxY,
        isFilled = filled,
        layerId = layerId
    )
}

private fun simplifyPolygon(points: List<Offset>, epsilon: Float): List<Offset> {
    if (points.size < 3) return points
    var dmax = 0f
    var index = 0
    val first = points.first()
    val last = points.last()
    for (i in 1 until points.size - 1) {
        val d = distancePointToSegment(points[i].x, points[i].y, first.x, first.y, last.x, last.y)
        if (d > dmax) {
            index = i
            dmax = d
        }
    }
    return if (dmax > epsilon) {
        val rec1 = simplifyPolygon(points.subList(0, index + 1), epsilon)
        val rec2 = simplifyPolygon(points.subList(index, points.size), epsilon)
        rec1.dropLast(1) + rec2
    } else {
        listOf(first, last)
    }
}

private fun polygonArea(pts: List<Offset>): Float {
    if (pts.size < 3) return 0f
    var sum = 0f
    for (i in pts.indices) {
        val j = (i + 1) % pts.size
        sum += pts[i].x * pts[j].y - pts[j].x * pts[i].y
    }
    return abs(sum) * 0.5f
}

/**
 * Returns true if the point `(x, y)` lies within `radius + stroke.width/2` of any segment of [stroke].
 */
fun isPointNearStroke(x: Float, y: Float, stroke: Stroke, radius: Float): Boolean {
    val pts = stroke.points
    if (pts.isEmpty()) return false
    val threshold = radius + stroke.width * 0.5f
    if (pts.size == 1) {
        return hypot(x - pts[0].x, y - pts[0].y) <= threshold
    }
    for (i in 0 until pts.size - 1) {
        if (distancePointToSegment(x, y, pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y) <= threshold) {
            return true
        }
    }
    return false
}

/**
 * Splits a [Stroke] wherever its points fall within `radius` of `(eraserX, eraserY)`.
 * Returns the remaining stroke segments (empty if completely erased).
 */
fun splitStrokeByEraser(
    stroke: Stroke,
    eraserX: Float,
    eraserY: Float,
    radius: Float
): List<Stroke> {
    val pts = stroke.points
    if (pts.isEmpty()) return emptyList()
    val hitRadius = radius + stroke.width * 0.35f
    var anyRemoved = false
    val segments = mutableListOf<MutableList<StrokePoint>>()
    var current = mutableListOf<StrokePoint>()

    for (p in pts) {
        val dist = hypot(p.x - eraserX, p.y - eraserY)
        if (dist <= hitRadius) {
            anyRemoved = true
            if (current.isNotEmpty()) {
                segments.add(current)
                current = mutableListOf()
            }
        } else {
            current.add(p)
        }
    }
    if (current.isNotEmpty()) segments.add(current)

    if (!anyRemoved) return listOf(stroke)

    return segments
        .filter { it.size >= 2 || (pts.size == 1 && it.size == 1) }
        .map { seg -> stroke.copy(id = UUID.randomUUID().toString(), points = seg) }
}

/**
 * Ray-casting polygon containment check: returns true if a stroke has at least one point inside [polygon].
 */
fun isStrokeInsidePolygon(stroke: Stroke, polygon: List<Offset>): Boolean {
    if (polygon.size < 3 || stroke.points.isEmpty()) return false
    for (p in stroke.points) {
        if (isPointInPolygon(p.x, p.y, polygon)) return true
    }
    return false
}

/**
 * Translates all points of [stroke] by `(dx, dy)`.
 */
fun translateStroke(stroke: Stroke, dx: Float, dy: Float): Stroke {
    return stroke.copy(points = stroke.points.map { p -> p.copy(x = p.x + dx, y = p.y + dy) })
}

/**
 * Scales all points and width of [stroke] uniformly around `(pivotX, pivotY)`.
 */
fun scaleStroke(stroke: Stroke, pivotX: Float, pivotY: Float, scale: Float): Stroke {
    val clamped = scale.coerceIn(0.25f, 4.0f)
    return stroke.copy(
        width = (stroke.width * clamped).coerceIn(1.0f, 64f),
        points = stroke.points.map { p ->
            p.copy(
                x = pivotX + (p.x - pivotX) * clamped,
                y = pivotY + (p.y - pivotY) * clamped
            )
        }
    )
}

/**
 * Duplicates [strokes] with fresh IDs offset by `(dx, dy)`.
 */
fun duplicateStrokes(strokes: List<Stroke>, dx: Float = 28f, dy: Float = 28f): List<Stroke> {
    return strokes.map { s ->
        s.copy(
            id = UUID.randomUUID().toString(),
            points = s.points.map { p -> p.copy(x = p.x + dx, y = p.y + dy) }
        )
    }
}

/**
 * Computes the axis-aligned bounding [Rect] containing all points of [strokes], or null if empty.
 */
fun computeStrokesBounds(strokes: List<Stroke>): Rect? {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var found = false
    for (stroke in strokes) {
        val pad = stroke.width * 0.5f
        for (p in stroke.points) {
            found = true
            if (p.x - pad < minX) minX = p.x - pad
            if (p.y - pad < minY) minY = p.y - pad
            if (p.x + pad > maxX) maxX = p.x + pad
            if (p.y + pad > maxY) maxY = p.y + pad
        }
    }
    return if (found) Rect(minX, minY, maxX, maxY) else null
}

private fun distancePointToSegment(
    px: Float,
    py: Float,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float
): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq == 0f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}

private fun isPointInPolygon(x: Float, y: Float, polygon: List<Offset>): Boolean {
    var inside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        val intersect = ((yi > y) != (yj > y)) &&
            (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}
