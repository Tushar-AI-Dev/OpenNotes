# OpenNotes

**Free, offline-first, zero-ads, minimalist Android note-taking & PDF study app** built from scratch with **Kotlin**, **Jetpack Compose**, and **Material 3**.

---

## Design Philosophy

OpenNotes uses a calm, distraction-free stationery aesthetic:
- Warm-stone light palette (`#F6F5F1`) and soft-obsidian dark palette (`#111215`)
- Hairline borders instead of heavy visual chrome
- Restrained user-selectable accent colors (Indigo, Sage, Amber, Plum, Slate, Terracotta)
- **Focus Mode** that hides all bars so only your paper remains
- Movable/dockable floating tool pill (**Top**, **Bottom**, **Left**, **Right**, or collapsed)

Everything is **100% free, local-first, and offline** — no accounts, no paywalls, no ads, and no `INTERNET` permission.

---

## Features

### Handwriting, Ink & Canvas
- **Brushes:** Pressure-sensitive **Fountain Pen**, smooth **Ballpoint**, textured **Pencil**, calligraphy **Brush Pen**, translucent **Highlighter**
- **Auto-Shape Draw & Hold:** Pause briefly after drawing a rough line, rectangle, oval, or triangle to snap it cleanly into a vector shape
- **Pinned Pen Presets** & custom palette picker (*Ink*, *Pastel Study*, *Nordic*, *Warm Earth*, custom hex)
- **Erasers:** Stroke eraser, partial segment eraser, and **Erase Highlighter Only** toggle
- **Enhanced Lasso:** Drag to move, resize, recolor, duplicate, extract text (OCR), or delete selected strokes
- **Ruler Straightedge:** Movable & rotatable minimal frosted ruler with stroke snapping
- **Zoom Box:** Magnified writing strip with auto-advance across the line
- **Active Recall Tape:** Mask formulas/answers and tap to toggle reveal/hide (with Reveal All / Hide All)
- **Laser Pointer:** Fading trail or dot mode
- **Gestures:** Two-finger pan & pinch zoom, stylus-only palm rejection, 2-finger tap Undo, 3-finger tap Redo

### Paper Templates, Covers & Stickers
- **15 Procedural Vector Templates:** Blank, Lined, Wide Lined, Grid, Dot Grid, Cornell, Music Staff, Isometric, Hexagon, Daily Planner, Weekly Planner, Monthly Calendar, Checklist, Two-Column, Storyboard
- **8 Paper Colors:** White, Warm Ivory, Cream, Sepia, Sage Mist, Dark Charcoal, Slate, Chalkboard
- **7 Minimalist Cover Styles:** Solid, Stripe, Grid, Gradient, Minimal Badge, Archival, Mono Frame
- **18 Original Vector Stickers & Stamps** (draggable, resizable, tintable)
- **Rich Text Boxes** (size, bold, italic, interactive checklist mode), **Sticky Notes**, **Images**, and **Internal/External Page Links**

### Study & Exam Prep Tools
- **Per-Page Layers:** Add, rename, reorder, toggle visibility, lock, and adjust opacity
- **Split-Screen Study Mode:** Open two notebooks or pages side-by-side in-app
- **Study & Exam Timer:** Pomodoro (25/5), custom countdown, stopwatch with floating corner chip
- **Flashcards (Active Recall Decks):** Smooth 3D flip animation, spaced-repetition rating (*Again / Hard / Good / Easy*), auto-extraction from notes
- **On-Device OCR & Study Helper:** Bundled offline ML Kit Latin OCR (`com.google.mlkit:text-recognition`) for handwritten/PDF pages and Lasso regions, word/read-time stats, deterministic bullet summaries, and Q&A flashcard extraction
- **Deep Library Search:** Searches notebook titles, folders, tags, typed text, checklists, sticky notes, voice memos, and cached OCR text — jumping straight to the matching page

### PDF & Audio
- **PDF Import & Append:** Open any PDF as a new annotatable notebook or append pages into an existing notebook
- **PDF Merge:** Combine multiple PDFs right inside the app
- **Page Management:** PDF thumbnails, rotation (`0°/90°/180°/270°`), duplicate, reorder, bookmark filter, delete
- **Export & Share:** Multi-page **PDF** (with layers, tapes, stickers, templates, checklists, rotations), **PNG**, and **Markdown** (`.md`)
- **Voice Memos:** AAC `.m4a` recording with live amplitude meter, **timestamped page markers**, seek bar, and **playback speed control** (`0.75×`–`2×`)
- **Portable Backup & Restore:** Full `.opennotes.zip` backup & restore (notes DB + PDFs + images + voice memos)

---

## Project Structure

```text
app/src/main/java/com/opennotes/app/
├── MainActivity.kt               # Edge-to-edge host, theme & navigation
├── model/Models.kt               # Immutable data models & enums
├── data/NoteRepository.kt        # Thread-safe atomic JSON persistence
├── engine/
│   ├── PdfEngine.kt              # PdfRenderer import, cache, thumbnails, merge
│   ├── ExportEngine.kt           # PDF/PNG/Markdown export & OCR bitmap renderer
│   ├── AudioEngine.kt            # AAC recorder & variable-speed player
│   ├── OcrStudyEngine.kt         # Offline ML Kit OCR & local study helpers
│   └── BackupEngine.kt           # Portable .opennotes.zip backup & restore
└── ui/
    ├── theme/                    # Minimal warm-stone/obsidian M3 theme & type
    ├── components/               # MinimalChrome (floating pills, hairline cards, covers)
    ├── canvas/                   # PaperBackground, InkEngine, StickerArt, RulerOverlay, ZoomBoxView, NoteCanvas
    └── screens/                  # LibraryScreen, EditorScreen, StudySheets, SettingsSheet
```

---

## Build Instructions

### Requirements
- Android Studio Ladybug+ (or JDK 17+ / 21 + Android SDK 35 + Gradle 8.8)
- `minSdk`: 26 (Android 8.0) • `targetSdk`: 35 (Android 15)

### Build Debug APK
```bash
gradle --no-daemon assembleDebug
```
The compiled APK is output to:
```text
app/build/outputs/apk/debug/app-debug.apk
```

> **Note:** `settings.gradle.kts` includes a Maven Central mirror after `google()` in case of rate limits; you can switch to `mavenCentral()` directly in Android Studio if preferred.

---

## License

MIT License — 100% clean-room original code and procedural vector artwork.
