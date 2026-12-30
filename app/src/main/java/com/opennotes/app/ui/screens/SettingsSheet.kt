package com.opennotes.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.opennotes.app.model.AppSettings
import com.opennotes.app.model.PaperColor
import com.opennotes.app.model.PaperTemplate
import com.opennotes.app.model.ToolbarPosition
import com.opennotes.app.ui.components.ColorSwatchDot
import com.opennotes.app.ui.components.HairlineCard
import com.opennotes.app.ui.components.HairlineWidth
import com.opennotes.app.ui.theme.AccentPalette
import com.opennotes.app.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    notebookCount: Int,
    pageCount: Int,
    flashcardCount: Int,
    voiceMemoCount: Int,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Appearance
            SettingsSectionLabel("APPEARANCE")
            HairlineCard {
                Column {
                    SettingsSwitchRow(
                        title = "Dark mode",
                        subtitle = "True neutral obsidian for low-light study",
                        checked = settings.darkMode,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(darkMode = checked) }
                        }
                    )
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Accent color",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AccentPalette.forEach { (hex, label) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ColorSwatchDot(
                                        color = parseHexColor(hex),
                                        selected = settings.accentHex.equals(hex, ignoreCase = true),
                                        onClick = { onUpdateSettings { it.copy(accentHex = hex) } },
                                        size = 30.dp,
                                        contentDescription = label
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Library grid columns", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Compact or spacious notebook shelf",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3).forEach { cols ->
                                FilterChip(
                                    selected = settings.gridColumns == cols,
                                    onClick = { onUpdateSettings { it.copy(gridColumns = cols) } },
                                    label = { Text("$cols") }
                                )
                            }
                        }
                    }
                }
            }

            // Paper defaults
            SettingsSectionLabel("PAPER DEFAULTS")
            HairlineCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Default template",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
                    ) {
                        items(PaperTemplate.entries) { tpl ->
                            FilterChip(
                                selected = settings.defaultTemplate == tpl,
                                onClick = { onUpdateSettings { it.copy(defaultTemplate = tpl) } },
                                label = { Text(tpl.displayName) }
                            )
                        }
                    }
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = "Default paper tone",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
                    ) {
                        items(PaperColor.entries) { pc ->
                            FilterChip(
                                selected = settings.defaultPaperColor == pc,
                                onClick = { onUpdateSettings { it.copy(defaultPaperColor = pc) } },
                                label = { Text(pc.displayName) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(Color(pc.backgroundColorArgb))
                                            .border(HairlineWidth, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Writing & Canvas
            SettingsSectionLabel("WRITING & TOOLBAR")
            HairlineCard {
                Column {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Toolbar dock position", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolbarPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = settings.toolbarPosition == pos,
                                    onClick = { onUpdateSettings { it.copy(toolbarPosition = pos) } },
                                    label = { Text(pos.displayName) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    SettingsSwitchRow(
                        title = "Stylus-only palm rejection",
                        subtitle = "Ignore finger strokes by default when opening notes",
                        checked = settings.defaultStylusOnly,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(defaultStylusOnly = checked) }
                        }
                    )
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    SettingsSwitchRow(
                        title = "Auto-shape snap",
                        subtitle = "Hold at the end of a stroke to snap lines & shapes",
                        checked = settings.autoShapeSnap,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoShapeSnap = checked) }
                        }
                    )
                    HorizontalDivider(thickness = HairlineWidth, color = MaterialTheme.colorScheme.outline)
                    SettingsSwitchRow(
                        title = "Erase highlighter only",
                        subtitle = "Protect pen ink while erasing highlight marks",
                        checked = settings.eraseHighlighterOnly,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(eraseHighlighterOnly = checked) }
                        }
                    )
                }
            }

            // Library Stats
            SettingsSectionLabel("LIBRARY")
            HairlineCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCell(value = notebookCount.toString(), label = "Notebooks")
                    StatCell(value = pageCount.toString(), label = "Pages")
                    StatCell(value = flashcardCount.toString(), label = "Flashcards")
                    StatCell(value = voiceMemoCount.toString(), label = "Memos")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "OpenNotes v3.0 • 100% Free & Offline",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StatCell(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
