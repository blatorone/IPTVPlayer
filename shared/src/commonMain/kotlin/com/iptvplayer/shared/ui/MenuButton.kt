package com.iptvplayer.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton as MaterialTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// The menu buttons of StreamWatch (top bar, categories, lists), shared by Android and iOS.
// Moved unchanged from MainActivity.kt / CatalogDialogs.kt.

/** Draws a channel or category logo from its address; each platform provides its image loader. */
val LocalChannelLogo = staticCompositionLocalOf<@Composable (String?, Modifier) -> Unit> { { _, _ -> } }

@Composable
fun MenuButton(
    label: String,
    modifier: Modifier,
    selected: Boolean = false,
    logo: String? = null,
    count: Int? = null,
    /** Small marker at the top right of the label (e.g. an update at "Einstellungen"). */
    badge: Int? = null,
    hiddenIndicator: Boolean = false,
    leadingIcon: Painter? = null,
    providerMark: String? = null,
    providerIcon: Painter? = null,
    providerMarkOnly: Boolean = false,
    iconOnly: Boolean = false,
    /** Selection shown in the accent colour (symbol, or the text without symbol) instead of a stripe. */
    tintSelection: Boolean = false,
    enabled: Boolean = true,
    onFocused: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val highlighted = focused || hovered
    val colors = MaterialTheme.colorScheme
    // Same look as the settings rows: the focused entry gets a brighter surface and an accent
    // border; the selected one is written in the accent colour (symbol and text).
    val container = when {
        enabled && highlighted -> colors.surfaceContainerHighest
        // The selected entry (e.g. the open category): a light accent tint, the text stays white.
        selected && !tintSelection -> colors.primary.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    Surface(
        modifier = modifier
            .then(if (enabled) Modifier.hoverable(interactions) else Modifier)
            .onFocusChanged {
                if (it.isFocused && !focused) onFocused?.invoke()
                focused = it.isFocused
            }
            .focusProperties { canFocus = enabled || focused }
            // The press and focus effect stays inside the rounded shape (no square corners).
            .clip(RoundedCornerShape(12.dp))
            // Disabled entries ignore clicks but keep their focus (see SettingRow).
            .combinedClickable(
                onClick = { if (enabled) onClick() },
                onLongClick = onLongPress?.let { longPress -> { if (enabled) longPress() } }
            ),
        color = container,
        contentColor = when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            else -> colors.onSurface
        },
        shape = RoundedCornerShape(12.dp),
        border = when {
            enabled && highlighted -> BorderStroke(2.dp, accentBrush())
            else -> null
        }
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LocalChannelLogo.current(logo, Modifier.padding(end = 8.dp))
            providerIcon?.let { icon ->
                Icon(
                    icon, contentDescription = null,
                    modifier = Modifier.padding(end = if (providerMarkOnly) 0.dp else 8.dp).size(24.dp),
                    tint = Color.Unspecified
                )
            }
            providerMark?.let { mark ->
                Surface(
                    color = when (mark) {
                        "N" -> Color(0xFFE50914)
                        "prime video" -> Color(0xFF1689D4)
                        "tv+" -> Color(0xFF30343B)
                        "D+" -> Color(0xFF132A75)
                        "MAX" -> Color(0xFF4A248A)
                        "P+" -> Color(0xFF0756A8)
                        "sky" -> Color(0xFF0072C6)
                        else -> colors.primaryContainer
                    },
                    contentColor = Color.White,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.padding(end = if (providerMarkOnly) 0.dp else 8.dp)
                ) {
                    Text(
                        mark,
                        Modifier.padding(horizontal = if (mark.length > 1) 6.dp else 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            leadingIcon?.let { icon ->
                Icon(
                    icon,
                    contentDescription = label.takeIf { iconOnly },
                    modifier = Modifier.size(20.dp),
                    tint = if (selected) colors.primary else LocalContentColor.current
                )
                if (!iconOnly) Box(Modifier.width(9.dp))
            }
            if (hiddenIndicator) {
                HiddenCategoryIcon()
                Box(Modifier.width(8.dp))
            }
            if ((!iconOnly || leadingIcon == null) && !providerMarkOnly) Text(
                label,
                modifier = if (count == null) Modifier else Modifier.weight(1f),
                // The top bar without symbols marks the text; elsewhere the tint and symbol do it.
                color = if (selected && tintSelection && leadingIcon == null) colors.primary else Color.Unspecified,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count != null) {
                Text(count.toString(), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelSmall)
            }
            if (badge != null) Box(
                Modifier.align(Alignment.Top).padding(start = 4.dp)
                    .background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape).padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(badge.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val highlighted = enabled && (focused || hovered)
    MaterialTextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp).hoverable(interactions, enabled).onFocusChanged { focused = it.isFocused },
        interactionSource = interactions,
        shape = RoundedCornerShape(12.dp),
        border = if (highlighted) BorderStroke(2.dp, accentBrush()) else null,
        // Small cards like the settings rows: brighter with an accent border when focused.
        colors = ButtonDefaults.textButtonColors(
            // One step lighter than the dialog (which has surfaceContainerHigh), lighter still when focused.
            containerColor = if (highlighted) colors.onSurface.copy(alpha = 0.14f).compositeOver(colors.surfaceContainerHighest)
                else colors.surfaceContainerHighest,
            contentColor = colors.onSurface
        ),
        content = content
    )
}

@Composable
fun HiddenCategoryIcon() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(18.dp)) {
        drawOval(
            color = color, topLeft = Offset(size.width * 0.08f, size.height * 0.25f),
            size = Size(size.width * 0.84f, size.height * 0.5f), style = Stroke(1.5.dp.toPx())
        )
        drawCircle(color, radius = size.width * 0.11f)
        drawLine(color, Offset(size.width * 0.15f, size.height * 0.84f),
            Offset(size.width * 0.85f, size.height * 0.16f), strokeWidth = 2.dp.toPx())
    }
}

/** A channel or category logo, drawn by the platform's image loader. */
@Composable
fun ChannelLogo(address: String?, modifier: Modifier = Modifier) = LocalChannelLogo.current(address, modifier)

/** Draws a poster or picture from its address; each platform provides its image loader. */
val LocalPortalImage = staticCompositionLocalOf<@Composable (String?, Modifier, androidx.compose.ui.layout.ContentScale, Int) -> Unit> {
    { _, _, _, _ -> }
}

/** A poster or picture of a portal, drawn by the platform's image loader. */
@Composable
fun PortalImage(
    address: String?,
    modifier: Modifier,
    contentScale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Crop,
    maxPixels: Int = 384
) = LocalPortalImage.current(address, modifier, contentScale, maxPixels)
