package com.opennotes.app.ui.canvas

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.graphics.nativeCanvas
import com.opennotes.app.model.StickerType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws a crisp, original minimalist vector sticker centered at `(size/2, size/2)` inside a
 * `size × size` box on a Compose [DrawScope].
 */
fun DrawScope.drawSticker(type: StickerType, size: Float, color: Color) {
    val s = size
    val sw = (s * 0.075f).coerceAtLeast(1.8f)
    val stroke = ComposeStroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val softFill = color.copy(alpha = 0.16f)
    val cx = s * 0.5f
    val cy = s * 0.5f

    when (type) {
        StickerType.CHECK -> {
            drawCircle(color = softFill, radius = s * 0.42f, center = Offset(cx, cy))
            drawCircle(color = color, radius = s * 0.42f, center = Offset(cx, cy), style = stroke)
            val path = Path().apply {
                moveTo(s * 0.30f, s * 0.52f)
                lineTo(s * 0.44f, s * 0.66f)
                lineTo(s * 0.72f, s * 0.36f)
            }
            drawPath(path, color = color, style = stroke)
        }

        StickerType.STAR -> {
            val path = buildStarPathCompose(cx, cy, s * 0.42f, s * 0.19f)
            drawPath(path, color = softFill, style = Fill)
            drawPath(path, color = color, style = stroke)
        }

        StickerType.HEART -> {
            val path = Path().apply {
                moveTo(cx, s * 0.80f)
                cubicTo(s * 0.12f, s * 0.58f, s * 0.12f, s * 0.24f, s * 0.36f, s * 0.24f)
                cubicTo(s * 0.45f, s * 0.24f, cx, s * 0.32f, cx, s * 0.38f)
                cubicTo(cx, s * 0.32f, s * 0.55f, s * 0.24f, s * 0.64f, s * 0.24f)
                cubicTo(s * 0.88f, s * 0.24f, s * 0.88f, s * 0.58f, cx, s * 0.80f)
                close()
            }
            drawPath(path, color = softFill, style = Fill)
            drawPath(path, color = color, style = stroke)
        }

        StickerType.IDEA -> {
            // Minimal lightbulb
            drawCircle(color = softFill, radius = s * 0.24f, center = Offset(cx, s * 0.38f))
            drawCircle(color = color, radius = s * 0.24f, center = Offset(cx, s * 0.38f), style = stroke)
            drawLine(color, Offset(s * 0.40f, s * 0.62f), Offset(s * 0.60f, s * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(s * 0.42f, s * 0.72f), Offset(s * 0.58f, s * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(s * 0.45f, s * 0.81f), Offset(s * 0.55f, s * 0.81f), strokeWidth = sw, cap = StrokeCap.Round)
            // Subtle rays
            for (angleDeg in listOf(-90, -135, -45, 0, 180)) {
                val rad = angleDeg * PI / 180.0
                val x1 = cx + (s * 0.32f * cos(rad)).toFloat()
                val y1 = s * 0.38f + (s * 0.32f * sin(rad)).toFloat()
                val x2 = cx + (s * 0.42f * cos(rad)).toFloat()
                val y2 = s * 0.38f + (s * 0.42f * sin(rad)).toFloat()
                drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = sw * 0.75f, cap = StrokeCap.Round)
            }
        }

        StickerType.WARNING -> {
            val path = Path().apply {
                moveTo(cx, s * 0.16f)
                lineTo(s * 0.86f, s * 0.82f)
                lineTo(s * 0.14f, s * 0.82f)
                close()
            }
            drawPath(path, color = softFill, style = Fill)
            drawPath(path, color = color, style = stroke)
            drawLine(color, Offset(cx, s * 0.38f), Offset(cx, s * 0.59f), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(color, radius = sw * 0.55f, center = Offset(cx, s * 0.71f))
        }

        StickerType.QUESTION -> {
            drawCircle(color = softFill, radius = s * 0.42f, center = Offset(cx, cy))
            drawCircle(color = color, radius = s * 0.42f, center = Offset(cx, cy), style = stroke)
            val path = Path().apply {
                moveTo(s * 0.39f, s * 0.36f)
                cubicTo(s * 0.39f, s * 0.24f, s * 0.62f, s * 0.24f, s * 0.62f, s * 0.38f)
                cubicTo(s * 0.62f, s * 0.47f, cx, s * 0.49f, cx, s * 0.59f)
            }
            drawPath(path, color = color, style = stroke)
            drawCircle(color, radius = sw * 0.55f, center = Offset(cx, s * 0.71f))
        }

        StickerType.FLAG -> {
            drawLine(color, Offset(s * 0.28f, s * 0.16f), Offset(s * 0.28f, s * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
            val path = Path().apply {
                moveTo(s * 0.28f, s * 0.20f)
                lineTo(s * 0.80f, s * 0.33f)
                lineTo(s * 0.28f, s * 0.50f)
                close()
            }
            drawPath(path, color = softFill, style = Fill)
            drawPath(path, color = color, style = stroke)
        }

        StickerType.BOOKMARK_RIBBON -> {
            val path = Path().apply {
                moveTo(s * 0.28f, s * 0.16f)
                lineTo(s * 0.72f, s * 0.16f)
                lineTo(s * 0.72f, s * 0.84f)
                lineTo(cx, s * 0.66f)
                lineTo(s * 0.28f, s * 0.84f)
                close()
            }
            drawPath(path, color = softFill, style = Fill)
            drawPath(path, color = color, style = stroke)
        }

        StickerType.ARROW_RIGHT -> {
            drawLine(color, Offset(s * 0.14f, cy), Offset(s * 0.82f, cy), strokeWidth = sw * 1.15f, cap = StrokeCap.Round)
            val head = Path().apply {
                moveTo(s * 0.56f, s * 0.26f)
                lineTo(s * 0.84f, cy)
                lineTo(s * 0.56f, s * 0.74f)
            }
            drawPath(head, color = color, style = ComposeStroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        StickerType.ARROW_CURVED -> {
            val curve = Path().apply {
                moveTo(s * 0.18f, s * 0.76f)
                quadraticTo(s * 0.24f, s * 0.26f, s * 0.80f, s * 0.34f)
            }
            drawPath(curve, color = color, style = stroke)
            val head = Path().apply {
                moveTo(s * 0.62f, s * 0.18f)
                lineTo(s * 0.82f, s * 0.34f)
                lineTo(s * 0.60f, s * 0.50f)
            }
            drawPath(head, color = color, style = stroke)
        }

        StickerType.BADGE_IMPORTANT -> drawBadgePillCompose("IMP", s, color)
        StickerType.BADGE_EXAM -> drawBadgePillCompose("EXAM", s, color)
        StickerType.BADGE_REVIEW -> drawBadgePillCompose("REV", s, color)
        StickerType.BADGE_DONE -> drawBadgePillCompose("DONE", s, color)

        StickerType.BRACKET_NOTE -> {
            val path = Path().apply {
                moveTo(s * 0.62f, s * 0.14f)
                quadraticTo(s * 0.44f, s * 0.14f, s * 0.44f, s * 0.30f)
                lineTo(s * 0.44f, s * 0.41f)
                quadraticTo(s * 0.44f, cy, s * 0.28f, cy)
                quadraticTo(s * 0.44f, cy, s * 0.44f, s * 0.59f)
                lineTo(s * 0.44f, s * 0.70f)
                quadraticTo(s * 0.44f, s * 0.86f, s * 0.62f, s * 0.86f)
            }
            drawPath(path, color = color, style = stroke)
            drawLine(color.copy(alpha = 0.7f), Offset(s * 0.60f, s * 0.38f), Offset(s * 0.84f, s * 0.38f), strokeWidth = sw * 0.75f, cap = StrokeCap.Round)
            drawLine(color.copy(alpha = 0.7f), Offset(s * 0.60f, s * 0.52f), Offset(s * 0.84f, s * 0.52f), strokeWidth = sw * 0.75f, cap = StrokeCap.Round)
            drawLine(color.copy(alpha = 0.7f), Offset(s * 0.60f, s * 0.66f), Offset(s * 0.78f, s * 0.66f), strokeWidth = sw * 0.75f, cap = StrokeCap.Round)
        }

        StickerType.PIN -> {
            drawCircle(color = softFill, radius = s * 0.22f, center = Offset(cx, s * 0.34f))
            drawCircle(color = color, radius = s * 0.22f, center = Offset(cx, s * 0.34f), style = stroke)
            drawCircle(color = color, radius = s * 0.06f, center = Offset(cx, s * 0.34f))
            drawLine(color, Offset(cx, s * 0.56f), Offset(cx, s * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
        }

        StickerType.TROPHY -> {
            val cup = Path().apply {
                moveTo(s * 0.30f, s * 0.20f)
                lineTo(s * 0.70f, s * 0.20f)
                lineTo(s * 0.64f, s * 0.50f)
                quadraticTo(cx, s * 0.62f, s * 0.36f, s * 0.50f)
                close()
            }
            drawPath(cup, color = softFill, style = Fill)
            drawPath(cup, color = color, style = stroke)
            drawLine(color, Offset(cx, s * 0.56f), Offset(cx, s * 0.76f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(s * 0.34f, s * 0.78f), Offset(s * 0.66f, s * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
            drawArc(
                color = color,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(s * 0.16f, s * 0.24f),
                size = Size(s * 0.16f, s * 0.20f),
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(s * 0.68f, s * 0.24f),
                size = Size(s * 0.16f, s * 0.20f),
                style = stroke
            )
        }

        StickerType.SPARK -> {
            val path = Path().apply {
                moveTo(cx, s * 0.12f)
                quadraticTo(cx, cy, s * 0.88f, cy)
                quadraticTo(cx, cy, cx, s * 0.88f)
                quadraticTo(cx, cy, s * 0.12f, cy)
                quadraticTo(cx, cy, cx, s * 0.12f)
                close()
            }
            drawPath(path, color = softFill, style = Fill)
            drawPath(path, color = color, style = stroke)
        }
    }
}

private fun DrawScope.drawBadgePillCompose(label: String, s: Float, color: Color) {
    val rectH = s * 0.44f
    val rectY = (s - rectH) * 0.5f
    val sw = (s * 0.06f).coerceAtLeast(1.6f)
    drawRoundRect(
        color = color.copy(alpha = 0.14f),
        topLeft = Offset(s * 0.08f, rectY),
        size = Size(s * 0.84f, rectH),
        cornerRadius = CornerRadius(rectH * 0.35f, rectH * 0.35f),
        style = Fill
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(s * 0.08f, rectY),
        size = Size(s * 0.84f, rectH),
        cornerRadius = CornerRadius(rectH * 0.35f, rectH * 0.35f),
        style = ComposeStroke(width = sw)
    )
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        )
        textSize = s * 0.22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
        letterSpacing = 0.06f
    }
    val baseline = s * 0.5f - (paint.descent() + paint.ascent()) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(label, s * 0.5f, baseline, paint)
}

private fun buildStarPathCompose(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val px = cx + (r * cos(angle)).toFloat()
        val py = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}

/**
 * Draws the matching minimalist vector sticker onto an Android [AndroidCanvas] for PDF/PNG export.
 */
fun AndroidCanvas.drawStickerAndroid(type: StickerType, size: Float, colorArgb: Int) {
    val s = size
    val sw = (s * 0.075f).coerceAtLeast(1.8f)
    val cx = s * 0.5f
    val cy = s * 0.5f

    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = AndroidPaint.Style.STROKE
        strokeWidth = sw
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        alpha = 40
        style = AndroidPaint.Style.FILL
    }
    val dotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = AndroidPaint.Style.FILL
    }

    when (type) {
        StickerType.CHECK -> {
            drawCircle(cx, cy, s * 0.42f, fillPaint)
            drawCircle(cx, cy, s * 0.42f, strokePaint)
            val p = AndroidPath().apply {
                moveTo(s * 0.30f, s * 0.52f)
                lineTo(s * 0.44f, s * 0.66f)
                lineTo(s * 0.72f, s * 0.36f)
            }
            drawPath(p, strokePaint)
        }

        StickerType.STAR -> {
            val p = AndroidPath()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) s * 0.42f else s * 0.19f
                val angle = (-90.0 + i * 36.0) * PI / 180.0
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
        }

        StickerType.HEART -> {
            val p = AndroidPath().apply {
                moveTo(cx, s * 0.80f)
                cubicTo(s * 0.12f, s * 0.58f, s * 0.12f, s * 0.24f, s * 0.36f, s * 0.24f)
                cubicTo(s * 0.45f, s * 0.24f, cx, s * 0.32f, cx, s * 0.38f)
                cubicTo(cx, s * 0.32f, s * 0.55f, s * 0.24f, s * 0.64f, s * 0.24f)
                cubicTo(s * 0.88f, s * 0.24f, s * 0.88f, s * 0.58f, cx, s * 0.80f)
                close()
            }
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
        }

        StickerType.IDEA -> {
            drawCircle(cx, s * 0.38f, s * 0.24f, fillPaint)
            drawCircle(cx, s * 0.38f, s * 0.24f, strokePaint)
            drawLine(s * 0.40f, s * 0.62f, s * 0.60f, s * 0.62f, strokePaint)
            drawLine(s * 0.42f, s * 0.72f, s * 0.58f, s * 0.72f, strokePaint)
            drawLine(s * 0.45f, s * 0.81f, s * 0.55f, s * 0.81f, strokePaint)
        }

        StickerType.WARNING -> {
            val p = AndroidPath().apply {
                moveTo(cx, s * 0.16f)
                lineTo(s * 0.86f, s * 0.82f)
                lineTo(s * 0.14f, s * 0.82f)
                close()
            }
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
            drawLine(cx, s * 0.38f, cx, s * 0.59f, strokePaint)
            drawCircle(cx, s * 0.71f, sw * 0.55f, dotPaint)
        }

        StickerType.QUESTION -> {
            drawCircle(cx, cy, s * 0.42f, fillPaint)
            drawCircle(cx, cy, s * 0.42f, strokePaint)
            val p = AndroidPath().apply {
                moveTo(s * 0.39f, s * 0.36f)
                cubicTo(s * 0.39f, s * 0.24f, s * 0.62f, s * 0.24f, s * 0.62f, s * 0.38f)
                cubicTo(s * 0.62f, s * 0.47f, cx, s * 0.49f, cx, s * 0.59f)
            }
            drawPath(p, strokePaint)
            drawCircle(cx, s * 0.71f, sw * 0.55f, dotPaint)
        }

        StickerType.FLAG -> {
            drawLine(s * 0.28f, s * 0.16f, s * 0.28f, s * 0.86f, strokePaint)
            val p = AndroidPath().apply {
                moveTo(s * 0.28f, s * 0.20f)
                lineTo(s * 0.80f, s * 0.33f)
                lineTo(s * 0.28f, s * 0.50f)
                close()
            }
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
        }

        StickerType.BOOKMARK_RIBBON -> {
            val p = AndroidPath().apply {
                moveTo(s * 0.28f, s * 0.16f)
                lineTo(s * 0.72f, s * 0.16f)
                lineTo(s * 0.72f, s * 0.84f)
                lineTo(cx, s * 0.66f)
                lineTo(s * 0.28f, s * 0.84f)
                close()
            }
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
        }

        StickerType.ARROW_RIGHT -> {
            drawLine(s * 0.14f, cy, s * 0.82f, cy, strokePaint)
            val p = AndroidPath().apply {
                moveTo(s * 0.56f, s * 0.26f)
                lineTo(s * 0.84f, cy)
                lineTo(s * 0.56f, s * 0.74f)
            }
            drawPath(p, strokePaint)
        }

        StickerType.ARROW_CURVED -> {
            val p = AndroidPath().apply {
                moveTo(s * 0.18f, s * 0.76f)
                quadTo(s * 0.24f, s * 0.26f, s * 0.80f, s * 0.34f)
            }
            drawPath(p, strokePaint)
            val h = AndroidPath().apply {
                moveTo(s * 0.62f, s * 0.18f)
                lineTo(s * 0.82f, s * 0.34f)
                lineTo(s * 0.60f, s * 0.50f)
            }
            drawPath(h, strokePaint)
        }

        StickerType.BADGE_IMPORTANT -> drawBadgePillAndroid("IMP", s, colorArgb)
        StickerType.BADGE_EXAM -> drawBadgePillAndroid("EXAM", s, colorArgb)
        StickerType.BADGE_REVIEW -> drawBadgePillAndroid("REV", s, colorArgb)
        StickerType.BADGE_DONE -> drawBadgePillAndroid("DONE", s, colorArgb)

        StickerType.BRACKET_NOTE -> {
            val p = AndroidPath().apply {
                moveTo(s * 0.62f, s * 0.14f)
                quadTo(s * 0.44f, s * 0.14f, s * 0.44f, s * 0.30f)
                lineTo(s * 0.44f, s * 0.41f)
                quadTo(s * 0.44f, cy, s * 0.28f, cy)
                quadTo(s * 0.44f, cy, s * 0.44f, s * 0.59f)
                lineTo(s * 0.44f, s * 0.70f)
                quadTo(s * 0.44f, s * 0.86f, s * 0.62f, s * 0.86f)
            }
            drawPath(p, strokePaint)
            drawLine(s * 0.60f, s * 0.38f, s * 0.84f, s * 0.38f, strokePaint)
            drawLine(s * 0.60f, s * 0.52f, s * 0.84f, s * 0.52f, strokePaint)
            drawLine(s * 0.60f, s * 0.66f, s * 0.78f, s * 0.66f, strokePaint)
        }

        StickerType.PIN -> {
            drawCircle(cx, s * 0.34f, s * 0.22f, fillPaint)
            drawCircle(cx, s * 0.34f, s * 0.22f, strokePaint)
            drawCircle(cx, s * 0.34f, s * 0.06f, dotPaint)
            drawLine(cx, s * 0.56f, cx, s * 0.86f, strokePaint)
        }

        StickerType.TROPHY -> {
            val p = AndroidPath().apply {
                moveTo(s * 0.30f, s * 0.20f)
                lineTo(s * 0.70f, s * 0.20f)
                lineTo(s * 0.64f, s * 0.50f)
                quadTo(cx, s * 0.62f, s * 0.36f, s * 0.50f)
                close()
            }
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
            drawLine(cx, s * 0.56f, cx, s * 0.76f, strokePaint)
            drawLine(s * 0.34f, s * 0.78f, s * 0.66f, s * 0.78f, strokePaint)
        }

        StickerType.SPARK -> {
            val p = AndroidPath().apply {
                moveTo(cx, s * 0.12f)
                quadTo(cx, cy, s * 0.88f, cy)
                quadTo(cx, cy, cx, s * 0.88f)
                quadTo(cx, cy, s * 0.12f, cy)
                quadTo(cx, cy, cx, s * 0.12f)
                close()
            }
            drawPath(p, fillPaint)
            drawPath(p, strokePaint)
        }
    }
}

private fun AndroidCanvas.drawBadgePillAndroid(label: String, s: Float, colorArgb: Int) {
    val rectH = s * 0.44f
    val rectY = (s - rectH) * 0.5f
    val rect = RectF(s * 0.08f, rectY, s * 0.92f, rectY + rectH)
    val radius = rectH * 0.35f
    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        alpha = 36
        style = AndroidPaint.Style.FILL
    }
    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = AndroidPaint.Style.STROKE
        strokeWidth = (s * 0.06f).coerceAtLeast(1.6f)
    }
    val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        textSize = s * 0.22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
        letterSpacing = 0.06f
    }
    drawRoundRect(rect, radius, radius, fillPaint)
    drawRoundRect(rect, radius, radius, strokePaint)
    val baseline = s * 0.5f - (textPaint.descent() + textPaint.ascent()) * 0.5f
    drawText(label, s * 0.5f, baseline, textPaint)
}
