package com.opennotes.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Handles importing, inspecting, rendering (with LRU caching and rotation),
 * thumbnail generation, and merging PDF files inside app-private storage.
 */
class PdfEngine(private val context: Context) {

    private val renderLock = Any()

    private val pageCache = object : LruCache<String, Bitmap>(MAX_CACHED_PAGES) {}

    private val pdfDir: File
        get() = File(context.filesDir, PDF_SUBDIR).apply { if (!exists()) mkdirs() }

    /**
     * Copies a PDF from [uri] into app-private storage (`filesDir/pdfs/`), validates it with
     * [PdfRenderer], and returns `(absoluteFilePath, pageCount)` or `null` on failure.
     */
    fun importPdfFromUri(
        uri: Uri,
        targetName: String = "imported_${System.currentTimeMillis()}.pdf"
    ): Pair<String, Int>? {
        val safeName = sanitizePdfFileName(targetName)
        val destFile = resolveUniqueFile(pdfDir, safeName)

        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            val pageCount = getPdfPageCount(destFile.absolutePath)
            if (pageCount <= 0) {
                destFile.delete()
                null
            } else {
                Pair(destFile.absolutePath, pageCount)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import PDF from URI: $uri", e)
            if (destFile.exists()) destFile.delete()
            null
        }
    }

    /**
     * Renders a single page of [pdfFilePath] onto a white ARGB_8888 [Bitmap] while preserving
     * the page's aspect ratio within [targetWidth] x [targetHeight] and applying [rotationDegrees].
     * Uses an internal LRU cache; always returns a fresh copy so callers may safely recycle it.
     */
    fun renderPdfPage(
        pdfFilePath: String,
        pageIndex: Int,
        targetWidth: Int = 1200,
        targetHeight: Int = 1600,
        rotationDegrees: Int = 0
    ): Bitmap? {
        if (targetWidth <= 0 || targetHeight <= 0 || pageIndex < 0) return null
        val normRotation = normalizeRotation(rotationDegrees)
        val cacheKey = "$pdfFilePath|$pageIndex|$targetWidth|$targetHeight|$normRotation"

        synchronized(pageCache) {
            val cached = pageCache.get(cacheKey)
            if (cached != null && !cached.isRecycled) {
                return cached.copy(Bitmap.Config.ARGB_8888, false)
            }
        }

        val rendered = renderPdfPageInternal(
            pdfFilePath = pdfFilePath,
            pageIndex = pageIndex,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
            rotationDegrees = normRotation
        ) ?: return null

        val cachedCopy = rendered.copy(Bitmap.Config.ARGB_8888, false)
        if (cachedCopy != null) {
            synchronized(pageCache) {
                pageCache.put(cacheKey, cachedCopy)
            }
        }
        return rendered
    }

    /**
     * Renders a lightweight thumbnail of [pageIndex] preserving aspect ratio within [maxDim].
     */
    fun renderPdfThumbnail(
        pdfFilePath: String,
        pageIndex: Int,
        maxDim: Int = 240,
        rotationDegrees: Int = 0
    ): Bitmap? {
        if (maxDim <= 0 || pageIndex < 0) return null
        val normRotation = normalizeRotation(rotationDegrees)
        val thumbW = if (normRotation == 90 || normRotation == 270) maxDim else (maxDim * 0.75f).roundToInt().coerceAtLeast(1)
        val thumbH = if (normRotation == 90 || normRotation == 270) (maxDim * 0.75f).roundToInt().coerceAtLeast(1) else maxDim
        return renderPdfPageInternal(
            pdfFilePath = pdfFilePath,
            pageIndex = pageIndex,
            targetWidth = thumbW,
            targetHeight = thumbH,
            rotationDegrees = normRotation
        )
    }

    /**
     * Clears the internal rendered-page LRU cache.
     */
    fun clearCache() {
        synchronized(pageCache) {
            pageCache.evictAll()
        }
    }

    /**
     * Returns the number of pages in [pdfFilePath], or `0` if the file cannot be read.
     */
    fun getPdfPageCount(pdfFilePath: String): Int {
        val file = File(pdfFilePath)
        if (!file.exists() || !file.canRead()) return 0

        synchronized(renderLock) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            return try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                renderer.pageCount
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read PDF page count for $pdfFilePath", e)
                0
            } finally {
                try {
                    renderer?.close()
                } catch (_: Exception) {
                }
                try {
                    pfd?.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    /**
     * Renders every page from each valid PDF in [sourcePdfPaths] and writes a single combined PDF
     * into `filesDir/pdfs/`, returning the output absolute path or `null` on failure.
     */
    fun mergePdfs(
        sourcePdfPaths: List<String>,
        outputFileName: String = "merged_${System.currentTimeMillis()}.pdf"
    ): String? {
        if (sourcePdfPaths.isEmpty()) return null

        val safeName = sanitizePdfFileName(outputFileName)
        val outputFile = resolveUniqueFile(pdfDir, safeName)
        val document = PdfDocument()
        var totalPagesWritten = 0

        return try {
            val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            for (path in sourcePdfPaths) {
                val count = getPdfPageCount(path)
                for (pageIndex in 0 until count) {
                    val bitmap = renderPdfPageInternal(
                        pdfFilePath = path,
                        pageIndex = pageIndex,
                        targetWidth = DEFAULT_MERGE_WIDTH,
                        targetHeight = DEFAULT_MERGE_HEIGHT,
                        rotationDegrees = 0
                    ) ?: continue

                    try {
                        val pageInfo = PdfDocument.PageInfo.Builder(
                            bitmap.width,
                            bitmap.height,
                            totalPagesWritten + 1
                        ).create()
                        val docPage = document.startPage(pageInfo)
                        docPage.canvas.drawColor(Color.WHITE)
                        docPage.canvas.drawBitmap(bitmap, 0f, 0f, bitmapPaint)
                        document.finishPage(docPage)
                        totalPagesWritten++
                    } finally {
                        bitmap.recycle()
                    }
                }
            }

            if (totalPagesWritten == 0) {
                null
            } else {
                FileOutputStream(outputFile).use { out ->
                    document.writeTo(out)
                }
                outputFile.absolutePath
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to merge PDFs", e)
            if (outputFile.exists()) outputFile.delete()
            null
        } finally {
            document.close()
        }
    }

    private fun renderPdfPageInternal(
        pdfFilePath: String,
        pageIndex: Int,
        targetWidth: Int,
        targetHeight: Int,
        rotationDegrees: Int
    ): Bitmap? {
        val file = File(pdfFilePath)
        if (!file.exists() || !file.canRead()) return null

        synchronized(renderLock) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            var page: PdfRenderer.Page? = null
            return try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                if (pageIndex >= renderer.pageCount) return null

                page = renderer.openPage(pageIndex)
                val rawPageW = page.width.coerceAtLeast(1)
                val rawPageH = page.height.coerceAtLeast(1)
                val swapped = rotationDegrees == 90 || rotationDegrees == 270
                val effW = if (swapped) rawPageH else rawPageW
                val effH = if (swapped) rawPageW else rawPageH

                val scale = min(
                    targetWidth.toFloat() / effW.toFloat(),
                    targetHeight.toFloat() / effH.toFloat()
                )
                val drawW = (effW * scale).roundToInt().coerceAtLeast(1)
                val drawH = (effH * scale).roundToInt().coerceAtLeast(1)

                val renderW = if (swapped) drawH else drawW
                val renderH = if (swapped) drawW else drawH

                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)

                val left = (targetWidth - drawW) / 2
                val top = (targetHeight - drawH) / 2
                val destRect = Rect(left, top, left + drawW, top + drawH)

                if (rotationDegrees == 0 && renderW == targetWidth && renderH == targetHeight) {
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                } else {
                    val tempBitmap = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                    tempBitmap.eraseColor(Color.WHITE)
                    try {
                        page.render(tempBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val canvas = Canvas(bitmap)
                        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                        if (rotationDegrees == 0) {
                            canvas.drawBitmap(tempBitmap, null, destRect, paint)
                        } else {
                            val matrix = Matrix().apply {
                                postTranslate(-renderW / 2f, -renderH / 2f)
                                postRotate(rotationDegrees.toFloat())
                                postTranslate(targetWidth / 2f, targetHeight / 2f)
                            }
                            canvas.drawBitmap(tempBitmap, matrix, paint)
                        }
                    } finally {
                        tempBitmap.recycle()
                    }
                }
                bitmap
            } catch (e: Exception) {
                Log.e(TAG, "Failed to render PDF page $pageIndex of $pdfFilePath", e)
                null
            } finally {
                try {
                    page?.close()
                } catch (_: Exception) {
                }
                try {
                    renderer?.close()
                } catch (_: Exception) {
                }
                try {
                    pfd?.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun normalizeRotation(degrees: Int): Int {
        val mod = ((degrees % 360) + 360) % 360
        return when {
            mod < 45 || mod >= 315 -> 0
            mod < 135 -> 90
            mod < 225 -> 180
            else -> 270
        }
    }

    private fun sanitizePdfFileName(raw: String): String {
        val base = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifEmpty { "document_${System.currentTimeMillis()}" }
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val dot = fileName.lastIndexOf('.')
        val stem = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${stem}_$counter$ext")
            counter++
        }
        return candidate
    }

    companion object {
        private const val TAG = "PdfEngine"
        private const val PDF_SUBDIR = "pdfs"
        private const val MAX_CACHED_PAGES = 6
        private const val DEFAULT_MERGE_WIDTH = 1200
        private const val DEFAULT_MERGE_HEIGHT = 1600
    }
}
