package com.opennotes.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opennotes.app.engine.OcrStudyEngine
import com.opennotes.app.engine.PdfEngine
import com.opennotes.app.model.Flashcard
import com.opennotes.app.model.Layer
import com.opennotes.app.model.NotePage
import com.opennotes.app.model.Notebook
import com.opennotes.app.model.PageLink
import com.opennotes.app.model.PenPreset
import com.opennotes.app.model.StickerType
import com.opennotes.app.model.StickyNote
import com.opennotes.app.model.TextElement
import com.opennotes.app.model.ToolConfig
import com.opennotes.app.ui.canvas.drawSticker
import com.opennotes.app.ui.components.ColorSwatchDot
import com.opennotes.app.ui.components.FloatingPill
import com.opennotes.app.ui.components.HairlineCard
import com.opennotes.app.ui.components.HairlineWidth
import com.opennotes.app.ui.components.MinimalIconButton
import com.opennotes.app.ui.theme.BrandAmber
import com.opennotes.app.ui.theme.BrandRose
import com.opennotes.app.ui.theme.BrandTeal
import com.opennotes.app.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// -----------------------------------------------------------------------------
// 1. Layers Sheet
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersSheet(
    layers: List<Layer>,
    activeLayerId: String,
    onSetActive: (String) -> Unit,
    onAddLayer: () -> Unit,
    onUpdateLayer: (Layer) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onReorderLayers: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Display top layer first (highest order descending)
    val sortedDesc = remember(layers) { layers.sortedByDescending { it.order } }
    var renameTarget by remember { mutableStateOf<Layer?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Layers (${layers.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onAddLayer,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Layer")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sortedDesc, key = { it.id }) { layer ->
                    val isActive = layer.id == activeLayerId
                    val idxDesc = sortedDesc.indexOfFirst { it.id == layer.id }
                    HairlineCard(
                        containerColor = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetActive(layer.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = layer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MinimalIconButton(
                                    icon = Icons.Rounded.Edit,
                                    contentDescription = "Rename layer",
                                    size = 30.dp,
                                    iconSize = 15.dp,
                                    onClick = { renameTarget = layer }
                                )
                                MinimalIconButton(
                                    icon = if (layer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Toggle visibility",
                                    size = 30.dp,
                                    iconSize = 16.dp,
                                    selected = !layer.isVisible,
                                    onClick = { onUpdateLayer(layer.copy(isVisible = !layer.isVisible)) }
                                )
                                MinimalIconButton(
                                    icon = if (layer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "Toggle lock",
                                    size = 30.dp,
                                    iconSize = 16.dp,
                                    selected = layer.isLocked,
                                    onClick = { onUpdateLayer(layer.copy(isLocked = !layer.isLocked)) }
                                )
                                MinimalIconButton(
                                    icon = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move up",
                                    size = 28.dp,
                                    iconSize = 15.dp,
                                    enabled = idxDesc > 0,
                                    onClick = {
                                        if (idxDesc > 0) {
                                            val asc = sortedDesc.reversed().map { it.id }.toMutableList()
                                            val ascIdx = asc.indexOf(layer.id)
                                            if (ascIdx < asc.lastIndex) {
                                                asc[ascIdx] = asc[ascIdx + 1].also { asc[ascIdx + 1] = asc[ascIdx] }
                                                onReorderLayers(asc)
                                            }
                                        }
                                    }
                                )
                                MinimalIconButton(
                                    icon = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move down",
                                    size = 28.dp,
                                    iconSize = 15.dp,
                                    enabled = idxDesc < sortedDesc.lastIndex,
                                    onClick = {
                                        if (idxDesc < sortedDesc.lastIndex) {
                                            val asc = sortedDesc.reversed().map { it.id }.toMutableList()
                                            val ascIdx = asc.indexOf(layer.id)
                                            if (ascIdx > 0) {
                                                asc[ascIdx] = asc[ascIdx - 1].also { asc[ascIdx - 1] = asc[ascIdx] }
                                                onReorderLayers(asc)
                                            }
                                        }
                                    }
                                )
                                MinimalIconButton(
                                    icon = Icons.Rounded.Delete,
                                    contentDescription = "Delete layer",
                                    size = 28.dp,
                                    iconSize = 15.dp,
                                    enabled = layers.size > 1,
                                    tint = if (layers.size > 1) MaterialTheme.colorScheme.error else null,
                                    onClick = { onDeleteLayer(layer.id) }
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${(layer.opacity * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp)
                                )
                                Slider(
                                    value = layer.opacity.coerceIn(0.1f, 1f),
                                    onValueChange = { onUpdateLayer(layer.copy(opacity = it)) },
                                    valueRange = 0.1f..1f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var text by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Layer") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isNotEmpty()) onUpdateLayer(target.copy(name = trimmed))
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

// -----------------------------------------------------------------------------
// 2. Flashcards Sheet (with 3D flip + spaced repetition)
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsSheet(
    flashcards: List<Flashcard>,
    defaultDeckName: String = "General",
    onAddCard: (Flashcard) -> Unit,
    onUpdateCard: (Flashcard) -> Unit,
    onReviewCard: (id: String, quality: Int) -> Unit,
    onDeleteCard: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val now = remember { System.currentTimeMillis() }
    val decks = remember(flashcards) {
        flashcards.map { it.deckName }.distinct().sorted()
    }
    var selectedDeck by remember { mutableStateOf<String?>(null) }
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Review, 1 = Browse
    var showCreateDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Flashcard?>(null) }

    val deckCards = remember(flashcards, selectedDeck) {
        if (selectedDeck == null) flashcards else flashcards.filter { it.deckName == selectedDeck }
    }
    val dueCards = remember(deckCards, now) {
        deckCards.filter { it.nextReviewAt <= now }.sortedBy { it.nextReviewAt }
    }
    var isFlipped by remember { mutableStateOf(false) }
    val currentReviewCard = dueCards.firstOrNull() ?: deckCards.firstOrNull()

    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "cardFlip"
    )
    val cameraDistancePx = with(LocalDensity.current) { 14.dp.toPx() }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Flashcards", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${dueCards.size} due • ${deckCards.size} total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Card")
                }
            }

            if (decks.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedDeck == null,
                            onClick = {
                                selectedDeck = null
                                isFlipped = false
                            },
                            label = { Text("All") }
                        )
                    }
                    items(decks) { deck ->
                        FilterChip(
                            selected = selectedDeck == deck,
                            onClick = {
                                selectedDeck = deck
                                isFlipped = false
                            },
                            label = { Text(deck) }
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = tabIndex, containerColor = Color.Transparent) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Review") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Cards (${deckCards.size})") })
            }

            if (tabIndex == 0) {
                if (currentReviewCard == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No flashcards yet. Create one or extract from OCR.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .graphicsLayer {
                                this.rotationY = rotationY
                                this.cameraDistance = cameraDistancePx * 8f
                            }
                            .clickable { isFlipped = !isFlipped },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(HairlineWidth, MaterialTheme.colorScheme.outline),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val showBack = rotationY > 90f
                            Column(
                                modifier = Modifier.graphicsLayer {
                                    if (showBack) this.rotationY = 180f
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (showBack) "ANSWER" else currentReviewCard.deckName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (showBack) currentReviewCard.back else currentReviewCard.front,
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!showBack) {
                                    Text(
                                        text = "Tap to flip",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }

                    if (isFlipped) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReviewRatingButton("Again", BrandRose, Modifier.weight(1f)) {
                                onReviewCard(currentReviewCard.id, 1)
                                isFlipped = false
                            }
                            ReviewRatingButton("Hard", BrandAmber, Modifier.weight(1f)) {
                                onReviewCard(currentReviewCard.id, 2)
                                isFlipped = false
                            }
                            ReviewRatingButton("Good", BrandTeal, Modifier.weight(1f)) {
                                onReviewCard(currentReviewCard.id, 3)
                                isFlipped = false
                            }
                            ReviewRatingButton("Easy", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                                onReviewCard(currentReviewCard.id, 4)
                                isFlipped = false
                            }
                        }
                    } else {
                        Button(
                            onClick = { isFlipped = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Show Answer")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(deckCards, key = { it.id }) { card ->
                        HairlineCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.front,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = card.back,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                MinimalIconButton(
                                    icon = Icons.Rounded.Edit,
                                    contentDescription = "Edit card",
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    onClick = { editTarget = card }
                                )
                                MinimalIconButton(
                                    icon = Icons.Rounded.Delete,
                                    contentDescription = "Delete card",
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    tint = MaterialTheme.colorScheme.error,
                                    onClick = { onDeleteCard(card.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        FlashcardEditDialog(
            initialDeck = selectedDeck ?: defaultDeckName,
            initialFront = "",
            initialBack = "",
            onDismiss = { showCreateDialog = false },
            onSave = { deck, front, back ->
                onAddCard(Flashcard(deckName = deck, front = front, back = back))
                showCreateDialog = false
            }
        )
    }

    editTarget?.let { target ->
        FlashcardEditDialog(
            initialDeck = target.deckName,
            initialFront = target.front,
            initialBack = target.back,
            onDismiss = { editTarget = null },
            onSave = { deck, front, back ->
                onUpdateCard(target.copy(deckName = deck, front = front, back = back))
                editTarget = null
            }
        )
    }
}

@Composable
private fun ReviewRatingButton(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(HairlineWidth, accent.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}

@Composable
private fun FlashcardEditDialog(
    initialDeck: String,
    initialFront: String,
    initialBack: String,
    onDismiss: () -> Unit,
    onSave: (deck: String, front: String, back: String) -> Unit
) {
    var deck by remember { mutableStateOf(initialDeck) }
    var front by remember { mutableStateOf(initialFront) }
    var back by remember { mutableStateOf(initialBack) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialFront.isBlank()) "New Flashcard" else "Edit Flashcard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = deck,
                    onValueChange = { deck = it },
                    label = { Text("Deck") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Front (Question)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Back (Answer)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val f = front.trim()
                val b = back.trim()
                if (f.isNotEmpty() && b.isNotEmpty()) {
                    onSave(deck.trim().ifEmpty { "General" }, f, b)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// -----------------------------------------------------------------------------
// 3. Study Timer Sheet & Floating Corner Pill
// -----------------------------------------------------------------------------

enum class StudyTimerMode(val label: String) {
    POMODORO("Pomodoro"),
    EXAM("Exam"),
    STOPWATCH("Stopwatch")
}

@Composable
fun FloatingTimerChip(
    label: String,
    isRunning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingPill(
        modifier = modifier.clickable(onClick = onClick),
        contentPadding = 6.dp
    ) {
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isRunning) BrandTeal else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 6.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyTimerSheet(
    mode: StudyTimerMode,
    seconds: Int,
    isRunning: Boolean,
    customMinutes: Int,
    onModeChange: (StudyTimerMode) -> Unit,
    onCustomMinutesChange: (Int) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Study Timer", style = MaterialTheme.typography.titleLarge)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudyTimerMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { onModeChange(m) },
                        label = { Text(m.label) }
                    )
                }
            }

            HairlineCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatTimerSeconds(seconds),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            isRunning -> "Focus session active"
                            mode == StudyTimerMode.POMODORO -> "25 / 5 focus cadence"
                            mode == StudyTimerMode.EXAM -> "$customMinutes min countdown"
                            else -> "Elapsed stopwatch"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (mode == StudyTimerMode.EXAM && !isRunning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${customMinutes}m", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(40.dp))
                    Slider(
                        value = customMinutes.toFloat(),
                        onValueChange = { onCustomMinutesChange(it.toInt().coerceIn(5, 180)) },
                        valueRange = 5f..180f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onReset, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(onClick = onStartPause, shape = RoundedCornerShape(12.dp)) {
                    Icon(
                        if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Pause" else "Start")
                }
            }
        }
    }
}

fun formatTimerSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val min = (safe % 3600) / 60
    val sec = safe % 60
    return if (hrs > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hrs, min, sec)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", min, sec)
    }
}

// -----------------------------------------------------------------------------
// 4. OCR & Study Tools Sheet
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrStudySheet(
    page: NotePage,
    notebookId: String,
    notebookTitle: String,
    ocrBitmapProvider: () -> Bitmap,
    initialText: String?,
    ocrStudyEngine: OcrStudyEngine,
    onSaveOcrText: (String) -> Unit,
    onInsertAsTextBox: (String) -> Unit,
    onAddFlashcards: (List<Flashcard>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val stats = remember(page) { ocrStudyEngine.computeStudyStats(page) }
    var recognizedText by remember(initialText, page.ocrText) {
        mutableStateOf(initialText ?: page.ocrText)
    }
    var isScanning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var summaryBullets by remember { mutableStateOf<List<String>>(emptyList()) }
    var extractedCards by remember { mutableStateOf<List<Flashcard>>(emptyList()) }

    LaunchedEffect(Unit) {
        if (initialText == null && recognizedText.isBlank()) {
            isScanning = true
            val bmp = withContext(Dispatchers.Default) { ocrBitmapProvider() }
            val result = ocrStudyEngine.recognizeText(bmp)
            isScanning = false
            result.onSuccess { text ->
                recognizedText = text
                if (text.isNotBlank()) {
                    onSaveOcrText(text)
                    statusMessage = "Recognized on-device and saved for search."
                } else {
                    statusMessage = "No text detected on this page."
                }
            }.onFailure {
                statusMessage = "OCR failed: ${it.message ?: "unknown error"}"
            }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("OCR & Study Tools", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isScanning = true
                            statusMessage = null
                            val bmp = withContext(Dispatchers.Default) { ocrBitmapProvider() }
                            val result = ocrStudyEngine.recognizeText(bmp)
                            isScanning = false
                            result.onSuccess { text ->
                                recognizedText = text
                                if (text.isNotBlank()) {
                                    onSaveOcrText(text)
                                    statusMessage = "Updated OCR text on Page ${page.index + 1}."
                                } else {
                                    statusMessage = "No text detected."
                                }
                            }.onFailure {
                                statusMessage = "OCR failed: ${it.message ?: "error"}"
                            }
                        }
                    },
                    enabled = !isScanning,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Rescan")
                }
            }

            // On-device study stats row
            HairlineCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStat("${stats.wordCount}", "Words")
                    MiniStat("${stats.strokeCount}", "Strokes")
                    MiniStat("${stats.estimatedReadMinutes}m", "Read")
                }
            }

            if (isScanning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Recognizing text offline…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = recognizedText,
                onValueChange = { recognizedText = it },
                label = { Text("Recognized text (editable)") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("OpenNotes OCR", recognizedText))
                        statusMessage = "Copied to clipboard."
                    },
                    enabled = recognizedText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        if (recognizedText.isNotBlank()) {
                            onInsertAsTextBox(recognizedText)
                            onDismiss()
                        }
                    },
                    enabled = recognizedText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Insert")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        summaryBullets = ocrStudyEngine.summarizeText(recognizedText)
                        if (summaryBullets.isEmpty()) statusMessage = "Add more text to build a summary."
                    },
                    enabled = recognizedText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Key Bullets")
                }
                Button(
                    onClick = {
                        val cards = ocrStudyEngine.extractFlashcards(
                            text = recognizedText,
                            deckName = notebookTitle,
                            notebookId = notebookId,
                            pageIndex = page.index
                        )
                        extractedCards = cards
                        if (cards.isEmpty()) statusMessage = "No Term: Definition or Q/A pairs found."
                    },
                    enabled = recognizedText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Extract Cards")
                }
            }

            if (summaryBullets.isNotEmpty()) {
                HairlineCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("On-Device Summary", style = MaterialTheme.typography.titleSmall)
                        summaryBullets.forEach { bullet ->
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (extractedCards.isNotEmpty()) {
                HairlineCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Extracted ${extractedCards.size} flashcards",
                            style = MaterialTheme.typography.titleSmall
                        )
                        extractedCards.take(4).forEach { card ->
                            Text(
                                "${card.front} → ${card.back}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                onAddFlashcards(extractedCards)
                                statusMessage = "Saved ${extractedCards.size} cards to \"$notebookTitle\" deck."
                                extractedCards = emptyList()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save All to Deck")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// -----------------------------------------------------------------------------
// 5. Sticker Picker Sheet (all 18 minimal vector stickers)
// -----------------------------------------------------------------------------

private val StickerColors: List<Long> = listOf(
    0xFF3B5BDB,
    0xFF1C1C1F,
    0xFF4D7C6B,
    0xFFB45309,
    0xFFBE4B49,
    0xFF6D5CAE
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    selectedType: StickerType,
    selectedColorArgb: Long,
    onSelect: (StickerType, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var colorArgb by remember { mutableStateOf(selectedColorArgb) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Stickers", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StickerColors.forEach { argb ->
                    ColorSwatchDot(
                        color = Color(argb),
                        selected = colorArgb == argb,
                        onClick = { colorArgb = argb },
                        size = 28.dp
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(StickerType.entries) { type ->
                    val isSelected = type == selectedType
                    Surface(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelect(type, colorArgb)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(HairlineWidth, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Canvas(modifier = Modifier.size(34.dp)) {
                                drawSticker(type, size.minDimension, Color(colorArgb))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 6. Page Link Dialog (internal notebook/page or external URL)
// -----------------------------------------------------------------------------

@Composable
fun LinkDialog(
    notebooks: List<Notebook>,
    currentNotebookId: String,
    initialX: Float,
    initialY: Float,
    onCreate: (PageLink) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Internal Page, 1 = External URL
    var label by remember { mutableStateOf("") }
    var targetNotebookId by remember { mutableStateOf(currentNotebookId) }
    var targetPageNumber by remember { mutableStateOf("1") }
    var url by remember { mutableStateOf("https://") }

    val targetNotebook = notebooks.firstOrNull { it.id == targetNotebookId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("Add Page Link")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Notebook") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Web URL") })
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Link label") },
                    placeholder = { Text(if (tab == 0) "See summary" else "Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (tab == 0) {
                    Text("Target notebook", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(notebooks, key = { it.id }) { nb ->
                            FilterChip(
                                selected = nb.id == targetNotebookId,
                                onClick = { targetNotebookId = nb.id },
                                label = { Text(nb.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetPageNumber,
                        onValueChange = { targetPageNumber = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Page (1–${targetNotebook?.pages?.size ?: 1})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (tab == 0) {
                    val maxPage = (targetNotebook?.pages?.size ?: 1).coerceAtLeast(1)
                    val pageIdx = (targetPageNumber.toIntOrNull() ?: 1).coerceIn(1, maxPage) - 1
                    val finalLabel = label.trim().ifEmpty {
                        "${targetNotebook?.title ?: "Note"} p.${pageIdx + 1}"
                    }
                    onCreate(
                        PageLink(
                            label = finalLabel,
                            x = initialX,
                            y = initialY,
                            targetNotebookId = targetNotebookId,
                            targetPageIndex = pageIdx
                        )
                    )
                } else {
                    val cleanUrl = url.trim()
                    if (cleanUrl.isNotEmpty()) {
                        onCreate(
                            PageLink(
                                label = label.trim().ifEmpty { cleanUrl.removePrefix("https://").removePrefix("http://") },
                                x = initialX,
                                y = initialY,
                                externalUrl = cleanUrl
                            )
                        )
                    }
                }
            }) { Text("Insert") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// -----------------------------------------------------------------------------
// 7. Merge PDFs Sheet
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergePdfsSheet(
    pdfNotebooks: List<Notebook>,
    pdfEngine: PdfEngine,
    onMerged: (title: String, mergedPath: String, pageCount: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedIds = remember { mutableStateListOf<String>() }
    var mergedTitle by remember { mutableStateOf("Merged PDF") }
    var isMerging by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.MergeType, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Merge PDFs", style = MaterialTheme.typography.titleLarge)
            }

            if (pdfNotebooks.size < 2) {
                Text(
                    "Import at least 2 PDF notebooks to merge them into a single document.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedTextField(
                    value = mergedTitle,
                    onValueChange = { mergedTitle = it },
                    label = { Text("New notebook title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(pdfNotebooks, key = { it.id }) { nb ->
                        val checked = nb.id in selectedIds
                        HairlineCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedIds.remove(nb.id) else selectedIds.add(nb.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it && !checked) selectedIds.add(nb.id) else if (!it) selectedIds.remove(nb.id)
                                })
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = BrandRose, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nb.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${nb.pages.size} pages", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        val paths = selectedIds.mapNotNull { id ->
                            pdfNotebooks.firstOrNull { it.id == id }?.pdfFilePath
                        }
                        if (paths.size < 2) return@Button
                        scope.launch {
                            isMerging = true
                            errorMsg = null
                            val merged = withContext(Dispatchers.IO) {
                                val outName = mergedTitle.trim().ifEmpty { "Merged_PDF" }
                                val path = pdfEngine.mergePdfs(paths, "$outName.pdf")
                                if (path != null) path to pdfEngine.getPdfPageCount(path) else null
                            }
                            isMerging = false
                            if (merged != null && merged.second > 0) {
                                onMerged(mergedTitle.trim().ifEmpty { "Merged PDF" }, merged.first, merged.second)
                            } else {
                                errorMsg = "Could not merge selected PDFs."
                            }
                        }
                    },
                    enabled = selectedIds.size >= 2 && !isMerging,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isMerging) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("Merge ${selectedIds.size} PDFs")
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 8. Palette & Pen Preset Dialog
// -----------------------------------------------------------------------------

private val AestheticPalettes: List<Pair<String, List<Long>>> = listOf(
    "Ink" to listOf(0xFF1C1C1F, 0xFF3F3F46, 0xFF71717A, 0xFF3B5BDB, 0xFFBE4B49),
    "Pastel Study" to listOf(0xFF60A5FA, 0xFF818CF8, 0xFF34D399, 0xFFFBBF24, 0xFFF472B6),
    "Nordic" to listOf(0xFF334155, 0xFF475569, 0xFF5D8A78, 0xFF6B8E9B, 0xFFC77D63),
    "Warm Earth" to listOf(0xFF451A03, 0xFF92400E, 0xFFB45309, 0xFF78716C, 0xFF57534E)
)

@Composable
fun PalettePresetDialog(
    currentToolConfig: ToolConfig,
    onSelectColor: (Long) -> Unit,
    onSavePenPreset: (PenPreset) -> Unit,
    onDismiss: () -> Unit
) {
    var hexInput by remember {
        mutableStateOf(String.format("#%06X", (currentToolConfig.colorArgb and 0xFFFFFFL)))
    }
    var presetLabel by remember { mutableStateOf(currentToolConfig.activeTool.displayName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Color Palette & Pen Preset") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AestheticPalettes.forEach { (name, colors) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            colors.forEach { argb ->
                                ColorSwatchDot(
                                    color = Color(argb),
                                    selected = currentToolConfig.colorArgb == argb,
                                    onClick = {
                                        onSelectColor(argb)
                                        hexInput = String.format("#%06X", (argb and 0xFFFFFFL))
                                    },
                                    size = 28.dp
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it },
                    label = { Text("Custom Hex (e.g. #3B5BDB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = presetLabel,
                    onValueChange = { presetLabel = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = try {
                    val clean = hexInput.trim().removePrefix("#")
                    if (clean.length == 6) (clean.toLong(16) or 0xFF000000L) else currentToolConfig.colorArgb
                } catch (_: Exception) {
                    currentToolConfig.colorArgb
                }
                onSelectColor(parsed)
                onSavePenPreset(
                    PenPreset(
                        tool = currentToolConfig.activeTool,
                        colorArgb = parsed,
                        width = if (currentToolConfig.activeTool.name == "HIGHLIGHTER") {
                            currentToolConfig.highlighterWidth
                        } else {
                            currentToolConfig.strokeWidth
                        },
                        alpha = if (currentToolConfig.activeTool.name == "HIGHLIGHTER") 0.35f else 1f,
                        label = presetLabel.trim().ifEmpty { currentToolConfig.activeTool.displayName }
                    )
                )
                onDismiss()
            }) { Text("Save Preset") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

// -----------------------------------------------------------------------------
// 9. Text Box Create / Edit Dialog
// -----------------------------------------------------------------------------

private val TextColorChoices = listOf(
    0xFF1C1C1F,
    0xFF3B5BDB,
    0xFFBE4B49,
    0xFF4D7C6B,
    0xFF6D5CAE,
    0xFFB45309,
    0xFFFFFFFF
)

@Composable
fun TextBoxDialog(
    initialElement: TextElement? = null,
    defaultColorArgb: Long = 0xFF1C1C1F,
    defaultFontSizeSp: Float = 16f,
    onSave: (text: String, colorArgb: Long, fontSizeSp: Float, isBold: Boolean, isItalic: Boolean, isChecklist: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialElement?.text ?: "") }
    var colorArgb by remember { mutableStateOf(initialElement?.colorArgb ?: defaultColorArgb) }
    var fontSize by remember { mutableFloatStateOf(initialElement?.fontSizeSp ?: defaultFontSizeSp) }
    var isBold by remember { mutableStateOf(initialElement?.isBold ?: false) }
    var isItalic by remember { mutableStateOf(initialElement?.isItalic ?: false) }
    var isChecklist by remember { mutableStateOf(initialElement?.isChecklist ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialElement == null) "Add Text Box" else "Edit Text Box") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(if (isChecklist) "One item per line" else "Text") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = isBold,
                        onClick = { isBold = !isBold },
                        label = { Text("B", fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = isItalic,
                        onClick = { isItalic = !isItalic },
                        label = { Text("I", fontStyle = FontStyle.Italic) }
                    )
                    FilterChip(
                        selected = isChecklist,
                        onClick = { isChecklist = !isChecklist },
                        label = { Text("Checklist") },
                        leadingIcon = {
                            Icon(Icons.Rounded.CheckBox, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${fontSize.toInt()}sp", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 12f..32f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextColorChoices.forEach { argb ->
                        ColorSwatchDot(
                            color = Color(argb),
                            selected = colorArgb == argb,
                            onClick = { colorArgb = argb },
                            size = 24.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmed = text.trim()
                if (trimmed.isNotEmpty()) {
                    onSave(trimmed, colorArgb, fontSize, isBold, isItalic, isChecklist)
                } else {
                    onDismiss()
                }
            }) { Text(if (initialElement == null) "Insert" else "Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

// -----------------------------------------------------------------------------
// 10. Sticky Note Create / Edit Dialog
// -----------------------------------------------------------------------------

private val PastelStickyColors = listOf(
    "#FEF08A",
    "#E5EEE9",
    "#E0E7FF",
    "#FCE7F3",
    "#F6EBDD",
    "#F1F5F9"
)

@Composable
fun StickyNoteDialog(
    initialNote: StickyNote? = null,
    defaultColorHex: String = "#FEF08A",
    onSave: (text: String, colorHex: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialNote?.text ?: "") }
    var colorHex by remember { mutableStateOf(initialNote?.colorHex ?: defaultColorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialNote == null) "Add Sticky Note" else "Edit Sticky Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Note") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PastelStickyColors.forEach { hex ->
                        ColorSwatchDot(
                            color = parseHexColor(hex),
                            selected = colorHex.equals(hex, ignoreCase = true),
                            onClick = { colorHex = hex },
                            size = 28.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val trimmed = text.trim()
                if (trimmed.isNotEmpty()) {
                    onSave(trimmed, colorHex)
                } else {
                    onDismiss()
                }
            }) { Text(if (initialNote == null) "Add Note" else "Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
