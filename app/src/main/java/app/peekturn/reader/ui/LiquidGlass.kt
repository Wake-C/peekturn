package app.peekturn.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient radial light field behind translucent Liquid Glass shelves, statistics and settings.
 * Reading pages remain calm uniform paper stocks without ambient orbs.
 */
@Composable
internal fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                val radiusPrimary = size.minDimension * 0.72f
                val radiusSecondary = size.minDimension * 0.68f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.ambientPrimary, Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = radiusPrimary.coerceAtLeast(1f)
                    ),
                    radius = radiusPrimary,
                    center = Offset(size.width * 0.16f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.ambientSecondary, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.24f),
                        radius = radiusSecondary.coerceAtLeast(1f)
                    ),
                    radius = radiusSecondary,
                    center = Offset(size.width * 0.88f, size.height * 0.24f)
                )
                val radiusLower = size.minDimension * 0.64f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.ambientPrimary.copy(alpha = glass.ambientPrimary.alpha * 0.68f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.86f),
                        radius = radiusLower.coerceAtLeast(1f)
                    ),
                    radius = radiusLower,
                    center = Offset(size.width * 0.18f, size.height * 0.86f)
                )
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

/**
 * Applies iOS / macOS 27 Liquid Glass optical fill, 135-degree specular sheen, and directional
 * refractive rim border to any Compose container.
 */
@Composable
internal fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    strong: Boolean = false,
    modal: Boolean = false,
    elevation: Dp = 6.dp
): Modifier {
    val glass = LocalLiquidGlass.current
    val modalBacking = if (modal) MaterialTheme.colorScheme.surface.copy(alpha = 0.96f) else Color.Transparent
    val baseFill = if (strong || modal) glass.glassFillStrong else glass.glassFill
    val rimBrush = Brush.linearGradient(
        colors = listOf(glass.specularTopRim, glass.specularBottomRim)
    )
    val sheenBrush = Brush.linearGradient(
        colors = listOf(glass.sheenStart, Color.Transparent, glass.sheenEnd)
    )
    return this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = glass.dropShadowColor,
                    spotColor = glass.dropShadowColor
                )
            } else Modifier
        )
        .clip(shape)
        .then(if (modal) Modifier.background(modalBacking, shape) else Modifier)
        .background(baseFill, shape)
        .background(sheenBrush, shape)
        .border(BorderStroke(1.dp, rimBrush), shape)
}

@Composable
internal fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    strong: Boolean = false,
    modal: Boolean = false,
    elevation: Dp = 4.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.liquidGlassSurface(shape = shape, strong = strong, modal = modal, elevation = elevation),
        contentAlignment = contentAlignment
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

@Composable
internal fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    strong: Boolean = false,
    elevation: Dp = 3.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    if (selected) {
        val accentRim = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.48f), colors.primary)
        )
        Box(
            modifier = modifier
                .shadow(elevation, CircleShape, ambientColor = glass.dropShadowColor, spotColor = glass.dropShadowColor)
                .clip(CircleShape)
                .background(colors.primary, CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)),
                    CircleShape
                )
                .border(BorderStroke(1.dp, accentRim), CircleShape),
            contentAlignment = contentAlignment,
            content = content
        )
    } else {
        Box(
            modifier = modifier.liquidGlassSurface(shape = CircleShape, strong = strong, elevation = elevation),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

/**
 * Squircle glass medallion used behind redrawn duotone icons in disclosure rows and sheets.
 */
@Composable
internal fun LiquidGlassIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f), shape)
            .background(
                Brush.linearGradient(listOf(glass.sheenStart, Color.Transparent)),
                shape
            )
            .border(
                BorderStroke(
                    0.75.dp,
                    Brush.linearGradient(
                        listOf(
                            glass.specularTopRim.copy(alpha = glass.specularTopRim.alpha * 0.85f),
                            glass.specularBottomRim.copy(alpha = glass.specularBottomRim.alpha * 0.55f)
                        )
                    )
                ),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = tint)
    }
}
