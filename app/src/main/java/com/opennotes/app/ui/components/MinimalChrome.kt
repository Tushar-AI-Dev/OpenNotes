package com.opennotes.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.opennotes.app.ui.theme.parseHexColor

val HairlineWidth: Dp = 0.75.dp

/**
 * Calm frosted pill surface used for floating docks, page indicators, and corner chips.
 */
@Composable
fun FloatingPill(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    shadowElevation: Dp = 4.dp,
    tonalElevation: Dp = 2.dp,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    contentPadding: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = BorderStroke(HairlineWidth, borderColor)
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
    val bg = when {
        selected -> selectedContainerColor
        else -> Color.Transparent
    }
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
    val checkColor = if (color.luminance() > 0.62f) Color(0xFF1C1C1F) else Color.White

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
 * Refined stationery book cover artwork supporting all 7 [CoverStyle]s.
 */
@Composable
fun StationeryCoverArtwork(
    title: String,
    coverColorHex: String,
    coverStyle: CoverStyle,
    isPdfNotebook: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val baseColor = parseHexColor(coverColorHex, BrandBlue)
    val darkerColor = Color(
        red = (baseColor.red * 0.78f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.78f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.78f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val lighterColor = Color(
        red = (baseColor.red + (1f - baseColor.red) * 0.2f).coerceIn(0f, 1f),
        green = (baseColor.green + (1f - baseColor.green) * 0.2f).coerceIn(0f, 1f),
        blue = (baseColor.blue + (1f - baseColor.blue) * 0.2f).coerceIn(0f, 1f),
        alpha = 1f
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            when (coverStyle) {
                CoverStyle.SOLID -> {
                    drawRect(color = baseColor)
                }

                CoverStyle.LINED_STRIPE -> {
                    drawRect(color = baseColor)
                    val bandY = h * 0.58f
                    drawRect(
                        color = Color.White.copy(alpha = 0.16f),
                        topLeft = Offset(0f, bandY),
                        size = Size(w, h * 0.08f)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.78f),
                        topLeft = Offset(0f, bandY + h * 0.08f),
                        size = Size(w, (h * 0.015f).coerceAtLeast(1.5f))
                    )
                    var y = h * 0.76f
                    while (y < h * 0.92f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(w * 0.16f, y),
                            end = Offset(w * 0.86f, y),
                            strokeWidth = 1f
                        )
                        y += h * 0.055f
                    }
                }

                CoverStyle.GRID_COVER -> {
                    drawRect(color = baseColor)
                    val step = (w / 7.5f).coerceAtLeast(8f)
                    var gx = step
                    while (gx < w) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, h),
                            strokeWidth = 0.9f
                        )
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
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
                        color = Color.White.copy(alpha = 0.1f),
                        radius = w * 0.44f,
                        center = Offset(w * 0.9f, h * 0.18f)
                    )
                }

                CoverStyle.MINIMAL_BADGE -> {
                    drawRect(color = baseColor)
                    drawRoundRect(
                        color = Color(0xFFFAF8F3),
                        topLeft = Offset(w * 0.17f, h * 0.24f),
                        size = Size(w * 0.7f, h * 0.34f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawLine(
                        color = baseColor.copy(alpha = 0.45f),
                        start = Offset(w * 0.24f, h * 0.51f),
                        end = Offset(w * 0.54f, h * 0.51f),
                        strokeWidth = 2f
                    )
                }

                CoverStyle.ARCHIVAL -> {
                    // Warm cloth spine + crisp archival paper label band
                    drawRect(color = baseColor)
                    drawRect(
                        color = Color(0xFFFAF8F3),
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = Size(w * 0.76f, h * 0.72f)
                    )
                    drawRect(
                        color = baseColor.copy(alpha = 0.14f),
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = Size(w * 0.76f, h * 0.72f),
                        style = Stroke(width = 1.5f)
                    )
                    drawLine(
                        color = baseColor.copy(alpha = 0.7f),
                        start = Offset(w * 0.22f, h * 0.68f),
                        end = Offset(w * 0.82f, h * 0.68f),
                        strokeWidth = 1.2f
                    )
                    drawLine(
                        color = baseColor.copy(alpha = 0.3f),
                        start = Offset(w * 0.22f, h * 0.74f),
                        end = Offset(w * 0.6f, h * 0.74f),
                        strokeWidth = 1.2f
                    )
                }

                CoverStyle.MONO_FRAME -> {
                    // Minimal matte cover with crisp inset rectangular hairline frame
                    drawRect(color = darkerColor)
                    drawRect(
                        color = baseColor,
                        topLeft = Offset(w * 0.08f, 0f),
                        size = Size(w * 0.92f, h)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(w * 0.17f, h * 0.11f),
                        size = Size(w * 0.72f, h * 0.78f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 1.4f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.32f),
                        start = Offset(w * 0.25f, h * 0.76f),
                        end = Offset(w * 0.45f, h * 0.76f),
                        strokeWidth = 1.4f
                    )
                }
            }

            // Subtle book spine crease on the left
            val spineW = (w * 0.075f).coerceAtLeast(4f)
            drawRect(
                color = Color.Black.copy(alpha = 0.18f),
                topLeft = Offset(0f, 0f),
                size = Size(spineW, h)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(spineW, 0f),
                end = Offset(spineW, h),
                strokeWidth = 1.2f
            )
        }

        if (!compact && title.isNotBlank()) {
            val isLightBg = coverStyle == CoverStyle.MINIMAL_BADGE || coverStyle == CoverStyle.ARCHIVAL
            val textColor = if (isLightBg) Color(0xFF1C1C1F) else Color(0xFFF9F8F5)
            val alignment = when (coverStyle) {
                CoverStyle.MINIMAL_BADGE -> Alignment.Center
                CoverStyle.ARCHIVAL -> Alignment.TopStart
                else -> Alignment.TopStart
            }
            val topPad = when (coverStyle) {
                CoverStyle.ARCHIVAL -> 34.dp
                CoverStyle.MINIMAL_BADGE -> 0.dp
                else -> 34.dp
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 12.dp, top = topPad, bottom = 14.dp),
                contentAlignment = alignment
            ) {
                Text(
                    text = title,
                    color = textColor,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 19.sp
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
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
