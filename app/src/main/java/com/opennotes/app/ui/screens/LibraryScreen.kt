package com.opennotes.app.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opennotes.app.data.NoteRepository
import com.opennotes.app.engine.BackupEngine
import com.opennotes.app.engine.ExportEngine
import com.opennotes.app.engine.PdfEngine
import com.opennotes.app.model.CoverStyle
import com.opennotes.app.model.Folder
import com.opennotes.app.model.Notebook
import com.opennotes.app.model.PaperColor
import com.opennotes.app.model.PaperTemplate
import com.opennotes.app.model.SearchHit
import com.opennotes.app.model.SortOrder
import com.opennotes.app.ui.components.ColorSwatchDot
import com.opennotes.app.ui.components.HairlineCard
import com.opennotes.app.ui.components.HairlineWidth
import com.opennotes.app.ui.components.MinimalIconButton
import com.opennotes.app.ui.components.StationeryCoverArtwork
import com.opennotes.app.ui.theme.BrandBlue
import com.opennotes.app.ui.theme.BrandRose
import com.opennotes.app.ui.theme.BrandTeal
import com.opennotes.app.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = "__ALL__"
private const val FILTER_STARRED = "__STARRED__"

private val CoverColorSwatches = listOf(
    "#3B5BDB", // Indigo
    "#4D7C6B", // Sage
    "#334155", // Slate
    "#B45309", // Amber
    "#6D5CAE", // Plum
    "#BE4B49", // Terracotta
    "#1C1C1F", // Charcoal
    "#6B8E9B"  // Dusty Blue
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    repository: NoteRepository,
    pdfEngine: PdfEngine,
    exportEngine: ExportEngine,
    backupEngine: BackupEngine,
    onOpenNotebook: (notebookId: String, initialPageIndex: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val folders by repository.folders.collectAsState()
    val allNotebooks by repository.notebooks.collectAsState()
    val flashcards by repository.flashcards.collectAsState()
    val settings by repository.settings.collectAsState()

    val dueCardCount = remember(flashcards) {
        val now = System.currentTimeMillis()
        flashcards.count { it.nextReviewAt <= now }
    }

    var selectedFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var sortOrder by rememberSaveable { mutableStateOf(SortOrder.UPDATED) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isGridView by rememberSaveable { mutableStateOf(true) }

    var fabMenuExpanded by remember { mutableStateOf(false) }
    var showNewNotebookDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showFlashcardsSheet by remember { mutableStateOf(false) }
    var showMergePdfsSheet by remember { mutableStateOf(false) }
    var appendPdfTarget by remember { mutableStateOf<Notebook?>(null) }

    var renameNotebookTarget by remember { mutableStateOf<Notebook?>(null) }
    var tagsNotebookTarget by remember { mutableStateOf<Notebook?>(null) }
    var moveNotebookTarget by remember { mutableStateOf<Notebook?>(null) }
    var deleteNotebookTarget by remember { mutableStateOf<Notebook?>(null) }

    var isBusy by remember { mutableStateOf(false) }
    var busyMessage by remember { mutableStateOf("") }

    val pdfImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appendTarget = appendPdfTarget
        appendPdfTarget = null
        scope.launch {
            isBusy = true
            busyMessage = if (appendTarget != null) "Appending PDF…" else "Importing PDF…"
            val displayName = withContext(Dispatchers.IO) {
                resolveDisplayName(context, uri) ?: "Imported PDF"
            }
            val cleanTitle = displayName.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "Imported PDF" }
            val result = withContext(Dispatchers.IO) {
                pdfEngine.importPdfFromUri(uri, cleanTitle)
            }
            isBusy = false
            if (result != null) {
                val (path, pageCount) = result
                if (appendTarget != null) {
                    repository.appendPdfPages(appendTarget.id, path, pageCount)
                    snackbarHostState.showSnackbar("Appended $pageCount pages to \"${appendTarget.title}\"")
                } else {
                    val folderId = selectedFilter.takeUnless { it == FILTER_ALL || it == FILTER_STARRED }
                    val nb = repository.createPdfNotebook(
                        title = cleanTitle,
                        pdfFilePath = path,
                        pageCount = pageCount,
                        folderId = folderId
                    )
                    snackbarHostState.showSnackbar("Imported \"$cleanTitle\" ($pageCount pages)")
                    onOpenNotebook(nb.id, 0)
                }
            } else {
                snackbarHostState.showSnackbar("Could not import PDF.")
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            busyMessage = "Restoring backup…"
            val result = withContext(Dispatchers.IO) {
                backupEngine.importBackupZip(uri, repository.getDatabaseFile())
            }
            if (result.isSuccess) {
                repository.reloadFromDisk()
                isBusy = false
                snackbarHostState.showSnackbar("Restored ${result.getOrDefault(0)} files from backup.")
            } else {
                isBusy = false
                snackbarHostState.showSnackbar("Restore failed: ${result.exceptionOrNull()?.message ?: "invalid archive"}")
            }
        }
    }

    val deepSearchHits: List<SearchHit> = remember(allNotebooks, folders, searchQuery) {
        if (searchQuery.isBlank()) emptyList() else repository.searchAll(searchQuery)
    }

    val filteredNotebooks = remember(allNotebooks, selectedFilter, sortOrder) {
        val base = when (selectedFilter) {
            FILTER_ALL -> allNotebooks
            FILTER_STARRED -> allNotebooks.filter { it.isStarred }
            else -> allNotebooks.filter { it.folderId == selectedFilter }
        }
        when (sortOrder) {
            SortOrder.UPDATED -> base.sortedByDescending { it.updatedAt }
            SortOrder.NAME -> base.sortedBy { it.title.lowercase(Locale.getDefault()) }
            SortOrder.CREATED -> base.sortedByDescending { it.createdAt }
        }
    }

    val folderMap = remember(folders) { folders.associateBy { it.id } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Text(
                            text = "OpenNotes",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1
                        )
                    },
                    actions = {
                        MinimalIconButton(
                            icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search",
                            selected = searchExpanded,
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) searchQuery = ""
                            }
                        )
                        Box {
                            MinimalIconButton(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort",
                                onClick = { sortMenuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                SortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = { Text(order.displayName) },
                                        trailingIcon = {
                                            if (sortOrder == order) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            sortOrder = order
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        MinimalIconButton(
                            icon = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = if (isGridView) "List view" else "Grid view",
                            onClick = { isGridView = !isGridView }
                        )
                        Box {
                            MinimalIconButton(
                                icon = Icons.Rounded.Style,
                                contentDescription = "Flashcards",
                                onClick = { showFlashcardsSheet = true }
                            )
                            if (dueCardCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(BrandRose)
                                )
                            }
                        }
                        MinimalIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            onClick = { showSettingsSheet = true }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                )

                AnimatedVisibility(
                    visible = searchExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search titles, tags, notes, OCR, memos…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(19.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                MinimalIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    size = 30.dp,
                                    iconSize = 16.dp,
                                    onClick = { searchQuery = "" }
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // Minimal folder chips row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        MinimalFilterPill(
                            label = "All",
                            selected = selectedFilter == FILTER_ALL,
                            onClick = { selectedFilter = FILTER_ALL }
                        )
                    }
                    item {
                        MinimalFilterPill(
                            label = "Starred",
                            selected = selectedFilter == FILTER_STARRED,
                            onClick = { selectedFilter = FILTER_STARRED }
                        )
                    }
                    items(folders, key = { it.id }) { folder ->
                        MinimalFilterPill(
                            label = folder.name,
                            dotColor = parseHexColor(folder.colorHex, BrandBlue),
                            selected = selectedFilter == folder.id,
                            onClick = { selectedFilter = folder.id }
                        )
                    }
                    item {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showNewFolderDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            border = BorderStroke(HairlineWidth, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "+ Folder",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { fabMenuExpanded = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create or import")
                }
                DropdownMenu(
                    expanded = fabMenuExpanded,
                    onDismissRequest = { fabMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("New Notebook") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                        onClick = {
                            fabMenuExpanded = false
                            showNewNotebookDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Import PDF") },
                        leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = BrandTeal) },
                        onClick = {
                            fabMenuExpanded = false
                            appendPdfTarget = null
                            pdfImportLauncher.launch(arrayOf("application/pdf"))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Merge PDFs") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MergeType, contentDescription = null) },
                        onClick = {
                            fabMenuExpanded = false
                            showMergePdfsSheet = true
                        }
                    )
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    DropdownMenuItem(
                        text = { Text("Backup Library (.zip)") },
                        leadingIcon = { Icon(Icons.Rounded.Backup, contentDescription = null) },
                        onClick = {
                            fabMenuExpanded = false
                            scope.launch {
                                isBusy = true
                                busyMessage = "Creating backup…"
                                repository.saveNow()
                                val zip = withContext(Dispatchers.IO) {
                                    backupEngine.exportBackupZip(repository.getDatabaseFile())
                                }
                                isBusy = false
                                if (zip != null) {
                                    exportEngine.shareFile(zip, "application/zip", "Save OpenNotes Backup")
                                } else {
                                    snackbarHostState.showSnackbar("Backup failed.")
                                }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Restore Backup") },
                        leadingIcon = { Icon(Icons.Rounded.Restore, contentDescription = null) },
                        onClick = {
                            fabMenuExpanded = false
                            restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (searchQuery.isNotBlank()) {
                // Deep search results jumping straight to target notebook + page
                if (deepSearchHits.isEmpty()) {
                    LibraryEmptyState(
                        title = "No matches found",
                        subtitle = "Try another keyword across titles, tags, notes, or OCR text.",
                        actionLabel = "Clear Search",
                        onAction = { searchQuery = "" }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(deepSearchHits) { hit ->
                            HairlineCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenNotebook(hit.notebookId, hit.pageIndex) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = hit.notebookTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "p.${hit.pageIndex + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "• ${hit.matchType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = hit.snippet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (filteredNotebooks.isEmpty()) {
                LibraryEmptyState(
                    title = "Quiet shelf",
                    subtitle = "Create a notebook or import a PDF to start writing.",
                    actionLabel = "New Notebook",
                    onAction = { showNewNotebookDialog = true }
                )
            } else if (isGridView) {
                val columns = settings.gridColumns.coerceIn(2, 3)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredNotebooks, key = { it.id }) { notebook ->
                        NotebookGridItem(
                            notebook = notebook,
                            folder = notebook.folderId?.let { folderMap[it] },
                            onClick = { onOpenNotebook(notebook.id, 0) },
                            onToggleStar = { repository.toggleStar(notebook.id) },
                            onRename = { renameNotebookTarget = notebook },
                            onEditTags = { tagsNotebookTarget = notebook },
                            onMoveToFolder = { moveNotebookTarget = notebook },
                            onAppendPdf = {
                                appendPdfTarget = notebook
                                pdfImportLauncher.launch(arrayOf("application/pdf"))
                            },
                            onExportPdf = {
                                scope.launch {
                                    isBusy = true
                                    busyMessage = "Exporting PDF…"
                                    val exported = withContext(Dispatchers.IO) {
                                        exportEngine.exportNotebookToPdf(notebook, pdfEngine)
                                    }
                                    isBusy = false
                                    if (exported != null) {
                                        exportEngine.shareFile(exported, "application/pdf", "Share ${notebook.title}")
                                    } else {
                                        snackbarHostState.showSnackbar("Failed to export PDF.")
                                    }
                                }
                            },
                            onExportMarkdown = {
                                scope.launch {
                                    isBusy = true
                                    busyMessage = "Exporting Markdown…"
                                    val md = withContext(Dispatchers.IO) {
                                        exportEngine.exportNotebookToMarkdown(notebook)
                                    }
                                    isBusy = false
                                    if (md != null) {
                                        exportEngine.shareFile(md, "text/markdown", "Share ${notebook.title}")
                                    } else {
                                        snackbarHostState.showSnackbar("Failed to export Markdown.")
                                    }
                                }
                            },
                            onDelete = { deleteNotebookTarget = notebook }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredNotebooks, key = { it.id }) { notebook ->
                        NotebookListItem(
                            notebook = notebook,
                            folder = notebook.folderId?.let { folderMap[it] },
                            onClick = { onOpenNotebook(notebook.id, 0) },
                            onToggleStar = { repository.toggleStar(notebook.id) },
                            onRename = { renameNotebookTarget = notebook },
                            onEditTags = { tagsNotebookTarget = notebook },
                            onMoveToFolder = { moveNotebookTarget = notebook },
                            onAppendPdf = {
                                appendPdfTarget = notebook
                                pdfImportLauncher.launch(arrayOf("application/pdf"))
                            },
                            onExportPdf = {
                                scope.launch {
                                    isBusy = true
                                    busyMessage = "Exporting PDF…"
                                    val exported = withContext(Dispatchers.IO) {
                                        exportEngine.exportNotebookToPdf(notebook, pdfEngine)
                                    }
                                    isBusy = false
                                    if (exported != null) {
                                        exportEngine.shareFile(exported, "application/pdf", "Share ${notebook.title}")
                                    } else {
                                        snackbarHostState.showSnackbar("Failed to export PDF.")
                                    }
                                }
                            },
                            onExportMarkdown = {
                                scope.launch {
                                    isBusy = true
                                    busyMessage = "Exporting Markdown…"
                                    val md = withContext(Dispatchers.IO) {
                                        exportEngine.exportNotebookToMarkdown(notebook)
                                    }
                                    isBusy = false
                                    if (md != null) {
                                        exportEngine.shareFile(md, "text/markdown", "Share ${notebook.title}")
                                    } else {
                                        snackbarHostState.showSnackbar("Failed to export Markdown.")
                                    }
                                }
                            },
                            onDelete = { deleteNotebookTarget = notebook }
                        )
                    }
                }
            }

            if (isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    HairlineCard {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(busyMessage, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }

    if (showNewNotebookDialog) {
        NewNotebookDialog(
            folders = folders,
            initialFolderId = selectedFilter.takeUnless { it == FILTER_ALL || it == FILTER_STARRED },
            defaultTemplate = settings.defaultTemplate,
            defaultPaperColor = settings.defaultPaperColor,
            onDismiss = { showNewNotebookDialog = false },
            onCreate = { title, folderId, coverHex, coverStyle, template, paperColor ->
                val nb = repository.createNotebook(
                    title = title,
                    folderId = folderId,
                    coverColorHex = coverHex,
                    coverStyle = coverStyle,
                    template = template,
                    paperColor = paperColor
                )
                showNewNotebookDialog = false
                onOpenNotebook(nb.id, 0)
            }
        )
    }

    if (showNewFolderDialog) {
        NewFolderDialog(
            onDismiss = { showNewFolderDialog = false },
            onCreate = { name, colorHex ->
                val created = repository.createFolder(name, colorHex)
                selectedFilter = created.id
                showNewFolderDialog = false
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            notebookCount = allNotebooks.size,
            pageCount = allNotebooks.sumOf { it.pages.size },
            flashcardCount = flashcards.size,
            voiceMemoCount = allNotebooks.sumOf { it.voiceMemos.size },
            onUpdateSettings = { transform -> repository.updateSettings(transform) },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showFlashcardsSheet) {
        FlashcardsSheet(
            flashcards = flashcards,
            onAddCard = { repository.addFlashcard(it) },
            onUpdateCard = { repository.updateFlashcard(it) },
            onReviewCard = { id, quality -> repository.reviewFlashcard(id, quality) },
            onDeleteCard = { repository.deleteFlashcard(it) },
            onDismiss = { showFlashcardsSheet = false }
        )
    }

    if (showMergePdfsSheet) {
        MergePdfsSheet(
            pdfNotebooks = allNotebooks.filter { it.isPdfNotebook && it.pdfFilePath != null },
            pdfEngine = pdfEngine,
            onMerged = { title, mergedPath, pageCount ->
                val nb = repository.createPdfNotebook(
                    title = title,
                    pdfFilePath = mergedPath,
                    pageCount = pageCount
                )
                showMergePdfsSheet = false
                onOpenNotebook(nb.id, 0)
            },
            onDismiss = { showMergePdfsSheet = false }
        )
    }

    renameNotebookTarget?.let { target ->
        RenameNotebookDialog(
            initialTitle = target.title,
            onDismiss = { renameNotebookTarget = null },
            onConfirm = { newTitle ->
                repository.renameNotebook(target.id, newTitle)
                renameNotebookTarget = null
            }
        )
    }

    tagsNotebookTarget?.let { target ->
        EditTagsDialog(
            initialTags = target.tags,
            onDismiss = { tagsNotebookTarget = null },
            onConfirm = { newTags ->
                repository.updateNotebookTags(target.id, newTags)
                tagsNotebookTarget = null
            }
        )
    }

    moveNotebookTarget?.let { target ->
        MoveToFolderDialog(
            notebook = target,
            folders = folders,
            onDismiss = { moveNotebookTarget = null },
            onSelectFolder = { folderId ->
                repository.moveNotebookToFolder(target.id, folderId)
                moveNotebookTarget = null
            }
        )
    }

    deleteNotebookTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteNotebookTarget = null },
            title = { Text("Delete notebook?") },
            text = { Text("\"${target.title}\" and all ${target.pages.size} pages will be removed.") },
            confirmButton = {
                Button(onClick = {
                    repository.deleteNotebook(target.id)
                    deleteNotebookTarget = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteNotebookTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MinimalFilterPill(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = HairlineWidth,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LibraryEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(18.dp))
        OutlinedButton(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun NotebookGridItem(
    notebook: Notebook,
    folder: Folder?,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onEditTags: () -> Unit,
    onMoveToFolder: () -> Unit,
    onAppendPdf: () -> Unit,
    onExportPdf: () -> Unit,
    onExportMarkdown: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f),
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 3.dp,
            border = BorderStroke(HairlineWidth, MaterialTheme.colorScheme.outline)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                StationeryCoverArtwork(
                    title = notebook.title,
                    coverColorHex = notebook.coverColorHex,
                    coverStyle = notebook.coverStyle,
                    isPdfNotebook = notebook.isPdfNotebook,
                    modifier = Modifier.fillMaxSize()
                )
                MinimalIconButton(
                    icon = if (notebook.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Star",
                    size = 30.dp,
                    iconSize = 16.dp,
                    tint = if (notebook.isStarred) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.22f)),
                    onClick = onToggleStar
                )
                if (notebook.isPdfNotebook) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "PDF",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notebook.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("${notebook.pages.size}p")
                        if (folder != null) append(" • ${folder.name}")
                        if (notebook.tags.isNotEmpty()) append(" • #${notebook.tags.first()}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                MinimalIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    size = 26.dp,
                    iconSize = 16.dp,
                    onClick = { menuExpanded = true }
                )
                NotebookItemMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onRename = onRename,
                    onEditTags = onEditTags,
                    onMoveToFolder = onMoveToFolder,
                    onAppendPdf = onAppendPdf,
                    onExportPdf = onExportPdf,
                    onExportMarkdown = onExportMarkdown,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun NotebookListItem(
    notebook: Notebook,
    folder: Folder?,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onEditTags: () -> Unit,
    onMoveToFolder: () -> Unit,
    onAppendPdf: () -> Unit,
    onExportPdf: () -> Unit,
    onExportMarkdown: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateText = remember(notebook.updatedAt) {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(notebook.updatedAt))
    }

    HairlineCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                StationeryCoverArtwork(
                    title = "",
                    coverColorHex = notebook.coverColorHex,
                    coverStyle = notebook.coverStyle,
                    isPdfNotebook = notebook.isPdfNotebook,
                    compact = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notebook.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${notebook.pages.size} pages • $dateText" +
                        (if (folder != null) " • ${folder.name}" else "") +
                        (if (notebook.tags.isNotEmpty()) " • #${notebook.tags.joinToString(" #")}" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MinimalIconButton(
                icon = if (notebook.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = "Star",
                tint = if (notebook.isStarred) Color(0xFFD97706) else null,
                onClick = onToggleStar
            )
            Box {
                MinimalIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    onClick = { menuExpanded = true }
                )
                NotebookItemMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onRename = onRename,
                    onEditTags = onEditTags,
                    onMoveToFolder = onMoveToFolder,
                    onAppendPdf = onAppendPdf,
                    onExportPdf = onExportPdf,
                    onExportMarkdown = onExportMarkdown,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun NotebookItemMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onEditTags: () -> Unit,
    onMoveToFolder: () -> Unit,
    onAppendPdf: () -> Unit,
    onExportPdf: () -> Unit,
    onExportMarkdown: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text("Edit Tags") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null) },
            onClick = { onDismiss(); onEditTags() }
        )
        DropdownMenuItem(
            text = { Text("Move to Folder") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
            onClick = { onDismiss(); onMoveToFolder() }
        )
        DropdownMenuItem(
            text = { Text("Append PDF Pages") },
            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
            onClick = { onDismiss(); onAppendPdf() }
        )
        DropdownMenuItem(
            text = { Text("Export PDF") },
            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
            onClick = { onDismiss(); onExportPdf() }
        )
        DropdownMenuItem(
            text = { Text("Export Markdown") },
            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
            onClick = { onDismiss(); onExportMarkdown() }
        )
        HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
        DropdownMenuItem(
            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Composable
private fun NewNotebookDialog(
    folders: List<Folder>,
    initialFolderId: String?,
    defaultTemplate: PaperTemplate,
    defaultPaperColor: PaperColor,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        folderId: String?,
        coverHex: String,
        coverStyle: CoverStyle,
        template: PaperTemplate,
        paperColor: PaperColor
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedFolderId by remember { mutableStateOf(initialFolderId) }
    var selectedCoverHex by remember { mutableStateOf(CoverColorSwatches.first()) }
    var selectedCoverStyle by remember { mutableStateOf(CoverStyle.ARCHIVAL) }
    var selectedTemplate by remember { mutableStateOf(defaultTemplate) }
    var selectedPaperColor by remember { mutableStateOf(defaultPaperColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Notebook") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(98.dp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        StationeryCoverArtwork(
                            title = title.ifBlank { "Untitled" },
                            coverColorHex = selectedCoverHex,
                            coverStyle = selectedCoverStyle,
                            isPdfNotebook = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        placeholder = { Text("Lecture Notes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Cover color", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CoverColorSwatches) { hex ->
                        ColorSwatchDot(
                            color = parseHexColor(hex),
                            selected = selectedCoverHex == hex,
                            onClick = { selectedCoverHex = hex },
                            size = 28.dp
                        )
                    }
                }

                Text("Cover style", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CoverStyle.entries) { style ->
                        FilterChip(
                            selected = selectedCoverStyle == style,
                            onClick = { selectedCoverStyle = style },
                            label = { Text(style.displayName) }
                        )
                    }
                }

                Text("Paper template", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaperTemplate.entries) { tpl ->
                        FilterChip(
                            selected = selectedTemplate == tpl,
                            onClick = { selectedTemplate = tpl },
                            label = { Text(tpl.displayName) }
                        )
                    }
                }

                Text("Paper tone", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaperColor.entries) { pc ->
                        FilterChip(
                            selected = selectedPaperColor == pc,
                            onClick = { selectedPaperColor = pc },
                            label = { Text(pc.displayName) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(pc.backgroundColorArgb))
                                        .border(HairlineWidth, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            }
                        )
                    }
                }

                if (folders.isNotEmpty()) {
                    Text("Folder", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedFolderId == null,
                                onClick = { selectedFolderId = null },
                                label = { Text("None") }
                            )
                        }
                        items(folders, key = { it.id }) { folder ->
                            FilterChip(
                                selected = selectedFolderId == folder.id,
                                onClick = { selectedFolderId = folder.id },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onCreate(
                    title.ifBlank { "Untitled Notebook" },
                    selectedFolderId,
                    selectedCoverHex,
                    selectedCoverStyle,
                    selectedTemplate,
                    selectedPaperColor
                )
            }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NewFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(CoverColorSwatches.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CoverColorSwatches) { hex ->
                        ColorSwatchDot(
                            color = parseHexColor(hex),
                            selected = selectedColor == hex,
                            onClick = { selectedColor = hex },
                            size = 28.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name.ifBlank { "New Folder" }, selectedColor) }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RenameNotebookDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Notebook") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                val trimmed = title.trim()
                if (trimmed.isNotEmpty()) onConfirm(trimmed) else onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditTagsDialog(
    initialTags: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var input by remember { mutableStateOf(initialTags.joinToString(", ")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Tags") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Comma-separated tags") },
                placeholder = { Text("exam, calculus, week1") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                val parsed = input.split(",")
                    .map { it.trim().removePrefix("#") }
                    .filter { it.isNotEmpty() }
                    .distinct()
                onConfirm(parsed)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MoveToFolderDialog(
    notebook: Notebook,
    folders: List<Folder>,
    onDismiss: () -> Unit,
    onSelectFolder: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FolderPickerRow("No Folder", MaterialTheme.colorScheme.outline, notebook.folderId == null) {
                    onSelectFolder(null)
                }
                folders.forEach { folder ->
                    FolderPickerRow(folder.name, parseHexColor(folder.colorHex), notebook.folderId == folder.id) {
                        onSelectFolder(folder.id)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun FolderPickerRow(
    label: String,
    dotColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Folder, contentDescription = null, tint = dotColor, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (isSelected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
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
