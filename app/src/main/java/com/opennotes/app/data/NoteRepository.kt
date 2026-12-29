package com.opennotes.app.data

import android.content.Context
import com.opennotes.app.model.AppSettings
import com.opennotes.app.model.CoverStyle
import com.opennotes.app.model.DEFAULT_LAYER_ID
import com.opennotes.app.model.Flashcard
import com.opennotes.app.model.Folder
import com.opennotes.app.model.ImageElement
import com.opennotes.app.model.Layer
import com.opennotes.app.model.NotePage
import com.opennotes.app.model.Notebook
import com.opennotes.app.model.PageLink
import com.opennotes.app.model.PaperColor
import com.opennotes.app.model.PaperTemplate
import com.opennotes.app.model.PenPreset
import com.opennotes.app.model.SearchHit
import com.opennotes.app.model.ShapeElement
import com.opennotes.app.model.ShapeType
import com.opennotes.app.model.StickerElement
import com.opennotes.app.model.StickerType
import com.opennotes.app.model.StickyNote
import com.opennotes.app.model.Stroke
import com.opennotes.app.model.StrokePoint
import com.opennotes.app.model.TapeElement
import com.opennotes.app.model.TextElement
import com.opennotes.app.model.ToolType
import com.opennotes.app.model.ToolbarPosition
import com.opennotes.app.model.VoiceMarker
import com.opennotes.app.model.VoiceMemo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class NoteRepository(private val context: Context) {

    private val dbFile = File(context.filesDir, DB_FILE_NAME)
    private val tempFile = File(context.filesDir, "$DB_FILE_NAME.tmp")
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistMutex = Mutex()
    private val stateLock = Any()

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    private val _notebooks = MutableStateFlow<List<Notebook>>(emptyList())
    val notebooks: StateFlow<List<Notebook>> = _notebooks.asStateFlow()

    private val _penPresets = MutableStateFlow<List<PenPreset>>(defaultPenPresets())
    val penPresets: StateFlow<List<PenPreset>> = _penPresets.asStateFlow()

    private val _flashcards = MutableStateFlow<List<Flashcard>>(emptyList())
    val flashcards: StateFlow<List<Flashcard>> = _flashcards.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        loadFromDiskOrSeed()
    }

    // -------------------------------------------------------------------------
    // Folder CRUD
    // -------------------------------------------------------------------------

    fun createFolder(name: String, colorHex: String = "#3B5BDB"): Folder {
        val folder = Folder(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "Untitled Folder" },
            colorHex = colorHex,
            createdAt = System.currentTimeMillis()
        )
        synchronized(stateLock) {
            _folders.value = _folders.value + folder
        }
        scheduleSave()
        return folder
    }

    fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        synchronized(stateLock) {
            _folders.value = _folders.value.map {
                if (it.id == folderId) it.copy(name = trimmed) else it
            }
        }
        scheduleSave()
    }

    fun updateFolderColor(folderId: String, colorHex: String) {
        synchronized(stateLock) {
            _folders.value = _folders.value.map {
                if (it.id == folderId) it.copy(colorHex = colorHex) else it
            }
        }
        scheduleSave()
    }

    fun deleteFolder(folderId: String) {
        synchronized(stateLock) {
            _folders.value = _folders.value.filterNot { it.id == folderId }
            _notebooks.value = _notebooks.value.map { nb ->
                if (nb.folderId == folderId) nb.copy(folderId = null) else nb
            }
        }
        scheduleSave()
    }

    // -------------------------------------------------------------------------
    // Notebook CRUD
    // -------------------------------------------------------------------------

    fun getNotebook(notebookId: String): Notebook? {
        return _notebooks.value.firstOrNull { it.id == notebookId }
    }

    fun createNotebook(
        title: String,
        folderId: String? = null,
        coverColorHex: String = "#3B5BDB",
        coverStyle: CoverStyle = CoverStyle.ARCHIVAL,
        template: PaperTemplate = _settings.value.defaultTemplate,
        paperColor: PaperColor = _settings.value.defaultPaperColor
    ): Notebook {
        val now = System.currentTimeMillis()
        val notebook = Notebook(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifEmpty { "Untitled Notebook" },
            folderId = folderId,
            coverColorHex = coverColorHex,
            coverStyle = coverStyle,
            template = template,
            paperColor = paperColor,
            isStarred = false,
            isPdfNotebook = false,
            pdfFilePath = null,
            pages = listOf(
                NotePage(
                    id = UUID.randomUUID().toString(),
                    index = 0,
                    template = template,
                    paperColor = paperColor
                )
            ),
            voiceMemos = emptyList(),
            createdAt = now,
            updatedAt = now
        )
        synchronized(stateLock) {
            _notebooks.value = listOf(notebook) + _notebooks.value
        }
        scheduleSave()
        return notebook
    }

    fun createPdfNotebook(
        title: String,
        pdfFilePath: String,
        pageCount: Int,
        folderId: String? = null,
        coverColorHex: String = "#4D7C6B"
    ): Notebook {
        val now = System.currentTimeMillis()
        val safePageCount = pageCount.coerceAtLeast(1)
        val pages = (0 until safePageCount).map { idx ->
            NotePage(
                id = UUID.randomUUID().toString(),
                index = idx,
                template = PaperTemplate.BLANK,
                paperColor = PaperColor.WHITE,
                pdfPageIndex = idx
            )
        }
        val notebook = Notebook(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifEmpty { "Imported PDF" },
            folderId = folderId,
            coverColorHex = coverColorHex,
            coverStyle = CoverStyle.MINIMAL_BADGE,
            template = PaperTemplate.BLANK,
            paperColor = PaperColor.WHITE,
            isStarred = false,
            isPdfNotebook = true,
            pdfFilePath = pdfFilePath,
            pages = pages,
            voiceMemos = emptyList(),
            createdAt = now,
            updatedAt = now
        )
        synchronized(stateLock) {
            _notebooks.value = listOf(notebook) + _notebooks.value
        }
        scheduleSave()
        return notebook
    }

    fun updateNotebook(notebook: Notebook) {
        val updated = notebook.copy(updatedAt = System.currentTimeMillis())
        synchronized(stateLock) {
            _notebooks.value = _notebooks.value.map {
                if (it.id == updated.id) updated else it
            }
        }
        scheduleSave()
    }

    fun renameNotebook(notebookId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        mutateNotebook(notebookId) { it.copy(title = trimmed) }
    }

    fun moveNotebookToFolder(notebookId: String, folderId: String?) {
        mutateNotebook(notebookId) { it.copy(folderId = folderId) }
    }

    fun toggleStar(notebookId: String) {
        mutateNotebook(notebookId) { it.copy(isStarred = !it.isStarred) }
    }

    fun updateNotebookTags(notebookId: String, tags: List<String>) {
        val cleaned = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        mutateNotebook(notebookId) { it.copy(tags = cleaned) }
    }

    fun deleteNotebook(notebookId: String) {
        synchronized(stateLock) {
            _notebooks.value = _notebooks.value.filterNot { it.id == notebookId }
        }
        scheduleSave()
    }

    fun searchNotebooks(query: String): List<Notebook> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return _notebooks.value
        return _notebooks.value.filter { nb ->
            nb.title.lowercase().contains(q) ||
                nb.tags.any { it.lowercase().contains(q) } ||
                nb.pages.any { page ->
                    page.ocrText.lowercase().contains(q) ||
                        page.textElements.any { it.text.lowercase().contains(q) } ||
                        page.stickyNotes.any { it.text.lowercase().contains(q) }
                } ||
                nb.voiceMemos.any { it.title.lowercase().contains(q) }
        }
    }

    fun searchAll(query: String): List<SearchHit> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val folderNames = _folders.value.associate { it.id to it.name }
        val hits = mutableListOf<SearchHit>()

        for (nb in _notebooks.value) {
            if (nb.title.lowercase().contains(q)) {
                hits.add(
                    SearchHit(
                        notebookId = nb.id,
                        notebookTitle = nb.title,
                        pageIndex = 0,
                        snippet = nb.title,
                        matchType = "Title"
                    )
                )
            }
            nb.tags.firstOrNull { it.lowercase().contains(q) }?.let { tag ->
                hits.add(
                    SearchHit(
                        notebookId = nb.id,
                        notebookTitle = nb.title,
                        pageIndex = 0,
                        snippet = "#$tag",
                        matchType = "Tag"
                    )
                )
            }
            val folderName = nb.folderId?.let { folderNames[it] }
            if (folderName != null && folderName.lowercase().contains(q)) {
                hits.add(
                    SearchHit(
                        notebookId = nb.id,
                        notebookTitle = nb.title,
                        pageIndex = 0,
                        snippet = folderName,
                        matchType = "Folder"
                    )
                )
            }
            for (page in nb.pages) {
                page.textElements.forEach { el ->
                    if (el.text.lowercase().contains(q)) {
                        hits.add(
                            SearchHit(
                                notebookId = nb.id,
                                notebookTitle = nb.title,
                                pageIndex = page.index,
                                snippet = buildSnippet(el.text, q),
                                matchType = "Text"
                            )
                        )
                    }
                }
                page.stickyNotes.forEach { note ->
                    if (note.text.lowercase().contains(q)) {
                        hits.add(
                            SearchHit(
                                notebookId = nb.id,
                                notebookTitle = nb.title,
                                pageIndex = page.index,
                                snippet = buildSnippet(note.text, q),
                                matchType = "Sticky Note"
                            )
                        )
                    }
                }
                if (page.ocrText.isNotBlank() && page.ocrText.lowercase().contains(q)) {
                    hits.add(
                        SearchHit(
                            notebookId = nb.id,
                            notebookTitle = nb.title,
                            pageIndex = page.index,
                            snippet = buildSnippet(page.ocrText, q),
                            matchType = "Handwriting OCR"
                        )
                    )
                }
            }
            nb.voiceMemos.forEach { memo ->
                if (memo.title.lowercase().contains(q)) {
                    hits.add(
                        SearchHit(
                            notebookId = nb.id,
                            notebookTitle = nb.title,
                            pageIndex = memo.pageIndex,
                            snippet = memo.title,
                            matchType = "Voice Memo"
                        )
                    )
                }
            }
        }
        return hits
    }

    // -------------------------------------------------------------------------
    // Page Operations
    // -------------------------------------------------------------------------

    fun addPage(
        notebookId: String,
        afterIndex: Int? = null,
        template: PaperTemplate? = null,
        paperColor: PaperColor? = null
    ): NotePage? {
        var created: NotePage? = null
        mutateNotebook(notebookId) { nb ->
            val newPage = NotePage(
                id = UUID.randomUUID().toString(),
                index = nb.pages.size,
                template = template ?: nb.template,
                paperColor = paperColor ?: nb.paperColor
            )
            created = newPage
            val mutable = nb.pages.toMutableList()
            val insertAt = if (afterIndex != null && afterIndex in mutable.indices) {
                afterIndex + 1
            } else {
                mutable.size
            }
            mutable.add(insertAt, newPage)
            nb.copy(pages = reindexPages(mutable))
        }
        return created
    }

    fun appendPdfPages(notebookId: String, pdfFilePath: String, pdfPageCount: Int) {
        val count = pdfPageCount.coerceAtLeast(1)
        mutateNotebook(notebookId) { nb ->
            val startIdx = nb.pages.size
            val newPages = (0 until count).map { offset ->
                NotePage(
                    id = UUID.randomUUID().toString(),
                    index = startIdx + offset,
                    template = PaperTemplate.BLANK,
                    paperColor = PaperColor.WHITE,
                    pdfPageIndex = offset
                )
            }
            nb.copy(
                isPdfNotebook = true,
                pdfFilePath = nb.pdfFilePath ?: pdfFilePath,
                pages = reindexPages(nb.pages + newPages)
            )
        }
    }

    fun duplicatePage(notebookId: String, pageIndex: Int): NotePage? {
        var duplicated: NotePage? = null
        mutateNotebook(notebookId) { nb ->
            val source = nb.pages.getOrNull(pageIndex) ?: return@mutateNotebook nb
            val copy = source.copy(
                id = UUID.randomUUID().toString(),
                strokes = source.strokes.map { it.copy(id = UUID.randomUUID().toString()) },
                shapes = source.shapes.map { it.copy(id = UUID.randomUUID().toString()) },
                textElements = source.textElements.map { it.copy(id = UUID.randomUUID().toString()) },
                stickyNotes = source.stickyNotes.map { it.copy(id = UUID.randomUUID().toString()) },
                imageElements = source.imageElements.map { it.copy(id = UUID.randomUUID().toString()) },
                tapes = source.tapes.map { it.copy(id = UUID.randomUUID().toString()) },
                stickers = source.stickers.map { it.copy(id = UUID.randomUUID().toString()) },
                links = source.links.map { it.copy(id = UUID.randomUUID().toString()) }
            )
            duplicated = copy
            val mutable = nb.pages.toMutableList()
            mutable.add((pageIndex + 1).coerceAtMost(mutable.size), copy)
            nb.copy(pages = reindexPages(mutable))
        }
        return duplicated
    }

    fun reorderPage(notebookId: String, fromIndex: Int, toIndex: Int) {
        mutateNotebook(notebookId) { nb ->
            if (fromIndex !in nb.pages.indices || toIndex !in nb.pages.indices || fromIndex == toIndex) {
                return@mutateNotebook nb
            }
            val mutable = nb.pages.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            nb.copy(pages = reindexPages(mutable))
        }
    }

    fun deletePage(notebookId: String, pageIndex: Int) {
        mutateNotebook(notebookId) { nb ->
            if (nb.pages.size <= 1 || pageIndex !in nb.pages.indices) {
                return@mutateNotebook nb
            }
            val mutable = nb.pages.toMutableList()
            mutable.removeAt(pageIndex)
            nb.copy(pages = reindexPages(mutable))
        }
    }

    fun toggleBookmark(notebookId: String, pageIndex: Int) {
        mutatePage(notebookId, pageIndex) { it.copy(isBookmarked = !it.isBookmarked) }
    }

    fun rotatePage(notebookId: String, pageIndex: Int) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(rotationDegrees = (page.rotationDegrees + 90) % 360)
        }
    }

    fun updatePageOcrText(notebookId: String, pageIndex: Int, text: String) {
        mutatePage(notebookId, pageIndex) { it.copy(ocrText = text) }
    }

    fun updatePageTemplate(
        notebookId: String,
        pageIndex: Int,
        template: PaperTemplate,
        paperColor: PaperColor
    ) {
        mutatePage(notebookId, pageIndex) {
            it.copy(template = template, paperColor = paperColor)
        }
    }

    fun updatePage(notebookId: String, page: NotePage) {
        mutateNotebook(notebookId) { nb ->
            val updatedPages = nb.pages.map { existing ->
                if (existing.id == page.id) page else existing
            }
            nb.copy(pages = reindexPages(updatedPages))
        }
    }

    // -------------------------------------------------------------------------
    // Layer CRUD
    // -------------------------------------------------------------------------

    fun addLayer(notebookId: String, pageIndex: Int, name: String? = null): Layer? {
        var created: Layer? = null
        mutatePage(notebookId, pageIndex) { page ->
            val layer = Layer(
                id = UUID.randomUUID().toString(),
                name = name?.trim()?.takeIf { it.isNotEmpty() } ?: "Layer ${page.layers.size + 1}",
                isVisible = true,
                isLocked = false,
                opacity = 1f,
                order = page.layers.size
            )
            created = layer
            page.copy(
                layers = page.layers + layer,
                activeLayerId = layer.id
            )
        }
        return created
    }

    fun updateLayer(notebookId: String, pageIndex: Int, layer: Layer) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(
                layers = page.layers.map { if (it.id == layer.id) layer else it }
            )
        }
    }

    fun deleteLayer(notebookId: String, pageIndex: Int, layerId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            if (page.layers.size <= 1) return@mutatePage page
            val remaining = page.layers
                .filterNot { it.id == layerId }
                .mapIndexed { idx, l -> l.copy(order = idx) }
            val nextActive = if (page.activeLayerId == layerId) {
                remaining.first().id
            } else {
                page.activeLayerId
            }
            page.copy(
                layers = remaining,
                activeLayerId = nextActive,
                strokes = page.strokes.filterNot { it.layerId == layerId },
                shapes = page.shapes.filterNot { it.layerId == layerId },
                textElements = page.textElements.filterNot { it.layerId == layerId },
                stickyNotes = page.stickyNotes.filterNot { it.layerId == layerId },
                imageElements = page.imageElements.filterNot { it.layerId == layerId },
                tapes = page.tapes.filterNot { it.layerId == layerId },
                stickers = page.stickers.filterNot { it.layerId == layerId },
                links = page.links.filterNot { it.layerId == layerId }
            )
        }
    }

    fun setActiveLayer(notebookId: String, pageIndex: Int, layerId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            if (page.layers.any { it.id == layerId }) {
                page.copy(activeLayerId = layerId)
            } else {
                page
            }
        }
    }

    fun reorderLayers(notebookId: String, pageIndex: Int, orderedLayerIds: List<String>) {
        mutatePage(notebookId, pageIndex) { page ->
            val byId = page.layers.associateBy { it.id }
            val reordered = orderedLayerIds.mapNotNull { byId[it] }
            val leftovers = page.layers.filterNot { it.id in orderedLayerIds }
            val finalLayers = (reordered + leftovers).mapIndexed { idx, layer ->
                layer.copy(order = idx)
            }
            page.copy(layers = finalLayers)
        }
    }

    // -------------------------------------------------------------------------
    // Canvas Element Mutations
    // -------------------------------------------------------------------------

    fun addStroke(notebookId: String, pageIndex: Int, stroke: Stroke) {
        mutatePage(notebookId, pageIndex) { it.copy(strokes = it.strokes + stroke) }
    }

    fun removeStroke(notebookId: String, pageIndex: Int, strokeId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(strokes = page.strokes.filterNot { it.id == strokeId })
        }
    }

    fun addShape(notebookId: String, pageIndex: Int, shape: ShapeElement) {
        mutatePage(notebookId, pageIndex) { it.copy(shapes = it.shapes + shape) }
    }

    fun removeShape(notebookId: String, pageIndex: Int, shapeId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(shapes = page.shapes.filterNot { it.id == shapeId })
        }
    }

    fun addTextElement(notebookId: String, pageIndex: Int, element: TextElement) {
        mutatePage(notebookId, pageIndex) { it.copy(textElements = it.textElements + element) }
    }

    fun updateTextElement(notebookId: String, pageIndex: Int, element: TextElement) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(textElements = page.textElements.map { if (it.id == element.id) element else it })
        }
    }

    fun removeTextElement(notebookId: String, pageIndex: Int, elementId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(textElements = page.textElements.filterNot { it.id == elementId })
        }
    }

    fun addStickyNote(notebookId: String, pageIndex: Int, note: StickyNote) {
        mutatePage(notebookId, pageIndex) { it.copy(stickyNotes = it.stickyNotes + note) }
    }

    fun updateStickyNote(notebookId: String, pageIndex: Int, note: StickyNote) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(stickyNotes = page.stickyNotes.map { if (it.id == note.id) note else it })
        }
    }

    fun removeStickyNote(notebookId: String, pageIndex: Int, noteId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(stickyNotes = page.stickyNotes.filterNot { it.id == noteId })
        }
    }

    fun addImageElement(notebookId: String, pageIndex: Int, image: ImageElement) {
        mutatePage(notebookId, pageIndex) { it.copy(imageElements = it.imageElements + image) }
    }

    fun updateImageElement(notebookId: String, pageIndex: Int, image: ImageElement) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(imageElements = page.imageElements.map { if (it.id == image.id) image else it })
        }
    }

    fun removeImageElement(notebookId: String, pageIndex: Int, imageId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(imageElements = page.imageElements.filterNot { it.id == imageId })
        }
    }

    // -------------------------------------------------------------------------
    // Recall Tape CRUD
    // -------------------------------------------------------------------------

    fun addTape(notebookId: String, pageIndex: Int, tape: TapeElement) {
        mutatePage(notebookId, pageIndex) { it.copy(tapes = it.tapes + tape) }
    }

    fun updateTape(notebookId: String, pageIndex: Int, tape: TapeElement) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(tapes = page.tapes.map { if (it.id == tape.id) tape else it })
        }
    }

    fun toggleTapeRevealed(notebookId: String, pageIndex: Int, tapeId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(
                tapes = page.tapes.map {
                    if (it.id == tapeId) it.copy(isRevealed = !it.isRevealed) else it
                }
            )
        }
    }

    fun setAllTapesRevealed(notebookId: String, pageIndex: Int, revealed: Boolean) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(tapes = page.tapes.map { it.copy(isRevealed = revealed) })
        }
    }

    fun removeTape(notebookId: String, pageIndex: Int, tapeId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(tapes = page.tapes.filterNot { it.id == tapeId })
        }
    }

    // -------------------------------------------------------------------------
    // Sticker CRUD
    // -------------------------------------------------------------------------

    fun addSticker(notebookId: String, pageIndex: Int, sticker: StickerElement) {
        mutatePage(notebookId, pageIndex) { it.copy(stickers = it.stickers + sticker) }
    }

    fun updateSticker(notebookId: String, pageIndex: Int, sticker: StickerElement) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(stickers = page.stickers.map { if (it.id == sticker.id) sticker else it })
        }
    }

    fun removeSticker(notebookId: String, pageIndex: Int, stickerId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(stickers = page.stickers.filterNot { it.id == stickerId })
        }
    }

    // -------------------------------------------------------------------------
    // Page Links CRUD
    // -------------------------------------------------------------------------

    fun addLink(notebookId: String, pageIndex: Int, link: PageLink) {
        mutatePage(notebookId, pageIndex) { it.copy(links = it.links + link) }
    }

    fun removeLink(notebookId: String, pageIndex: Int, linkId: String) {
        mutatePage(notebookId, pageIndex) { page ->
            page.copy(links = page.links.filterNot { it.id == linkId })
        }
    }

    // -------------------------------------------------------------------------
    // Voice Memos & Markers
    // -------------------------------------------------------------------------

    fun addVoiceMemo(notebookId: String, memo: VoiceMemo) {
        mutateNotebook(notebookId) { it.copy(voiceMemos = it.voiceMemos + memo) }
    }

    fun addVoiceMarker(notebookId: String, memoId: String, marker: VoiceMarker) {
        mutateNotebook(notebookId) { nb ->
            nb.copy(
                voiceMemos = nb.voiceMemos.map { memo ->
                    if (memo.id == memoId) {
                        memo.copy(markers = (memo.markers + marker).sortedBy { it.timeMs })
                    } else {
                        memo
                    }
                }
            )
        }
    }

    fun removeVoiceMemo(notebookId: String, memoId: String) {
        mutateNotebook(notebookId) { nb ->
            nb.copy(voiceMemos = nb.voiceMemos.filterNot { it.id == memoId })
        }
    }

    // -------------------------------------------------------------------------
    // Pen Presets CRUD
    // -------------------------------------------------------------------------

    fun addPenPreset(preset: PenPreset) {
        synchronized(stateLock) {
            _penPresets.value = _penPresets.value + preset
        }
        scheduleSave()
    }

    fun updatePenPreset(preset: PenPreset) {
        synchronized(stateLock) {
            _penPresets.value = _penPresets.value.map {
                if (it.id == preset.id) preset else it
            }
        }
        scheduleSave()
    }

    fun removePenPreset(presetId: String) {
        synchronized(stateLock) {
            _penPresets.value = _penPresets.value.filterNot { it.id == presetId }
        }
        scheduleSave()
    }

    // -------------------------------------------------------------------------
    // Flashcards CRUD & Spaced Repetition
    // -------------------------------------------------------------------------

    fun addFlashcard(card: Flashcard) {
        synchronized(stateLock) {
            _flashcards.value = listOf(card) + _flashcards.value
        }
        scheduleSave()
    }

    fun updateFlashcard(card: Flashcard) {
        synchronized(stateLock) {
            _flashcards.value = _flashcards.value.map {
                if (it.id == card.id) card else it
            }
        }
        scheduleSave()
    }

    /**
     * Simple SM-2 style interval update.
     * quality: 0 = Again (10m), 1 = Hard (12h), 2 = Good (1d * 2^ease), 3 = Easy (3d * 2^ease)
     */
    fun reviewFlashcard(id: String, quality: Int) {
        val now = System.currentTimeMillis()
        synchronized(stateLock) {
            _flashcards.value = _flashcards.value.map { card ->
                if (card.id != id) return@map card
                val clamped = quality.coerceIn(0, 3)
                val (newEase, intervalMs) = when (clamped) {
                    0 -> 0 to 10L * 60L * 1000L
                    1 -> card.easeLevel.coerceAtLeast(0) to 12L * 3600L * 1000L
                    2 -> (card.easeLevel + 1).coerceAtMost(8) to
                        (DAY_MS * (1L shl card.easeLevel.coerceIn(0, 6)))
                    else -> (card.easeLevel + 2).coerceAtMost(8) to
                        (3L * DAY_MS * (1L shl card.easeLevel.coerceIn(0, 5)))
                }
                card.copy(easeLevel = newEase, nextReviewAt = now + intervalMs)
            }
        }
        scheduleSave()
    }

    fun deleteFlashcard(id: String) {
        synchronized(stateLock) {
            _flashcards.value = _flashcards.value.filterNot { it.id == id }
        }
        scheduleSave()
    }

    // -------------------------------------------------------------------------
    // App Settings
    // -------------------------------------------------------------------------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        synchronized(stateLock) {
            _settings.value = transform(_settings.value)
        }
        scheduleSave()
    }

    // -------------------------------------------------------------------------
    // Persistence & Backup Helpers
    // -------------------------------------------------------------------------

    fun getDatabaseFile(): File = dbFile

    suspend fun reloadFromDisk() {
        persistMutex.withLock {
            loadFromDiskOrSeed()
        }
    }

    suspend fun saveNow() {
        val snapshotFolders: List<Folder>
        val snapshotNotebooks: List<Notebook>
        val snapshotPresets: List<PenPreset>
        val snapshotFlashcards: List<Flashcard>
        val snapshotSettings: AppSettings
        synchronized(stateLock) {
            snapshotFolders = _folders.value
            snapshotNotebooks = _notebooks.value
            snapshotPresets = _penPresets.value
            snapshotFlashcards = _flashcards.value
            snapshotSettings = _settings.value
        }
        persistMutex.withLock {
            writeJsonToDisk(
                folders = snapshotFolders,
                notebooks = snapshotNotebooks,
                penPresets = snapshotPresets,
                flashcards = snapshotFlashcards,
                settings = snapshotSettings
            )
        }
    }

    private fun scheduleSave() {
        ioScope.launch {
            saveNow()
        }
    }

    private fun mutateNotebook(notebookId: String, transform: (Notebook) -> Notebook) {
        val now = System.currentTimeMillis()
        synchronized(stateLock) {
            _notebooks.value = _notebooks.value.map { nb ->
                if (nb.id == notebookId) {
                    val transformed = transform(nb)
                    if (transformed !== nb) transformed.copy(updatedAt = now) else nb
                } else {
                    nb
                }
            }
        }
        scheduleSave()
    }

    private fun mutatePage(notebookId: String, pageIndex: Int, transform: (NotePage) -> NotePage) {
        mutateNotebook(notebookId) { nb ->
            if (pageIndex !in nb.pages.indices) return@mutateNotebook nb
            val updatedPages = nb.pages.mapIndexed { idx, page ->
                if (idx == pageIndex) transform(page) else page
            }
            nb.copy(pages = updatedPages)
        }
    }

    private fun reindexPages(pages: List<NotePage>): List<NotePage> {
        return pages.mapIndexed { idx, page -> page.copy(index = idx) }
    }

    private fun buildSnippet(text: String, queryLower: String): String {
        val clean = text.replace("\n", " ").trim()
        val idx = clean.lowercase().indexOf(queryLower)
        if (idx < 0 || clean.length <= 90) return clean.take(90)
        val start = (idx - 25).coerceAtLeast(0)
        val end = (idx + queryLower.length + 45).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return prefix + clean.substring(start, end) + suffix
    }

    private fun loadFromDiskOrSeed() {
        if (!dbFile.exists()) {
            seedStarterData()
            return
        }
        try {
            val raw = dbFile.readText(Charsets.UTF_8)
            val root = JSONObject(raw)
            val loadedFolders = root.optJSONArray("folders")?.let(::parseFolders) ?: emptyList()
            val loadedNotebooks = root.optJSONArray("notebooks")?.let(::parseNotebooks) ?: emptyList()
            val loadedPresets = root.optJSONArray("penPresets")?.let(::parsePenPresets)
                ?.takeIf { it.isNotEmpty() }
                ?: defaultPenPresets()
            val loadedFlashcards = root.optJSONArray("flashcards")?.let(::parseFlashcards)
                ?: defaultFlashcards()
            val loadedSettings = root.optJSONObject("settings")?.let(::parseSettings)
                ?: AppSettings()
            synchronized(stateLock) {
                _folders.value = loadedFolders
                _notebooks.value = loadedNotebooks
                _penPresets.value = loadedPresets
                _flashcards.value = loadedFlashcards
                _settings.value = loadedSettings
            }
        } catch (_: Exception) {
            seedStarterData()
        }
    }

    private fun writeJsonToDisk(
        folders: List<Folder>,
        notebooks: List<Notebook>,
        penPresets: List<PenPreset>,
        flashcards: List<Flashcard>,
        settings: AppSettings
    ) {
        try {
            val root = JSONObject().apply {
                put("version", DB_VERSION)
                put("folders", serializeFolders(folders))
                put("notebooks", serializeNotebooks(notebooks))
                put("penPresets", serializePenPresets(penPresets))
                put("flashcards", serializeFlashcards(flashcards))
                put("settings", serializeSettings(settings))
            }
            if (!context.filesDir.exists()) {
                context.filesDir.mkdirs()
            }
            tempFile.writeText(root.toString(), Charsets.UTF_8)
            if (dbFile.exists()) {
                dbFile.delete()
            }
            tempFile.renameTo(dbFile)
        } catch (_: Exception) {
            // Keep app responsive even if disk write fails transiently
        }
    }

    private fun defaultPenPresets(): List<PenPreset> = listOf(
        PenPreset(
            id = "preset-fountain-ink",
            tool = ToolType.FOUNTAIN_PEN,
            colorArgb = 0xFF18181B,
            width = 3.8f,
            alpha = 1f,
            label = "Ink"
        ),
        PenPreset(
            id = "preset-ballpoint-indigo",
            tool = ToolType.BALLPOINT,
            colorArgb = 0xFF3B5BDB,
            width = 3.0f,
            alpha = 1f,
            label = "Blue"
        ),
        PenPreset(
            id = "preset-pencil-graphite",
            tool = ToolType.PENCIL,
            colorArgb = 0xFF52525B,
            width = 3.2f,
            alpha = 0.85f,
            label = "Pencil"
        ),
        PenPreset(
            id = "preset-highlighter-sun",
            tool = ToolType.HIGHLIGHTER,
            colorArgb = 0xFFFDE047,
            width = 20f,
            alpha = 0.35f,
            label = "Highlight"
        )
    )

    private fun defaultFlashcards(): List<Flashcard> {
        val now = System.currentTimeMillis()
        return listOf(
            Flashcard(
                id = "card-calc-1",
                deckName = "Calculus & Linear Algebra",
                front = "What does A·v = λ·v mean geometrically?",
                back = "Vector v stays along its own span direction under linear transform A and is scaled by factor λ (the eigenvalue).",
                sourceNotebookId = "notebook-calculus",
                sourcePageIndex = 0,
                easeLevel = 0,
                nextReviewAt = now,
                createdAt = now - 3_600_000L * 3
            ),
            Flashcard(
                id = "card-calc-2",
                deckName = "Calculus & Linear Algebra",
                front = "What equation finds the eigenvalues of matrix A?",
                back = "The characteristic equation: det(A - λI) = 0.",
                sourceNotebookId = "notebook-calculus",
                sourcePageIndex = 0,
                easeLevel = 0,
                nextReviewAt = now,
                createdAt = now - 3_600_000L * 2
            ),
            Flashcard(
                id = "card-calc-3",
                deckName = "Calculus & Linear Algebra",
                front = "When is an n×n matrix A diagonalizable?",
                back = "When it has n linearly independent eigenvectors (equivalently, geometric multiplicity equals algebraic multiplicity for every eigenvalue).",
                sourceNotebookId = "notebook-calculus",
                sourcePageIndex = 1,
                easeLevel = 0,
                nextReviewAt = now,
                createdAt = now - 3_600_000L
            )
        )
    }

    private fun seedStarterData() {
        val now = System.currentTimeMillis()
        val coursesFolder = Folder(
            id = "folder-courses",
            name = "Courses",
            colorHex = "#3B5BDB",
            createdAt = now - DAY_MS * 4
        )
        val researchFolder = Folder(
            id = "folder-research",
            name = "Research & Projects",
            colorHex = "#4D7C6B",
            createdAt = now - DAY_MS * 2
        )
        val personalFolder = Folder(
            id = "folder-personal",
            name = "Personal Journal",
            colorHex = "#B45309",
            createdAt = now - DAY_MS
        )

        val sampleWaveStroke = Stroke(
            id = "stroke-sample-curve",
            tool = ToolType.FOUNTAIN_PEN,
            colorArgb = 0xFF3B5BDB,
            width = 4.5f,
            alpha = 1f,
            points = listOf(
                StrokePoint(270f, 360f, 0.7f, now),
                StrokePoint(310f, 330f, 0.85f, now + 10),
                StrokePoint(360f, 290f, 1.0f, now + 20),
                StrokePoint(420f, 265f, 0.95f, now + 30),
                StrokePoint(490f, 262f, 0.9f, now + 40),
                StrokePoint(555f, 285f, 0.85f, now + 50),
                StrokePoint(610f, 330f, 0.8f, now + 60),
                StrokePoint(665f, 358f, 0.75f, now + 70)
            )
        )

        val sampleHighlightStroke = Stroke(
            id = "stroke-sample-highlight",
            tool = ToolType.HIGHLIGHTER,
            colorArgb = 0xFFFDE047,
            width = 22f,
            alpha = 0.38f,
            points = listOf(
                StrokePoint(245f, 152f, 1f, now),
                StrokePoint(360f, 152f, 1f, now + 10),
                StrokePoint(480f, 152f, 1f, now + 20),
                StrokePoint(590f, 152f, 1f, now + 30)
            )
        )

        val calculusNotebook = Notebook(
            id = "notebook-calculus",
            title = "Calculus & Linear Algebra",
            folderId = coursesFolder.id,
            coverColorHex = "#3B5BDB",
            coverStyle = CoverStyle.ARCHIVAL,
            template = PaperTemplate.CORNELL,
            paperColor = PaperColor.WARM_IVORY,
            isStarred = true,
            isPdfNotebook = false,
            tags = listOf("math", "exam-prep"),
            pages = listOf(
                NotePage(
                    id = "page-calc-1",
                    index = 0,
                    template = PaperTemplate.CORNELL,
                    paperColor = PaperColor.WARM_IVORY,
                    isBookmarked = true,
                    strokes = listOf(sampleHighlightStroke, sampleWaveStroke),
                    shapes = listOf(
                        ShapeElement(
                            id = "shape-axis-x",
                            shapeType = ShapeType.ARROW,
                            colorArgb = 0xFF334155,
                            width = 3f,
                            startX = 250f,
                            startY = 380f,
                            endX = 695f,
                            endY = 380f
                        ),
                        ShapeElement(
                            id = "shape-axis-y",
                            shapeType = ShapeType.ARROW,
                            colorArgb = 0xFF334155,
                            width = 3f,
                            startX = 270f,
                            startY = 420f,
                            endX = 270f,
                            endY = 230f
                        )
                    ),
                    textElements = listOf(
                        TextElement(
                            id = "text-calc-title",
                            text = "Eigenvalues & Fundamental Theorem",
                            x = 245f,
                            y = 70f,
                            width = 480f,
                            colorArgb = 0xFF1C1C1F,
                            fontSizeSp = 20f,
                            isBold = true
                        ),
                        TextElement(
                            id = "text-calc-cue",
                            text = "Key Question:\nWhat does A·v = λ·v mean geometrically?",
                            x = 36f,
                            y = 140f,
                            width = 180f,
                            colorArgb = 0xFF3B5BDB,
                            fontSizeSp = 13f,
                            isBold = true
                        ),
                        TextElement(
                            id = "text-calc-body",
                            text = "Integral intuition: area under f(x) accumulates rate of change.\n\nEigenvectors keep their span direction under linear transform A; eigenvalues scale them by λ.",
                            x = 245f,
                            y = 128f,
                            width = 480f,
                            colorArgb = 0xFF1C1C1F,
                            fontSizeSp = 15f,
                            isBold = false
                        )
                    ),
                    stickyNotes = listOf(
                        StickyNote(
                            id = "sticky-exam-tip",
                            text = "Exam tip:\nAlways check det(A - λI) = 0 first, then solve (A - λI)v = 0.",
                            x = 460f,
                            y = 450f,
                            colorHex = "#FEF08A",
                            width = 230f,
                            height = 150f
                        )
                    )
                ),
                NotePage(
                    id = "page-calc-2",
                    index = 1,
                    template = PaperTemplate.GRID,
                    paperColor = PaperColor.WHITE,
                    textElements = listOf(
                        TextElement(
                            id = "text-calc-p2",
                            text = "Practice Problems — Matrix Diagonalization",
                            x = 60f,
                            y = 64f,
                            width = 520f,
                            colorArgb = 0xFF1C1C1F,
                            fontSizeSp = 18f,
                            isBold = true
                        )
                    )
                )
            ),
            createdAt = now - DAY_MS * 3,
            updatedAt = now - 3_600_000L
        )

        val quickIdeasNotebook = Notebook(
            id = "notebook-ideas",
            title = "Project Sketchbook",
            folderId = researchFolder.id,
            coverColorHex = "#4D7C6B",
            coverStyle = CoverStyle.MONO_FRAME,
            template = PaperTemplate.DOT_GRID,
            paperColor = PaperColor.SAGE_MIST,
            isStarred = false,
            tags = listOf("design", "ideas"),
            pages = listOf(
                NotePage(
                    id = "page-ideas-1",
                    index = 0,
                    template = PaperTemplate.DOT_GRID,
                    paperColor = PaperColor.SAGE_MIST,
                    textElements = listOf(
                        TextElement(
                            id = "text-ideas-1",
                            text = "Architecture brainstorming & quick wireframes",
                            x = 64f,
                            y = 70f,
                            width = 480f,
                            colorArgb = 0xFF1C1C1F,
                            fontSizeSp = 17f,
                            isBold = true
                        )
                    )
                )
            ),
            createdAt = now - DAY_MS * 2,
            updatedAt = now - 7_200_000L
        )

        synchronized(stateLock) {
            _folders.value = listOf(coursesFolder, researchFolder, personalFolder)
            _notebooks.value = listOf(calculusNotebook, quickIdeasNotebook)
            _penPresets.value = defaultPenPresets()
            _flashcards.value = defaultFlashcards()
            _settings.value = AppSettings()
        }
        scheduleSave()
    }

    // -------------------------------------------------------------------------
    // JSON Serialization Helpers
    // -------------------------------------------------------------------------

    private fun serializeFolders(folders: List<Folder>): JSONArray {
        val arr = JSONArray()
        folders.forEach { folder ->
            arr.put(
                JSONObject().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("colorHex", folder.colorHex)
                    put("createdAt", folder.createdAt)
                }
            )
        }
        return arr
    }

    private fun parseFolders(arr: JSONArray): List<Folder> {
        val result = mutableListOf<Folder>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                Folder(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Folder"),
                    colorHex = obj.optString("colorHex", "#3B5BDB"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return result
    }

    private fun serializeNotebooks(notebooks: List<Notebook>): JSONArray {
        val arr = JSONArray()
        notebooks.forEach { nb ->
            arr.put(
                JSONObject().apply {
                    put("id", nb.id)
                    put("title", nb.title)
                    put("folderId", nb.folderId ?: JSONObject.NULL)
                    put("coverColorHex", nb.coverColorHex)
                    put("coverStyle", nb.coverStyle.name)
                    put("template", nb.template.name)
                    put("paperColor", nb.paperColor.name)
                    put("isStarred", nb.isStarred)
                    put("isPdfNotebook", nb.isPdfNotebook)
                    put("pdfFilePath", nb.pdfFilePath ?: JSONObject.NULL)
                    put("tags", JSONArray(nb.tags))
                    put("pages", serializePages(nb.pages))
                    put("voiceMemos", serializeVoiceMemos(nb.voiceMemos))
                    put("createdAt", nb.createdAt)
                    put("updatedAt", nb.updatedAt)
                }
            )
        }
        return arr
    }

    private fun parseNotebooks(arr: JSONArray): List<Notebook> {
        val result = mutableListOf<Notebook>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val pages = obj.optJSONArray("pages")?.let(::parsePages)
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(NotePage(index = 0))
            result.add(
                Notebook(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "Notebook"),
                    folderId = if (obj.isNull("folderId")) null else obj.optString("folderId"),
                    coverColorHex = obj.optString("coverColorHex", "#3B5BDB"),
                    coverStyle = enumValueOrDefault(obj.optString("coverStyle"), CoverStyle.ARCHIVAL),
                    template = enumValueOrDefault(obj.optString("template"), PaperTemplate.DOT_GRID),
                    paperColor = enumValueOrDefault(obj.optString("paperColor"), PaperColor.WARM_IVORY),
                    isStarred = obj.optBoolean("isStarred", false),
                    isPdfNotebook = obj.optBoolean("isPdfNotebook", false),
                    pdfFilePath = if (obj.isNull("pdfFilePath")) null else obj.optString("pdfFilePath"),
                    pages = pages,
                    voiceMemos = obj.optJSONArray("voiceMemos")?.let(::parseVoiceMemos) ?: emptyList(),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    tags = obj.optJSONArray("tags")?.let(::parseStringList) ?: emptyList()
                )
            )
        }
        return result
    }

    private fun serializePages(pages: List<NotePage>): JSONArray {
        val arr = JSONArray()
        pages.forEach { page ->
            arr.put(
                JSONObject().apply {
                    put("id", page.id)
                    put("index", page.index)
                    put("template", page.template.name)
                    put("paperColor", page.paperColor.name)
                    put("pdfPageIndex", page.pdfPageIndex ?: JSONObject.NULL)
                    put("isBookmarked", page.isBookmarked)
                    put("strokes", serializeStrokes(page.strokes))
                    put("shapes", serializeShapes(page.shapes))
                    put("textElements", serializeTextElements(page.textElements))
                    put("stickyNotes", serializeStickyNotes(page.stickyNotes))
                    put("imageElements", serializeImageElements(page.imageElements))
                    put("layers", serializeLayers(page.layers))
                    put("activeLayerId", page.activeLayerId)
                    put("tapes", serializeTapes(page.tapes))
                    put("stickers", serializeStickers(page.stickers))
                    put("links", serializeLinks(page.links))
                    put("ocrText", page.ocrText)
                    put("rotationDegrees", page.rotationDegrees)
                }
            )
        }
        return arr
    }

    private fun parsePages(arr: JSONArray): List<NotePage> {
        val result = mutableListOf<NotePage>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val parsedLayers = obj.optJSONArray("layers")?.let(::parseLayers)
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(Layer(id = DEFAULT_LAYER_ID, name = "Layer 1", order = 0))
            val activeLayerId = obj.optString("activeLayerId", parsedLayers.first().id)
                .takeIf { id -> parsedLayers.any { it.id == id } }
                ?: parsedLayers.first().id

            result.add(
                NotePage(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    index = obj.optInt("index", i),
                    template = enumValueOrDefault(obj.optString("template"), PaperTemplate.DOT_GRID),
                    paperColor = enumValueOrDefault(obj.optString("paperColor"), PaperColor.WARM_IVORY),
                    pdfPageIndex = if (obj.isNull("pdfPageIndex")) null else obj.optInt("pdfPageIndex"),
                    isBookmarked = obj.optBoolean("isBookmarked", false),
                    strokes = obj.optJSONArray("strokes")?.let(::parseStrokes) ?: emptyList(),
                    shapes = obj.optJSONArray("shapes")?.let(::parseShapes) ?: emptyList(),
                    textElements = obj.optJSONArray("textElements")?.let(::parseTextElements) ?: emptyList(),
                    stickyNotes = obj.optJSONArray("stickyNotes")?.let(::parseStickyNotes) ?: emptyList(),
                    imageElements = obj.optJSONArray("imageElements")?.let(::parseImageElements) ?: emptyList(),
                    layers = parsedLayers,
                    activeLayerId = activeLayerId,
                    tapes = obj.optJSONArray("tapes")?.let(::parseTapes) ?: emptyList(),
                    stickers = obj.optJSONArray("stickers")?.let(::parseStickers) ?: emptyList(),
                    links = obj.optJSONArray("links")?.let(::parseLinks) ?: emptyList(),
                    ocrText = obj.optString("ocrText", ""),
                    rotationDegrees = obj.optInt("rotationDegrees", 0)
                )
            )
        }
        return result
    }

    private fun serializeLayers(layers: List<Layer>): JSONArray {
        val arr = JSONArray()
        layers.forEach { layer ->
            arr.put(
                JSONObject().apply {
                    put("id", layer.id)
                    put("name", layer.name)
                    put("isVisible", layer.isVisible)
                    put("isLocked", layer.isLocked)
                    put("opacity", layer.opacity.toDouble())
                    put("order", layer.order)
                }
            )
        }
        return arr
    }

    private fun parseLayers(arr: JSONArray): List<Layer> {
        val result = mutableListOf<Layer>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                Layer(
                    id = obj.optString("id", DEFAULT_LAYER_ID),
                    name = obj.optString("name", "Layer ${i + 1}"),
                    isVisible = obj.optBoolean("isVisible", true),
                    isLocked = obj.optBoolean("isLocked", false),
                    opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                    order = obj.optInt("order", i)
                )
            )
        }
        return result.sortedBy { it.order }
    }

    private fun serializeStrokes(strokes: List<Stroke>): JSONArray {
        val arr = JSONArray()
        strokes.forEach { stroke ->
            val ptsArr = JSONArray()
            stroke.points.forEach { pt ->
                ptsArr.put(
                    JSONObject().apply {
                        put("x", pt.x.toDouble())
                        put("y", pt.y.toDouble())
                        put("p", pt.pressure.toDouble())
                        put("t", pt.timestamp)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", stroke.id)
                    put("tool", stroke.tool.name)
                    put("colorArgb", stroke.colorArgb)
                    put("width", stroke.width.toDouble())
                    put("alpha", stroke.alpha.toDouble())
                    put("layerId", stroke.layerId)
                    put("points", ptsArr)
                }
            )
        }
        return arr
    }

    private fun parseStrokes(arr: JSONArray): List<Stroke> {
        val result = mutableListOf<Stroke>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val ptsArr = obj.optJSONArray("points") ?: JSONArray()
            val pts = ArrayList<StrokePoint>(ptsArr.length())
            for (j in 0 until ptsArr.length()) {
                val pObj = ptsArr.optJSONObject(j) ?: continue
                pts.add(
                    StrokePoint(
                        x = pObj.optDouble("x", 0.0).toFloat(),
                        y = pObj.optDouble("y", 0.0).toFloat(),
                        pressure = pObj.optDouble("p", 1.0).toFloat(),
                        timestamp = pObj.optLong("t", 0L)
                    )
                )
            }
            result.add(
                Stroke(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    tool = enumValueOrDefault(obj.optString("tool"), ToolType.FOUNTAIN_PEN),
                    colorArgb = obj.optLong("colorArgb", 0xFF1C1C1F),
                    width = obj.optDouble("width", 4.0).toFloat(),
                    alpha = obj.optDouble("alpha", 1.0).toFloat(),
                    points = pts,
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeShapes(shapes: List<ShapeElement>): JSONArray {
        val arr = JSONArray()
        shapes.forEach { shape ->
            arr.put(
                JSONObject().apply {
                    put("id", shape.id)
                    put("shapeType", shape.shapeType.name)
                    put("colorArgb", shape.colorArgb)
                    put("width", shape.width.toDouble())
                    put("startX", shape.startX.toDouble())
                    put("startY", shape.startY.toDouble())
                    put("endX", shape.endX.toDouble())
                    put("endY", shape.endY.toDouble())
                    put("isFilled", shape.isFilled)
                    put("layerId", shape.layerId)
                }
            )
        }
        return arr
    }

    private fun parseShapes(arr: JSONArray): List<ShapeElement> {
        val result = mutableListOf<ShapeElement>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                ShapeElement(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    shapeType = enumValueOrDefault(obj.optString("shapeType"), ShapeType.RECT),
                    colorArgb = obj.optLong("colorArgb", 0xFF3B5BDB),
                    width = obj.optDouble("width", 4.0).toFloat(),
                    startX = obj.optDouble("startX", 0.0).toFloat(),
                    startY = obj.optDouble("startY", 0.0).toFloat(),
                    endX = obj.optDouble("endX", 0.0).toFloat(),
                    endY = obj.optDouble("endY", 0.0).toFloat(),
                    isFilled = obj.optBoolean("isFilled", false),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeTextElements(elements: List<TextElement>): JSONArray {
        val arr = JSONArray()
        elements.forEach { el ->
            arr.put(
                JSONObject().apply {
                    put("id", el.id)
                    put("text", el.text)
                    put("x", el.x.toDouble())
                    put("y", el.y.toDouble())
                    put("width", el.width.toDouble())
                    put("colorArgb", el.colorArgb)
                    put("fontSizeSp", el.fontSizeSp.toDouble())
                    put("isBold", el.isBold)
                    put("isItalic", el.isItalic)
                    put("isChecklist", el.isChecklist)
                    put("checkedItems", JSONArray(el.checkedItems))
                    put("layerId", el.layerId)
                }
            )
        }
        return arr
    }

    private fun parseTextElements(arr: JSONArray): List<TextElement> {
        val result = mutableListOf<TextElement>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                TextElement(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    text = obj.optString("text", ""),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    width = obj.optDouble("width", 260.0).toFloat(),
                    colorArgb = obj.optLong("colorArgb", 0xFF1C1C1F),
                    fontSizeSp = obj.optDouble("fontSizeSp", 16.0).toFloat(),
                    isBold = obj.optBoolean("isBold", false),
                    isItalic = obj.optBoolean("isItalic", false),
                    isChecklist = obj.optBoolean("isChecklist", false),
                    checkedItems = obj.optJSONArray("checkedItems")?.let(::parseBooleanList) ?: emptyList(),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeStickyNotes(notes: List<StickyNote>): JSONArray {
        val arr = JSONArray()
        notes.forEach { note ->
            arr.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("text", note.text)
                    put("x", note.x.toDouble())
                    put("y", note.y.toDouble())
                    put("colorHex", note.colorHex)
                    put("width", note.width.toDouble())
                    put("height", note.height.toDouble())
                    put("layerId", note.layerId)
                }
            )
        }
        return arr
    }

    private fun parseStickyNotes(arr: JSONArray): List<StickyNote> {
        val result = mutableListOf<StickyNote>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                StickyNote(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    text = obj.optString("text", ""),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    colorHex = obj.optString("colorHex", "#FEF08A"),
                    width = obj.optDouble("width", 190.0).toFloat(),
                    height = obj.optDouble("height", 170.0).toFloat(),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeImageElements(images: List<ImageElement>): JSONArray {
        val arr = JSONArray()
        images.forEach { img ->
            arr.put(
                JSONObject().apply {
                    put("id", img.id)
                    put("filePath", img.filePath)
                    put("x", img.x.toDouble())
                    put("y", img.y.toDouble())
                    put("width", img.width.toDouble())
                    put("height", img.height.toDouble())
                    put("rotation", img.rotation.toDouble())
                    put("layerId", img.layerId)
                }
            )
        }
        return arr
    }

    private fun parseImageElements(arr: JSONArray): List<ImageElement> {
        val result = mutableListOf<ImageElement>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                ImageElement(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    filePath = obj.optString("filePath", ""),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    width = obj.optDouble("width", 260.0).toFloat(),
                    height = obj.optDouble("height", 200.0).toFloat(),
                    rotation = obj.optDouble("rotation", 0.0).toFloat(),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeTapes(tapes: List<TapeElement>): JSONArray {
        val arr = JSONArray()
        tapes.forEach { tape ->
            arr.put(
                JSONObject().apply {
                    put("id", tape.id)
                    put("x", tape.x.toDouble())
                    put("y", tape.y.toDouble())
                    put("width", tape.width.toDouble())
                    put("height", tape.height.toDouble())
                    put("colorHex", tape.colorHex)
                    put("isRevealed", tape.isRevealed)
                    put("layerId", tape.layerId)
                }
            )
        }
        return arr
    }

    private fun parseTapes(arr: JSONArray): List<TapeElement> {
        val result = mutableListOf<TapeElement>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                TapeElement(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    width = obj.optDouble("width", 240.0).toFloat(),
                    height = obj.optDouble("height", 48.0).toFloat(),
                    colorHex = obj.optString("colorHex", "#94A3B8"),
                    isRevealed = obj.optBoolean("isRevealed", false),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeStickers(stickers: List<StickerElement>): JSONArray {
        val arr = JSONArray()
        stickers.forEach { sticker ->
            arr.put(
                JSONObject().apply {
                    put("id", sticker.id)
                    put("stickerType", sticker.stickerType.name)
                    put("x", sticker.x.toDouble())
                    put("y", sticker.y.toDouble())
                    put("size", sticker.size.toDouble())
                    put("colorArgb", sticker.colorArgb)
                    put("rotation", sticker.rotation.toDouble())
                    put("layerId", sticker.layerId)
                }
            )
        }
        return arr
    }

    private fun parseStickers(arr: JSONArray): List<StickerElement> {
        val result = mutableListOf<StickerElement>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                StickerElement(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    stickerType = enumValueOrDefault(obj.optString("stickerType"), StickerType.STAR),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    size = obj.optDouble("size", 96.0).toFloat(),
                    colorArgb = obj.optLong("colorArgb", 0xFF3B5BDB),
                    rotation = obj.optDouble("rotation", 0.0).toFloat(),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeLinks(links: List<PageLink>): JSONArray {
        val arr = JSONArray()
        links.forEach { link ->
            arr.put(
                JSONObject().apply {
                    put("id", link.id)
                    put("label", link.label)
                    put("x", link.x.toDouble())
                    put("y", link.y.toDouble())
                    put("targetNotebookId", link.targetNotebookId ?: JSONObject.NULL)
                    put("targetPageIndex", link.targetPageIndex ?: JSONObject.NULL)
                    put("externalUrl", link.externalUrl ?: JSONObject.NULL)
                    put("layerId", link.layerId)
                }
            )
        }
        return arr
    }

    private fun parseLinks(arr: JSONArray): List<PageLink> {
        val result = mutableListOf<PageLink>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                PageLink(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    label = obj.optString("label", "Link"),
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    targetNotebookId = if (obj.isNull("targetNotebookId")) null else obj.optString("targetNotebookId"),
                    targetPageIndex = if (obj.isNull("targetPageIndex")) null else obj.optInt("targetPageIndex"),
                    externalUrl = if (obj.isNull("externalUrl")) null else obj.optString("externalUrl"),
                    layerId = obj.optString("layerId", DEFAULT_LAYER_ID)
                )
            )
        }
        return result
    }

    private fun serializeVoiceMemos(memos: List<VoiceMemo>): JSONArray {
        val arr = JSONArray()
        memos.forEach { memo ->
            val markersArr = JSONArray()
            memo.markers.forEach { m ->
                markersArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("timeMs", m.timeMs)
                        put("pageIndex", m.pageIndex)
                        put("label", m.label)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", memo.id)
                    put("title", memo.title)
                    put("filePath", memo.filePath)
                    put("durationMs", memo.durationMs)
                    put("pageIndex", memo.pageIndex)
                    put("createdAt", memo.createdAt)
                    put("markers", markersArr)
                }
            )
        }
        return arr
    }

    private fun parseVoiceMemos(arr: JSONArray): List<VoiceMemo> {
        val result = mutableListOf<VoiceMemo>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val markers = obj.optJSONArray("markers")?.let { mArr ->
                val list = mutableListOf<VoiceMarker>()
                for (j in 0 until mArr.length()) {
                    val mObj = mArr.optJSONObject(j) ?: continue
                    list.add(
                        VoiceMarker(
                            id = mObj.optString("id", UUID.randomUUID().toString()),
                            timeMs = mObj.optLong("timeMs", 0L),
                            pageIndex = mObj.optInt("pageIndex", 0),
                            label = mObj.optString("label", "")
                        )
                    )
                }
                list
            } ?: emptyList()
            result.add(
                VoiceMemo(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "Voice Memo"),
                    filePath = obj.optString("filePath", ""),
                    durationMs = obj.optLong("durationMs", 0L),
                    pageIndex = obj.optInt("pageIndex", 0),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    markers = markers
                )
            )
        }
        return result
    }

    private fun serializePenPresets(presets: List<PenPreset>): JSONArray {
        val arr = JSONArray()
        presets.forEach { preset ->
            arr.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("tool", preset.tool.name)
                    put("colorArgb", preset.colorArgb)
                    put("width", preset.width.toDouble())
                    put("alpha", preset.alpha.toDouble())
                    put("label", preset.label)
                }
            )
        }
        return arr
    }

    private fun parsePenPresets(arr: JSONArray): List<PenPreset> {
        val result = mutableListOf<PenPreset>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                PenPreset(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    tool = enumValueOrDefault(obj.optString("tool"), ToolType.FOUNTAIN_PEN),
                    colorArgb = obj.optLong("colorArgb", 0xFF18181B),
                    width = obj.optDouble("width", 4.0).toFloat(),
                    alpha = obj.optDouble("alpha", 1.0).toFloat(),
                    label = obj.optString("label", "")
                )
            )
        }
        return result
    }

    private fun serializeFlashcards(cards: List<Flashcard>): JSONArray {
        val arr = JSONArray()
        cards.forEach { card ->
            arr.put(
                JSONObject().apply {
                    put("id", card.id)
                    put("deckName", card.deckName)
                    put("front", card.front)
                    put("back", card.back)
                    put("sourceNotebookId", card.sourceNotebookId ?: JSONObject.NULL)
                    put("sourcePageIndex", card.sourcePageIndex ?: JSONObject.NULL)
                    put("easeLevel", card.easeLevel)
                    put("nextReviewAt", card.nextReviewAt)
                    put("createdAt", card.createdAt)
                }
            )
        }
        return arr
    }

    private fun parseFlashcards(arr: JSONArray): List<Flashcard> {
        val result = mutableListOf<Flashcard>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                Flashcard(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    deckName = obj.optString("deckName", "General"),
                    front = obj.optString("front", ""),
                    back = obj.optString("back", ""),
                    sourceNotebookId = if (obj.isNull("sourceNotebookId")) null else obj.optString("sourceNotebookId"),
                    sourcePageIndex = if (obj.isNull("sourcePageIndex")) null else obj.optInt("sourcePageIndex"),
                    easeLevel = obj.optInt("easeLevel", 0),
                    nextReviewAt = obj.optLong("nextReviewAt", 0L),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return result
    }

    private fun serializeSettings(s: AppSettings): JSONObject = JSONObject().apply {
        put("darkMode", s.darkMode)
        put("accentHex", s.accentHex)
        put("defaultTemplate", s.defaultTemplate.name)
        put("defaultPaperColor", s.defaultPaperColor.name)
        put("defaultStylusOnly", s.defaultStylusOnly)
        put("toolbarPosition", s.toolbarPosition.name)
        put("autoShapeSnap", s.autoShapeSnap)
        put("eraseHighlighterOnly", s.eraseHighlighterOnly)
        put("showRuler", s.showRuler)
        put("showZoomBox", s.showZoomBox)
        put("gridColumns", s.gridColumns)
    }

    private fun parseSettings(obj: JSONObject): AppSettings = AppSettings(
        darkMode = obj.optBoolean("darkMode", false),
        accentHex = obj.optString("accentHex", "#3B5BDB"),
        defaultTemplate = enumValueOrDefault(obj.optString("defaultTemplate"), PaperTemplate.DOT_GRID),
        defaultPaperColor = enumValueOrDefault(obj.optString("defaultPaperColor"), PaperColor.WARM_IVORY),
        defaultStylusOnly = obj.optBoolean("defaultStylusOnly", false),
        toolbarPosition = enumValueOrDefault(obj.optString("toolbarPosition"), ToolbarPosition.BOTTOM),
        autoShapeSnap = obj.optBoolean("autoShapeSnap", true),
        eraseHighlighterOnly = obj.optBoolean("eraseHighlighterOnly", false),
        showRuler = obj.optBoolean("showRuler", false),
        showZoomBox = obj.optBoolean("showZoomBox", false),
        gridColumns = obj.optInt("gridColumns", 2).coerceIn(1, 4)
    )

    private fun parseStringList(arr: JSONArray): List<String> {
        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i)
            if (s.isNotBlank()) result.add(s)
        }
        return result
    }

    private fun parseBooleanList(arr: JSONArray): List<Boolean> {
        val result = mutableListOf<Boolean>()
        for (i in 0 until arr.length()) {
            result.add(arr.optBoolean(i, false))
        }
        return result
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return try {
            enumValueOf<T>(value)
        } catch (_: IllegalArgumentException) {
            default
        }
    }

    companion object {
        private const val DB_FILE_NAME = "opennotes_db.json"
        private const val DB_VERSION = 2
        private const val DAY_MS = 86_400_000L
    }
}
