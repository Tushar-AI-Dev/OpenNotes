package com.opennotes.app.engine

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.opennotes.app.model.ImageElement
import com.opennotes.app.model.Layer
import com.opennotes.app.model.NotePage
import com.opennotes.app.model.Notebook
import com.opennotes.app.model.PageLink
import com.opennotes.app.model.PaperColor
import com.opennotes.app.model.PaperTemplate
import com.opennotes.app.model.ShapeElement
import com.opennotes.app.model.ShapeType
import com.opennotes.app.model.StickerElement
import com.opennotes.app.model.StickerType
import com.opennotes.app.model.StickyNote
import com.opennotes.app.model.Stroke
import com.opennotes.app.model.TapeElement
import com.opennotes.app.model.TextElement
import com.opennotes.app.model.ToolType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Self-contained renderer and exporter for note pages (PNG, OCR bitmap),
 * notebooks (multi-page PDF and structured Markdown), image import copying,
 * and FileProvider sharing.
 */
class ExportEngine(private val context: Context) {

    private val exportDir: File
        get() = File(context.cacheDir, EXPORT_SUBDIR).apply { if (!exists()) mkdirs() }

    private val imagesDir: File
        get() = File(context.filesDir, IMAGES_SUBDIR).apply { if (!exists()) mkdirs() }

    /**
     * Renders a single [NotePage] to a PNG file under `cacheDir/exports/`.
     */
    fun exportPageToPng(
        page: NotePage,
        pdfBackground: Bitmap? = null,
        width: Int = 1200,
        height: Int = 1600,
        fileName: String = "page_${System.currentTimeMillis()}.png"
    ): File? {
        if (width <= 0 || height <= 0) return null
        val safeName = sanitizeFileName(fileName, ".png")
        val outFile = File(exportDir, safeName)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        return try {
            val canvas = Canvas(bitmap)
            renderPageToCanvas(
                canvas = canvas,
                page = page,
                pdfBackground = pdfBackground,
                width = width.toFloat(),
                height = height.toFloat(),
                includeTapes = true
            )
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export page to PNG: $safeName", e)
            if (outFile.exists()) outFile.delete()
            null
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Renders a clean [Bitmap] of [page] suitable for on-device OCR.
     * Unrevealed recall tapes are omitted so underlying ink/text can be recognized.
     */
    fun renderPageBitmapForOcr(
        page: NotePage,
        pdfBackground: Bitmap? = null,
        width: Int = 1200,
        height: Int = 1600
    ): Bitmap {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        renderPageToCanvas(
            canvas = canvas,
            page = page,
            pdfBackground = pdfBackground,
            width = safeW.toFloat(),
            height = safeH.toFloat(),
            includeTapes = false
        )
        return bitmap
    }

    /**
     * Renders every page of [notebook] into a multi-page PDF saved under `cacheDir/exports/`.
     */
    fun exportNotebookToPdf(
        notebook: Notebook,
        pdfEngine: PdfEngine? = null,
        pageWidth: Int = 1200,
        pageHeight: Int = 1600,
        fileName: String? = null
    ): File? {
        if (pageWidth <= 0 || pageHeight <= 0 || notebook.pages.isEmpty()) return null
        val rawName = fileName ?: "${notebook.title.ifBlank { "notebook" }}_${System.currentTimeMillis()}.pdf"
        val safeName = sanitizeFileName(rawName, ".pdf")
        val outFile = File(exportDir, safeName)
        val document = PdfDocument()

        return try {
            notebook.pages.sortedBy { it.index }.forEachIndexed { idx, page ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create()
                val docPage = document.startPage(pageInfo)

                var pdfBg: Bitmap? = null
                try {
                    val pdfPath = notebook.pdfFilePath
                    val pdfIdx = page.pdfPageIndex
                    if (pdfEngine != null && !pdfPath.isNullOrBlank() && pdfIdx != null) {
                        pdfBg = pdfEngine.renderPdfPage(
                            pdfFilePath = pdfPath,
                            pageIndex = pdfIdx,
                            targetWidth = pageWidth,
                            targetHeight = pageHeight,
                            rotationDegrees = page.rotationDegrees
                        )
                    }
                    renderPageToCanvas(
                        canvas = docPage.canvas,
                        page = page,
                        pdfBackground = pdfBg,
                        width = pageWidth.toFloat(),
                        height = pageHeight.toFloat(),
                        includeTapes = true
                    )
                } finally {
                    pdfBg?.recycle()
                    document.finishPage(docPage)
                }
            }

            FileOutputStream(outFile).use { out ->
                document.writeTo(out)
            }
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export notebook '${notebook.title}' to PDF", e)
            if (outFile.exists()) outFile.delete()
            null
        } finally {
            document.close()
        }
    }

    /**
     * Exports [notebook] as structured Markdown under `cacheDir/exports/`.
     */
    fun exportNotebookToMarkdown(
        notebook: Notebook,
        fileName: String? = null
    ): File? {
        val rawName = fileName ?: "${notebook.title.ifBlank { "notebook" }}_${System.currentTimeMillis()}.md"
        val safeName = sanitizeFileName(rawName, ".md")
        val outFile = File(exportDir, safeName)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        return try {
            val sb = StringBuilder()
            sb.appendLine("# ${notebook.title}")
            sb.appendLine()
            sb.appendLine("- **Created:** ${dateFormat.format(Date(notebook.createdAt))}")
            sb.appendLine("- **Updated:** ${dateFormat.format(Date(notebook.updatedAt))}")
            if (notebook.tags.isNotEmpty()) {
                sb.appendLine("- **Tags:** ${notebook.tags.joinToString(", ") { "#$it" }}")
            }
            sb.appendLine("- **Pages:** ${notebook.pages.size}")
            sb.appendLine()

            val sortedPages = notebook.pages.sortedBy { it.index }
            sortedPages.forEachIndexed { idx, page ->
                sb.appendLine("---")
                sb.appendLine()
                val bookmarkTag = if (page.isBookmarked) " ★" else ""
                sb.appendLine("## Page ${idx + 1}$bookmarkTag")
                sb.appendLine()

                if (page.textElements.isNotEmpty()) {
                    page.textElements.forEach { te ->
                        if (te.isChecklist) {
                            val lines = te.text.lines()
                            lines.forEachIndexed { li, line ->
                                if (line.isNotBlank()) {
                                    val checked = te.checkedItems.getOrNull(li) == true
                                    sb.appendLine("- [${if (checked) "x" else " "}] $line")
                                }
                            }
                            sb.appendLine()
                        } else {
                            sb.appendLine(te.text)
                            sb.appendLine()
                        }
                    }
                }

                if (page.stickyNotes.isNotEmpty()) {
                    sb.appendLine("### Sticky Notes")
                    sb.appendLine()
                    page.stickyNotes.forEach { note ->
                        val clean = note.text.replace("\n", "\n> ")
                        sb.appendLine("> $clean")
                        sb.appendLine()
                    }
                }

                if (page.ocrText.isNotBlank()) {
                    sb.appendLine("### Recognized Handwriting (OCR)")
                    sb.appendLine()
                    sb.appendLine(page.ocrText.trim())
                    sb.appendLine()
                }

                if (page.links.isNotEmpty()) {
                    sb.appendLine("### Links")
                    sb.appendLine()
                    page.links.forEach { link ->
                        val target = when {
                            !link.externalUrl.isNullOrBlank() -> link.externalUrl
                            link.targetPageIndex != null -> "Page ${link.targetPageIndex + 1}"
                            else -> "Internal link"
                        }
                        sb.appendLine("- [${link.label}]($target)")
                    }
                    sb.appendLine()
                }

                val pageMemos = notebook.voiceMemos.filter { it.pageIndex == page.index }
                if (pageMemos.isNotEmpty()) {
                    sb.appendLine("### Voice Memos")
                    sb.appendLine()
                    pageMemos.forEach { memo ->
                        val secs = memo.durationMs / 1000L
                        sb.appendLine("- **${memo.title}** (${secs}s) — ${dateFormat.format(Date(memo.createdAt))}")
                        memo.markers.forEach { marker ->
                            sb.appendLine("  - `${formatMs(marker.timeMs)}` ${marker.label.ifBlank { "Marker" }}")
                        }
                    }
                    sb.appendLine()
                }
            }

            val orphanMemos = notebook.voiceMemos.filter { memo ->
                sortedPages.none { it.index == memo.pageIndex }
            }
            if (orphanMemos.isNotEmpty()) {
                sb.appendLine("---")
                sb.appendLine()
                sb.appendLine("## Voice Memos")
                sb.appendLine()
                orphanMemos.forEach { memo ->
                    sb.appendLine("- **${memo.title}** (${memo.durationMs / 1000L}s)")
                }
            }

            outFile.writeText(sb.toString(), Charsets.UTF_8)
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export notebook '${notebook.title}' to Markdown", e)
            if (outFile.exists()) outFile.delete()
            null
        }
    }

    /**
     * Shares [file] via Android's [FileProvider] with read URI permission.
     */
    fun shareFile(file: File, mimeType: String, chooserTitle: String = "Share Note") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share file: ${file.absolutePath}", e)
        }
    }

    /**
     * Copies a picked image from [uri] into `filesDir/images/` and returns its absolute path.
     */
    fun copyImageFromUri(uri: Uri): String? {
        return try {
            val mimeType = context.contentResolver.getType(uri)
            val extension = mimeType
                ?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                ?.takeIf { it.isNotBlank() }
                ?: "png"
            val destFile = File(imagesDir, "img_${System.currentTimeMillis()}.$extension")
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { inStream ->
                FileOutputStream(destFile).use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy image from URI: $uri", e)
            null
        }
    }

    private fun renderPageToCanvas(
        canvas: Canvas,
        page: NotePage,
        pdfBackground: Bitmap?,
        width: Float,
        height: Float,
        includeTapes: Boolean
    ) {
        if (pdfBackground != null && !pdfBackground.isRecycled) {
            canvas.drawColor(Color.WHITE)
            val dst = RectF(0f, 0f, width, height)
            canvas.drawBitmap(pdfBackground, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            drawPaperTemplate(canvas, page.template, page.paperColor, width, height)
        }

        val orderedLayers = if (page.layers.isNotEmpty()) {
            page.layers.sortedBy { it.order }
        } else {
            listOf(Layer(id = "layer_default", name = "Layer 1", order = 0))
        }
        val knownLayerIds = orderedLayers.map { it.id }.toSet()

        orderedLayers.forEach { layer ->
            if (!layer.isVisible) return@forEach
            val layerAlpha = layer.opacity.coerceIn(0f, 1f)
            if (layerAlpha <= 0f) return@forEach

            val saveCount = if (layerAlpha < 0.999f) {
                canvas.saveLayerAlpha(0f, 0f, width, height, (layerAlpha * 255).toInt().coerceIn(0, 255))
            } else {
                canvas.save()
            }
            try {
                drawLayerContents(
                    canvas = canvas,
                    page = page,
                    layerFilter = { it == layer.id },
                    includeTapes = includeTapes
                )
            } finally {
                canvas.restoreToCount(saveCount)
            }
        }

        // Draw any orphaned elements whose layerId is not in page.layers
        drawLayerContents(
            canvas = canvas,
            page = page,
            layerFilter = { it !in knownLayerIds },
            includeTapes = includeTapes
        )
    }

    private fun drawLayerContents(
        canvas: Canvas,
        page: NotePage,
        layerFilter: (String) -> Boolean,
        includeTapes: Boolean
    ) {
        page.imageElements.filter { layerFilter(it.layerId) }.forEach { drawImageElement(canvas, it) }
        page.strokes.filter { it.tool == ToolType.HIGHLIGHTER && layerFilter(it.layerId) }
            .forEach { drawStroke(canvas, it) }
        page.shapes.filter { layerFilter(it.layerId) }.forEach { drawShape(canvas, it) }
        page.strokes.filter { it.tool != ToolType.HIGHLIGHTER && layerFilter(it.layerId) }
            .forEach { drawStroke(canvas, it) }
        page.stickers.filter { layerFilter(it.layerId) }.forEach { drawSticker(canvas, it) }
        page.stickyNotes.filter { layerFilter(it.layerId) }.forEach { drawStickyNote(canvas, it) }
        page.textElements.filter { layerFilter(it.layerId) }.forEach { drawTextElement(canvas, it) }
        page.links.filter { layerFilter(it.layerId) }.forEach { drawPageLink(canvas, it) }
        if (includeTapes) {
            page.tapes.filter { layerFilter(it.layerId) }.forEach { drawTape(canvas, it) }
        }
    }

    private fun drawPaperTemplate(
        canvas: Canvas,
        template: PaperTemplate,
        paperColor: PaperColor,
        width: Float,
        height: Float
    ) {
        canvas.drawColor(paperColor.backgroundColorArgb.toInt())

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paperColor.lineColorArgb.toInt()
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paperColor.accentLineColorArgb.toInt()
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paperColor.accentLineColorArgb.toInt()
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtleTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paperColor.lineColorArgb.toInt()
            alpha = 220
            textSize = 15f
        }

        when (template) {
            PaperTemplate.BLANK -> Unit

            PaperTemplate.LINED -> {
                val spacing = 42f
                var y = 80f
                while (y < height - 40f) {
                    canvas.drawLine(0f, y, width, y, linePaint)
                    y += spacing
                }
                canvas.drawLine(110f, 0f, 110f, height, accentPaint)
            }

            PaperTemplate.WIDE_LINED -> {
                val spacing = 64f
                var y = 96f
                while (y < height - 40f) {
                    canvas.drawLine(0f, y, width, y, linePaint)
                    y += spacing
                }
                canvas.drawLine(110f, 0f, 110f, height, accentPaint)
            }

            PaperTemplate.GRID -> {
                val spacing = 40f
                var x = spacing
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height, linePaint)
                    x += spacing
                }
                var y = spacing
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, linePaint)
                    y += spacing
                }
            }

            PaperTemplate.DOT_GRID -> {
                val spacing = 40f
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = paperColor.lineColorArgb.toInt()
                    style = Paint.Style.FILL
                }
                var y = spacing
                while (y < height) {
                    var x = spacing
                    while (x < width) {
                        canvas.drawCircle(x, y, 2.5f, dotPaint)
                        x += spacing
                    }
                    y += spacing
                }
            }

            PaperTemplate.CORNELL -> {
                val cueX = width * 0.28f
                val headerY = height * 0.11f
                val summaryY = height * 0.80f
                val spacing = 42f
                var y = headerY + spacing
                while (y < summaryY) {
                    canvas.drawLine(cueX, y, width, y, linePaint)
                    y += spacing
                }
                canvas.drawLine(0f, headerY, width, headerY, accentPaint)
                canvas.drawLine(cueX, headerY, cueX, summaryY, accentPaint)
                canvas.drawLine(0f, summaryY, width, summaryY, accentPaint)
                canvas.drawText("CUES", 32f, headerY + 30f, labelPaint)
                canvas.drawText("NOTES", cueX + 24f, headerY + 30f, labelPaint)
                canvas.drawText("SUMMARY", 32f, summaryY + 34f, labelPaint)
            }

            PaperTemplate.MUSIC_STAFF -> {
                val staffLineSpacing = 14f
                val staffGap = 76f
                var y = 80f
                while (y + staffLineSpacing * 4 < height - 60f) {
                    for (i in 0 until 5) {
                        val ly = y + i * staffLineSpacing
                        canvas.drawLine(60f, ly, width - 60f, ly, linePaint)
                    }
                    y += staffLineSpacing * 4 + staffGap
                }
            }

            PaperTemplate.ISOMETRIC -> {
                val step = 48f
                val dx = step * cos(Math.toRadians(30.0)).toFloat()
                val dy = step * sin(Math.toRadians(30.0)).toFloat()
                var x = -height
                while (x < width + height) {
                    canvas.drawLine(x, 0f, x + height * (dx / dy), height, linePaint)
                    canvas.drawLine(x, 0f, x - height * (dx / dy), height, linePaint)
                    x += step
                }
                var vx = 0f
                while (vx < width) {
                    canvas.drawLine(vx, 0f, vx, height, linePaint)
                    vx += dx
                }
            }

            PaperTemplate.HEX -> {
                val r = 30f
                val hexH = (sqrt(3.0) * r).toFloat()
                val colStep = r * 1.5f
                var col = 0
                var cx = 0f
                while (cx < width + r * 2) {
                    var cy = if (col % 2 == 0) 0f else hexH / 2f
                    while (cy < height + hexH) {
                        val hexPath = Path()
                        for (i in 0 until 6) {
                            val angle = Math.toRadians((60 * i).toDouble())
                            val px = cx + r * cos(angle).toFloat()
                            val py = cy + r * sin(angle).toFloat()
                            if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                        }
                        hexPath.close()
                        canvas.drawPath(hexPath, linePaint)
                        cy += hexH
                    }
                    cx += colStep
                    col++
                }
            }

            PaperTemplate.DAILY_PLANNER -> {
                val pad = 48f
                val headerY = 120f
                val splitX = width * 0.52f
                canvas.drawText("DAILY PLAN", pad, 76f, labelPaint)
                canvas.drawLine(pad, headerY, width - pad, headerY, accentPaint)
                canvas.drawLine(splitX, headerY, splitX, height - pad, accentPaint)

                // Left: Schedule (6am - 10pm)
                val hours = 17
                val rowH = (height - headerY - pad - 30f) / hours
                for (i in 0 until hours) {
                    val y = headerY + 30f + i * rowH
                    val hour = 6 + i
                    val label = if (hour <= 12) "${hour}:00" else "${hour - 12}:00"
                    canvas.drawText(label, pad, y + 18f, subtleTextPaint)
                    canvas.drawLine(pad + 56f, y + rowH - 8f, splitX - 24f, y + rowH - 8f, linePaint)
                }

                // Right: Top 3 Priorities + Tasks + Notes
                val rightX = splitX + 24f
                canvas.drawText("TOP PRIORITIES", rightX, headerY + 36f, labelPaint)
                for (i in 0 until 3) {
                    val y = headerY + 72f + i * 54f
                    canvas.drawRect(rightX, y - 16f, rightX + 20f, y + 4f, accentPaint)
                    canvas.drawLine(rightX + 32f, y + 4f, width - pad, y + 4f, linePaint)
                }

                val taskStartY = headerY + 260f
                canvas.drawText("TASKS", rightX, taskStartY, labelPaint)
                var ty = taskStartY + 36f
                while (ty < height * 0.65f) {
                    canvas.drawCircle(rightX + 10f, ty - 6f, 8f, linePaint)
                    canvas.drawLine(rightX + 28f, ty, width - pad, ty, linePaint)
                    ty += 44f
                }

                val notesStartY = height * 0.68f
                canvas.drawLine(splitX, notesStartY, width - pad, notesStartY, accentPaint)
                canvas.drawText("NOTES", rightX, notesStartY + 32f, labelPaint)
                var ny = notesStartY + 68f
                while (ny < height - pad) {
                    canvas.drawLine(rightX, ny, width - pad, ny, linePaint)
                    ny += 40f
                }
            }

            PaperTemplate.WEEKLY_PLANNER -> {
                val pad = 48f
                val headerY = 110f
                canvas.drawText("WEEKLY PLAN", pad, 72f, labelPaint)
                canvas.drawLine(pad, headerY, width - pad, headerY, accentPaint)

                val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN", "NOTES")
                val cols = 2
                val rows = 4
                val cellW = (width - pad * 2) / cols
                val cellH = (height - headerY - pad - 20f) / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val x = pad + c * cellW
                        val y = headerY + 20f + r * cellH
                        val rect = RectF(x + 8f, y + 8f, x + cellW - 8f, y + cellH - 8f)
                        canvas.drawRoundRect(rect, 10f, 10f, linePaint)
                        canvas.drawText(days[idx], rect.left + 16f, rect.top + 30f, labelPaint)
                        canvas.drawLine(rect.left + 14f, rect.top + 44f, rect.right - 14f, rect.top + 44f, accentPaint)
                        var ly = rect.top + 84f
                        while (ly < rect.bottom - 18f) {
                            canvas.drawLine(rect.left + 14f, ly, rect.right - 14f, ly, linePaint)
                            ly += 38f
                        }
                    }
                }
            }

            PaperTemplate.MONTHLY_CALENDAR -> {
                val pad = 48f
                val headerY = 118f
                canvas.drawText("MONTH", pad, 76f, labelPaint)
                val dayNames = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
                val gridTop = headerY + 34f
                val gridW = width - pad * 2
                val gridH = height - gridTop - pad
                val colW = gridW / 7f
                val rowH = gridH / 6f

                dayNames.forEachIndexed { idx, name ->
                    canvas.drawText(name, pad + idx * colW + 14f, headerY + 20f, labelPaint)
                }
                for (r in 0..6) {
                    val y = gridTop + r * rowH
                    canvas.drawLine(pad, y, width - pad, y, if (r == 0) accentPaint else linePaint)
                }
                for (c in 0..7) {
                    val x = pad + c * colW
                    canvas.drawLine(x, gridTop, x, gridTop + 6 * rowH, linePaint)
                }
            }

            PaperTemplate.TODO_LIST -> {
                val pad = 56f
                val headerY = 120f
                canvas.drawText("CHECKLIST", pad, 78f, labelPaint)
                canvas.drawLine(pad, headerY, width - pad, headerY, accentPaint)
                var y = headerY + 56f
                while (y < height - pad) {
                    val box = RectF(pad, y - 22f, pad + 26f, y + 4f)
                    canvas.drawRoundRect(box, 5f, 5f, accentPaint)
                    canvas.drawLine(pad + 44f, y + 4f, width - pad, y + 4f, linePaint)
                    y += 58f
                }
            }

            PaperTemplate.TWO_COLUMN -> {
                val pad = 48f
                val midX = width / 2f
                val topY = 80f
                canvas.drawLine(midX, topY, midX, height - pad, accentPaint)
                var y = topY + 42f
                while (y < height - pad) {
                    canvas.drawLine(pad, y, midX - 24f, y, linePaint)
                    canvas.drawLine(midX + 24f, y, width - pad, y, linePaint)
                    y += 42f
                }
            }

            PaperTemplate.STORYBOARD -> {
                val pad = 56f
                val headerY = 104f
                canvas.drawText("STORYBOARD", pad, 68f, labelPaint)
                val cols = 2
                val rows = 3
                val gap = 36f
                val frameW = (width - pad * 2 - gap * (cols - 1)) / cols
                val frameH = (height - headerY - pad - gap * (rows - 1)) / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val x = pad + c * (frameW + gap)
                        val y = headerY + r * (frameH + gap)
                        val boxH = frameH * 0.68f
                        canvas.drawRoundRect(RectF(x, y, x + frameW, y + boxH), 10f, 10f, accentPaint)
                        var ly = y + boxH + 34f
                        while (ly < y + frameH) {
                            canvas.drawLine(x, ly, x + frameW, ly, linePaint)
                            ly += 34f
                        }
                    }
                }
            }
        }
    }

    private fun drawStroke(canvas: Canvas, stroke: Stroke) {
        if (stroke.points.isEmpty()) return
        val baseColor = stroke.colorArgb.toInt()
        val effectiveAlpha = when (stroke.tool) {
            ToolType.HIGHLIGHTER -> (stroke.alpha * 0.35f).coerceIn(0f, 1f)
            ToolType.PENCIL -> (stroke.alpha * 0.72f).coerceIn(0f, 1f)
            else -> stroke.alpha.coerceIn(0f, 1f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseColor
            alpha = (effectiveAlpha * 255).toInt().coerceIn(0, 255)
            style = Paint.Style.STROKE
            strokeWidth = stroke.width.coerceAtLeast(1f)
            strokeCap = if (stroke.tool == ToolType.HIGHLIGHTER) Paint.Cap.SQUARE else Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        if (stroke.points.size == 1) {
            val pt = stroke.points.first()
            paint.style = Paint.Style.FILL
            canvas.drawCircle(pt.x, pt.y, (stroke.width / 2f).coerceAtLeast(1f), paint)
            return
        }

        if (stroke.tool == ToolType.BRUSH_PEN) {
            for (i in 1 until stroke.points.size) {
                val p0 = stroke.points[i - 1]
                val p1 = stroke.points[i]
                val pressure = ((p0.pressure + p1.pressure) / 2f).coerceIn(0.25f, 1.8f)
                paint.strokeWidth = (stroke.width * pressure * 1.25f).coerceAtLeast(1f)
                canvas.drawLine(p0.x, p0.y, p1.x, p1.y, paint)
            }
            return
        }

        val path = Path()
        val first = stroke.points.first()
        path.moveTo(first.x, first.y)
        for (i in 1 until stroke.points.size) {
            val prev = stroke.points[i - 1]
            val curr = stroke.points[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            path.quadTo(prev.x, prev.y, midX, midY)
        }
        val last = stroke.points.last()
        path.lineTo(last.x, last.y)
        canvas.drawPath(path, paint)

        // Subtle second graphite texture pass for pencil strokes
        if (stroke.tool == ToolType.PENCIL) {
            val grainPaint = Paint(paint).apply {
                alpha = (effectiveAlpha * 95).toInt().coerceIn(0, 255)
                strokeWidth = (stroke.width * 0.55f).coerceAtLeast(0.8f)
                pathEffect = DashPathEffect(floatArrayOf(4f, 6f), 2f)
            }
            canvas.save()
            canvas.translate(0.7f, 0.7f)
            canvas.drawPath(path, grainPaint)
            canvas.restore()
        }
    }

    private fun drawShape(canvas: Canvas, shape: ShapeElement) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = shape.colorArgb.toInt()
            strokeWidth = shape.width.coerceAtLeast(1f)
            style = if (shape.isFilled && shape.shapeType != ShapeType.LINE && shape.shapeType != ShapeType.ARROW) {
                Paint.Style.FILL_AND_STROKE
            } else {
                Paint.Style.STROKE
            }
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val left = minOf(shape.startX, shape.endX)
        val top = minOf(shape.startY, shape.endY)
        val right = maxOf(shape.startX, shape.endX)
        val bottom = maxOf(shape.startY, shape.endY)

        when (shape.shapeType) {
            ShapeType.LINE -> canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, paint)
            ShapeType.RECT -> canvas.drawRect(left, top, right, bottom, paint)
            ShapeType.OVAL -> canvas.drawOval(RectF(left, top, right, bottom), paint)
            ShapeType.TRIANGLE -> {
                val path = Path().apply {
                    moveTo((left + right) / 2f, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            ShapeType.ARROW -> {
                canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, paint)
                val angle = atan2(
                    (shape.endY - shape.startY).toDouble(),
                    (shape.endX - shape.startX).toDouble()
                )
                val headLength = (shape.width * 4f).coerceIn(16f, 42f)
                val arrowAngle = Math.toRadians(28.0)
                val x1 = shape.endX - headLength * cos(angle - arrowAngle).toFloat()
                val y1 = shape.endY - headLength * sin(angle - arrowAngle).toFloat()
                val x2 = shape.endX - headLength * cos(angle + arrowAngle).toFloat()
                val y2 = shape.endY - headLength * sin(angle + arrowAngle).toFloat()
                canvas.drawLine(shape.endX, shape.endY, x1, y1, paint)
                canvas.drawLine(shape.endX, shape.endY, x2, y2, paint)
            }
        }
    }

    private fun drawTextElement(canvas: Canvas, element: TextElement) {
        if (element.text.isEmpty()) return
        val styleInt = when {
            element.isBold && element.isItalic -> Typeface.BOLD_ITALIC
            element.isBold -> Typeface.BOLD
            element.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = element.colorArgb.toInt()
            textSize = element.fontSizeSp.coerceAtLeast(8f) * 1.3f
            typeface = Typeface.create(Typeface.DEFAULT, styleInt)
        }

        if (element.isChecklist) {
            val lines = element.text.lines()
            val rowStep = textPaint.textSize * 1.45f
            val boxSize = textPaint.textSize * 0.85f
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = element.colorArgb.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = element.colorArgb.toInt()
                style = Paint.Style.FILL
            }
            lines.forEachIndexed { idx, line ->
                val checked = element.checkedItems.getOrNull(idx) == true
                val y = element.y + idx * rowStep
                val boxRect = RectF(element.x, y + 3f, element.x + boxSize, y + 3f + boxSize)
                if (checked) {
                    canvas.drawRoundRect(boxRect, 4f, 4f, fillPaint)
                    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        style = Paint.Style.STROKE
                        strokeWidth = 2.5f
                        strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawLine(boxRect.left + 4f, boxRect.centerY(), boxRect.centerX() - 1f, boxRect.bottom - 5f, tickPaint)
                    canvas.drawLine(boxRect.centerX() - 1f, boxRect.bottom - 5f, boxRect.right - 4f, boxRect.top + 5f, tickPaint)
                } else {
                    canvas.drawRoundRect(boxRect, 4f, 4f, strokePaint)
                }
                textPaint.isStrikeThruText = checked
                canvas.drawText(line, element.x + boxSize + 12f, y + boxSize + 1f, textPaint)
            }
            textPaint.isStrikeThruText = false
            return
        }

        val boxWidth = element.width.toInt().coerceAtLeast(40)
        val layout = StaticLayout.Builder
            .obtain(element.text, 0, element.text.length, textPaint, boxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(element.x, element.y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawStickyNote(canvas: Canvas, note: StickyNote) {
        val bgColor = parseColorSafe(note.colorHex, Color.parseColor("#FEF08A"))
        val rect = RectF(note.x, note.y, note.x + note.width, note.y + note.height)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(45, 0, 0, 0)
            style = Paint.Style.FILL
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 0, 0, 0)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val shadowRect = RectF(rect.left + 4f, rect.top + 6f, rect.right + 4f, rect.bottom + 6f)
        canvas.drawRoundRect(shadowRect, 12f, 12f, shadowPaint)
        canvas.drawRoundRect(rect, 12f, 12f, cardPaint)
        canvas.drawRoundRect(rect, 12f, 12f, borderPaint)

        if (note.text.isNotEmpty()) {
            val padding = 14f
            val textWidth = (note.width - padding * 2).toInt().coerceAtLeast(24)
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1C1F")
                textSize = 18f
            }
            val layout = StaticLayout.Builder
                .obtain(note.text, 0, note.text.length, textPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(note.x + padding, note.y + padding)
            canvas.clipRect(0f, 0f, textWidth.toFloat(), (note.height - padding * 2).coerceAtLeast(16f))
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawImageElement(canvas: Canvas, element: ImageElement) {
        val file = File(element.filePath)
        if (!file.exists()) return
        val bitmap = try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode image element: ${element.filePath}", e)
            null
        } ?: return

        try {
            val dst = RectF(
                element.x,
                element.y,
                element.x + element.width,
                element.y + element.height
            )
            canvas.save()
            if (element.rotation != 0f) {
                canvas.rotate(element.rotation, dst.centerX(), dst.centerY())
            }
            canvas.drawBitmap(bitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawTape(canvas: Canvas, tape: TapeElement) {
        val rect = RectF(tape.x, tape.y, tape.x + tape.width, tape.y + tape.height)
        val baseColor = parseColorSafe(tape.colorHex, Color.parseColor("#94A3B8"))
        if (tape.isRevealed) {
            val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = baseColor
                alpha = 90
                style = Paint.Style.STROKE
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
            }
            canvas.drawRoundRect(rect, 8f, 8f, outline)
            return
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, 8f, 8f, fillPaint)

        // Subtle diagonal hatching stripes
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 40
            strokeWidth = 6f
        }
        canvas.save()
        canvas.clipRect(rect)
        var sx = rect.left - rect.height()
        while (sx < rect.right + rect.height()) {
            canvas.drawLine(sx, rect.bottom, sx + rect.height(), rect.top, stripePaint)
            sx += 22f
        }
        canvas.restore()
    }

    private fun drawPageLink(canvas: Canvas, link: PageLink) {
        val label = link.label.ifBlank {
            if (link.targetPageIndex != null) "p.${link.targetPageIndex + 1}" else "Link"
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B5BDB")
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }
        val textW = textPaint.measureText(label)
        val pillRect = RectF(link.x, link.y, link.x + textW + 44f, link.y + 34f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EEF2FF")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B5BDB")
            alpha = 140
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(pillRect, 17f, 17f, bgPaint)
        canvas.drawRoundRect(pillRect, 17f, 17f, borderPaint)
        canvas.drawCircle(pillRect.left + 16f, pillRect.centerY(), 4f, borderPaint)
        canvas.drawText(label, pillRect.left + 28f, pillRect.centerY() + 6f, textPaint)
    }

    private fun drawSticker(canvas: Canvas, sticker: StickerElement) {
        val cx = sticker.x + sticker.size / 2f
        val cy = sticker.y + sticker.size / 2f
        val r = sticker.size * 0.42f
        val color = sticker.colorArgb.toInt()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = (sticker.size * 0.08f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        canvas.save()
        if (sticker.rotation != 0f) canvas.rotate(sticker.rotation, cx, cy)

        when (sticker.stickerType) {
            StickerType.CHECK -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.7f, cy)
                    lineTo(cx - r * 0.15f, cy + r * 0.55f)
                    lineTo(cx + r * 0.75f, cy - r * 0.5f)
                }
                canvas.drawPath(p, strokePaint)
            }
            StickerType.STAR -> {
                val path = Path()
                val inner = r * 0.46f
                for (i in 0 until 10) {
                    val angle = -PI / 2 + i * (PI / 5)
                    val rad = if (i % 2 == 0) r else inner
                    val px = cx + (rad * cos(angle)).toFloat()
                    val py = cy + (rad * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, fillPaint)
            }
            StickerType.HEART -> {
                val p = Path().apply {
                    moveTo(cx, cy + r * 0.7f)
                    cubicTo(cx - r * 1.1f, cy + r * 0.05f, cx - r * 0.8f, cy - r * 0.9f, cx, cy - r * 0.25f)
                    cubicTo(cx + r * 0.8f, cy - r * 0.9f, cx + r * 1.1f, cy + r * 0.05f, cx, cy + r * 0.7f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            StickerType.IDEA -> {
                canvas.drawCircle(cx, cy - r * 0.15f, r * 0.48f, strokePaint)
                canvas.drawLine(cx - r * 0.22f, cy + r * 0.5f, cx + r * 0.22f, cy + r * 0.5f, strokePaint)
                canvas.drawLine(cx - r * 0.18f, cy + r * 0.72f, cx + r * 0.18f, cy + r * 0.72f, strokePaint)
            }
            StickerType.WARNING -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.8f)
                    lineTo(cx + r * 0.85f, cy + r * 0.65f)
                    lineTo(cx - r * 0.85f, cy + r * 0.65f)
                    close()
                }
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(cx, cy - r * 0.25f, cx, cy + r * 0.22f, strokePaint)
                canvas.drawCircle(cx, cy + r * 0.42f, 3.5f, fillPaint)
            }
            StickerType.QUESTION -> {
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    textSize = sticker.size * 0.75f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("?", cx, cy + r * 0.65f, tp)
            }
            StickerType.FLAG -> {
                canvas.drawLine(cx - r * 0.45f, cy - r * 0.75f, cx - r * 0.45f, cy + r * 0.8f, strokePaint)
                val p = Path().apply {
                    moveTo(cx - r * 0.45f, cy - r * 0.7f)
                    lineTo(cx + r * 0.65f, cy - r * 0.35f)
                    lineTo(cx - r * 0.45f, cy + r * 0.05f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            StickerType.BOOKMARK_RIBBON -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.45f, cy - r * 0.75f)
                    lineTo(cx + r * 0.45f, cy - r * 0.75f)
                    lineTo(cx + r * 0.45f, cy + r * 0.75f)
                    lineTo(cx, cy + r * 0.35f)
                    lineTo(cx - r * 0.45f, cy + r * 0.75f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            StickerType.ARROW_RIGHT -> {
                canvas.drawLine(cx - r * 0.8f, cy, cx + r * 0.7f, cy, strokePaint)
                canvas.drawLine(cx + r * 0.25f, cy - r * 0.4f, cx + r * 0.7f, cy, strokePaint)
                canvas.drawLine(cx + r * 0.25f, cy + r * 0.4f, cx + r * 0.7f, cy, strokePaint)
            }
            StickerType.ARROW_CURVED -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.7f, cy + r * 0.5f)
                    quadTo(cx - r * 0.2f, cy - r * 0.65f, cx + r * 0.65f, cy - r * 0.1f)
                }
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(cx + r * 0.3f, cy - r * 0.45f, cx + r * 0.65f, cy - r * 0.1f, strokePaint)
                canvas.drawLine(cx + r * 0.28f, cy + r * 0.15f, cx + r * 0.65f, cy - r * 0.1f, strokePaint)
            }
            StickerType.BADGE_IMPORTANT -> drawBadgeSticker(canvas, cx, cy, sticker.size, "IMP", color)
            StickerType.BADGE_EXAM -> drawBadgeSticker(canvas, cx, cy, sticker.size, "EXAM", color)
            StickerType.BADGE_REVIEW -> drawBadgeSticker(canvas, cx, cy, sticker.size, "REV", color)
            StickerType.BADGE_DONE -> drawBadgeSticker(canvas, cx, cy, sticker.size, "DONE", color)
            StickerType.BRACKET_NOTE -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.2f, cy - r * 0.85f)
                    quadTo(cx + r * 0.25f, cy - r * 0.85f, cx + r * 0.2f, cy - r * 0.15f)
                    lineTo(cx + r * 0.5f, cy)
                    lineTo(cx + r * 0.2f, cy + r * 0.15f)
                    quadTo(cx + r * 0.25f, cy + r * 0.85f, cx - r * 0.2f, cy + r * 0.85f)
                }
                canvas.drawPath(p, strokePaint)
            }
            StickerType.PIN -> {
                canvas.drawCircle(cx, cy - r * 0.3f, r * 0.35f, fillPaint)
                canvas.drawLine(cx, cy + r * 0.05f, cx, cy + r * 0.8f, strokePaint)
            }
            StickerType.TROPHY -> {
                val cup = RectF(cx - r * 0.45f, cy - r * 0.65f, cx + r * 0.45f, cy + r * 0.15f)
                canvas.drawRoundRect(cup, 8f, 8f, fillPaint)
                canvas.drawLine(cx, cy + r * 0.15f, cx, cy + r * 0.6f, strokePaint)
                canvas.drawLine(cx - r * 0.35f, cy + r * 0.65f, cx + r * 0.35f, cy + r * 0.65f, strokePaint)
            }
            StickerType.SPARK -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.9f)
                    lineTo(cx + r * 0.25f, cy - r * 0.25f)
                    lineTo(cx + r * 0.9f, cy)
                    lineTo(cx + r * 0.25f, cy + r * 0.25f)
                    lineTo(cx, cy + r * 0.9f)
                    lineTo(cx - r * 0.25f, cy + r * 0.25f)
                    lineTo(cx - r * 0.9f, cy)
                    lineTo(cx - r * 0.25f, cy - r * 0.25f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
        }
        canvas.restore()
    }

    private fun drawBadgeSticker(canvas: Canvas, cx: Float, cy: Float, size: Float, text: String, color: Int) {
        val w = size * 0.95f
        val h = size * 0.48f
        val rect = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, h / 2f, h / 2f, bg)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = min(h * 0.46f, 24f)
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(text, cx, cy + tp.textSize * 0.35f, tp)
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        return String.format(Locale.getDefault(), "%02d:%02d", totalSec / 60L, totalSec % 60L)
    }

    private fun sanitizeFileName(raw: String, expectedExt: String): String {
        val base = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifEmpty { "export_${System.currentTimeMillis()}" }
        return if (base.endsWith(expectedExt, ignoreCase = true)) base else "$base$expectedExt"
    }

    companion object {
        private const val TAG = "ExportEngine"
        private const val EXPORT_SUBDIR = "exports"
        private const val IMAGES_SUBDIR = "images"
    }
}
