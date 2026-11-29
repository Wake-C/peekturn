package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.peekturn.reader.R
import app.peekturn.reader.ui.PeekturnIcons

@Composable
internal fun VideoEntryMenu(
    title: String,
    onOpenSource: () -> Unit,
    description: String = stringResource(R.string.video_ui_video_options, title),
    secondaryTitle: String? = null,
    actions: @Composable (dismiss: () -> Unit) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    var showingTitle by rememberSaveable(title) { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
            Icon(PeekturnIcons.More, description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.video_ui_full_title)) }, onClick = {
                expanded = false
                showingTitle = true
            })
            DropdownMenuItem(text = { Text(stringResource(R.string.video_ui_open_youtube)) }, onClick = {
                expanded = false
                onOpenSource()
            })
            actions { expanded = false }
        }
    }
    if (showingTitle) VideoTitleDialog(title, secondaryTitle, onDismiss = { showingTitle = false })
}

@Composable
internal fun VideoTitleDialog(title: String, secondaryTitle: String? = null, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (LocalWindowInfo.current.containerDpSize.width <= 360.dp) Modifier.padding(horizontal = 12.dp) else Modifier,
        title = { Text(stringResource(R.string.video_ui_full_title)) },
        text = {
            SelectionContainer {
                Text(listOfNotNull(title, secondaryTitle).joinToString("\n\n"),
                    Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                    style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.shell_close)) } },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface
    )
}
