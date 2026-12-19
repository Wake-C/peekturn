package app.peekturn.reader.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.peekturn.reader.R

/** A setting gets the whole text column, never a narrow chip competing with two other languages. */
@Composable
internal fun SettingsDisclosure(
    title: String,
    summary: String,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            // Grouped rows carry their own gutter; standalone callers already pad the page.
            .padding(horizontal = if (icon != null) 14.dp else 0.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            LiquidGlassIconBadge(icon = icon)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                PeekturnIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
internal fun SettingsStatusPill(active: Boolean, label: String) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (active) colors.primary else glass.glassFillSubtle, CircleShape)
            .border(
                1.dp,
                if (active) colors.primary else glass.specularBottomRim,
                CircleShape
            )
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active) colors.onPrimary else colors.onSurfaceVariant
        )
    }
}

@Composable
internal fun AppearancePreference(
    selected: String,
    expandedInitially: Boolean = false,
    onSelect: (String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(expandedInitially) }
    val preview = peekturnColorScheme(selected)
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .heightIn(min = 64.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassIconBadge(icon = PeekturnIcons.Appearance)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(themeLabelRes(selected)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(preview.background, CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                if (expanded) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
        if (expanded) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(LocalLiquidGlass.current.glassFillSubtle)
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp)
            ) {
                ThemeChoices(
                    selected = selected,
                    onSelect = onSelect
                )
            }
        }
    }
}

@Composable
internal fun LanguagePreference(selected: String, onSelect: (String) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    val choices = listOf(
        "system" to R.string.settings_language_follow,
        "en" to R.string.settings_language_en,
        "zh" to R.string.settings_language_zh
    )
    SettingsDisclosure(
        stringResource(R.string.settings_language),
        stringResource(choices.firstOrNull { it.first == selected }?.second ?: R.string.settings_language_follow),
        icon = PeekturnIcons.Language
    ) {
        choosing = true
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            shape = MaterialTheme.shapes.large,
            containerColor = LocalLiquidGlass.current.glassFillStrong,
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(Modifier.fillMaxWidth().selectableGroup()) {
                    choices.forEachIndexed { index, (value, label) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected == value,
                                    role = Role.RadioButton,
                                    onClick = { choosing = false; onSelect(value) }
                                )
                                .heightIn(min = 56.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                            RadioButton(selected == value, onClick = null)
                        }
                        if (index < choices.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosing = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        )
    }
}

@Composable
internal fun ProfilePreference(
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .selectable(selected, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = 64.dp)
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected, onClick = null)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Box(Modifier.padding(end = 4.dp)) {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp)) {
                Icon(
                    PeekturnIcons.More,
                    contentDescription = stringResource(R.string.settings_edit_profile, title),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_edit_profile, title)) },
                    onClick = { menu = false; onEdit() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_delete)) },
                    onClick = { menu = false; onDelete() }
                )
            }
        }
    }
}
