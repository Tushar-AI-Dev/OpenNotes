package com.opennotes.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opennotes.app.model.CoverStyle
import com.opennotes.app.ui.theme.BrandBlue
import com.opennotes.app.ui.theme.ProFrost
import com.opennotes.app.ui.theme.ProObsidian
import com.opennotes.app.ui.theme.parseHexColor

val HairlineWidth: Dp = 0.75.dp

/**
 * Liquid Glass floating pill used for toolbars, corner page badges, and status chips.
 */
@Composable
fun FloatingPill(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    shadowElevation: Dp = 8.dp,
    tonalElevation: Dp = 0.dp,
    borderColor: Color? = null,
    contentPadding: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassBg = containerColor ?: if (isDark) {
        Color(0xE81E1F21)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    }
    val glassBorder = borderColor ?: if (isDark) {
        Color(0x1FFFFFFF)
    } else {
        Color(0x14000000)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = glassBg,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = BorderStroke(HairlineWidth, glassBorder)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = content
        )
    }
}

/**
 * High-contrast obsidian/frost primary action capsule button (e.g. "+ New").
 */
@Composable
fun ObsidianActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bg = if (isDark) ProFrost else ProObsidian
    val fg = if (isDark) ProObsidian else Color.White

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

/**
 * Clean soft-pastel quick-start tile for LibraryScreen (Quick Note, Import PDF, Whiteboard, Image).
 */
@Composable
fun QuickStartTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Crisp custom rounded vector folder silhouette tile with item count and selected ring.
 */
@Composable
fun FolderIconTile(
    label: String,
    count: Int,
    color: Color,
    selected: Boolean,
    isSpecial: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    Column(
        modifier = modifier
            .width(88.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(
                width = if (selected) 1.5.dp else HairlineWidth,
                color = if (selected) ringColor else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .width(46.dp)
                .height(34.dp)
        ) {
            val w = size.width
            val h = size.height
            val tabH = h * 0.22f
            val tabW = w * 0.42f

            // Back tab
            val tabPath = Path().apply {
                moveTo(0f, tabH)
                lineTo(0f, 4f)
                quadraticTo(0f, 0f, 6f, 0f)
                lineTo(tabW - 6f, 0f)
                quadraticTo(tabW, 0f, tabW + 4f, tabH)
                lineTo(w - 6f, tabH)
                quadraticTo(w, tabH, w, tabH + 6f)
                lineTo(w, h - 6f)
                quadraticTo(w, h, w - 6f, h)
                lineTo(6f, h)
                quadraticTo(0f, h, 0f, h - 6f)
                close()
            }
            drawPath(path = tabPath, color = color.copy(alpha = if (isSpecial) 0.78f else 0.92f))

            // Subtle front flap highlight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)
                ),
                topLeft = Offset(0f, tabH + 2f),
                size = Size(w, h - tabH - 2f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Clean minimal icon button with subtle selected pill highlight.
 */
@Composable
fun MinimalIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    tint: Color? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.primary
) {
    val bg = if (selected) selectedContainerColor else Color.Transparent
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        tint != null -> tint
        selected -> selectedContentColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Subtle hairline card container for grouped settings or list items.
 */
@Composable
fun HairlineCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(HairlineWidth, MaterialTheme.colorScheme.outline)
    ) {
        content()
    }
}

/**
 * Crisp color swatch circle with check indicator when selected.
 */
@Composable
fun ColorSwatchDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    contentDescription: String? = null
) {
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val checkColor = if (color.luminance() > 0.62f) ProObsidian else Color.White

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.25.dp else HairlineWidth,
                color = ringColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = contentDescription,
                tint = checkColor,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

/**
 * Sharp modern book cover artwork supporting all 7 [CoverStyle]s with spine highlight and subtle bevel.
 */
@Composable
fun StationeryCoverArtwork(
    title: String,
    coverColorHex: String,
    coverStyle: CoverStyle,
    isPdfNotebook: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    isStarred: Boolean = false
) {
    val baseColor = parseHexColor(coverColorHex, BrandBlue)
    val darkerColor = Color(
        red = (baseColor.red * 0.72f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.72f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val lighterColor = Color(
        red = (baseColor.red + (1f - baseColor.red) * 0.24f).coerceIn(0f, 1f),
        green = (baseColor.green + (1f - baseColor.green) * 0.24f).coerceIn(0f, 1f),
        blue = (baseColor.blue + (1f - baseColor.blue) * 0.24f).coerceIn(0f, 1f),
        alpha = 1f
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            when (coverStyle) {
                CoverStyle.SOLID -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(lighterColor, baseColor)
                        )
                    )
                }

                CoverStyle.LINED_STRIPE -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(baseColor, darkerColor)
                        )
                    )
                    val bandY = h * 0.58f
                    drawRect(
                        color = Color.White.copy(alpha = 0.2f),
                        topLeft = Offset(0f, bandY),
                        size = Size(w, h * 0.08f)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.88f),
                        topLeft = Offset(0f, bandY + h * 0.08f),
                        size = Size(w, (h * 0.016f).coerceAtLeast(1.5f))
                    )
                    var y = h * 0.76f
                    while (y < h * 0.92f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.18f),
                            start = Offset(w * 0.16f, y),
                            end = Offset(w * 0.88f, y),
                            strokeWidth = 1f
                        )
                        y += h * 0.055f
                    }
                }

                CoverStyle.GRID_COVER -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(lighterColor, baseColor, darkerColor),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                    val step = (w / 7f).coerceAtLeast(8f)
                    var gx = step
                    while (gx < w) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, h),
                            strokeWidth = 0.9f
                        )
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 0.9f
                        )
                        gy += step
                    }
                }

                CoverStyle.GRADIENT -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(lighterColor, baseColor, darkerColor),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = w * 0.45f,
                        center = Offset(w * 0.88f, h * 0.18f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = w * 0.3f,
                        center = Offset(w * 0.2f, h * 0.86f)
                    )
                }

                CoverStyle.MINIMAL_BADGE -> {
                    drawRect(color = baseColor)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.17f, h * 0.22f),
                        size = Size(w * 0.7f, h * 0.34f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawLine(
                        color = baseColor.copy(alpha = 0.5f),
                        start = Offset(w * 0.24f, h * 0.49f),
                        end = Offset(w * 0.54f, h * 0.49f),
                        strokeWidth = 2f
                    )
                }

                CoverStyle.ARCHIVAL -> {
                    drawRect(color = baseColor)
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.14f, h * 0.13f),
                        size = Size(w * 0.76f, h * 0.74f)
                    )
                    drawRect(
                        color = baseColor.copy(alpha = 0.16f),
                        topLeft = Offset(w * 0.14f, h * 0.13f),
                        size = Size(w * 0.76f, h * 0.74f),
                        style = Stroke(width = 1.4f)
                    )
                    drawLine(
                        color = baseColor.copy(alpha = 0.8f),
                        start = Offset(w * 0.22f, h * 0.69f),
                        end = Offset(w * 0.82f, h * 0.69f),
                        strokeWidth = 1.4f
                    )
                    drawLine(
                        color = baseColor.copy(alpha = 0.28f),
                        start = Offset(w * 0.22f, h * 0.75f),
                        end = Offset(w * 0.58f, h * 0.75f),
                        strokeWidth = 1.2f
                    )
                }

                CoverStyle.MONO_FRAME -> {
                    drawRect(color = darkerColor)
                    drawRect(
                        color = baseColor,
                        topLeft = Offset(w * 0.08f, 0f),
                        size = Size(w * 0.92f, h)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.62f),
                        topLeft = Offset(w * 0.17f, h * 0.11f),
                        size = Size(w * 0.72f, h * 0.78f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 1.3f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.36f),
                        start = Offset(w * 0.25f, h * 0.76f),
                        end = Offset(w * 0.45f, h * 0.76f),
                        strokeWidth = 1.4f
                    )
                }
            }

            // Left book spine crease
            val spineW = (w * 0.075f).coerceAtLeast(4f)
            drawRect(
                color = Color.Black.copy(alpha = 0.2f),
                topLeft = Offset(0f, 0f),
                size = Size(spineW, h)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(spineW, 0f),
                end = Offset(spineW, h),
                strokeWidth = 1.2f
            )

            // Delicate inner top bevel highlight
            drawRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                style = Stroke(width = 1.2f)
            )
        }

        if (!compact && title.isNotBlank()) {
            val isLightBg = coverStyle == CoverStyle.MINIMAL_BADGE || coverStyle == CoverStyle.ARCHIVAL
            val textColor = if (isLightBg) ProObsidian else Color.White
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 10.dp,
                        top = if (coverStyle == CoverStyle.MINIMAL_BADGE) 0.dp else 28.dp,
                        bottom = 12.dp
                    ),
                contentAlignment = if (coverStyle == CoverStyle.MINIMAL_BADGE) Alignment.Center else Alignment.TopStart
            ) {
                Text(
                    text = title,
                    color = textColor,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (compact && isPdfNotebook) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (!compact && isStarred) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = "Starred",
                tint = Color(0xFFFFD60A),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 0.dp, end = 6.dp)
                    .size(16.dp)
            )
        }

        if (!compact && isPdfNotebook) {
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Text(
                    text = "PDF",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
