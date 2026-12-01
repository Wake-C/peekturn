package app.peekturn.reader.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.narration.NarrationState
import java.math.BigDecimal
import java.math.RoundingMode

internal val narrationSpeeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

internal fun narrationSpeedLabel(speed: Float): String =
    BigDecimal(speed.toDouble()).setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString()

/**
 * The transport card overlays the reading menu without changing the publication viewport.
 * Every control keeps an independent touch target
 * so the book around the card receives its original taps and swipes.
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
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                NarrationSpeedMenu(state.speed, onSpeed)
                IconButton(onClick = onStop, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Close,
                        contentDescription = stringResource(R.string.reader_narration_stop),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            // Engine/source notices and reserve/cache counters remain in Settings/diagnostics,
            // not on the reading surface. Preparation status above and real failures below stay.
            if (state.error != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    Row(
                        Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            state.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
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
                Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Previous,
                        contentDescription = stringResource(R.string.reader_narration_previous),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(52.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    IconButton(onClick = onPlayPause, modifier = Modifier.size(52.dp)) {
                        Icon(
                            if (state.playing) PeekturnIcons.Pause else PeekturnIcons.Play,
                            contentDescription = stringResource(
                                if (state.playing) R.string.reader_narration_pause
                                else R.string.reader_narration_play
                            ),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Next,
                        contentDescription = stringResource(R.string.reader_narration_next),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onNextParagraph, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.NextParagraph,
                        contentDescription = stringResource(R.string.reader_narration_next_paragraph),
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
    val speedLabel = stringResource(R.string.reader_narration_speed_value, narrationSpeedLabel(speed))
    val description = "${stringResource(R.string.reader_narration_speed)}, $speedLabel"
    Box {
        TextButton(onClick = { expanded = true },
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = description }) {
            Text(speedLabel, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            narrationSpeeds.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reader_narration_speed_value, narrationSpeedLabel(option))) },
                    onClick = { expanded = false; onSpeed(option) },
                    modifier = Modifier.semantics { selected = option == speed },
                    trailingIcon = if (option == speed) {
                        { Icon(PeekturnIcons.Check, contentDescription = null) }
                    } else null
                )
            }
        }
    }
}
