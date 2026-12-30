package com.opennotes.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.opennotes.app.data.NoteRepository
import com.opennotes.app.engine.AudioEngine
import com.opennotes.app.engine.ExportEngine
import com.opennotes.app.engine.OcrStudyEngine
import com.opennotes.app.engine.PdfEngine
import com.opennotes.app.model.ImageElement
import com.opennotes.app.model.NotePage
import com.opennotes.app.model.Notebook
import com.opennotes.app.model.PageLink
import com.opennotes.app.model.PaperColor
import com.opennotes.app.model.PaperTemplate
import com.opennotes.app.model.PenPreset
import com.opennotes.app.model.StickerElement
import com.opennotes.app.model.StickyNote
import com.opennotes.app.model.Stroke
import com.opennotes.app.model.TextElement
import com.opennotes.app.model.ToolConfig
import com.opennotes.app.model.ToolType
import com.opennotes.app.model.ToolbarPosition
import com.opennotes.app.model.VoiceMarker
import com.opennotes.app.model.VoiceMemo
import com.opennotes.app.ui.canvas.NoteCanvas
import com.opennotes.app.ui.canvas.PAGE_HEIGHT
import com.opennotes.app.ui.canvas.PAGE_WIDTH
import com.opennotes.app.ui.canvas.RulerState
import com.opennotes.app.ui.canvas.ZoomBoxView
import com.opennotes.app.ui.canvas.computeStrokesBounds
import com.opennotes.app.ui.components.ColorSwatchDot
import com.opennotes.app.ui.components.FloatingPill
import com.opennotes.app.ui.components.HairlineCard
import com.opennotes.app.ui.components.HairlineWidth
import com.opennotes.app.ui.components.MinimalIconButton
import com.opennotes.app.ui.theme.BrandRose
import com.opennotes.app.ui.theme.EditorBackdropDark
import com.opennotes.app.ui.theme.EditorBackdropLight
import com.opennotes.app.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val PinnedInkColors: List<Long> = listOf(
    0xFF0B141C, // Obsidian Ink
    0xFF007AFF, // Electric Blue
    0xFFE5484D  // Clean Red
)

private val ExtendedInkSwatches: List<Long> = listOf(
    0xFF0B141C,
    0xFF007AFF,
    0xFFE5484D,
    0xFF16A34A,
    0xFFEA580C,
    0xFF6366F1,
    0xFFFFFFFF
)

private val TapeColorSwatches = listOf("#94A3B8", "#CBD5E1", "#E9D5FF", "#BBF7D0", "#FDE68A")
private val PlaybackSpeeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private const val MAX_UNDO_STACK = 40

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    notebookId: String,
    initialPageIndex: Int = 0,
    openTabs: List<Notebook> = emptyList(),
    onSelectTab: (String) -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onAddTabNotebook: (String) -> Unit = {},
    repository: NoteRepository,
    pdfEngine: PdfEngine,
    exportEngine: ExportEngine,
    audioEngine: AudioEngine,
    ocrStudyEngine: OcrStudyEngine,
    onNavigateToNotebook: (notebookId: String, pageIndex: Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val editorBackdrop = if (isDark) EditorBackdropDark else EditorBackdropLight

    val notebooks by repository.notebooks.collectAsState()
    val settings by repository.settings.collectAsState()
    val penPresets by repository.penPresets.collectAsState()
    val flashcards by repository.flashcards.collectAsState()

    val notebook = notebooks.firstOrNull { it.id == notebookId }
    if (notebook == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val effectiveTabs = if (openTabs.isNotEmpty()) openTabs else listOf(notebook)

    var currentPageIndex by rememberSaveable(notebookId) {
        mutableIntStateOf(initialPageIndex.coerceIn(0, (notebook.pages.size - 1).coerceAtLeast(0)))
    }
    LaunchedEffect(notebookId, initialPageIndex) {
        currentPageIndex = initialPageIndex.coerceIn(0, (notebook.pages.size - 1).coerceAtLeast(0))
    }

    val safePageIndex = currentPageIndex.coerceIn(0, (notebook.pages.size - 1).coerceAtLeast(0))
    val currentPage = notebook.pages[safePageIndex]

    var toolConfig by remember(notebookId) {
        mutableStateOf(
            ToolConfig(
                colorArgb = if (isDark) 0xFFF4F5F5 else 0xFF0B141C,
                stylusOnly = settings.defaultStylusOnly,
                autoShapeSnap = settings.autoShapeSnap,
                eraseHighlighterOnly = settings.eraseHighlighterOnly
            )
        )
    }
    LaunchedEffect(settings.autoShapeSnap, settings.eraseHighlighterOnly) {
        toolConfig = toolConfig.copy(
            autoShapeSnap = settings.autoShapeSnap,
            eraseHighlighterOnly = settings.eraseHighlighterOnly
        )
    }

    var focusMode by rememberSaveable { mutableStateOf(false) }
    var toolbarCollapsed by rememberSaveable { mutableStateOf(false) }
    var showToolOptions by rememberSaveable { mutableStateOf(false) }
    var showAddTabMenu by remember { mutableStateOf(false) }
    var splitNotebookId by rememberSaveable { mutableStateOf<String?>(null) }
    var splitPageIndex by rememberSaveable { mutableIntStateOf(0) }
    var showSplitPicker by remember { mutableStateOf(false) }

    // Ruler & ZoomBox states
    var rulerState by remember { mutableStateOf<RulerState?>(if (settings.showRuler) RulerState() else null) }
    var zoomBoxRect by remember {
        mutableStateOf<Rect?>(if (settings.showZoomBox) Rect(80f, 120f, 640f, 340f) else null)
    }

    // Study Timer state
    var timerMode by remember { mutableStateOf(StudyTimerMode.POMODORO) }
    var timerCustomMinutes by remember { mutableIntStateOf(45) }
    var timerSeconds by remember { mutableIntStateOf(25 * 60) }
    var timerRunning by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning, timerMode) {
        while (timerRunning) {
            delay(1000L)
            if (timerMode == StudyTimerMode.STOPWATCH) {
                timerSeconds++
            } else if (timerSeconds > 0) {
                timerSeconds--
            } else {
                timerRunning = false
                snackbarHostState.showSnackbar("Timer complete!")
            }
        }
    }

    // Page-level Undo/Redo snapshot stacks keyed by page ID
    val undoStacks = remember(notebookId) { mutableStateMapOf<String, List<NotePage>>() }
    val redoStacks = remember(notebookId) { mutableStateMapOf<String, List<NotePage>>() }

    fun pushUndoSnapshot(page: NotePage) {
        val current = undoStacks[page.id].orEmpty()
        undoStacks[page.id] = if (current.size >= MAX_UNDO_STACK) current.drop(1) + page else current + page
        redoStacks[page.id] = emptyList()
    }

    fun performUndo() {
        val stack = undoStacks[currentPage.id].orEmpty()
        if (stack.isEmpty()) return
        val prev = stack.last()
        undoStacks[currentPage.id] = stack.dropLast(1)
        redoStacks[currentPage.id] = redoStacks[currentPage.id].orEmpty() + currentPage
        repository.updatePage(notebook.id, prev)
    }

    fun performRedo() {
        val stack = redoStacks[currentPage.id].orEmpty()
        if (stack.isEmpty()) return
        val next = stack.last()
        redoStacks[currentPage.id] = stack.dropLast(1)
        undoStacks[currentPage.id] = undoStacks[currentPage.id].orEmpty() + currentPage
        repository.updatePage(notebook.id, next)
    }

    // Async PDF rendering for primary pane
    var pdfBitmap by remember(notebook.pdfFilePath, currentPage.pdfPageIndex, currentPage.rotationDegrees) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(notebook.pdfFilePath, currentPage.pdfPageIndex, currentPage.rotationDegrees) {
        val pdfPath = notebook.pdfFilePath
        val pdfIdx = currentPage.pdfPageIndex
        if (pdfPath != null && pdfIdx != null) {
            pdfBitmap = withContext(Dispatchers.IO) {
                pdfEngine.renderPdfPage(pdfPath, pdfIdx, 1200, 1600, currentPage.rotationDegrees)
            }
        } else {
            pdfBitmap = null
        }
    }

    // Split-screen secondary pane PDF bitmap
    val splitNotebook = splitNotebookId?.let { id -> notebooks.firstOrNull { it.id == id } }
    val safeSplitPageIdx = splitNotebook?.let { splitPageIndex.coerceIn(0, (it.pages.size - 1).coerceAtLeast(0)) } ?: 0
    val splitPage = splitNotebook?.pages?.getOrNull(safeSplitPageIdx)
    var splitPdfBitmap by remember(splitNotebook?.pdfFilePath, splitPage?.pdfPageIndex, splitPage?.rotationDegrees) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(splitNotebook?.pdfFilePath, splitPage?.pdfPageIndex, splitPage?.rotationDegrees) {
        val path = splitNotebook?.pdfFilePath
        val idx = splitPage?.pdfPageIndex
        if (path != null && idx != null) {
            splitPdfBitmap = withContext(Dispatchers.IO) {
                pdfEngine.renderPdfPage(path, idx, 900, 1200, splitPage.rotationDegrees)
            }
        } else {
            splitPdfBitmap = null
        }
    }

    // Menus & Sheets
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var shareMenuExpanded by remember { mutableStateOf(false) }
    var showPagesSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showFlashcardsSheet by remember { mutableStateOf(false) }
    var showOcrSheet by remember { mutableStateOf(false) }
    var lassoOcrText by remember { mutableStateOf<String?>(null) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    // Pending element creations
    var pendingTextBoxCoords by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var pendingStickyCoords by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var pendingImageCoords by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var pendingLinkCoords by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val coords = pendingImageCoords
        pendingImageCoords = null
        if (uri == null || coords == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) { exportEngine.copyImageFromUri(uri) }
            if (savedPath != null) {
                pushUndoSnapshot(currentPage)
                repository.addImageElement(
                    notebook.id,
                    safePageIndex,
                    ImageElement(
                        filePath = savedPath,
                        x = coords.first,
                        y = coords.second,
                        layerId = currentPage.activeLayerId
                    )
                )
            } else {
                snackbarHostState.showSnackbar("Could not insert image.")
            }
        }
    }

    val appendPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isExporting = true
            val name = withContext(Dispatchers.IO) {
                resolveEditorDisplayName(context, uri) ?: "Appended PDF"
            }
            val result = withContext(Dispatchers.IO) {
                pdfEngine.importPdfFromUri(uri, name.removeSuffix(".pdf"))
            }
            isExporting = false
            if (result != null) {
                repository.appendPdfPages(notebook.id, result.first, result.second)
                snackbarHostState.showSnackbar("Appended ${result.second} PDF pages.")
            } else {
                snackbarHostState.showSnackbar("Could not append PDF.")
            }
        }
    }

    // Audio flows
    val isRecording by audioEngine.isRecording.collectAsState()
    val isPlaying by audioEngine.isPlaying.collectAsState()
    val currentlyPlayingId by audioEngine.currentlyPlayingId.collectAsState()
    val amplitude by audioEngine.amplitude.collectAsState()
    val playbackPosMs by audioEngine.currentPositionMs.collectAsState()
    val playbackDurMs by audioEngine.durationMs.collectAsState()
    val playbackSpeed by audioEngine.playbackSpeed.collectAsState()

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (audioEngine.startRecording() == null) {
                scope.launch { snackbarHostState.showSnackbar("Could not start recording.") }
            }
        } else {
            scope.launch { snackbarHostState.showSnackbar("Microphone permission required.") }
        }
    }

    val canUndo = undoStacks[currentPage.id]?.isNotEmpty() == true
    val canRedo = redoStacks[currentPage.id]?.isNotEmpty() == true
    val allTapesRevealed = currentPage.tapes.isNotEmpty() && currentPage.tapes.all { it.isRevealed }
    val activeToolbarPos = settings.toolbarPosition

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(editorBackdrop)
    ) {
        // ---- Browser-Style Multi-Document Tab Bar (hidden in Focus Mode) ----
        AnimatedVisibility(visible = !focusMode, enter = fadeIn(), exit = fadeOut()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinimalIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Library",
                        size = 34.dp,
                        iconSize = 19.dp,
                        onClick = onBack
                    )

                    // Scrollable open document tabs
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        effectiveTabs.forEach { tabNb ->
                            val isActive = tabNb.id == notebook.id
                            val tabBg = if (isActive) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tabBg)
                                    .clickable {
                                        if (isActive) showRenameDialog = true else onSelectTab(tabNb.id)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tabNb.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(if (isActive) 128.dp else 96.dp)
                                )
                                if (effectiveTabs.size > 1) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close tab",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .clickable { onCloseTab(tabNb.id) }
                                    )
                                }
                            }
                        }

                        // "+" quick open another notebook tab
                        Box {
                            MinimalIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Open another note",
                                size = 28.dp,
                                iconSize = 16.dp,
                                onClick = { showAddTabMenu = true }
                            )
                            DropdownMenu(
                                expanded = showAddTabMenu,
                                onDismissRequest = { showAddTabMenu = false }
                            ) {
                                val closedNotebooks = notebooks.filter { nb ->
                                    effectiveTabs.none { it.id == nb.id }
                                }
                                closedNotebooks.take(8).forEach { nb ->
                                    DropdownMenuItem(
                                        text = { Text(nb.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                        onClick = {
                                            showAddTabMenu = false
                                            onAddTabNotebook(nb.id)
                                        }
                                    )
                                }
                                if (closedNotebooks.isNotEmpty()) {
                                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                                }
                                DropdownMenuItem(
                                    text = { Text("New Blank Note") },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    onClick = {
                                        showAddTabMenu = false
                                        val created = repository.createNotebook(
                                            title = "Untitled Note",
                                            template = settings.defaultTemplate,
                                            paperColor = settings.defaultPaperColor
                                        )
                                        onAddTabNotebook(created.id)
                                    }
                                )
                            }
                        }
                    }

                    // Compact right actions: Share, Focus, More
                    Box {
                        MinimalIconButton(
                            icon = Icons.Rounded.IosShare,
                            contentDescription = "Share / Export",
                            size = 32.dp,
                            iconSize = 17.dp,
                            onClick = { shareMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = shareMenuExpanded,
                            onDismissRequest = { shareMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export PDF") },
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    shareMenuExpanded = false
                                    scope.launch {
                                        isExporting = true
                                        val file = withContext(Dispatchers.IO) {
                                            exportEngine.exportNotebookToPdf(notebook, pdfEngine, fileName = notebook.title)
                                        }
                                        isExporting = false
                                        if (file != null) exportEngine.shareFile(file, "application/pdf", "Share PDF")
                                        else snackbarHostState.showSnackbar("Export failed.")
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Page PNG") },
                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                onClick = {
                                    shareMenuExpanded = false
                                    scope.launch {
                                        isExporting = true
                                        val file = withContext(Dispatchers.IO) {
                                            exportEngine.exportPageToPng(
                                                page = currentPage,
                                                pdfBackground = pdfBitmap,
                                                fileName = "${notebook.title}_p${safePageIndex + 1}"
                                            )
                                        }
                                        isExporting = false
                                        if (file != null) exportEngine.shareFile(file, "image/png", "Share PNG")
                                        else snackbarHostState.showSnackbar("Export failed.")
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Markdown") },
                                leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                onClick = {
                                    shareMenuExpanded = false
                                    scope.launch {
                                        isExporting = true
                                        val file = withContext(Dispatchers.IO) {
                                            exportEngine.exportNotebookToMarkdown(notebook)
                                        }
                                        isExporting = false
                                        if (file != null) exportEngine.shareFile(file, "text/markdown", "Share Markdown")
                                        else snackbarHostState.showSnackbar("Export failed.")
                                    }
                                }
                            )
                        }
                    }
                    MinimalIconButton(
                        icon = Icons.Rounded.Fullscreen,
                        contentDescription = "Focus mode",
                        size = 32.dp,
                        iconSize = 18.dp,
                        onClick = { focusMode = true }
                    )
                    Box {
                        MinimalIconButton(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More",
                            size = 32.dp,
                            iconSize = 19.dp,
                            onClick = { moreMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (currentPage.isBookmarked) "Remove Bookmark" else "Bookmark Page") },
                                leadingIcon = {
                                    Icon(
                                        if (currentPage.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = null
                                    )
                                },
                                onClick = { moreMenuExpanded = false; repository.toggleBookmark(notebook.id, safePageIndex) }
                            )
                            DropdownMenuItem(
                                text = { Text("Pages & Bookmarks") },
                                leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; showPagesSheet = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Layers (${currentPage.layers.size})") },
                                leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; showLayersSheet = true }
                            )
                            DropdownMenuItem(
                                text = { Text("OCR & Study Tools") },
                                leadingIcon = { Icon(Icons.Rounded.DocumentScanner, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; lassoOcrText = null; showOcrSheet = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Flashcards") },
                                leadingIcon = { Icon(Icons.Rounded.Style, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; showFlashcardsSheet = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Voice Memos") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = if (isRecording) BrandRose else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { moreMenuExpanded = false; showAudioSheet = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Study Timer") },
                                leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; showTimerSheet = true }
                            )
                            HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                            DropdownMenuItem(
                                text = { Text(if (splitNotebookId != null) "Close Split View" else "Split Screen") },
                                leadingIcon = { Icon(Icons.Rounded.ViewColumn, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    if (splitNotebookId != null) splitNotebookId = null else showSplitPicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (rulerState == null) "Show Ruler" else "Hide Ruler") },
                                leadingIcon = { Icon(Icons.Rounded.Straighten, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    rulerState = if (rulerState == null) RulerState() else null
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (zoomBoxRect == null) "Show Zoom Box" else "Hide Zoom Box") },
                                leadingIcon = { Icon(Icons.Rounded.ZoomIn, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    zoomBoxRect = if (zoomBoxRect == null) Rect(80f, 120f, 640f, 340f) else null
                                }
                            )
                            if (currentPage.tapes.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text(if (allTapesRevealed) "Hide All Tape" else "Reveal All Tape") },
                                    leadingIcon = {
                                        Icon(
                                            if (allTapesRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        moreMenuExpanded = false
                                        repository.setAllTapesRevealed(notebook.id, safePageIndex, !allTapesRevealed)
                                    }
                                )
                            }
                            HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                            DropdownMenuItem(
                                text = { Text("Paper Template & Tone") },
                                leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; showTemplateDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Rotate Page 90°") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; repository.rotatePage(notebook.id, safePageIndex) }
                            )
                            DropdownMenuItem(
                                text = { Text("Append PDF Pages") },
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; appendPdfLauncher.launch(arrayOf("application/pdf")) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (toolConfig.stylusOnly) "Stylus-Only: ON" else "Stylus-Only: OFF") },
                                leadingIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    toolConfig = toolConfig.copy(stylusOnly = !toolConfig.stylusOnly)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; showSettingsSheet = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Page", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = { moreMenuExpanded = false; showClearConfirm = true }
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // ---- Canvas Area ----
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(editorBackdrop)
        ) {
            if (splitNotebook != null && splitPage != null) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        PrimaryCanvasPane(
                            page = currentPage,
                            toolConfig = toolConfig,
                            pdfBitmap = pdfBitmap,
                            rulerState = rulerState,
                            onRulerStateChange = { rulerState = it },
                            onRulerClose = { rulerState = null },
                            zoomBoxRect = zoomBoxRect,
                            onZoomBoxRectChange = { zoomBoxRect = it },
                            notebookId = notebook.id,
                            pageIndex = safePageIndex,
                            repository = repository,
                            onUndoSnapshot = { pushUndoSnapshot(currentPage) },
                            onUndo = ::performUndo,
                            onRedo = ::performRedo,
                            onTextBoxTap = { x, y -> pendingTextBoxCoords = x to y },
                            onStickyNoteTap = { x, y -> pendingStickyCoords = x to y },
                            onImageTap = { x, y ->
                                pendingImageCoords = x to y
                                imagePickerLauncher.launch("image/*")
                            },
                            onStickerTap = { x, y ->
                                pushUndoSnapshot(currentPage)
                                repository.addSticker(
                                    notebook.id,
                                    safePageIndex,
                                    StickerElement(
                                        stickerType = toolConfig.activeSticker,
                                        x = x - 48f,
                                        y = y - 48f,
                                        colorArgb = toolConfig.colorArgb,
                                        layerId = currentPage.activeLayerId
                                    )
                                )
                            },
                            onLinkTap = { x, y -> pendingLinkCoords = x to y },
                            onLinkActivate = { link -> handleLinkActivation(context, link, onNavigateToNotebook) },
                            onLassoOcr = { strokes ->
                                runLassoOcr(scope, strokes, currentPage, pdfBitmap, exportEngine, ocrStudyEngine) { text ->
                                    lassoOcrText = text
                                    showOcrSheet = true
                                }
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(HairlineWidth)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NoteCanvas(
                            page = splitPage,
                            toolConfig = toolConfig,
                            pdfBackgroundBitmap = splitPdfBitmap,
                            modifier = Modifier.fillMaxSize(),
                            onStrokeAdded = { repository.addStroke(splitNotebook.id, safeSplitPageIdx, it) },
                            onStrokeRemoved = { repository.removeStroke(splitNotebook.id, safeSplitPageIdx, it) },
                            onStrokesReplaced = { removed, added ->
                                val updated = splitPage.strokes.filterNot { it.id in removed } + added
                                repository.updatePage(splitNotebook.id, splitPage.copy(strokes = updated))
                            },
                            onShapeAdded = { repository.addShape(splitNotebook.id, safeSplitPageIdx, it) },
                            onTextBoxTap = { _, _ -> },
                            onTextBoxUpdated = { repository.updateTextElement(splitNotebook.id, safeSplitPageIdx, it) },
                            onTextBoxDeleted = { repository.removeTextElement(splitNotebook.id, safeSplitPageIdx, it) },
                            onStickyNoteTap = { _, _ -> },
                            onStickyNoteUpdated = { repository.updateStickyNote(splitNotebook.id, safeSplitPageIdx, it) },
                            onStickyNoteDeleted = { repository.removeStickyNote(splitNotebook.id, safeSplitPageIdx, it) },
                            onImageTap = { _, _ -> },
                            onImageUpdated = { repository.updateImageElement(splitNotebook.id, safeSplitPageIdx, it) },
                            onImageDeleted = { repository.removeImageElement(splitNotebook.id, safeSplitPageIdx, it) }
                        )
                        FloatingPill(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                            contentPadding = 3.dp
                        ) {
                            Text(
                                text = "${safeSplitPageIdx + 1}/${splitNotebook.pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            MinimalIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Prev split page",
                                size = 24.dp,
                                iconSize = 13.dp,
                                enabled = safeSplitPageIdx > 0,
                                onClick = { splitPageIndex = (safeSplitPageIdx - 1).coerceAtLeast(0) }
                            )
                            MinimalIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Next split page",
                                size = 24.dp,
                                iconSize = 13.dp,
                                enabled = safeSplitPageIdx < splitNotebook.pages.lastIndex,
                                onClick = { splitPageIndex = (safeSplitPageIdx + 1).coerceAtMost(splitNotebook.pages.lastIndex) }
                            )
                            MinimalIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close split",
                                size = 24.dp,
                                iconSize = 13.dp,
                                onClick = { splitNotebookId = null }
                            )
                        }
                    }
                }
            } else {
                PrimaryCanvasPane(
                    page = currentPage,
                    toolConfig = toolConfig,
                    pdfBitmap = pdfBitmap,
                    rulerState = rulerState,
                    onRulerStateChange = { rulerState = it },
                    onRulerClose = { rulerState = null },
                    zoomBoxRect = zoomBoxRect,
                    onZoomBoxRectChange = { zoomBoxRect = it },
                    notebookId = notebook.id,
                    pageIndex = safePageIndex,
                    repository = repository,
                    onUndoSnapshot = { pushUndoSnapshot(currentPage) },
                    onUndo = ::performUndo,
                    onRedo = ::performRedo,
                    onTextBoxTap = { x, y -> pendingTextBoxCoords = x to y },
                    onStickyNoteTap = { x, y -> pendingStickyCoords = x to y },
                    onImageTap = { x, y ->
                        pendingImageCoords = x to y
                        imagePickerLauncher.launch("image/*")
                    },
                    onStickerTap = { x, y ->
                        pushUndoSnapshot(currentPage)
                        repository.addSticker(
                            notebook.id,
                            safePageIndex,
                            StickerElement(
                                stickerType = toolConfig.activeSticker,
                                x = x - 48f,
                                y = y - 48f,
                                colorArgb = toolConfig.colorArgb,
                                layerId = currentPage.activeLayerId
                            )
                        )
                    },
                    onLinkTap = { x, y -> pendingLinkCoords = x to y },
                    onLinkActivate = { link -> handleLinkActivation(context, link, onNavigateToNotebook) },
                    onLassoOcr = { strokes ->
                        runLassoOcr(scope, strokes, currentPage, pdfBitmap, exportEngine, ocrStudyEngine) { text ->
                            lassoOcrText = text
                            showOcrSheet = true
                        }
                    }
                )
            }

            // Single Clean Liquid Glass Toolbar (hidden in Focus Mode)
            if (!focusMode) {
                val align = when (activeToolbarPos) {
                    ToolbarPosition.TOP -> Alignment.TopCenter
                    ToolbarPosition.BOTTOM -> Alignment.BottomCenter
                    ToolbarPosition.LEFT -> Alignment.CenterStart
                    ToolbarPosition.RIGHT -> Alignment.CenterEnd
                }
                val isVertical = activeToolbarPos == ToolbarPosition.LEFT || activeToolbarPos == ToolbarPosition.RIGHT

                LiquidGlassToolbar(
                    toolConfig = toolConfig,
                    penPresets = penPresets,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    isDark = isDark,
                    isVertical = isVertical,
                    collapsed = toolbarCollapsed,
                    showOptions = showToolOptions,
                    onUndo = ::performUndo,
                    onRedo = ::performRedo,
                    onToggleCollapsed = { toolbarCollapsed = !toolbarCollapsed },
                    onSelectTool = { selected ->
                        if (toolConfig.activeTool == selected) {
                            showToolOptions = !showToolOptions
                        } else {
                            toolConfig = toolConfig.copy(activeTool = selected)
                            showToolOptions = selected.isEraserTool || selected == ToolType.TAPE
                        }
                    },
                    onApplyPreset = { preset ->
                        toolConfig = toolConfig.copy(
                            activeTool = preset.tool,
                            colorArgb = preset.colorArgb,
                            strokeWidth = if (preset.tool == ToolType.HIGHLIGHTER) toolConfig.strokeWidth else preset.width,
                            highlighterWidth = if (preset.tool == ToolType.HIGHLIGHTER) preset.width else toolConfig.highlighterWidth
                        )
                    },
                    onColorSelected = { argb ->
                        if (toolConfig.colorArgb == argb) showPaletteDialog = true
                        else toolConfig = toolConfig.copy(colorArgb = argb)
                    },
                    onOpenPaletteDialog = { showPaletteDialog = true },
                    onOpenStickerSheet = { showStickerSheet = true },
                    onWidthChanged = { w ->
                        toolConfig = when (toolConfig.activeTool) {
                            ToolType.HIGHLIGHTER -> toolConfig.copy(highlighterWidth = w)
                            ToolType.ERASER_STROKE, ToolType.ERASER_PARTIAL -> toolConfig.copy(eraserWidth = w)
                            else -> toolConfig.copy(strokeWidth = w)
                        }
                    },
                    onToggleFilled = { toolConfig = toolConfig.copy(shapeFilled = !toolConfig.shapeFilled) },
                    onToggleEraseHighlighterOnly = {
                        val next = !toolConfig.eraseHighlighterOnly
                        toolConfig = toolConfig.copy(eraseHighlighterOnly = next)
                        repository.updateSettings { it.copy(eraseHighlighterOnly = next) }
                    },
                    onToggleAutoShape = {
                        val next = !toolConfig.autoShapeSnap
                        toolConfig = toolConfig.copy(autoShapeSnap = next)
                        repository.updateSettings { it.copy(autoShapeSnap = next) }
                    },
                    onToggleLaserTrail = { toolConfig = toolConfig.copy(laserTrailMode = !toolConfig.laserTrailMode) },
                    onTapeColorSelected = { hex -> toolConfig = toolConfig.copy(tapeColorHex = hex) },
                    onToggleAllTapes = { repository.setAllTapesRevealed(notebook.id, safePageIndex, !allTapesRevealed) },
                    modifier = Modifier
                        .align(align)
                        .then(
                            when (activeToolbarPos) {
                                ToolbarPosition.TOP -> Modifier.padding(top = 10.dp, start = 12.dp, end = 12.dp)
                                ToolbarPosition.BOTTOM -> Modifier.navigationBarsPadding().padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
                                ToolbarPosition.LEFT -> Modifier.padding(start = 10.dp, top = 12.dp, bottom = 68.dp)
                                ToolbarPosition.RIGHT -> Modifier.padding(end = 10.dp, top = 12.dp, bottom = 68.dp)
                            }
                        )
                )
            }

            // Focus mode exit pill
            if (focusMode) {
                FloatingPill(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    MinimalIconButton(
                        icon = Icons.Rounded.FullscreenExit,
                        contentDescription = "Exit focus mode",
                        size = 32.dp,
                        iconSize = 18.dp,
                        onClick = { focusMode = false }
                    )
                }
            }

            // Floating Pomodoro/Timer corner chip (bottom-left)
            if (timerRunning || (timerMode != StudyTimerMode.STOPWATCH && timerSeconds < 25 * 60 && timerSeconds > 0)) {
                FloatingTimerChip(
                    label = formatTimerSeconds(timerSeconds),
                    isRunning = timerRunning,
                    onClick = { showTimerSheet = true },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(start = 14.dp, bottom = 14.dp)
                )
            }

            // ZoomBoxView docked writing strip
            zoomBoxRect?.let { zRect ->
                ZoomBoxView(
                    page = currentPage,
                    toolConfig = toolConfig,
                    pdfBackgroundBitmap = pdfBitmap,
                    boxRect = zRect,
                    onBoxRectChange = { zoomBoxRect = it },
                    onStrokeAdded = { stroke ->
                        pushUndoSnapshot(currentPage)
                        repository.addStroke(notebook.id, safePageIndex, stroke)
                    },
                    onClose = { zoomBoxRect = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (activeToolbarPos == ToolbarPosition.BOTTOM && !focusMode) 80.dp else 60.dp)
                        .padding(horizontal = 12.dp)
                )
            }

            // Bottom-Right Subtle Floating Page Pill (`‹ 3 / 12 › +`)
            FloatingPill(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = if (activeToolbarPos == ToolbarPosition.BOTTOM && !focusMode) 70.dp else 14.dp),
                contentPadding = 2.dp
            ) {
                MinimalIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Previous page",
                    size = 26.dp,
                    iconSize = 14.dp,
                    enabled = safePageIndex > 0,
                    onClick = { if (safePageIndex > 0) currentPageIndex = safePageIndex - 1 }
                )
                Text(
                    text = "${safePageIndex + 1} / ${notebook.pages.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showPagesSheet = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
                MinimalIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Next page",
                    size = 26.dp,
                    iconSize = 14.dp,
                    enabled = safePageIndex < notebook.pages.lastIndex,
                    onClick = { if (safePageIndex < notebook.pages.lastIndex) currentPageIndex = safePageIndex + 1 }
                )
                MinimalIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Add page",
                    size = 26.dp,
                    iconSize = 15.dp,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        repository.addPage(notebook.id, afterIndex = safePageIndex)
                        currentPageIndex = safePageIndex + 1
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 56.dp, start = 16.dp, end = 16.dp)
            )

            if (isExporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    HairlineCard {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Working…", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }

    // ---- Modal Sheets & Dialogs ----

    if (showPagesSheet) {
        PagesBottomSheet(
            pages = notebook.pages,
            pdfFilePath = notebook.pdfFilePath,
            pdfEngine = pdfEngine,
            currentPageIndex = safePageIndex,
            onDismiss = { showPagesSheet = false },
            onSelectPage = { idx ->
                currentPageIndex = idx
                showPagesSheet = false
            },
            onAddPage = {
                repository.addPage(notebook.id, afterIndex = safePageIndex)
                currentPageIndex = safePageIndex + 1
            },
            onAppendPdf = {
                showPagesSheet = false
                appendPdfLauncher.launch(arrayOf("application/pdf"))
            },
            onRotatePage = { idx -> repository.rotatePage(notebook.id, idx) },
            onDuplicatePage = { idx ->
                repository.duplicatePage(notebook.id, idx)
                currentPageIndex = (idx + 1).coerceAtMost(notebook.pages.size)
            },
            onMovePage = { from, to ->
                repository.reorderPage(notebook.id, from, to)
                if (currentPageIndex == from) currentPageIndex = to
                else if (currentPageIndex == to) currentPageIndex = from
            },
            onToggleBookmark = { idx -> repository.toggleBookmark(notebook.id, idx) },
            onDeletePage = { idx ->
                if (notebook.pages.size > 1) {
                    repository.deletePage(notebook.id, idx)
                    if (currentPageIndex >= notebook.pages.size - 1) {
                        currentPageIndex = (notebook.pages.size - 2).coerceAtLeast(0)
                    }
                }
            }
        )
    }

    if (showAudioSheet) {
        VoiceMemosBottomSheet(
            memos = notebook.voiceMemos,
            currentPageIndex = safePageIndex,
            isRecording = isRecording,
            isPlaying = isPlaying,
            currentlyPlayingId = currentlyPlayingId,
            amplitude = amplitude,
            playbackPositionMs = playbackPosMs,
            playbackDurationMs = playbackDurMs,
            playbackSpeed = playbackSpeed,
            onDismiss = { showAudioSheet = false },
            onStartRecord = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) {
                    if (audioEngine.startRecording() == null) {
                        scope.launch { snackbarHostState.showSnackbar("Could not start recording.") }
                    }
                } else {
                    recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onStopRecord = {
                audioEngine.stopRecording()?.let { (path, dur) ->
                    repository.addVoiceMemo(
                        notebook.id,
                        VoiceMemo(
                            title = "Memo ${notebook.voiceMemos.size + 1}",
                            filePath = path,
                            durationMs = dur,
                            pageIndex = safePageIndex
                        )
                    )
                }
            },
            onPlayStopMemo = { memo ->
                if (isPlaying && currentlyPlayingId == memo.id) audioEngine.stopPlayback()
                else audioEngine.playMemo(memo.id, memo.filePath) {}
            },
            onSeekTo = { ms -> audioEngine.seekTo(ms) },
            onSpeedChange = { speed -> audioEngine.setPlaybackSpeed(speed) },
            onAddMarker = { memo ->
                repository.addVoiceMarker(
                    notebook.id,
                    memo.id,
                    VoiceMarker(timeMs = playbackPosMs, pageIndex = safePageIndex, label = "Page ${safePageIndex + 1}")
                )
            },
            onJumpToPage = { idx ->
                if (idx in notebook.pages.indices) {
                    currentPageIndex = idx
                    showAudioSheet = false
                }
            },
            onDeleteMemo = { memo ->
                if (currentlyPlayingId == memo.id) audioEngine.stopPlayback()
                audioEngine.deleteMemoFile(memo.filePath)
                repository.removeVoiceMemo(notebook.id, memo.id)
            }
        )
    }

    if (showLayersSheet) {
        LayersSheet(
            layers = currentPage.layers,
            activeLayerId = currentPage.activeLayerId,
            onSetActive = { layerId -> repository.setActiveLayer(notebook.id, safePageIndex, layerId) },
            onAddLayer = { repository.addLayer(notebook.id, safePageIndex) },
            onUpdateLayer = { layer -> repository.updateLayer(notebook.id, safePageIndex, layer) },
            onDeleteLayer = { layerId -> repository.deleteLayer(notebook.id, safePageIndex, layerId) },
            onReorderLayers = { ids -> repository.reorderLayers(notebook.id, safePageIndex, ids) },
            onDismiss = { showLayersSheet = false }
        )
    }

    if (showFlashcardsSheet) {
        FlashcardsSheet(
            flashcards = flashcards,
            defaultDeckName = notebook.title,
            onAddCard = { repository.addFlashcard(it) },
            onUpdateCard = { repository.updateFlashcard(it) },
            onReviewCard = { id, q -> repository.reviewFlashcard(id, q) },
            onDeleteCard = { repository.deleteFlashcard(it) },
            onDismiss = { showFlashcardsSheet = false }
        )
    }

    if (showTimerSheet) {
        StudyTimerSheet(
            mode = timerMode,
            seconds = timerSeconds,
            isRunning = timerRunning,
            customMinutes = timerCustomMinutes,
            onModeChange = { next ->
                timerRunning = false
                timerMode = next
                timerSeconds = when (next) {
                    StudyTimerMode.POMODORO -> 25 * 60
                    StudyTimerMode.EXAM -> timerCustomMinutes * 60
                    StudyTimerMode.STOPWATCH -> 0
                }
            },
            onCustomMinutesChange = { min ->
                timerCustomMinutes = min
                if (timerMode == StudyTimerMode.EXAM && !timerRunning) timerSeconds = min * 60
            },
            onStartPause = { timerRunning = !timerRunning },
            onReset = {
                timerRunning = false
                timerSeconds = when (timerMode) {
                    StudyTimerMode.POMODORO -> 25 * 60
                    StudyTimerMode.EXAM -> timerCustomMinutes * 60
                    StudyTimerMode.STOPWATCH -> 0
                }
            },
            onDismiss = { showTimerSheet = false }
        )
    }

    if (showOcrSheet) {
        OcrStudySheet(
            page = currentPage,
            notebookId = notebook.id,
            notebookTitle = notebook.title,
            ocrBitmapProvider = { exportEngine.renderPageBitmapForOcr(currentPage, pdfBitmap) },
            initialText = lassoOcrText,
            ocrStudyEngine = ocrStudyEngine,
            onSaveOcrText = { text -> repository.updatePageOcrText(notebook.id, safePageIndex, text) },
            onInsertAsTextBox = { text ->
                pushUndoSnapshot(currentPage)
                repository.addTextElement(
                    notebook.id,
                    safePageIndex,
                    TextElement(
                        text = text,
                        x = 120f,
                        y = 140f,
                        width = 480f,
                        colorArgb = toolConfig.colorArgb,
                        layerId = currentPage.activeLayerId
                    )
                )
            },
            onAddFlashcards = { cards -> cards.forEach { repository.addFlashcard(it) } },
            onDismiss = {
                showOcrSheet = false
                lassoOcrText = null
            }
        )
    }

    if (showStickerSheet) {
        StickerPickerSheet(
            selectedType = toolConfig.activeSticker,
            selectedColorArgb = toolConfig.colorArgb,
            onSelect = { type, colorArgb ->
                toolConfig = toolConfig.copy(activeSticker = type, colorArgb = colorArgb)
            },
            onDismiss = { showStickerSheet = false }
        )
    }

    if (showPaletteDialog) {
        PalettePresetDialog(
            currentToolConfig = toolConfig,
            onSelectColor = { argb -> toolConfig = toolConfig.copy(colorArgb = argb) },
            onSavePenPreset = { preset -> repository.addPenPreset(preset) },
            onDismiss = { showPaletteDialog = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            notebookCount = notebooks.size,
            pageCount = notebooks.sumOf { it.pages.size },
            flashcardCount = flashcards.size,
            voiceMemoCount = notebooks.sumOf { it.voiceMemos.size },
            onUpdateSettings = { transform -> repository.updateSettings(transform) },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showSplitPicker) {
        AlertDialog(
            onDismissRequest = { showSplitPicker = false },
            title = { Text("Open Split View") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(notebooks, key = { it.id }) { nb ->
                        HairlineCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    splitNotebookId = nb.id
                                    splitPageIndex = if (nb.id == notebook.id && safePageIndex + 1 < nb.pages.size) {
                                        safePageIndex + 1
                                    } else 0
                                    showSplitPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nb.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${nb.pages.size} pp.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showSplitPicker = false }) { Text("Cancel") } }
        )
    }

    if (showRenameDialog) {
        var titleText by remember { mutableStateOf(notebook.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Notebook") },
            text = {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = titleText.trim()
                    if (trimmed.isNotEmpty()) repository.renameNotebook(notebook.id, trimmed)
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showTemplateDialog) {
        var tpl by remember { mutableStateOf(currentPage.template) }
        var color by remember { mutableStateOf(currentPage.paperColor) }
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            title = { Text("Paper Template & Tone") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaperTemplate.entries) { t ->
                            FilterChip(selected = tpl == t, onClick = { tpl = t }, label = { Text(t.displayName) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaperColor.entries) { pc ->
                            FilterChip(
                                selected = color == pc,
                                onClick = { color = pc },
                                label = { Text(pc.displayName) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(pc.backgroundColorArgb))
                                    )
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    pushUndoSnapshot(currentPage)
                    repository.updatePageTemplate(notebook.id, safePageIndex, tpl, color)
                    showTemplateDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showTemplateDialog = false }) { Text("Cancel") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Page ${safePageIndex + 1}?") },
            text = { Text("Removes all strokes, shapes, text boxes, sticky notes, tapes, stickers, links, and images on this page.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        pushUndoSnapshot(currentPage)
                        repository.updatePage(
                            notebook.id,
                            currentPage.copy(
                                strokes = emptyList(),
                                shapes = emptyList(),
                                textElements = emptyList(),
                                stickyNotes = emptyList(),
                                imageElements = emptyList(),
                                tapes = emptyList(),
                                stickers = emptyList(),
                                links = emptyList()
                            )
                        )
                        showClearConfirm = false
                    }
                ) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }

    pendingTextBoxCoords?.let { (tx, ty) ->
        TextBoxDialog(
            defaultColorArgb = toolConfig.colorArgb,
            defaultFontSizeSp = toolConfig.fontSizeSp,
            onSave = { text, colorArgb, sizeSp, isBold, isItalic, isChecklist ->
                pushUndoSnapshot(currentPage)
                repository.addTextElement(
                    notebook.id,
                    safePageIndex,
                    TextElement(
                        text = text,
                        x = tx,
                        y = ty,
                        colorArgb = colorArgb,
                        fontSizeSp = sizeSp,
                        isBold = isBold,
                        isItalic = isItalic,
                        isChecklist = isChecklist,
                        checkedItems = if (isChecklist) text.lines().map { false } else emptyList(),
                        layerId = currentPage.activeLayerId
                    )
                )
                pendingTextBoxCoords = null
            },
            onDismiss = { pendingTextBoxCoords = null }
        )
    }

    pendingStickyCoords?.let { (sx, sy) ->
        StickyNoteDialog(
            defaultColorHex = toolConfig.stickyColorHex,
            onSave = { text, colorHex ->
                pushUndoSnapshot(currentPage)
                toolConfig = toolConfig.copy(stickyColorHex = colorHex)
                repository.addStickyNote(
                    notebook.id,
                    safePageIndex,
                    com.opennotes.app.model.StickyNote(
                        text = text,
                        x = sx,
                        y = sy,
                        colorHex = colorHex,
                        layerId = currentPage.activeLayerId
                    )
                )
                pendingStickyCoords = null
            },
            onDismiss = { pendingStickyCoords = null }
        )
    }

    pendingLinkCoords?.let { (lx, ly) ->
        LinkDialog(
            notebooks = notebooks,
            currentNotebookId = notebook.id,
            initialX = lx,
            initialY = ly,
            onCreate = { link ->
                pushUndoSnapshot(currentPage)
                repository.addLink(notebook.id, safePageIndex, link.copy(layerId = currentPage.activeLayerId))
                pendingLinkCoords = null
            },
            onDismiss = { pendingLinkCoords = null }
        )
    }
}

@Composable
private fun PrimaryCanvasPane(
    page: NotePage,
    toolConfig: ToolConfig,
    pdfBitmap: Bitmap?,
    rulerState: RulerState?,
    onRulerStateChange: (RulerState) -> Unit,
    onRulerClose: () -> Unit,
    zoomBoxRect: Rect?,
    onZoomBoxRectChange: (Rect) -> Unit,
    notebookId: String,
    pageIndex: Int,
    repository: NoteRepository,
    onUndoSnapshot: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTextBoxTap: (Float, Float) -> Unit,
    onStickyNoteTap: (Float, Float) -> Unit,
    onImageTap: (Float, Float) -> Unit,
    onStickerTap: (Float, Float) -> Unit,
    onLinkTap: (Float, Float) -> Unit,
    onLinkActivate: (PageLink) -> Unit,
    onLassoOcr: (List<Stroke>) -> Unit
) {
    NoteCanvas(
        page = page,
        toolConfig = toolConfig,
        pdfBackgroundBitmap = pdfBitmap,
        modifier = Modifier.fillMaxSize(),
        rulerState = rulerState,
        onRulerStateChange = onRulerStateChange,
        onRulerClose = onRulerClose,
        zoomBoxRect = zoomBoxRect,
        onZoomBoxRectChange = onZoomBoxRectChange,
        onStrokeAdded = { stroke -> repository.addStroke(notebookId, pageIndex, stroke) },
        onStrokeRemoved = { strokeId -> repository.removeStroke(notebookId, pageIndex, strokeId) },
        onStrokesReplaced = { removedIds, added ->
            val updated = page.strokes.filterNot { it.id in removedIds } + added
            repository.updatePage(notebookId, page.copy(strokes = updated))
        },
        onShapeAdded = { shape -> repository.addShape(notebookId, pageIndex, shape) },
        onTextBoxTap = onTextBoxTap,
        onTextBoxUpdated = { repository.updateTextElement(notebookId, pageIndex, it) },
        onTextBoxDeleted = { onUndoSnapshot(); repository.removeTextElement(notebookId, pageIndex, it) },
        onStickyNoteTap = onStickyNoteTap,
        onStickyNoteUpdated = { repository.updateStickyNote(notebookId, pageIndex, it) },
        onStickyNoteDeleted = { onUndoSnapshot(); repository.removeStickyNote(notebookId, pageIndex, it) },
        onImageTap = onImageTap,
        onImageUpdated = { repository.updateImageElement(notebookId, pageIndex, it) },
        onImageDeleted = { onUndoSnapshot(); repository.removeImageElement(notebookId, pageIndex, it) },
        onTapeAdded = { tape -> onUndoSnapshot(); repository.addTape(notebookId, pageIndex, tape) },
        onTapeToggleReveal = { tapeId -> repository.toggleTapeRevealed(notebookId, pageIndex, tapeId) },
        onTapeDeleted = { tapeId -> onUndoSnapshot(); repository.removeTape(notebookId, pageIndex, tapeId) },
        onStickerTap = onStickerTap,
        onStickerUpdated = { repository.updateSticker(notebookId, pageIndex, it) },
        onStickerDeleted = { onUndoSnapshot(); repository.removeSticker(notebookId, pageIndex, it) },
        onLinkTap = onLinkTap,
        onLinkActivate = onLinkActivate,
        onLinkDeleted = { onUndoSnapshot(); repository.removeLink(notebookId, pageIndex, it) },
        onLassoOcrRequested = onLassoOcr,
        onTwoFingerUndo = onUndo,
        onThreeFingerRedo = onRedo,
        onUndoSnapshotRequested = onUndoSnapshot
    )
}

@Composable
private fun LiquidGlassToolbar(
    toolConfig: ToolConfig,
    penPresets: List<PenPreset>,
    canUndo: Boolean,
    canRedo: Boolean,
    isDark: Boolean,
    isVertical: Boolean,
    collapsed: Boolean,
    showOptions: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleCollapsed: () -> Unit,
    onSelectTool: (ToolType) -> Unit,
    onApplyPreset: (PenPreset) -> Unit,
    onColorSelected: (Long) -> Unit,
    onOpenPaletteDialog: () -> Unit,
    onOpenStickerSheet: () -> Unit,
    onWidthChanged: (Float) -> Unit,
    onToggleFilled: () -> Unit,
    onToggleEraseHighlighterOnly: () -> Unit,
    onToggleAutoShape: () -> Unit,
    onToggleLaserTrail: () -> Unit,
    onTapeColorSelected: (String) -> Unit,
    onToggleAllTapes: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shapesMenuExpanded by remember { mutableStateOf(false) }

    val coreTools = remember {
        listOf(
            ToolType.FOUNTAIN_PEN to Icons.Rounded.Create,
            ToolType.PENCIL to Icons.Rounded.Draw,
            ToolType.BRUSH_PEN to Icons.Rounded.Brush,
            ToolType.BALLPOINT to Icons.Rounded.Edit,
            ToolType.HIGHLIGHTER to Icons.Rounded.Highlight,
            ToolType.ERASER_STROKE to Icons.Rounded.CleaningServices,
            ToolType.ERASER_PARTIAL to Icons.Rounded.AutoFixHigh,
            ToolType.LASSO to Icons.Rounded.Gesture,
            ToolType.TAPE to Icons.Rounded.VisibilityOff
        )
    }
    val insertTools = remember {
        listOf(
            ToolType.TEXT_BOX to Icons.Rounded.TextFields,
            ToolType.STICKY_NOTE to Icons.AutoMirrored.Rounded.StickyNote2,
            ToolType.IMAGE to Icons.Rounded.Image,
            ToolType.LINK to Icons.Rounded.Link,
            ToolType.LASER to Icons.Rounded.Circle,
            ToolType.PAN to Icons.Rounded.PanTool
        )
    }

    val pinnedColors = remember(isDark) {
        if (isDark) listOf(0xFFF4F5F5, 0xFF0091FF, 0xFFFF6369) else PinnedInkColors
    }

    val widthSizes: List<Pair<Float, Float>> = when (toolConfig.activeTool) {
        ToolType.HIGHLIGHTER -> listOf(12f to 4.5f, 20f to 6.5f, 32f to 9f)
        ToolType.ERASER_STROKE, ToolType.ERASER_PARTIAL -> listOf(16f to 4.5f, 28f to 6.5f, 44f to 9f)
        else -> listOf(2.5f to 4f, 4.5f to 6f, 8f to 9f)
    }
    val currentWidth = when (toolConfig.activeTool) {
        ToolType.HIGHLIGHTER -> toolConfig.highlighterWidth
        ToolType.ERASER_STROKE, ToolType.ERASER_PARTIAL -> toolConfig.eraserWidth
        else -> toolConfig.strokeWidth
    }

    if (collapsed) {
        FloatingPill(modifier = modifier, contentPadding = 3.dp) {
            MinimalIconButton(
                icon = Icons.Rounded.Create,
                contentDescription = "Expand toolbar",
                selected = true,
                size = 34.dp,
                iconSize = 18.dp,
                onClick = onToggleCollapsed
            )
        }
        return
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isVertical) {
            FloatingPill(contentPadding = 4.dp) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MinimalIconButton(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Collapse",
                        size = 28.dp,
                        iconSize = 15.dp,
                        onClick = onToggleCollapsed
                    )
                    MinimalIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        enabled = canUndo,
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = onUndo
                    )
                    MinimalIconButton(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        enabled = canRedo,
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = onRedo
                    )
                    HorizontalDivider(modifier = Modifier.width(20.dp), thickness = HairlineWidth)
                    (coreTools + insertTools).forEach { (tool, icon) ->
                        MinimalIconButton(
                            icon = icon,
                            contentDescription = tool.displayName,
                            selected = toolConfig.activeTool == tool,
                            size = 32.dp,
                            iconSize = 17.dp,
                            onClick = { onSelectTool(tool) }
                        )
                    }
                    MinimalIconButton(
                        icon = Icons.Rounded.Style,
                        contentDescription = "Stickers",
                        size = 32.dp,
                        iconSize = 17.dp,
                        onClick = onOpenStickerSheet
                    )
                }
            }
        } else {
            // Single Unified Liquid Glass Horizontal Pill
            FloatingPill(contentPadding = 4.dp) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Undo / Redo
                    MinimalIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        enabled = canUndo,
                        size = 32.dp,
                        iconSize = 17.dp,
                        onClick = onUndo
                    )
                    MinimalIconButton(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        enabled = canRedo,
                        size = 32.dp,
                        iconSize = 17.dp,
                        onClick = onRedo
                    )
                    ToolbarDivider()

                    // Core writing & editing tools
                    coreTools.forEach { (tool, icon) ->
                        MinimalIconButton(
                            icon = icon,
                            contentDescription = tool.displayName,
                            selected = toolConfig.activeTool == tool,
                            size = 33.dp,
                            iconSize = 17.dp,
                            onClick = { onSelectTool(tool) }
                        )
                    }

                    // Shapes dropdown
                    Box {
                        MinimalIconButton(
                            icon = Icons.Rounded.Rectangle,
                            contentDescription = "Shapes",
                            selected = toolConfig.activeTool.isShapeTool,
                            size = 33.dp,
                            iconSize = 17.dp,
                            onClick = { shapesMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = shapesMenuExpanded,
                            onDismissRequest = { shapesMenuExpanded = false }
                        ) {
                            listOf(
                                ToolType.SHAPE_LINE to Icons.Rounded.HorizontalRule,
                                ToolType.SHAPE_RECT to Icons.Rounded.Rectangle,
                                ToolType.SHAPE_OVAL to Icons.Rounded.Circle,
                                ToolType.SHAPE_ARROW to Icons.AutoMirrored.Rounded.ArrowForward,
                                ToolType.SHAPE_TRIANGLE to Icons.Rounded.ChangeHistory
                            ).forEach { (shapeTool, icon) ->
                                DropdownMenuItem(
                                    text = { Text(shapeTool.displayName) },
                                    leadingIcon = { Icon(icon, contentDescription = null) },
                                    onClick = {
                                        shapesMenuExpanded = false
                                        onSelectTool(shapeTool)
                                    }
                                )
                            }
                        }
                    }

                    insertTools.forEach { (tool, icon) ->
                        MinimalIconButton(
                            icon = icon,
                            contentDescription = tool.displayName,
                            selected = toolConfig.activeTool == tool,
                            tint = if (tool == ToolType.LASER && toolConfig.activeTool == tool) Color.White else null,
                            selectedContainerColor = if (tool == ToolType.LASER) BrandRose else MaterialTheme.colorScheme.primaryContainer,
                            size = 33.dp,
                            iconSize = 17.dp,
                            onClick = { onSelectTool(tool) }
                        )
                    }

                    MinimalIconButton(
                        icon = Icons.Rounded.Style,
                        contentDescription = "Stickers",
                        size = 33.dp,
                        iconSize = 17.dp,
                        onClick = onOpenStickerSheet
                    )

                    ToolbarDivider()

                    // 3 pinned live color dots + palette icon
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pinnedColors.forEach { argb ->
                            val selected = toolConfig.colorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 2.dp else HairlineWidth,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { onColorSelected(argb) }
                            )
                        }
                        MinimalIconButton(
                            icon = Icons.Rounded.Palette,
                            contentDescription = "Palette & Presets",
                            size = 26.dp,
                            iconSize = 15.dp,
                            onClick = onOpenPaletteDialog
                        )
                    }

                    ToolbarDivider()

                    // 3 live stroke-width dots (thin / medium / thick)
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        widthSizes.forEach { (widthPx, dotDp) ->
                            val isSelected = kotlin.math.abs(currentWidth - widthPx) < 1.2f
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                    )
                                    .clickable { onWidthChanged(widthPx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(dotDp.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                )
                            }
                        }
                    }

                    MinimalIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse toolbar",
                        size = 26.dp,
                        iconSize = 15.dp,
                        onClick = onToggleCollapsed
                    )
                }
            }

            // Contextual advanced popover pill (only shown when active tool tapped again / eraser / tape)
            val active = toolConfig.activeTool
            if (showOptions && (active.isInkTool || active.isEraserTool || active.isShapeTool || active == ToolType.TAPE || active == ToolType.LASER)) {
                FloatingPill(contentPadding = 6.dp) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (active == ToolType.TAPE) {
                            TapeColorSwatches.forEach { hex ->
                                ColorSwatchDot(
                                    color = parseHexColor(hex),
                                    selected = toolConfig.tapeColorHex.equals(hex, ignoreCase = true),
                                    onClick = { onTapeColorSelected(hex) },
                                    size = 22.dp
                                )
                            }
                            TextButton(
                                onClick = onToggleAllTapes,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("Toggle All", style = MaterialTheme.typography.labelSmall) }
                        } else if (active.isEraserTool) {
                            FilterChip(
                                selected = toolConfig.eraseHighlighterOnly,
                                onClick = onToggleEraseHighlighterOnly,
                                label = { Text("Highlighter only", style = MaterialTheme.typography.labelSmall) }
                            )
                        } else {
                            ExtendedInkSwatches.forEach { argb ->
                                ColorSwatchDot(
                                    color = Color(argb),
                                    selected = toolConfig.colorArgb == argb,
                                    onClick = { onColorSelected(argb) },
                                    size = 22.dp
                                )
                            }
                            if (penPresets.isNotEmpty()) {
                                ToolbarDivider()
                                penPresets.take(4).forEach { preset ->
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.colorArgb).copy(alpha = preset.alpha.coerceIn(0.45f, 1f)))
                                            .clickable { onApplyPreset(preset) }
                                    )
                                }
                            }
                        }

                        if (active.isInkTool || active.isEraserTool || active.isShapeTool) {
                            val range = when (active) {
                                ToolType.HIGHLIGHTER -> 8f..42f
                                ToolType.ERASER_STROKE, ToolType.ERASER_PARTIAL -> 10f..60f
                                else -> 1.5f..18f
                            }
                            Slider(
                                value = currentWidth.coerceIn(range.start, range.endInclusive),
                                onValueChange = onWidthChanged,
                                valueRange = range,
                                modifier = Modifier.width(96.dp)
                            )
                        }

                        if (active.isInkTool && active != ToolType.HIGHLIGHTER) {
                            FilterChip(
                                selected = toolConfig.autoShapeSnap,
                                onClick = onToggleAutoShape,
                                label = { Text("Snap", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (active.isShapeTool && active != ToolType.SHAPE_LINE && active != ToolType.SHAPE_ARROW) {
                            FilterChip(
                                selected = toolConfig.shapeFilled,
                                onClick = onToggleFilled,
                                label = { Text(if (toolConfig.shapeFilled) "Filled" else "Outline", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (active == ToolType.LASER) {
                            FilterChip(
                                selected = toolConfig.laserTrailMode,
                                onClick = onToggleLaserTrail,
                                label = { Text(if (toolConfig.laserTrailMode) "Trail" else "Dot", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(HairlineWidth)
            .height(18.dp)
            .background(MaterialTheme.colorScheme.outline)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PagesBottomSheet(
    pages: List<NotePage>,
    pdfFilePath: String?,
    pdfEngine: PdfEngine,
    currentPageIndex: Int,
    onDismiss: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onAppendPdf: () -> Unit,
    onRotatePage: (Int) -> Unit,
    onDuplicatePage: (Int) -> Unit,
    onMovePage: (from: Int, to: Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) }
    val indexed = remember(pages, tab) {
        val all = pages.mapIndexed { i, p -> i to p }
        if (tab == 1) all.filter { it.second.isBookmarked } else all
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Pages (${pages.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onAppendPdf,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("+ PDF") }
                Button(
                    onClick = onAddPage,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) { Text("+ Page") }
            }
            Spacer(modifier = Modifier.height(6.dp))
            TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("All (${pages.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Bookmarked (${pages.count { it.isBookmarked }})") })
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(340.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(indexed, key = { it.second.id }) { (idx, page) ->
                    val isCurrent = idx == currentPageIndex
                    var thumb by remember(pdfFilePath, page.pdfPageIndex, page.rotationDegrees) {
                        mutableStateOf<Bitmap?>(null)
                    }
                    LaunchedEffect(pdfFilePath, page.pdfPageIndex, page.rotationDegrees) {
                        if (pdfFilePath != null && page.pdfPageIndex != null) {
                            thumb = withContext(Dispatchers.IO) {
                                pdfEngine.renderPdfThumbnail(pdfFilePath, page.pdfPageIndex, 160, page.rotationDegrees)
                            }
                        }
                    }

                    HairlineCard(
                        modifier = Modifier.fillMaxWidth().clickable { onSelectPage(idx) },
                        containerColor = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(page.paperColor.backgroundColorArgb))
                                    .border(HairlineWidth, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb!!.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Page ${idx + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${page.template.displayName} · ${page.strokes.size} strokes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            MinimalIconButton(
                                icon = if (page.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark",
                                selected = page.isBookmarked,
                                size = 30.dp,
                                iconSize = 16.dp,
                                onClick = { onToggleBookmark(idx) }
                            )
                            MinimalIconButton(
                                icon = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate 90",
                                size = 30.dp,
                                iconSize = 16.dp,
                                onClick = { onRotatePage(idx) }
                            )
                            MinimalIconButton(
                                icon = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                enabled = idx > 0,
                                size = 28.dp,
                                iconSize = 15.dp,
                                onClick = { onMovePage(idx, idx - 1) }
                            )
                            MinimalIconButton(
                                icon = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                enabled = idx < pages.lastIndex,
                                size = 28.dp,
                                iconSize = 15.dp,
                                onClick = { onMovePage(idx, idx + 1) }
                            )
                            MinimalIconButton(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicate",
                                size = 28.dp,
                                iconSize = 15.dp,
                                onClick = { onDuplicatePage(idx) }
                            )
                            MinimalIconButton(
                                icon = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                enabled = pages.size > 1,
                                tint = if (pages.size > 1) MaterialTheme.colorScheme.error else null,
                                size = 28.dp,
                                iconSize = 15.dp,
                                onClick = { onDeletePage(idx) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceMemosBottomSheet(
    memos: List<VoiceMemo>,
    currentPageIndex: Int,
    isRecording: Boolean,
    isPlaying: Boolean,
    currentlyPlayingId: String?,
    amplitude: Int,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    playbackSpeed: Float,
    onDismiss: () -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onPlayStopMemo: (VoiceMemo) -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAddMarker: (VoiceMemo) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDeleteMemo: (VoiceMemo) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var elapsedSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRecording) {
        elapsedSec = 0
        while (isRecording) {
            delay(1000L)
            elapsedSec++
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Voice Memos (${memos.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (isRecording) {
                    Button(
                        onClick = onStopRecord,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formatTimerSeconds(elapsedSec))
                    }
                } else {
                    Button(onClick = onStartRecord, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Record")
                    }
                }
            }

            if (isRecording) {
                LinearProgressIndicator(
                    progress = { (amplitude / 20000f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = BrandRose
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Speed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlaybackSpeeds.forEach { sp ->
                    FilterChip(
                        selected = kotlin.math.abs(playbackSpeed - sp) < 0.05f,
                        onClick = { onSpeedChange(sp) },
                        label = { Text("${if (sp % 1f == 0f) sp.toInt().toString() else sp.toString()}x", fontSize = 11.sp) }
                    )
                }
            }

            if (memos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Record lecture audio synced with page markers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(270.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(memos, key = { _, m -> m.id }) { _, memo ->
                        val active = currentlyPlayingId == memo.id
                        val playingThis = isPlaying && active
                        val dur = if (active && playbackDurationMs > 0L) playbackDurationMs else memo.durationMs
                        HairlineCard {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MinimalIconButton(
                                        icon = if (playingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Stop",
                                        selected = true,
                                        size = 36.dp,
                                        onClick = { onPlayStopMemo(memo) }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(memo.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${formatMs(if (active) playbackPositionMs else 0L)} / ${formatMs(dur)} · p.${memo.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (active) {
                                        TextButton(
                                            onClick = { onAddMarker(memo) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { Text("Mark p.${currentPageIndex + 1}", fontSize = 11.sp) }
                                    }
                                    MinimalIconButton(
                                        icon = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        size = 32.dp,
                                        iconSize = 16.dp,
                                        onClick = { onDeleteMemo(memo) }
                                    )
                                }
                                if (active && dur > 0L) {
                                    Slider(
                                        value = (playbackPositionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                                        onValueChange = { frac -> onSeekTo((frac * dur).toLong()) }
                                    )
                                }
                                if (memo.markers.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(memo.markers, key = { it.id }) { marker ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.clickable {
                                                    if (active) onSeekTo(marker.timeMs)
                                                    onJumpToPage(marker.pageIndex)
                                                }
                                            ) {
                                                Text(
                                                    "${formatMs(marker.timeMs)} · p.${marker.pageIndex + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun handleLinkActivation(
    context: android.content.Context,
    link: PageLink,
    onNavigateToNotebook: (String, Int) -> Unit
) {
    val ext = link.externalUrl
    if (!ext.isNullOrBlank()) {
        try {
            val uri = Uri.parse(if (ext.startsWith("http")) ext else "https://$ext")
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    } else if (link.targetNotebookId != null) {
        onNavigateToNotebook(link.targetNotebookId, link.targetPageIndex ?: 0)
    }
}

private fun runLassoOcr(
    scope: kotlinx.coroutines.CoroutineScope,
    strokes: List<Stroke>,
    page: NotePage,
    pdfBitmap: Bitmap?,
    exportEngine: ExportEngine,
    ocrStudyEngine: OcrStudyEngine,
    onResult: (String) -> Unit
) {
    val bounds = computeStrokesBounds(strokes) ?: return
    scope.launch {
        val fullBmp = withContext(Dispatchers.Default) {
            exportEngine.renderPageBitmapForOcr(page, pdfBitmap)
        }
        val cropRect = AndroidRect(
            (bounds.left - 24f).toInt().coerceIn(0, PAGE_WIDTH.toInt() - 1),
            (bounds.top - 24f).toInt().coerceIn(0, PAGE_HEIGHT.toInt() - 1),
            (bounds.right + 24f).toInt().coerceIn(1, PAGE_WIDTH.toInt()),
            (bounds.bottom + 24f).toInt().coerceIn(1, PAGE_HEIGHT.toInt())
        )
        val result = ocrStudyEngine.recognizeRegion(fullBmp, cropRect)
        onResult(result.getOrDefault("").ifBlank { "No text recognized in selection." })
    }
}

private fun formatMs(ms: Long): String {
    return formatTimerSeconds((ms / 1000L).toInt().coerceAtLeast(0))
}

private fun resolveEditorDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    } catch (_: Exception) {
        null
    }
}
