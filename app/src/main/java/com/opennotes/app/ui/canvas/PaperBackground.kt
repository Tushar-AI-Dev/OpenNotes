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
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.graphics.nativeCanvas
import com.opennotes.app.model.PaperColor
import com.opennotes.app.model.PaperTemplate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Draws a procedural vector paper background and template onto a Compose [DrawScope].
 * Covers all 15 [PaperTemplate] layouts with crisp, minimal stationery lines.
 */
fun DrawScope.drawPaperTemplate(
    template: PaperTemplate,
    paperColor: PaperColor,
    width: Float,
    height: Float
) {
    val bgColor = Color(paperColor.backgroundColorArgb.toInt())
    val lineColor = Color(paperColor.lineColorArgb.toInt())
    val accentColor = Color(paperColor.accentLineColorArgb.toInt())
    val labelArgb = if (paperColor.isDark) 0xFF9AA2B1.toInt() else 0xFF7B7973.toInt()

    drawRect(
        color = bgColor,
        topLeft = Offset.Zero,
        size = Size(width, height)
    )

    val unit = width / PAGE_WIDTH
    when (template) {
        PaperTemplate.BLANK -> Unit

        PaperTemplate.LINED -> drawLinedCompose(width, height, 42f * unit, 110f * unit, 112f * unit, lineColor, accentColor, unit)

        PaperTemplate.WIDE_LINED -> drawLinedCompose(width, height, 60f * unit, 120f * unit, 112f * unit, lineColor, accentColor, unit)

        PaperTemplate.GRID -> {
            val step = 40f * unit
            val strokeW = (1.3f * unit).coerceAtLeast(0.75f)
            val majorStrokeW = (2.0f * unit).coerceAtLeast(1.1f)
            val majorColor = lineColor.copy(alpha = (lineColor.alpha * 1.1f).coerceAtMost(1f))
            var x = step
            var col = 1
            while (x < width) {
                val isMajor = col % 5 == 0
                drawLine(
                    color = if (isMajor) majorColor else lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = if (isMajor) majorStrokeW else strokeW
                )
                x += step
                col++
            }
            var y = step
            var row = 1
            while (y < height) {
                val isMajor = row % 5 == 0
                drawLine(
                    color = if (isMajor) majorColor else lineColor,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = if (isMajor) majorStrokeW else strokeW
                )
                y += step
                row++
            }
        }

        PaperTemplate.DOT_GRID -> {
            val step = 40f * unit
            val radius = (2.6f * unit).coerceAtLeast(1.2f)
            var y = step
            while (y < height - step * 0.2f) {
                var x = step
                while (x < width - step * 0.2f) {
                    drawCircle(color = lineColor, radius = radius, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }

        PaperTemplate.CORNELL -> {
            val headerY = height * 0.105f
            val footerY = height * 0.835f
            val cueX = width * 0.285f
            val lineStep = 42f * unit
            val bodyStroke = (1.3f * unit).coerceAtLeast(0.75f)
            val dividerStroke = (2.4f * unit).coerceAtLeast(1.2f)

            var y = headerY + lineStep
            while (y < footerY - 8f * unit) {
                drawLine(lineColor, Offset(cueX + 18f * unit, y), Offset(width - 28f * unit, y), strokeWidth = bodyStroke)
                y += lineStep
            }
            var sy = footerY + lineStep
            while (sy < height - 28f * unit) {
                drawLine(lineColor, Offset(32f * unit, sy), Offset(width - 28f * unit, sy), strokeWidth = bodyStroke)
                sy += lineStep
            }
            drawLine(accentColor, Offset(0f, headerY), Offset(width, headerY), strokeWidth = dividerStroke)
            drawLine(accentColor, Offset(0f, footerY), Offset(width, footerY), strokeWidth = dividerStroke)
            drawLine(accentColor, Offset(cueX, headerY), Offset(cueX, footerY), strokeWidth = dividerStroke)
            drawLine(lineColor, Offset(32f * unit, headerY * 0.68f), Offset(width * 0.68f, headerY * 0.68f), strokeWidth = bodyStroke)
            drawLine(lineColor, Offset(width * 0.72f, headerY * 0.68f), Offset(width - 32f * unit, headerY * 0.68f), strokeWidth = bodyStroke)
        }

        PaperTemplate.MUSIC_STAFF -> {
            val marginX = 64f * unit
            val staffLineSpacing = 14f * unit
            val staffGap = 76f * unit
            val staffHeight = staffLineSpacing * 4f
            val strokeW = (1.6f * unit).coerceAtLeast(0.85f)
            val barStrokeW = (2.0f * unit).coerceAtLeast(1.0f)

            var topY = 96f * unit
            while (topY + staffHeight < height - 56f * unit) {
                for (i in 0 until 5) {
                    val y = topY + i * staffLineSpacing
                    drawLine(lineColor, Offset(marginX, y), Offset(width - marginX, y), strokeWidth = strokeW)
                }
                drawLine(accentColor.copy(alpha = 0.65f), Offset(marginX, topY), Offset(marginX, topY + staffHeight), strokeWidth = barStrokeW)
                drawLine(accentColor.copy(alpha = 0.65f), Offset(width - marginX, topY), Offset(width - marginX, topY + staffHeight), strokeWidth = barStrokeW)
                topY += staffHeight + staffGap
            }
        }

        PaperTemplate.ISOMETRIC -> {
            val step = 52f * unit
            val dx = step
            val dy = step * sqrt(3f) / 2f
            val strokeW = (1.25f * unit).coerceAtLeast(0.7f)

            var y = 0f
            while (y <= height) {
                drawLine(lineColor, Offset(0f, y), Offset(width, y), strokeWidth = strokeW)
                y += dy
            }
            val slope = sqrt(3f)
            val maxIntercept = width + height / slope
            var startX = -height / slope
            while (startX <= maxIntercept) {
                drawLine(lineColor, Offset(startX, 0f), Offset(startX + height / slope, height), strokeWidth = strokeW)
                drawLine(lineColor, Offset(startX, 0f), Offset(startX - height / slope, height), strokeWidth = strokeW)
                startX += dx
            }
        }

        PaperTemplate.HEX -> {
            val r = 34f * unit
            val hexW = sqrt(3f) * r
            val vertStep = 1.5f * r
            val strokeW = (1.35f * unit).coerceAtLeast(0.75f)
            val path = Path()
            var row = 0
            var cy = r
            while (cy - r <= height) {
                val xOffset = if (row % 2 == 1) hexW / 2f else 0f
                var cx = xOffset + hexW / 2f
                while (cx - hexW <= width) {
                    for (i in 0 until 6) {
                        val angleRad = Math.toRadians((60.0 * i) - 30.0)
                        val px = cx + (r * cos(angleRad)).toFloat()
                        val py = cy + (r * sin(angleRad)).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    cx += hexW
                }
                cy += vertStep
                row++
            }
            drawPath(path, lineColor, style = ComposeStroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        PaperTemplate.DAILY_PLANNER -> {
            drawContext.canvas.nativeCanvas.drawDailyPlanner(width, height, unit, lineColor.toArgbInt(), accentColor.toArgbInt(), labelArgb)
        }

        PaperTemplate.WEEKLY_PLANNER -> {
            drawContext.canvas.nativeCanvas.drawWeeklyPlanner(width, height, unit, lineColor.toArgbInt(), accentColor.toArgbInt(), labelArgb)
        }

        PaperTemplate.MONTHLY_CALENDAR -> {
            drawContext.canvas.nativeCanvas.drawMonthlyCalendar(width, height, unit, lineColor.toArgbInt(), accentColor.toArgbInt(), labelArgb)
        }

        PaperTemplate.TODO_LIST -> {
            drawContext.canvas.nativeCanvas.drawTodoList(width, height, unit, lineColor.toArgbInt(), accentColor.toArgbInt(), labelArgb)
        }

        PaperTemplate.TWO_COLUMN -> {
            drawContext.canvas.nativeCanvas.drawTwoColumn(width, height, unit, lineColor.toArgbInt(), accentColor.toArgbInt(), labelArgb)
        }

        PaperTemplate.STORYBOARD -> {
            drawContext.canvas.nativeCanvas.drawStoryboard(width, height, unit, lineColor.toArgbInt(), accentColor.toArgbInt(), labelArgb)
        }
    }
}

private fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255f).toInt(),
    (red * 255f).toInt(),
    (green * 255f).toInt(),
    (blue * 255f).toInt()
)

private fun DrawScope.drawLinedCompose(
    width: Float,
    height: Float,
    lineSpacing: Float,
    topMargin: Float,
    leftMargin: Float,
    lineColor: Color,
    accentColor: Color,
    unit: Float
) {
    val strokeW = (1.5f * unit).coerceAtLeast(0.8f)
    var y = topMargin
    while (y < height - 48f * unit) {
        drawLine(lineColor, Offset(0f, y), Offset(width, y), strokeWidth = strokeW)
        y += lineSpacing
    }
    drawLine(accentColor.copy(alpha = 0.8f), Offset(leftMargin, 0f), Offset(leftMargin, height), strokeWidth = (2.0f * unit).coerceAtLeast(1.0f))
}

/**
 * Draws the matching procedural paper template onto an Android [AndroidCanvas] for PDF/PNG export.
 */
fun AndroidCanvas.drawPaperTemplateAndroid(
    template: PaperTemplate,
    paperColor: PaperColor,
    width: Float,
    height: Float
) {
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = paperColor.backgroundColorArgb.toInt()
        style = AndroidPaint.Style.FILL
    }
    drawRect(0f, 0f, width, height, bgPaint)

    val unit = width / PAGE_WIDTH
    val lineColorArgb = paperColor.lineColorArgb.toInt()
    val accentColorArgb = paperColor.accentLineColorArgb.toInt()
    val labelArgb = if (paperColor.isDark) 0xFF9AA2B1.toInt() else 0xFF7B7973.toInt()

    val linePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = lineColorArgb
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        strokeWidth = (1.4f * unit).coerceAtLeast(0.8f)
    }
    val accentPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = accentColorArgb
        style = AndroidPaint.Style.STROKE
        strokeWidth = (2.2f * unit).coerceAtLeast(1.1f)
    }

    when (template) {
        PaperTemplate.BLANK -> Unit

        PaperTemplate.LINED -> drawLinedAndroid(width, height, 42f * unit, 110f * unit, 112f * unit, linePaint, accentPaint)

        PaperTemplate.WIDE_LINED -> drawLinedAndroid(width, height, 60f * unit, 120f * unit, 112f * unit, linePaint, accentPaint)

        PaperTemplate.GRID -> {
            val step = 40f * unit
            val baseW = (1.3f * unit).coerceAtLeast(0.75f)
            val majorW = (2.0f * unit).coerceAtLeast(1.1f)
            var x = step
            var col = 1
            while (x < width) {
                linePaint.strokeWidth = if (col % 5 == 0) majorW else baseW
                drawLine(x, 0f, x, height, linePaint)
                x += step
                col++
            }
            var y = step
            var row = 1
            while (y < height) {
                linePaint.strokeWidth = if (row % 5 == 0) majorW else baseW
                drawLine(0f, y, width, y, linePaint)
                y += step
                row++
            }
        }

        PaperTemplate.DOT_GRID -> {
            val dotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = lineColorArgb
                style = AndroidPaint.Style.FILL
            }
            val step = 40f * unit
            val radius = (2.6f * unit).coerceAtLeast(1.2f)
            var y = step
            while (y < height - step * 0.2f) {
                var x = step
                while (x < width - step * 0.2f) {
                    drawCircle(x, y, radius, dotPaint)
                    x += step
                }
                y += step
            }
        }

        PaperTemplate.CORNELL -> {
            val headerY = height * 0.105f
            val footerY = height * 0.835f
            val cueX = width * 0.285f
            val lineStep = 42f * unit
            linePaint.strokeWidth = (1.3f * unit).coerceAtLeast(0.75f)

            var y = headerY + lineStep
            while (y < footerY - 8f * unit) {
                drawLine(cueX + 18f * unit, y, width - 28f * unit, y, linePaint)
                y += lineStep
            }
            var sy = footerY + lineStep
            while (sy < height - 28f * unit) {
                drawLine(32f * unit, sy, width - 28f * unit, sy, linePaint)
                sy += lineStep
            }
            drawLine(0f, headerY, width, headerY, accentPaint)
            drawLine(0f, footerY, width, footerY, accentPaint)
            drawLine(cueX, headerY, cueX, footerY, accentPaint)
            drawLine(32f * unit, headerY * 0.68f, width * 0.68f, headerY * 0.68f, linePaint)
            drawLine(width * 0.72f, headerY * 0.68f, width - 32f * unit, headerY * 0.68f, linePaint)
        }

        PaperTemplate.MUSIC_STAFF -> {
            val marginX = 64f * unit
            val staffLineSpacing = 14f * unit
            val staffGap = 76f * unit
            val staffHeight = staffLineSpacing * 4f
            linePaint.strokeWidth = (1.6f * unit).coerceAtLeast(0.85f)
            accentPaint.alpha = 166
            accentPaint.strokeWidth = (2.0f * unit).coerceAtLeast(1.0f)

            var topY = 96f * unit
            while (topY + staffHeight < height - 56f * unit) {
                for (i in 0 until 5) {
                    val y = topY + i * staffLineSpacing
                    drawLine(marginX, y, width - marginX, y, linePaint)
                }
                drawLine(marginX, topY, marginX, topY + staffHeight, accentPaint)
                drawLine(width - marginX, topY, width - marginX, topY + staffHeight, accentPaint)
                topY += staffHeight + staffGap
            }
        }

        PaperTemplate.ISOMETRIC -> {
            val step = 52f * unit
            val dx = step
            val dy = step * sqrt(3f) / 2f
            linePaint.strokeWidth = (1.25f * unit).coerceAtLeast(0.7f)

            var y = 0f
            while (y <= height) {
                drawLine(0f, y, width, y, linePaint)
                y += dy
            }
            val slope = sqrt(3f)
            val maxIntercept = width + height / slope
            var startX = -height / slope
            while (startX <= maxIntercept) {
                drawLine(startX, 0f, startX + height / slope, height, linePaint)
                drawLine(startX, 0f, startX - height / slope, height, linePaint)
                startX += dx
            }
        }

        PaperTemplate.HEX -> {
            val r = 34f * unit
            val hexW = sqrt(3f) * r
            val vertStep = 1.5f * r
            linePaint.strokeWidth = (1.35f * unit).coerceAtLeast(0.75f)
            val path = AndroidPath()
            var row = 0
            var cy = r
            while (cy - r <= height) {
                val xOffset = if (row % 2 == 1) hexW / 2f else 0f
                var cx = xOffset + hexW / 2f
                while (cx - hexW <= width) {
                    for (i in 0 until 6) {
                        val angleRad = Math.toRadians((60.0 * i) - 30.0)
                        val px = cx + (r * cos(angleRad)).toFloat()
                        val py = cy + (r * sin(angleRad)).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    cx += hexW
                }
                cy += vertStep
                row++
            }
            drawPath(path, linePaint)
        }

        PaperTemplate.DAILY_PLANNER -> drawDailyPlanner(width, height, unit, lineColorArgb, accentColorArgb, labelArgb)
        PaperTemplate.WEEKLY_PLANNER -> drawWeeklyPlanner(width, height, unit, lineColorArgb, accentColorArgb, labelArgb)
        PaperTemplate.MONTHLY_CALENDAR -> drawMonthlyCalendar(width, height, unit, lineColorArgb, accentColorArgb, labelArgb)
        PaperTemplate.TODO_LIST -> drawTodoList(width, height, unit, lineColorArgb, accentColorArgb, labelArgb)
        PaperTemplate.TWO_COLUMN -> drawTwoColumn(width, height, unit, lineColorArgb, accentColorArgb, labelArgb)
        PaperTemplate.STORYBOARD -> drawStoryboard(width, height, unit, lineColorArgb, accentColorArgb, labelArgb)
    }
}

private fun AndroidCanvas.drawLinedAndroid(
    width: Float,
    height: Float,
    lineSpacing: Float,
    topMargin: Float,
    leftMargin: Float,
    linePaint: AndroidPaint,
    accentPaint: AndroidPaint
) {
    var y = topMargin
    while (y < height - 48f * (width / PAGE_WIDTH)) {
        drawLine(0f, y, width, y, linePaint)
        y += lineSpacing
    }
    accentPaint.alpha = 204
    drawLine(leftMargin, 0f, leftMargin, height, accentPaint)
}

private fun makeLinePaint(colorArgb: Int, strokeW: Float) = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    color = colorArgb
    style = AndroidPaint.Style.STROKE
    strokeWidth = strokeW.coerceAtLeast(0.8f)
    strokeCap = AndroidPaint.Cap.ROUND
}

private fun makeLabelPaint(colorArgb: Int, textSizePx: Float, bold: Boolean = true) = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    color = colorArgb
    textSize = textSizePx
    typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    letterSpacing = 0.08f
}

private fun AndroidCanvas.drawDailyPlanner(width: Float, height: Float, unit: Float, lineArgb: Int, accentArgb: Int, labelArgb: Int) {
    val pad = 56f * unit
    val linePaint = makeLinePaint(lineArgb, 1.4f * unit)
    val accentPaint = makeLinePaint(accentArgb, 2.2f * unit)
    val titlePaint = makeLabelPaint(labelArgb, 24f * unit, true)
    val smallPaint = makeLabelPaint(labelArgb, 15f * unit, false)

    // Header
    drawText("DAILY PLANNER", pad, 76f * unit, titlePaint)
    drawText("DATE", width - 320f * unit, 76f * unit, smallPaint)
    drawLine(width - 260f * unit, 80f * unit, width - pad, 80f * unit, linePaint)
    drawLine(pad, 108f * unit, width - pad, 108f * unit, accentPaint)

    // Left column: 6am - 10pm schedule
    val splitX = width * 0.54f
    drawText("SCHEDULE", pad, 148f * unit, smallPaint)
    val rowStart = 172f * unit
    val rowCount = 17
    val rowH = (height - rowStart - 64f * unit) / rowCount
    for (i in 0 until rowCount) {
        val hour24 = 6 + i
        val label = when {
            hour24 < 12 -> "${hour24} AM"
            hour24 == 12 -> "12 PM"
            else -> "${hour24 - 12} PM"
        }
        val y = rowStart + i * rowH
        drawText(label, pad, y + rowH * 0.62f, smallPaint)
        drawLine(pad + 68f * unit, y + rowH, splitX - 24f * unit, y + rowH, linePaint)
    }

    // Right column: Top Priorities, Notes, Meals/Water
    val rx = splitX + 16f * unit
    val rw = width - pad - rx
    val r = 12f * unit

    // Top Priorities
    val pTop = 148f * unit
    val pH = 290f * unit
    drawRoundRect(RectF(rx, pTop, rx + rw, pTop + pH), r, r, linePaint)
    drawText("TOP PRIORITIES", rx + 18f * unit, pTop + 34f * unit, smallPaint)
    for (i in 1..4) {
        val ly = pTop + 38f * unit + i * 56f * unit
        drawRoundRect(RectF(rx + 20f * unit, ly - 18f * unit, rx + 42f * unit, ly + 4f * unit), 4f * unit, 4f * unit, linePaint)
        drawLine(rx + 56f * unit, ly + 4f * unit, rx + rw - 20f * unit, ly + 4f * unit, linePaint)
    }

    // Notes box
    val nTop = pTop + pH + 34f * unit
    val nH = 560f * unit
    drawRoundRect(RectF(rx, nTop, rx + rw, nTop + nH), r, r, linePaint)
    drawText("NOTES", rx + 18f * unit, nTop + 34f * unit, smallPaint)
    var ny = nTop + 82f * unit
    while (ny < nTop + nH - 22f * unit) {
        drawLine(rx + 18f * unit, ny, rx + rw - 18f * unit, ny, linePaint)
        ny += 44f * unit
    }

    // Meals & Gratitude
    val mTop = nTop + nH + 34f * unit
    val mH = height - 64f * unit - mTop
    drawRoundRect(RectF(rx, mTop, rx + rw, mTop + mH), r, r, linePaint)
    drawText("MEALS & CHECK-IN", rx + 18f * unit, mTop + 34f * unit, smallPaint)
    var my = mTop + 82f * unit
    while (my < mTop + mH - 22f * unit) {
        drawLine(rx + 18f * unit, my, rx + rw - 18f * unit, my, linePaint)
        my += 52f * unit
    }
}

private fun AndroidCanvas.drawWeeklyPlanner(width: Float, height: Float, unit: Float, lineArgb: Int, accentArgb: Int, labelArgb: Int) {
    val pad = 52f * unit
    val gap = 22f * unit
    val linePaint = makeLinePaint(lineArgb, 1.4f * unit)
    val accentPaint = makeLinePaint(accentArgb, 2.2f * unit)
    val titlePaint = makeLabelPaint(labelArgb, 24f * unit, true)
    val smallPaint = makeLabelPaint(labelArgb, 15f * unit, true)

    drawText("WEEKLY PLANNER", pad, 76f * unit, titlePaint)
    drawText("WEEK OF", width - 360f * unit, 76f * unit, smallPaint)
    drawLine(width - 260f * unit, 80f * unit, width - pad, 80f * unit, linePaint)
    drawLine(pad, 108f * unit, width - pad, 108f * unit, accentPaint)

    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY", "WEEKLY GOALS")
    val cols = 2
    val rows = 4
    val cardW = (width - pad * 2f - gap * (cols - 1)) / cols
    val topY = 140f * unit
    val cardH = (height - topY - pad - gap * (rows - 1)) / rows
    val r = 12f * unit

    for (idx in days.indices) {
        val col = idx % cols
        val row = idx / cols
        val x = pad + col * (cardW + gap)
        val y = topY + row * (cardH + gap)
        val isGoals = idx == 7
        drawRoundRect(RectF(x, y, x + cardW, y + cardH), r, r, if (isGoals) accentPaint else linePaint)
        drawText(days[idx], x + 20f * unit, y + 36f * unit, smallPaint)
        drawLine(x + 18f * unit, y + 52f * unit, x + cardW - 18f * unit, y + 52f * unit, linePaint)
        var ly = y + 98f * unit
        while (ly < y + cardH - 18f * unit) {
            drawLine(x + 18f * unit, ly, x + cardW - 18f * unit, ly, linePaint)
            ly += 44f * unit
        }
    }
}

private fun AndroidCanvas.drawMonthlyCalendar(width: Float, height: Float, unit: Float, lineArgb: Int, accentArgb: Int, labelArgb: Int) {
    val pad = 52f * unit
    val linePaint = makeLinePaint(lineArgb, 1.4f * unit)
    val accentPaint = makeLinePaint(accentArgb, 2.2f * unit)
    val titlePaint = makeLabelPaint(labelArgb, 26f * unit, true)
    val dayPaint = makeLabelPaint(labelArgb, 15f * unit, true).apply { textAlign = AndroidPaint.Align.CENTER }

    drawText("MONTH", pad, 82f * unit, titlePaint)
    drawLine(pad + 130f * unit, 86f * unit, width * 0.56f, 86f * unit, linePaint)
    drawText("YEAR", width * 0.66f, 82f * unit, titlePaint)
    drawLine(width * 0.76f, 86f * unit, width - pad, 86f * unit, linePaint)
    drawLine(pad, 118f * unit, width - pad, 118f * unit, accentPaint)

    val gridTop = 176f * unit
    val notesHeight = 220f * unit
    val gridBottom = height - pad - notesHeight - 28f * unit
    val cols = 7
    val rows = 6
    val cellW = (width - pad * 2f) / cols
    val cellH = (gridBottom - gridTop) / rows

    val headers = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
    for (c in 0 until cols) {
        drawText(headers[c], pad + c * cellW + cellW * 0.5f, gridTop - 18f * unit, dayPaint)
    }

    drawRect(pad, gridTop, width - pad, gridBottom, linePaint)
    for (c in 1 until cols) {
        val x = pad + c * cellW
        drawLine(x, gridTop, x, gridBottom, linePaint)
    }
    for (r in 1 until rows) {
        val y = gridTop + r * cellH
        drawLine(pad, y, width - pad, y, linePaint)
    }

    // Notes strip at bottom
    val nTop = gridBottom + 28f * unit
    val r = 12f * unit
    drawRoundRect(RectF(pad, nTop, width - pad, height - pad), r, r, linePaint)
    val leftLabel = makeLabelPaint(labelArgb, 15f * unit, true)
    drawText("NOTES & REMINDERS", pad + 20f * unit, nTop + 34f * unit, leftLabel)
    var ny = nTop + 80f * unit
    while (ny < height - pad - 18f * unit) {
        drawLine(pad + 20f * unit, ny, width - pad - 20f * unit, ny, linePaint)
        ny += 44f * unit
    }
}

private fun AndroidCanvas.drawTodoList(width: Float, height: Float, unit: Float, lineArgb: Int, accentArgb: Int, labelArgb: Int) {
    val pad = 64f * unit
    val linePaint = makeLinePaint(lineArgb, 1.5f * unit)
    val accentPaint = makeLinePaint(accentArgb, 2.2f * unit)
    val titlePaint = makeLabelPaint(labelArgb, 26f * unit, true)
    val smallPaint = makeLabelPaint(labelArgb, 15f * unit, false)

    drawText("CHECKLIST", pad, 86f * unit, titlePaint)
    drawText("PROGRESS", width - 290f * unit, 86f * unit, smallPaint)
    // Mini progress bar outline
    drawRoundRect(RectF(width - 180f * unit, 70f * unit, width - pad, 90f * unit), 10f * unit, 10f * unit, linePaint)
    drawLine(pad, 118f * unit, width - pad, 118f * unit, accentPaint)

    val rowStep = 58f * unit
    val boxSize = 26f * unit
    var y = 176f * unit
    while (y < height - pad) {
        drawRoundRect(RectF(pad, y - boxSize + 6f * unit, pad + boxSize, y + 6f * unit), 6f * unit, 6f * unit, linePaint)
        drawLine(pad + boxSize + 24f * unit, y + 6f * unit, width - pad, y + 6f * unit, linePaint)
        y += rowStep
    }
}

private fun AndroidCanvas.drawTwoColumn(width: Float, height: Float, unit: Float, lineArgb: Int, accentArgb: Int, labelArgb: Int) {
    val pad = 56f * unit
    val centerX = width * 0.5f
    val colGap = 40f * unit
    val linePaint = makeLinePaint(lineArgb, 1.4f * unit)
    val accentPaint = makeLinePaint(accentArgb, 2.0f * unit)
    val smallPaint = makeLabelPaint(labelArgb, 16f * unit, true)

    drawText("COLUMN A", pad, 82f * unit, smallPaint)
    drawText("COLUMN B", centerX + colGap * 0.5f, 82f * unit, smallPaint)
    drawLine(pad, 108f * unit, width - pad, 108f * unit, accentPaint)
    drawLine(centerX, 108f * unit, centerX, height - pad, accentPaint)

    var y = 152f * unit
    while (y < height - pad) {
        drawLine(pad, y, centerX - colGap * 0.5f, y, linePaint)
        drawLine(centerX + colGap * 0.5f, y, width - pad, y, linePaint)
        y += 44f * unit
    }
}

private fun AndroidCanvas.drawStoryboard(width: Float, height: Float, unit: Float, lineArgb: Int, accentArgb: Int, labelArgb: Int) {
    val pad = 56f * unit
    val gapX = 36f * unit
    val gapY = 44f * unit
    val linePaint = makeLinePaint(lineArgb, 1.6f * unit)
    val accentPaint = makeLinePaint(accentArgb, 2.2f * unit)
    val titlePaint = makeLabelPaint(labelArgb, 24f * unit, true)
    val smallPaint = makeLabelPaint(labelArgb, 14f * unit, true)

    drawText("STORYBOARD", pad, 76f * unit, titlePaint)
    drawLine(pad, 106f * unit, width - pad, 106f * unit, accentPaint)

    val cols = 2
    val rows = 3
    val panelW = (width - pad * 2f - gapX) / cols
    val frameH = panelW * 9f / 16f
    val captionLines = 3
    val captionStep = 36f * unit
    val startY = 148f * unit
    val rowBlockH = (height - startY - pad - gapY * (rows - 1)) / rows
    val effectiveFrameH = minOf(frameH, rowBlockH - captionLines * captionStep - 30f * unit)
    val r = 10f * unit

    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val num = row * cols + col + 1
            val x = pad + col * (panelW + gapX)
            val y = startY + row * (rowBlockH + gapY)
            drawText("SCENE 0$num", x, y + 14f * unit, smallPaint)
            val frameTop = y + 26f * unit
            drawRoundRect(RectF(x, frameTop, x + panelW, frameTop + effectiveFrameH), r, r, linePaint)
            for (li in 1..captionLines) {
                val ly = frameTop + effectiveFrameH + li * captionStep
                drawLine(x, ly, x + panelW, ly, linePaint)
            }
        }
    }
}
