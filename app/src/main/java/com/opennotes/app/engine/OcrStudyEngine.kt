package com.opennotes.app.engine

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.opennotes.app.model.Flashcard
import com.opennotes.app.model.NotePage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.ceil

/**
 * On-device OCR via bundled ML Kit Latin text recognition plus honest,
 * deterministic study helpers (stats, extractive summary bullets, flashcard extraction).
 * Runs 100% offline with zero network calls.
 */
class OcrStudyEngine {

    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    data class StudyStats(
        val wordCount: Int,
        val charCount: Int,
        val lineCount: Int,
        val strokeCount: Int,
        val estimatedReadMinutes: Int
    )

    /**
     * Runs bundled on-device Latin OCR on [bitmap].
     */
    suspend fun recognizeText(bitmap: Bitmap): Result<String> {
        if (bitmap.isRecycled) {
            return Result.failure(IllegalArgumentException("Bitmap is recycled"))
        }
        return suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) {
                        cont.resume(Result.success(result.text.trim()))
                    }
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) {
                        cont.resume(Result.failure(error))
                    }
                }
        }
    }

    /**
     * Safely crops [rect] from [fullBitmap] and runs on-device OCR on the region.
     */
    suspend fun recognizeRegion(fullBitmap: Bitmap, rect: Rect): Result<String> {
        if (fullBitmap.isRecycled) {
            return Result.failure(IllegalArgumentException("Bitmap is recycled"))
        }
        val left = rect.left.coerceIn(0, (fullBitmap.width - 1).coerceAtLeast(0))
        val top = rect.top.coerceIn(0, (fullBitmap.height - 1).coerceAtLeast(0))
        val right = rect.right.coerceIn(left + 1, fullBitmap.width)
        val bottom = rect.bottom.coerceIn(top + 1, fullBitmap.height)
        val cropW = (right - left).coerceAtLeast(1)
        val cropH = (bottom - top).coerceAtLeast(1)

        val cropped = try {
            Bitmap.createBitmap(fullBitmap, left, top, cropW, cropH)
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return try {
            recognizeText(cropped)
        } finally {
            if (cropped !== fullBitmap && !cropped.isRecycled) {
                cropped.recycle()
            }
        }
    }

    /**
     * Computes deterministic reading & ink statistics for [page].
     */
    fun computeStudyStats(page: NotePage): StudyStats {
        val combined = buildString {
            page.textElements.forEach { appendLine(it.text) }
            page.stickyNotes.forEach { appendLine(it.text) }
            if (page.ocrText.isNotBlank()) appendLine(page.ocrText)
        }.trim()

        val words = if (combined.isEmpty()) 0 else combined.split(Regex("\\s+")).count { it.isNotBlank() }
        val chars = combined.length
        val lines = if (combined.isEmpty()) 0 else combined.lines().count { it.isNotBlank() }
        val readMinutes = if (words == 0) 0 else ceil(words / 200.0).toInt().coerceAtLeast(1)

        return StudyStats(
            wordCount = words,
            charCount = chars,
            lineCount = lines,
            strokeCount = page.strokes.size,
            estimatedReadMinutes = readMinutes
        )
    }

    /**
     * Extractive offline summary: ranks sentences/lines by keyword frequency,
     * definition cues, and clean length, returning up to [maxBullets] takeaways.
     */
    fun summarizeText(text: String, maxBullets: Int = 6): List<String> {
        val clean = text.trim()
        if (clean.isEmpty() || maxBullets <= 0) return emptyList()

        val candidates = clean
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim().replace(Regex("^[-*•\\d.)]+\\s*"), "") }
            .filter { it.length >= 12 }
            .distinctBy { it.lowercase() }

        if (candidates.isEmpty()) return emptyList()
        if (candidates.size <= maxBullets) return candidates

        val tokenCounts = mutableMapOf<String, Int>()
        candidates.forEach { sentence ->
            sentence.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 4 && it !in STOP_WORDS }
                .forEach { word -> tokenCounts[word] = (tokenCounts[word] ?: 0) + 1 }
        }

        val scored = candidates.mapIndexed { idx, sentence ->
            var score = 0.0
            val tokens = sentence.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 4 && it !in STOP_WORDS }
            if (tokens.isNotEmpty()) {
                score += tokens.sumOf { tokenCounts[it] ?: 0 }.toDouble() / tokens.size
            }
            if (sentence.contains(":") || sentence.contains(" - ")) score += 2.0
            if (Regex("\\b(is|are|means|equals|defined as|theorem|formula|law)\\b", RegexOption.IGNORE_CASE).containsMatchIn(sentence)) {
                score += 1.6
            }
            if (sentence.length in 35..160) score += 1.0
            if (idx == 0) score += 0.8
            Triple(idx, sentence, score)
        }

        return scored
            .sortedByDescending { it.third }
            .take(maxBullets)
            .sortedBy { it.first }
            .map { it.second }
    }

    /**
     * Deterministically extracts study [Flashcard]s from structured patterns in [text]:
     * `Q: ... A: ...`, `Term: Definition`, `Term - Definition`, and `is/are/means` statements.
     */
    fun extractFlashcards(
        text: String,
        deckName: String,
        notebookId: String? = null,
        pageIndex: Int? = null
    ): List<Flashcard> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()

        val cards = mutableListOf<Flashcard>()
        val seenFronts = mutableSetOf<String>()
        val lines = clean.lines().map { it.trim().replace(Regex("^[-*•]+\\s*"), "") }.filter { it.isNotBlank() }

        fun addCard(frontRaw: String, backRaw: String) {
            val front = frontRaw.trim().trimEnd(':', '-', '—')
            val back = backRaw.trim()
            if (front.length < 2 || back.length < 2 || front.length > 140) return
            val key = front.lowercase()
            if (seenFronts.add(key)) {
                cards.add(
                    Flashcard(
                        deckName = deckName.ifBlank { "General" },
                        front = front,
                        back = back,
                        sourceNotebookId = notebookId,
                        sourcePageIndex = pageIndex
                    )
                )
            }
        }

        var i = 0
        while (i < lines.size) {
            val line = lines[i]

            // Inline Q: ... A: ...
            val inlineQa = Regex("^Q[:.]\\s*(.+?)\\s+A[:.]\\s*(.+)$", RegexOption.IGNORE_CASE).find(line)
            if (inlineQa != null) {
                addCard(inlineQa.groupValues[1], inlineQa.groupValues[2])
                i++
                continue
            }

            // Multi-line Q: ... / next line A: ...
            val qLine = Regex("^Q[:.]\\s*(.+)$", RegexOption.IGNORE_CASE).find(line)
            if (qLine != null && i + 1 < lines.size) {
                val aLine = Regex("^A[:.]\\s*(.+)$", RegexOption.IGNORE_CASE).find(lines[i + 1])
                if (aLine != null) {
                    addCard(qLine.groupValues[1], aLine.groupValues[1])
                    i += 2
                    continue
                }
            }

            // Term: Definition
            val colonIdx = line.indexOf(':')
            if (colonIdx in 2..48 && colonIdx < line.lastIndex) {
                val left = line.substring(0, colonIdx).trim()
                val right = line.substring(colonIdx + 1).trim()
                if (!left.startsWith("http", ignoreCase = true) && right.isNotBlank()) {
                    addCard(left, right)
                    i++
                    continue
                }
            }

            // Term - Definition / Term — Definition
            val dashMatch = Regex("^([^\\-—]{2,48})\\s+[\\-—]\\s+(.+)$").find(line)
            if (dashMatch != null) {
                addCard(dashMatch.groupValues[1], dashMatch.groupValues[2])
                i++
                continue
            }

            // Definition sentence: "X is/are/means Y"
            val defMatch = Regex("^([A-Za-z][A-Za-z0-9\\s]{1,36}?)\\s+(is|are|means|refers to)\\s+(.{6,})$", RegexOption.IGNORE_CASE).find(line)
            if (defMatch != null) {
                val term = defMatch.groupValues[1].trim()
                val verb = defMatch.groupValues[2].trim()
                val body = defMatch.groupValues[3].trim()
                addCard("What $verb $term?", "$term $verb $body")
            }

            i++
        }

        return cards
    }

    /**
     * Closes the underlying ML Kit text recognizer.
     */
    fun close() {
        try {
            recognizer.close()
        } catch (_: Exception) {
        }
    }

    companion object {
        private val STOP_WORDS = setOf(
            "this", "that", "with", "from", "have", "were", "been", "their", "there",
            "about", "would", "could", "should", "which", "these", "those", "into",
            "your", "more", "some", "when", "what", "will", "then", "than", "also"
        )
    }
}
