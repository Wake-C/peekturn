@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.peekturn.reader.reader

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.ReaderPreferences
import app.peekturn.reader.ui.LiquidGlassCard
import app.peekturn.reader.ui.LiquidGlassIconBadge
import app.peekturn.reader.ui.LiquidGlassPill
import app.peekturn.reader.ui.LocalLiquidGlass
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.ui.SettingsDisclosure
import app.peekturn.reader.ui.ThemeChoices
import app.peekturn.reader.ui.peekturnColorScheme
import org.readium.r2.shared.publication.Link

/** Liquid Glass sheets lift on a 28dp squircle top radius over the reading surface. */
private val readerSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@Composable
private fun GlassSheetDragHandle() {
    Box(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(36.dp, 4.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f), CircleShape)
        )
    }
}

/**
 * Theme previews and named type/layout presets in Liquid Glass, with less-used spacing controls
 * folded behind More / Less. Only Apply commits the draft. The fixed footer stays reachable while
 * the body scrolls; opening or cancelling never rounds an existing custom preference to a preset.
 */
@Composable internal fun ReaderTypographySheet(
    settings: AppSettings,
    onApply: (ReaderPreferences, String) -> Unit,
    onDismiss: () -> Unit,
    saving: Boolean = false,
    saveError: String? = null,
    previewText: String = ""
) {
    var draft by remember(settings.reading) { mutableStateOf(settings.reading) }
    var draftTheme by remember(settings.appTheme) { mutableStateOf(settings.appTheme) }
    var more by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = readerFontFor(draft.fontFamily)
    var choosingFont by remember { mutableStateOf(false) }
    val fallbackPreview = stringResource(R.string.reader_preview_sample)
    // Keep the sampled passage stable while settings or a playing video update underneath.
    val sample = remember { previewText.trim().take(500).ifBlank { fallbackPreview } }
    val glass = LocalLiquidGlass.current

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        shape = readerSheetShape,
        containerColor = glass.glassFillStrong,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { GlassSheetDragHandle() }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconBadge(icon = PeekturnIcons.Typography, size = 32.dp, iconSize = 17.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.reader_typography_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                ReaderTypographyPreview(sample, draft, draftTheme)
                Text(stringResource(R.string.reader_typography_theme), style = MaterialTheme.typography.titleSmall)
                ThemeChoices(draftTheme, { draftTheme = it }, Modifier.padding(top = 8.dp, bottom = 14.dp))
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    strong = false,
                    elevation = 1.dp
                ) {
                    SettingsDisclosure(
                        title = stringResource(R.string.reader_typography_font),
                        summary = readerFontLabel(selected),
                        icon = PeekturnIcons.Typography
                    ) {
                        choosingFont = true
                    }
                }
                TypographyPresetRow(stringResource(R.string.reader_typography_size), ReaderTypographyPreset.FONT_SIZE, draft) { draft = it }
                TypographyPresetRow(stringResource(R.string.reader_typography_line_height), ReaderTypographyPreset.LINE_HEIGHT, draft) { draft = it }
                TypographyPresetRow(stringResource(R.string.reader_typography_side_margins), ReaderTypographyPreset.SIDE_MARGINS, draft) { draft = it }
                TextButton(
                    onClick = { more = !more },
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp).heightIn(min = 48.dp)
                ) {
                    Text(stringResource(if (more) R.string.reader_typography_less else R.string.reader_typography_more))
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (more) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (more) {
                    TypographyPresetRow(stringResource(R.string.reader_typography_paragraph_spacing), ReaderTypographyPreset.PARAGRAPH_SPACING, draft) { draft = it }
                    TypographyPresetRow(stringResource(R.string.reader_typography_letter_spacing), ReaderTypographyPreset.LETTER_SPACING, draft) { draft = it }
                    TypographyPresetRow(stringResource(R.string.reader_typography_vertical_padding), ReaderTypographyPreset.VERTICAL_PADDING, draft) { draft = it }
                    Spacer(Modifier.height(8.dp))
                }
            }
            HorizontalDivider(color = glass.specularBottomRim)
            if (saveError != null) {
                Text(
                    saveError,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, enabled = !saving, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.reader_typography_cancel))
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onApply(draft, draftTheme) },
                    enabled = !saving,
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.reader_typography_apply))
                }
            }
        }
    }
    if (choosingFont) {
        AlertDialog(
            onDismissRequest = { choosingFont = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = glass.glassFillStrong,
            title = { Text(stringResource(R.string.reader_typography_font)) },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).selectableGroup()) {
                    ReaderFonts.all.forEachIndexed { index, font ->
                        FontChoice(font, selected.id == font.id, Modifier.fillMaxWidth()) {
                            draft = draft.copy(fontFamily = font.id)
                            choosingFont = false
                        }
                        if (index < ReaderFonts.all.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosingFont = false }) {
                    Text(stringResource(R.string.reader_typography_cancel))
                }
            }
        )
    }
}

/** A native sample of the saved type preferences; EPUB layout remains Readium-owned. */
@Composable
internal fun ReaderTypographyPreview(text: String, preferences: ReaderPreferences, theme: String) {
    val scheme = peekturnColorScheme(theme)
    val glass = LocalLiquidGlass.current
    val fontFamily = rememberReaderFontFamily(preferences.fontFamily)
    val density = LocalDensity.current
    val previewShape = RoundedCornerShape(18.dp)
    Text(
        stringResource(R.string.reader_preview_title),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
    Surface(
        color = scheme.background,
        contentColor = scheme.onBackground,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(glass.specularTopRim, glass.specularBottomRim))
        ),
        shape = previewShape,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 220.dp)
    ) {
        BoxWithConstraints {
            val metrics = readerTextMetrics(preferences, maxWidth.value)
            val paragraphGap = with(density) { metrics.paragraphGapSp.sp.toDp() }
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.sidePaddingDp.dp)
                    .padding(top = metrics.topPaddingDp.dp, bottom = metrics.bottomPaddingDp.dp),
                verticalArrangement = Arrangement.spacedBy(paragraphGap)
            ) {
                text.split(Regex("\\n\\s*\\n")).forEachIndexed { index, paragraph ->
                    Text(
                        paragraph,
                        fontFamily = fontFamily,
                        fontSize = metrics.fontSizeSp.sp,
                        lineHeight = metrics.lineHeightSp.sp,
                        letterSpacing = metrics.letterSpacingEm.em,
                        color = scheme.onBackground,
                        modifier = Modifier.fillMaxWidth().testTag("reader-preview-paragraph-$index")
                    )
                }
            }
        }
    }
    Text(
        stringResource(R.string.reader_preview_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
    )
}

@Composable private fun FontChoice(
    font: ReaderFont,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val previewFamily = rememberReaderFontFamily(font.id)
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .heightIn(min = 60.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Aa",
            fontFamily = previewFamily,
            style = MaterialTheme.typography.titleLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(42.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            readerFontLabel(font),
            fontFamily = previewFamily,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable private fun readerFontLabel(font: ReaderFont): String =
    if (font.id == "system") stringResource(R.string.reader_typography_system_font) else font.familyName

@Composable internal fun TypographyPresetRow(
    title: String,
    preset: ReaderTypographyPreset,
    preferences: ReaderPreferences,
    onChange: (ReaderPreferences) -> Unit
) {
    val selected = preset.selected(preferences)
    val labels = if (preset == ReaderTypographyPreset.FONT_SIZE) listOf(
        R.string.reader_size_small,
        R.string.reader_size_medium,
        R.string.reader_size_large,
        R.string.reader_size_extra_large
    ) else listOf(
        R.string.reader_preset_small,
        R.string.reader_preset_medium,
        R.string.reader_preset_large
    )
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (selected == null) {
                Text(
                    stringResource(R.string.reader_typography_custom),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .selectableGroup()
                .semantics { contentDescription = title },
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val active = selected == index
                LiquidGlassPill(
                    selected = active,
                    strong = false,
                    elevation = if (active) 3.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = active,
                            role = Role.RadioButton,
                            onClick = { onChange(preset.apply(preferences, index)) }
                        )
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(label),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * The contents panel in Liquid Glass. Its header owns whole-book search, and rows use the
 * publication's own TOC titles and hierarchy with a translucent glass pill highlight for the
 * active chapter.
 */
@Composable internal fun ReaderContentsSheet(
    chapters: List<Pair<Int, Link>>,
    currentChapter: String,
    onOpen: (Link) -> Unit,
    onSearch: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = readerSheetShape,
        containerColor = glass.glassFillStrong,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { GlassSheetDragHandle() }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp, top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconBadge(icon = PeekturnIcons.Contents, size = 32.dp, iconSize = 17.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.reader_contents_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSearch, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Search,
                        contentDescription = stringResource(R.string.reader_contents_search),
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Close,
                        contentDescription = stringResource(R.string.reader_close),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = glass.specularBottomRim)
            if (chapters.isEmpty()) {
                Text(
                    stringResource(R.string.reader_contents_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 480.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(chapters) { index, (depth, link) ->
                        val title = link.title ?: stringResource(R.string.reader_chapter_untitled)
                        val current = title.equals(currentChapter.trim(), ignoreCase = true)
                        val rowShape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .then(
                                    if (current) {
                                        Modifier.background(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                                            rowShape
                                        )
                                    } else Modifier
                                )
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = title,
                                    onClick = { onOpen(link) }
                                )
                                .padding(
                                    start = (12 + depth.coerceAtMost(5) * 12).dp,
                                    end = 14.dp,
                                    top = 13.dp,
                                    bottom = 13.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (current) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (current) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    PeekturnIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (index < chapters.lastIndex && !current) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Reading behaviour toggles in grouped Liquid Glass cards. Each switch mutates only its own field. */
@Composable internal fun ReaderOptionsSheet(
    options: ReaderOptions,
    onChange: (ReaderOption, Boolean) -> Unit,
    cacheBytes: Long,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = readerSheetShape,
        containerColor = glass.glassFillStrong,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { GlassSheetDragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconBadge(icon = PeekturnIcons.Settings, size = 32.dp, iconSize = 17.dp)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.reader_options_title), style = MaterialTheme.typography.titleLarge)
            }
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                strong = false,
                elevation = 1.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
                    OptionSwitch(
                        title = stringResource(R.string.reader_options_immersive),
                        detail = stringResource(R.string.reader_options_immersive_detail),
                        checked = options.immersive
                    ) { onChange(ReaderOption.IMMERSIVE, it) }
                    OptionSwitch(
                        title = stringResource(R.string.reader_options_scroll),
                        detail = stringResource(R.string.reader_options_scroll_detail),
                        checked = options.scroll
                    ) { onChange(ReaderOption.SCROLL, it) }
                    OptionSwitch(
                        title = stringResource(R.string.reader_options_quick_explain),
                        detail = stringResource(R.string.reader_options_quick_explain_detail),
                        checked = options.quickExplain
                    ) { onChange(ReaderOption.QUICK_EXPLAIN, it) }
                    OptionSwitch(
                        title = stringResource(R.string.reader_options_auto_pronounce),
                        detail = stringResource(R.string.reader_options_auto_pronounce_detail),
                        checked = options.autoPronounce
                    ) { onChange(ReaderOption.AUTO_PRONOUNCE, it) }
                    OptionSwitch(
                        title = stringResource(R.string.reader_options_volume_keys),
                        detail = stringResource(R.string.reader_options_volume_keys_detail),
                        checked = options.volumeKeysNarration,
                        divider = false
                    ) { onChange(ReaderOption.VOLUME_KEYS_NARRATION, it) }
                }
            }

            Spacer(Modifier.height(14.dp))
            LiquidGlassCard(
                shape = RoundedCornerShape(18.dp),
                strong = false,
                elevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconBadge(icon = PeekturnIcons.Storage, size = 32.dp, iconSize = 17.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            stringResource(R.string.reader_options_narration_cache),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            stringResource(
                                R.string.reader_options_narration_cache_size,
                                Formatter.formatShortFileSize(LocalContext.current, cacheBytes)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onClearCache,
                        enabled = cacheBytes > 0,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.reader_options_narration_clear))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.reader_options_narration_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.reader_options_done))
                }
            }
        }
    }
}

@Composable private fun OptionSwitch(
    title: String,
    detail: String,
    checked: Boolean,
    divider: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
                .padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 16.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
        if (divider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}
