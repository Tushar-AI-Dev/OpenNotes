package com.opennotes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.opennotes.app.data.NoteRepository
import com.opennotes.app.engine.AudioEngine
import com.opennotes.app.engine.BackupEngine
import com.opennotes.app.engine.ExportEngine
import com.opennotes.app.engine.OcrStudyEngine
import com.opennotes.app.engine.PdfEngine
import com.opennotes.app.ui.screens.EditorScreen
import com.opennotes.app.ui.screens.LibraryScreen
import com.opennotes.app.ui.theme.OpenNotesTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: NoteRepository
    private lateinit var pdfEngine: PdfEngine
    private lateinit var exportEngine: ExportEngine
    private lateinit var audioEngine: AudioEngine
    private lateinit var ocrStudyEngine: OcrStudyEngine
    private lateinit var backupEngine: BackupEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        repository = NoteRepository(applicationContext)
        pdfEngine = PdfEngine(applicationContext)
        exportEngine = ExportEngine(this)
        audioEngine = AudioEngine(applicationContext)
        ocrStudyEngine = OcrStudyEngine()
        backupEngine = BackupEngine(applicationContext)

        setContent {
            val settings by repository.settings.collectAsState()
            var activeNotebookId by rememberSaveable { mutableStateOf<String?>(null) }
            var activeInitialPageIndex by rememberSaveable { mutableIntStateOf(0) }

            OpenNotesTheme(
                darkTheme = settings.darkMode,
                accentHex = settings.accentHex
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BackHandler(enabled = activeNotebookId != null) {
                        audioEngine.stopPlayback()
                        activeNotebookId = null
                    }

                    Crossfade(
                        targetState = activeNotebookId,
                        label = "ScreenTransition"
                    ) { notebookId ->
                        if (notebookId == null) {
                            LibraryScreen(
                                repository = repository,
                                pdfEngine = pdfEngine,
                                exportEngine = exportEngine,
                                backupEngine = backupEngine,
                                onOpenNotebook = { id, pageIdx ->
                                    activeInitialPageIndex = pageIdx
                                    activeNotebookId = id
                                }
                            )
                        } else {
                            EditorScreen(
                                notebookId = notebookId,
                                initialPageIndex = activeInitialPageIndex,
                                repository = repository,
                                pdfEngine = pdfEngine,
                                exportEngine = exportEngine,
                                audioEngine = audioEngine,
                                ocrStudyEngine = ocrStudyEngine,
                                onNavigateToNotebook = { targetId, pageIdx ->
                                    activeInitialPageIndex = pageIdx
                                    activeNotebookId = targetId
                                },
                                onBack = {
                                    audioEngine.stopPlayback()
                                    activeNotebookId = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::audioEngine.isInitialized) {
            audioEngine.release()
        }
        if (::ocrStudyEngine.isInitialized) {
            ocrStudyEngine.close()
        }
    }
}
