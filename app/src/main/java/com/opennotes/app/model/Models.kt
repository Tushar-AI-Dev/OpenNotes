package com.opennotes.app.model

import java.util.UUID

const val DEFAULT_LAYER_ID = "layer_default"

enum class CoverStyle(val displayName: String) {
    SOLID("Solid"),
    LINED_STRIPE("Stripe"),
    GRID_COVER("Grid"),
    GRADIENT("Gradient"),
    MINIMAL_BADGE("Minimal"),
    ARCHIVAL("Archival"),
    MONO_FRAME("Frame")
}

enum class PaperTemplate(val displayName: String) {
    BLANK("Blank"),
    LINED("Lined"),
    WIDE_LINED("Wide Lined"),
    GRID("Grid"),
    DOT_GRID("Dot Grid"),
    CORNELL("Cornell"),
    MUSIC_STAFF("Music Staff"),
    ISOMETRIC("Isometric"),
    HEX("Hexagon"),
    DAILY_PLANNER("Daily Planner"),
    WEEKLY_PLANNER("Weekly Planner"),
    MONTHLY_CALENDAR("Calendar"),
    TODO_LIST("Checklist"),
    TWO_COLUMN("Two Column"),
    STORYBOARD("Storyboard")
}

enum class PaperColor(
    val displayName: String,
    val backgroundColorArgb: Long,
    val lineColorArgb: Long,
    val accentLineColorArgb: Long,
    val isDark: Boolean
) {
    WHITE("White", 0xFFFFFFFF, 0xFFDCE4EE, 0xFFE57373, false),
    WARM_IVORY("Warm Ivory", 0xFFFAF8F3, 0xFFE8E3D8, 0xFFC77D63, false),
    CREAM("Cream", 0xFFFFFBF0, 0xFFE6DEC8, 0xFFD49A89, false),
    SEPIA("Sepia", 0xFFF4ECD8, 0xFFD8CCB0, 0xFFC28E6B, false),
    SAGE_MIST("Sage Mist", 0xFFF2F5F2, 0xFFD6DDD6, 0xFF5D8A78, false),
    DARK("Dark", 0xFF1A1D24, 0xFF2E3440, 0xFF7B61FF, true),
    SLATE("Slate", 0xFF263238, 0xFF3E4E56, 0xFF64B5F6, true),
    GREEN_BOARD("Chalkboard", 0xFF1E3A2F, 0xFF2F5446, 0xFFE6C07B, true)
}

enum class ShapeType(val displayName: String) {
    LINE("Line"),
    RECT("Rectangle"),
    OVAL("Oval"),
    ARROW("Arrow"),
    TRIANGLE("Triangle")
}

enum class ToolType(val displayName: String) {
    FOUNTAIN_PEN("Fountain Pen"),
    BALLPOINT("Ballpoint"),
    PENCIL("Pencil"),
    BRUSH_PEN("Brush Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER_STROKE("Stroke Eraser"),
    ERASER_PARTIAL("Partial Eraser"),
    LASSO("Lasso"),
    LASER("Laser"),
    TAPE("Recall Tape"),
    SHAPE_LINE("Line"),
    SHAPE_RECT("Rectangle"),
    SHAPE_OVAL("Oval"),
    SHAPE_ARROW("Arrow"),
    SHAPE_TRIANGLE("Triangle"),
    TEXT_BOX("Text"),
    STICKY_NOTE("Sticky Note"),
    IMAGE("Image"),
    LINK("Page Link"),
    PAN("Pan");

    val isInkTool: Boolean
        get() = this == FOUNTAIN_PEN ||
            this == BALLPOINT ||
            this == PENCIL ||
            this == BRUSH_PEN ||
            this == HIGHLIGHTER

    val isEraserTool: Boolean
        get() = this == ERASER_STROKE || this == ERASER_PARTIAL

    val isShapeTool: Boolean
        get() = this == SHAPE_LINE || this == SHAPE_RECT || this == SHAPE_OVAL ||
            this == SHAPE_ARROW || this == SHAPE_TRIANGLE

    fun toShapeType(): ShapeType? = when (this) {
        SHAPE_LINE -> ShapeType.LINE
        SHAPE_RECT -> ShapeType.RECT
        SHAPE_OVAL -> ShapeType.OVAL
        SHAPE_ARROW -> ShapeType.ARROW
        SHAPE_TRIANGLE -> ShapeType.TRIANGLE
        else -> null
    }
}

enum class ToolbarPosition(val displayName: String) {
    BOTTOM("Bottom"),
    TOP("Top"),
    LEFT("Left"),
    RIGHT("Right")
}

enum class SortOrder(val displayName: String) {
    UPDATED("Recent"),
    NAME("Name"),
    CREATED("Created")
}

enum class StickerType(val displayName: String) {
    CHECK("Check"),
    STAR("Star"),
    HEART("Heart"),
    IDEA("Idea"),
    WARNING("Warning"),
    QUESTION("Question"),
    FLAG("Flag"),
    BOOKMARK_RIBBON("Ribbon"),
    ARROW_RIGHT("Arrow"),
    ARROW_CURVED("Curved Arrow"),
    BADGE_IMPORTANT("Important"),
    BADGE_EXAM("Exam"),
    BADGE_REVIEW("Review"),
    BADGE_DONE("Done"),
    BRACKET_NOTE("Bracket"),
    PIN("Pin"),
    TROPHY("Trophy"),
    SPARK("Spark")
}

data class Folder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#3B5BDB",
    val createdAt: Long = System.currentTimeMillis()
)

data class Layer(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Layer 1",
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val opacity: Float = 1f,
    val order: Int = 0
)

data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f,
    val timestamp: Long = System.currentTimeMillis()
)

data class Stroke(
    val id: String = UUID.randomUUID().toString(),
    val tool: ToolType = ToolType.FOUNTAIN_PEN,
    val colorArgb: Long = 0xFF1C1C1F,
    val width: Float = 4f,
    val alpha: Float = 1f,
    val points: List<StrokePoint> = emptyList(),
    val layerId: String = DEFAULT_LAYER_ID
)

data class ShapeElement(
    val id: String = UUID.randomUUID().toString(),
    val shapeType: ShapeType = ShapeType.RECT,
    val colorArgb: Long = 0xFF3B5BDB,
    val width: Float = 4f,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val isFilled: Boolean = false,
    val layerId: String = DEFAULT_LAYER_ID
)

data class TextElement(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val x: Float,
    val y: Float,
    val width: Float = 260f,
    val colorArgb: Long = 0xFF1C1C1F,
    val fontSizeSp: Float = 16f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isChecklist: Boolean = false,
    val checkedItems: List<Boolean> = emptyList(),
    val layerId: String = DEFAULT_LAYER_ID
)

data class StickyNote(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val x: Float,
    val y: Float,
    val colorHex: String = "#FEF08A",
    val width: Float = 190f,
    val height: Float = 170f,
    val layerId: String = DEFAULT_LAYER_ID
)

data class ImageElement(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val x: Float,
    val y: Float,
    val width: Float = 260f,
    val height: Float = 200f,
    val rotation: Float = 0f,
    val layerId: String = DEFAULT_LAYER_ID
)

data class TapeElement(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val width: Float = 240f,
    val height: Float = 48f,
    val colorHex: String = "#94A3B8",
    val isRevealed: Boolean = false,
    val layerId: String = DEFAULT_LAYER_ID
)

data class StickerElement(
    val id: String = UUID.randomUUID().toString(),
    val stickerType: StickerType,
    val x: Float,
    val y: Float,
    val size: Float = 96f,
    val colorArgb: Long = 0xFF3B5BDB,
    val rotation: Float = 0f,
    val layerId: String = DEFAULT_LAYER_ID
)

data class PageLink(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val x: Float,
    val y: Float,
    val targetNotebookId: String? = null,
    val targetPageIndex: Int? = null,
    val externalUrl: String? = null,
    val layerId: String = DEFAULT_LAYER_ID
)

data class VoiceMarker(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val pageIndex: Int,
    val label: String = ""
)

data class VoiceMemo(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val filePath: String,
    val durationMs: Long = 0L,
    val pageIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val markers: List<VoiceMarker> = emptyList()
)

data class PenPreset(
    val id: String = UUID.randomUUID().toString(),
    val tool: ToolType,
    val colorArgb: Long,
    val width: Float,
    val alpha: Float = 1f,
    val label: String = ""
)

data class Flashcard(
    val id: String = UUID.randomUUID().toString(),
    val deckName: String = "General",
    val front: String,
    val back: String,
    val sourceNotebookId: String? = null,
    val sourcePageIndex: Int? = null,
    val easeLevel: Int = 0,
    val nextReviewAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class SearchHit(
    val notebookId: String,
    val notebookTitle: String,
    val pageIndex: Int,
    val snippet: String,
    val matchType: String
)

data class AppSettings(
    val darkMode: Boolean = false,
    val accentHex: String = "#3B5BDB",
    val defaultTemplate: PaperTemplate = PaperTemplate.DOT_GRID,
    val defaultPaperColor: PaperColor = PaperColor.WARM_IVORY,
    val defaultStylusOnly: Boolean = false,
    val toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    val autoShapeSnap: Boolean = true,
    val eraseHighlighterOnly: Boolean = false,
    val showRuler: Boolean = false,
    val showZoomBox: Boolean = false,
    val gridColumns: Int = 2
)

data class NotePage(
    val id: String = UUID.randomUUID().toString(),
    val index: Int = 0,
    val template: PaperTemplate = PaperTemplate.DOT_GRID,
    val paperColor: PaperColor = PaperColor.WARM_IVORY,
    val pdfPageIndex: Int? = null,
    val isBookmarked: Boolean = false,
    val strokes: List<Stroke> = emptyList(),
    val shapes: List<ShapeElement> = emptyList(),
    val textElements: List<TextElement> = emptyList(),
    val stickyNotes: List<StickyNote> = emptyList(),
    val imageElements: List<ImageElement> = emptyList(),
    val layers: List<Layer> = listOf(Layer(id = DEFAULT_LAYER_ID, name = "Layer 1", order = 0)),
    val activeLayerId: String = DEFAULT_LAYER_ID,
    val tapes: List<TapeElement> = emptyList(),
    val stickers: List<StickerElement> = emptyList(),
    val links: List<PageLink> = emptyList(),
    val ocrText: String = "",
    val rotationDegrees: Int = 0
)

data class Notebook(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val folderId: String? = null,
    val coverColorHex: String = "#3B5BDB",
    val coverStyle: CoverStyle = CoverStyle.ARCHIVAL,
    val template: PaperTemplate = PaperTemplate.DOT_GRID,
    val paperColor: PaperColor = PaperColor.WARM_IVORY,
    val isStarred: Boolean = false,
    val isPdfNotebook: Boolean = false,
    val pdfFilePath: String? = null,
    val pages: List<NotePage> = listOf(NotePage(index = 0)),
    val voiceMemos: List<VoiceMemo> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val tags: List<String> = emptyList()
)

data class ToolConfig(
    val activeTool: ToolType = ToolType.FOUNTAIN_PEN,
    val colorArgb: Long = 0xFF1C1C1F,
    val strokeWidth: Float = 4f,
    val highlighterWidth: Float = 18f,
    val eraserWidth: Float = 24f,
    val shapeFilled: Boolean = false,
    val stylusOnly: Boolean = false,
    val fontSizeSp: Float = 16f,
    val stickyColorHex: String = "#FEF08A",
    val eraseHighlighterOnly: Boolean = false,
    val autoShapeSnap: Boolean = true,
    val activeSticker: StickerType = StickerType.STAR,
    val tapeColorHex: String = "#94A3B8",
    val laserTrailMode: Boolean = true
)
