package app.peekturn.reader.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.narration.NarrationState
import app.peekturn.reader.ui.LiquidGlassIconBadge
import app.peekturn.reader.ui.LiquidGlassPill
import app.peekturn.reader.ui.LocalLiquidGlass
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.ui.liquidGlassSurface
import java.math.BigDecimal
import java.math.RoundingMode

internal val narrationSpeeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

internal fun narrationSpeedLabel(speed: Float): String =
    BigDecimal(speed.toDouble()).setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString()

/**
 * The translucent Liquid Glass transport card overlays the reading dock without changing the
 * publication viewport. Every control keeps an independent >= 48dp touch target so the book around
 * the card receives its original taps and swipes.
 */
@Composable
internal fun ReaderNarrationCard(
    state: NarrationState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onNextParagraph: () -> Unit,
    onSpeed: (Float) -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    val colors = MaterialTheme.colorScheme
    Surface(
        color = Color.Transparent,
        contentColor = colors.onSurface,
        shape = cardShape,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(cardShape, strong = true, elevation = 6.dp)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconBadge(
                    icon = PeekturnIcons.Audio,
                    size = 28.dp,
                    iconSize = 15.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(
                        when {
                            state.buffering -> R.string.reader_narration_status_preparing
                            state.playing -> R.string.reader_narration_status_playing
                            else -> R.string.reader_narration_status_paused
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp
                    ),
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                NarrationSpeedMenu(state.speed, onSpeed)
                IconButton(onClick = onStop, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Close,
                        contentDescription = stringResource(R.string.reader_narration_stop),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            // Engine/source notices and reserve/cache counters remain in Settings/diagnostics,
            // not on the reading surface. Preparation status above and real failures below stay.
            if (state.error != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    Row(
                        Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            state.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(vertical = 8.dp)
                        )
                        TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.reader_narration_retry))
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Previous,
                        contentDescription = stringResource(R.string.reader_narration_previous),
                        tint = colors.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    LiquidGlassPill(
                        modifier = Modifier.size(52.dp),
                        selected = true,
                        elevation = 4.dp
                    ) {}
                    IconButton(onClick = onPlayPause, modifier = Modifier.size(52.dp)) {
                        Icon(
                            if (state.playing) PeekturnIcons.Pause else PeekturnIcons.Play,
                            contentDescription = stringResource(
                                if (state.playing) R.string.reader_narration_pause
                                else R.string.reader_narration_play
                            ),
                            tint = colors.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Next,
                        contentDescription = stringResource(R.string.reader_narration_next),
                        tint = colors.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onNextParagraph, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.NextParagraph,
                        contentDescription = stringResource(R.string.reader_narration_next_paragraph),
                        tint = colors.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NarrationSpeedMenu(speed: Float, onSpeed: (Float) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val glass = LocalLiquidGlass.current
    val speedLabel = stringResource(R.string.reader_narration_speed_value, narrationSpeedLabel(speed))
    val description = "${stringResource(R.string.reader_narration_speed)}, $speedLabel"
    Box {
        TextButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = description }
        ) {
            Box(
                Modifier
                    .background(glass.glassFillSubtle, CircleShape)
                    .border(BorderStroke(1.dp, glass.specularBottomRim), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    speedLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = glass.glassFillStrong
        ) {
            narrationSpeeds.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reader_narration_speed_value, narrationSpeedLabel(option))) },
                    onClick = { expanded = false; onSpeed(option) },
                    modifier = Modifier.semantics { selected = option == speed },
                    trailingIcon = if (option == speed) {
                        {
                            Icon(
                                PeekturnIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null
                )
            }
        }
    }
}
