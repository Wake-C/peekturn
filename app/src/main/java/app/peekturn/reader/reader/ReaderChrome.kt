@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.peekturn.reader.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.narration.NarrationState
import app.peekturn.reader.ui.LiquidGlassPill
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.ui.isDarkTheme
import app.peekturn.reader.ui.liquidGlassSurface
import app.peekturn.reader.ui.peekturnColorScheme
import kotlin.math.roundToInt

internal fun readerPaper(theme: String) = peekturnColorScheme(theme).background

/**
 * The tint the navigator paints behind selected book text. Readium CSS draws `::selection` from
 * `--RS__selectionBackgroundColor`, whose stock #b4d8fe is the platform blue that fights the warm
 * palette; the theme's own accent at one alpha keeps the highlight inside the palette in every
 * theme while selected text keeps its ink colour.
 */
internal fun readerSelectionBackground(theme: String): String {
    val accent = peekturnColorScheme(theme).primary
    return "rgba(${(accent.red * 255f).roundToInt()}, ${(accent.green * 255f).roundToInt()}, " +
        "${(accent.blue * 255f).roundToInt()}, $SELECTION_ALPHA)"
}

private const val SELECTION_ALPHA = 0.32f

/**
 * Passive labels have no pointer-input modifiers and cannot steal book gestures. They are an
 * overlay, so they never change the publication viewport. Zero corner menu buttons exist here so
 * pure immersive reading remains undisturbed until a center-page tap summons [ReaderChrome].
 *
 * The reader reserves as little as 16dp above the book text for this label, so unlike body text it
 * keeps a fixed on-screen size: scaling it with the system font size would push it onto the first
 * line of the book. Book text itself still scales normally, and the reader keeps a real chapter
 * title visible for large-text readers at the cost of a label that stays 11dp tall.
 */
@Composable internal fun ReaderPosition(
    chapter: String,
    progress: String,
    theme: String,
    stableInsets: WindowInsets
) {
    val scheme = peekturnColorScheme(theme)
    val ink = scheme.onBackground
    val labelInk = ink.copy(alpha = if (isDarkTheme(theme)) 0.62f else 0.72f)
    val labelSize = with(LocalDensity.current) { 11.dp.toSp() }
    val labelStyle = TextStyle(
        fontSize = labelSize,
        lineHeight = labelSize * 1.25f,
        letterSpacing = 0.6.sp
    )
    val progressStyle = labelStyle.copy(
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
    Box(Modifier.fillMaxSize().windowInsetsPadding(stableInsets)) {
        val title = chapter.trim()
        if (title.isNotEmpty()) {
            Text(
                title,
                color = labelInk,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(0.72f)
                    .padding(start = 20.dp, top = 2.dp)
            )
        }
        val position = progress.trim()
        if (position.isNotEmpty()) {
            Text(
                position,
                color = labelInk,
                style = progressStyle,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.72f)
                    .padding(start = 20.dp, bottom = 6.dp)
            )
        }
    }
}

/**
 * The expanded reading dock and floating narration card overlay a stable publication viewport;
 * they never take or return book space. Summoned only by a center-page tap, the dock keeps the
 * same four entries while narration runs so Read Aloud lights up as an active Liquid Glass state.
 */
@Composable internal fun ReaderChrome(
    theme: String,
    immersive: Boolean,
    narration: NarrationState?,
    onContents: () -> Unit,
    onTypography: () -> Unit,
    onOptions: () -> Unit,
    onReadAloud: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onNextParagraph: () -> Unit,
    onSpeed: (Float) -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val systemInsets = WindowInsets.displayCutout.union(
        if (immersive) WindowInsets(0, 0, 0, 0) else WindowInsets.systemBarsIgnoringVisibility
    )
    Box(modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            if (narration != null) {
                ReaderNarrationCard(
                    state = narration,
                    onPlayPause = onPlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onNextParagraph = onNextParagraph,
                    onSpeed = onSpeed,
                    onStop = onStop,
                    onRetry = onRetry,
                    modifier = Modifier
                        .windowInsetsPadding(systemInsets.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            ReaderMenuBar(
                theme = theme,
                navigationInset = systemInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                narrationActive = narration != null,
                onContents = onContents,
                onTypography = onTypography,
                onOptions = onOptions,
                onReadAloud = onReadAloud
            )
        }
    }
}

/**
 * A collapsed narration session leaves only three transport buttons (`Previous`, `Play/Pause`,
 * `Next`) inside a compact translucent Liquid Glass pill in the footer band. It is centred against
 * the whole screen and consumes only its own button taps, leaving the rest of the page open to
 * Readium's gestures.
 */
@Composable internal fun ReaderCompactNarration(
    theme: String,
    immersive: Boolean,
    state: NarrationState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val scheme = peekturnColorScheme(theme)
    val insets = WindowInsets.displayCutout.union(
        if (immersive) WindowInsets(0, 0, 0, 0) else WindowInsets.systemBarsIgnoringVisibility
    ).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
    Box(Modifier.fillMaxSize().windowInsetsPadding(insets), contentAlignment = Alignment.BottomCenter) {
        LiquidGlassPill(
            modifier = Modifier.padding(bottom = 6.dp),
            strong = true,
            elevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CompactTransportButton(
                    icon = PeekturnIcons.Previous,
                    contentDescription = stringResource(R.string.reader_narration_previous),
                    tint = scheme.onSurface,
                    onClick = onPrevious
                )
                CompactTransportButton(
                    icon = if (state.playing) PeekturnIcons.Pause else PeekturnIcons.Play,
                    contentDescription = stringResource(
                        if (state.playing) R.string.reader_narration_pause else R.string.reader_narration_play
                    ),
                    tint = scheme.primary,
                    onClick = onPlayPause
                )
                CompactTransportButton(
                    icon = PeekturnIcons.Next,
                    contentDescription = stringResource(R.string.reader_narration_next),
                    tint = scheme.onSurface,
                    onClick = onNext
                )
            }
        }
    }
}

@Composable private fun CompactTransportButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable private fun ReaderMenuBar(
    theme: String,
    navigationInset: WindowInsets,
    narrationActive: Boolean,
    onContents: () -> Unit,
    onTypography: () -> Unit,
    onOptions: () -> Unit,
    onReadAloud: () -> Unit
) {
    val scheme = peekturnColorScheme(theme)
    val dockShape = RoundedCornerShape(26.dp)
    Surface(
        color = Color.Transparent,
        contentColor = scheme.onSurface,
        shape = dockShape,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(navigationInset)
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 12.dp)
            .liquidGlassSurface(dockShape, modal = true, elevation = 6.dp)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp).heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            readerToolbarEntries.forEach { entry ->
                val label = stringResource(entry.labelRes)
                val active = entry == ReaderToolbarEntry.READ_ALOUD && narrationActive
                ReaderToolbarAction(
                    entry = entry,
                    label = label,
                    scheme = scheme,
                    active = active,
                    modifier = Modifier.weight(1f),
                    onClick = when (entry) {
                        ReaderToolbarEntry.CONTENTS -> onContents
                        ReaderToolbarEntry.TYPOGRAPHY -> onTypography
                        ReaderToolbarEntry.OPTIONS -> onOptions
                        ReaderToolbarEntry.READ_ALOUD -> onReadAloud
                    }
                )
            }
        }
    }
}

@Composable private fun ReaderToolbarAction(
    entry: ReaderToolbarEntry,
    label: String,
    scheme: ColorScheme,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val icon = when (entry) {
        ReaderToolbarEntry.CONTENTS -> PeekturnIcons.Contents
        ReaderToolbarEntry.TYPOGRAPHY -> PeekturnIcons.Typography
        ReaderToolbarEntry.OPTIONS -> PeekturnIcons.Settings
        ReaderToolbarEntry.READ_ALOUD -> PeekturnIcons.Speaker
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(6.dp))
        if (active) {
            LiquidGlassPill(
                modifier = Modifier.size(48.dp, 30.dp),
                selected = true,
                elevation = 3.dp
            ) {
                Icon(icon, null, tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
            }
        } else {
            Box(
                Modifier.size(48.dp, 30.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = scheme.onSurface, modifier = Modifier.size(21.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (active) scheme.primary else scheme.onSurface,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.2.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
            ),
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(7.dp))
    }
}
