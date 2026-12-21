package app.peekturn.reader.learning

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.peekturn.reader.R
import app.peekturn.reader.data.OfflineDictionary
import app.peekturn.reader.model.*
import app.peekturn.reader.reader.rememberReaderFontFamily
import app.peekturn.reader.speech.PronunciationPlayer
import app.peekturn.reader.speech.SpeechReport
import app.peekturn.reader.speech.SpeechState
import app.peekturn.reader.ui.LiquidGlassPill
import app.peekturn.reader.ui.LocalLiquidGlass
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.ui.isDarkTheme
import app.peekturn.reader.ui.liquidGlassSurface
import kotlinx.coroutines.CancellationException

/**
 * Where the answer layer sits. [Bottom] is the reader's docked sheet above the text edge; [Center]
 * is a screen-centered overlay for video, independent of the video and caption containers.
 */
enum class LearningPopupPlacement { Bottom, Center }

/** Text determines height. Compact rows plus the card gap keep 48dp speech hit targets apart. */
@Composable
internal fun ExplanationExampleRow(
    example: ExplanationExample,
    language: ExplanationLanguage,
    playing: Boolean,
    tight: Boolean = false,
    onSpeech: () -> Unit
) {
    val lines = example.displayLines(language)
    val translated = lines.size > 1
    var singleLine by remember(example.text, language) { mutableStateOf(false) }
    val centerShortLine = !translated && singleLine
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = if (centerShortLine) Alignment.CenterVertically else Alignment.Top
    ) {
        Column(
            Modifier
                .weight(1f)
                .then(if (tight) Modifier.padding(vertical = 2.dp) else Modifier),
            verticalArrangement = Arrangement.spacedBy(if (tight) 1.dp else 2.dp)
        ) {
            lines.forEachIndexed { index, line ->
                Text(
                    line,
                    fontSize = if (tight) {
                        if (index == 0) 13.sp else 12.sp
                    } else {
                        if (index == 0) 14.sp else 13.sp
                    },
                    lineHeight = if (tight) {
                        if (index == 0) 18.sp else 16.sp
                    } else {
                        if (index == 0) 20.sp else 18.sp
                    },
                    fontWeight = if (tight && index == 0) FontWeight.Medium else FontWeight.Normal,
                    onTextLayout = { if (index == 0) singleLine = it.lineCount == 1 },
                    color = if (index == 0) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val speechDescription = stringResource(
            if (playing) R.string.reader_lookup_stop_pronouncing else R.string.reader_lookup_pronounce
        )
        val iconTint = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        if (tight) {
            // 36dp visual/layout target inside a 44dp+ card with 5dp inter-card gap keeps full
            // 48dp minimum touch bounds non-overlapping while eliminating vertical bloat.
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onSpeech),
                contentAlignment = if (centerShortLine) Alignment.Center else Alignment.TopCenter
            ) {
                Icon(
                    if (playing) PeekturnIcons.Stop else PeekturnIcons.Speaker,
                    contentDescription = speechDescription,
                    modifier = Modifier
                        .padding(top = if (centerShortLine) 0.dp else 4.dp)
                        .size(18.dp),
                    tint = iconTint
                )
            }
        } else {
            val actionSize = if (translated) 48.dp else 44.dp
            // Keep the icon on the first text line, rather than centering it in a tall translation.
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides actionSize) {
                IconButton(onClick = onSpeech, modifier = Modifier.width(48.dp).height(actionSize)) {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = if (centerShortLine) Alignment.Center else Alignment.TopCenter
                    ) {
                        Icon(
                            if (playing) PeekturnIcons.Stop else PeekturnIcons.Speaker,
                            contentDescription = speechDescription,
                            modifier = Modifier.size(20.dp),
                            tint = iconTint
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean editorial inline Synonyms & Antonyms on one horizontal row when space permits,
 * wrapping cleanly on narrow widths or 2x accessibility font scale. Never claims a relation is
 * absent while streaming (!complete).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExplanationRelations(answer: Explanation, complete: Boolean, tight: Boolean = false) {
    if (answer.synonyms.isBlank() && answer.antonyms.isBlank() && !complete) return
    val colors = MaterialTheme.colorScheme
    val showSynonyms = answer.synonyms.isNotBlank() || complete
    val showAntonyms = answer.antonyms.isNotBlank() || complete
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(if (tight) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (showSynonyms) {
            RelationText(
                resId = R.string.reader_lookup_synonyms,
                value = answer.synonyms,
                labelColor = colors.onSurface.copy(alpha = 0.80f),
                valueColor = colors.onSurfaceVariant,
                tight = tight
            )
        }
        if (showAntonyms) {
            RelationText(
                resId = R.string.reader_lookup_antonyms,
                value = answer.antonyms,
                labelColor = colors.onSurface.copy(alpha = 0.80f),
                valueColor = colors.onSurfaceVariant,
                tight = tight
            )
        }
    }
}

@Composable
private fun RelationText(
    resId: Int,
    value: String,
    labelColor: Color,
    valueColor: Color,
    tight: Boolean
) {
    val full = stringResource(resId, value.ifBlank { stringResource(R.string.reader_lookup_no_relation) })
    Text(
        styledRelationText(full, labelColor, valueColor),
        fontSize = if (tight) 11.5.sp else 13.sp,
        lineHeight = if (tight) 15.5.sp else 19.sp
    )
}

/**
 * Places compact relation items tightly left-to-right and aligns the trailing action cluster flush
 * to the right edge of its row when it shares a row, avoiding an unnecessary 3rd stacked row.
 */
@Composable
private fun CompactFooterLayout(
    hasTrailingActions: Boolean,
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 8.dp,
    verticalGap: Dp = 3.dp,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val maxWidth = constraints.maxWidth
        val hGap = horizontalGap.roundToPx()
        val vGap = verticalGap.roundToPx()
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val rows = mutableListOf<MutableList<Pair<Int, Placeable>>>()
        var currentRow = mutableListOf<Pair<Int, Placeable>>()
        var currentWidth = 0
        placeables.forEachIndexed { index, placeable ->
            val needed = if (currentRow.isEmpty()) placeable.width else currentWidth + hGap + placeable.width
            if (currentRow.isNotEmpty() && needed > maxWidth) {
                rows += currentRow
                currentRow = mutableListOf(index to placeable)
                currentWidth = placeable.width
            } else {
                currentRow += index to placeable
                currentWidth = needed
            }
        }
        if (currentRow.isNotEmpty()) rows += currentRow
        val rowHeights = rows.map { row -> row.maxOf { it.second.height } }
        val totalHeight = rowHeights.sum() + (rows.size - 1).coerceAtLeast(0) * vGap
        val trailingIndex = if (hasTrailingActions) placeables.lastIndex else -1
        layout(maxWidth, totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            rows.forEachIndexed { rowIdx, row ->
                val rowHeight = rowHeights[rowIdx]
                var x = 0
                row.forEach { (itemIndex, placeable) ->
                    val itemY = y + (rowHeight - placeable.height) / 2
                    val itemX = if (itemIndex == trailingIndex && row.size > 1) {
                        (maxWidth - placeable.width).coerceAtLeast(x)
                    } else {
                        x
                    }
                    placeable.placeRelative(itemX, itemY)
                    x = itemX + placeable.width + hGap
                }
                y += rowHeight + vGap
            }
        }
    }
}

private fun styledRelationText(full: String, labelColor: Color, valueColor: Color) = buildAnnotatedString {
    val colon = full.indexOfFirst { it == ':' || it == '：' }
    if (colon >= 0) {
        withStyle(SpanStyle(color = labelColor, fontWeight = FontWeight.SemiBold)) {
            append(full.substring(0, colon + 1))
        }
        withStyle(SpanStyle(color = valueColor)) {
            append(full.substring(colon + 1))
        }
    } else {
        withStyle(SpanStyle(color = valueColor)) { append(full) }
    }
}

/**
 * Compact translucent Liquid Glass lookup half-sheet; content and lookup ownership are unchanged.
 * The caller decides the placement and whether adjusting the source selection is meaningful.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearningPopup(
    context: LookupContext,
    settings: AppSettings,
    session: LearningSession,
    dictionary: OfflineDictionary,
    speech: PronunciationPlayer,
    modifier: Modifier = Modifier,
    initialDictionary: Boolean = false,
    // Resolved from the Activity's actual configuration at request time; "follow system" therefore
    // works without a second stored language, and an explicit app language already won there.
    language: ExplanationLanguage = ExplanationLanguage.forLocale(LocalConfiguration.current.locales[0]),
    onClose: () -> Unit,
    onCancel: () -> Unit,
    /** Null hides the adjust action: video has no source selection to re-open. */
    onAdjust: (() -> Unit)? = null,
    /** Null hides replay: only a source with a real sentence start can offer it. */
    onReplay: (() -> Unit)? = null,
    /** The thrown failure behind the visible dictionary error; the caller records it safely. */
    onDictionaryFailure: (Throwable) -> Unit = {},
    placement: LearningPopupPlacement = LearningPopupPlacement.Bottom,
    /**
     * Reports whether the visible tab currently shows real reading content: a validated answer with
     * meaning, context or examples, or a real dictionary entry. Loading, empty and failed tabs report
     * false, as does disposal. Null keeps every existing caller unchanged.
     */
    onReadableContent: ((Boolean) -> Unit)? = null,
    /** The cross-app WindowManager host owns the window; this renders the same answer in place. */
    externalOverlay: Boolean = false,
    /** Opens model configuration when this host can provide a route. */
    onOpenSettings: (() -> Unit)? = null,
    initiallyExpanded: Boolean = false
) {
    var dictionaryTab by remember(context) { mutableStateOf(initialDictionary) }
    var dictionaryRetry by remember(context) { mutableIntStateOf(0) }
    var entry by remember(context) { mutableStateOf<DictionaryEntry?>(null) }
    var dictionaryLoading by remember(context) { mutableStateOf(false) }
    var dictionaryError by remember(context) { mutableStateOf<String?>(null) }
    // Once Explain has been opened, changing tabs never interrupts its request.
    var explanationRequested by remember(context) { mutableStateOf(!initialDictionary) }
    // The session is shared, so its state can still describe the previous selection until this
    // context actually opens its request. Only then may the answer count as this popup's content.
    var explanationOwned by remember(context) { mutableStateOf(false) }
    val explanation by session.state.collectAsState()
    val answer = explanation.answer
    val latestSettings by rememberUpdatedState(settings)
    val playback by speech.state.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val androidContext = LocalContext.current
    val activity = remember(androidContext) {
        generateSequence(androidContext) { current ->
            (current as? ContextWrapper)?.baseContext?.takeUnless { it === current }
        }.filterIsInstance<Activity>().firstOrNull()
    }
    DisposableEffect(session, context) {
        onDispose { session.dismiss(context) }
    }
    DisposableEffect(speech, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) speech.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); speech.stop() }
    }
    LaunchedEffect(context) {
        if (latestSettings.autoPronounce) {
            speech.speakSelection(context.selection, latestSettings.accent, latestSettings.sentenceSpeechProvider)
        }
    }
    LaunchedEffect(context, explanationRequested, settings.activeProfileId, settings.model, language) {
        if (explanationRequested) {
            session.open(context, settings.activeProfileId, settings.model, language)
            explanationOwned = true
        }
    }
    // Resolved in composition: reading a resource from inside the coroutine would need a Context
    // and would not follow a language or configuration change.
    val dictionaryErrorMessage = stringResource(R.string.reader_lookup_dictionary_error)
    // Failures carry an app-owned category. Both interface languages localize the same distinction
    // instead of showing or translating provider text.
    val explanationFailure = explanation.failure
    val explanationErrorMessage = if (explanationFailure != null) stringResource(explanationFailureMessage(explanationFailure)) else null
    LaunchedEffect(context, dictionaryTab, dictionaryRetry) {
        if (!dictionaryTab || entry != null && dictionaryRetry == 0) return@LaunchedEffect
        dictionaryLoading = true
        dictionaryError = null
        try {
            entry = dictionary.lookup(context.selection)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            dictionaryError = dictionaryErrorMessage
            // Best-effort diagnostics: a failing sink must not replace the visible error.
            try {
                onDictionaryFailure(e)
            } catch (_: Throwable) {
                // Diagnostics must not become a second failure.
            }
        } finally {
            dictionaryLoading = false
        }
    }
    // Playback learning time may only accrue while the visible tab really shows content. The
    // dictionary resets per selection, and an explanation counts only after this context opened its
    // own request, so a previous selection's answer can never report readable here.
    val latestReadableContent = rememberUpdatedState(onReadableContent)
    val dictionaryReadable = entry != null && !dictionaryLoading && dictionaryError == null
    val explanationReadable = explanationOwned && !explanation.loading && explanation.failure == null &&
        (answer.meaning.isNotBlank() || answer.context.isNotBlank() || answer.examples.any { it.text.isNotBlank() })
    val readableContent = if (dictionaryTab) dictionaryReadable else explanationReadable
    LaunchedEffect(readableContent, onReadableContent != null) {
        latestReadableContent.value?.invoke(readableContent)
    }
    DisposableEffect(Unit) {
        // Leaving the answer layer ends explanation time even when no recomposition follows.
        onDispose { latestReadableContent.value?.invoke(false) }
    }
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val centered = placement == LearningPopupPlacement.Center || landscape
    val compactVideo = landscape && placement == LearningPopupPlacement.Center
    var expanded by rememberSaveable(context.selection, context.sectionKey) { mutableStateOf(initiallyExpanded) }
    var showOriginal by rememberSaveable(context) { mutableStateOf(false) }
    val serif = rememberReaderFontFamily("source-serif-4")
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val phonetic = if (dictionaryTab) entry?.phonetic.orEmpty() else if (settings.accent == "UK") answer.ukIpa else answer.usIpa
    val partOfSpeech = if (dictionaryTab) entry?.partOfSpeech.orEmpty() else answer.partOfSpeech
    val details = listOf(phonetic, partOfSpeech).filter(String::isNotBlank).joinToString("   ·   ")
    val loading = if (dictionaryTab) dictionaryLoading else explanation.loading
    val error = if (dictionaryTab) dictionaryError else explanationErrorMessage
    val needsModelSetup = !dictionaryTab && explanationFailure == ExplanationFailureCategory.Configuration
    val compactHeader = externalOverlay || compactVideo
    val contentInset = 12.dp
    val density = LocalDensity.current
    var tabLockedHeight by remember(context) { mutableStateOf(0.dp) }
    var lastMeasuredHeight by remember(context) { mutableStateOf(0.dp) }
    fun switchTab(toDictionary: Boolean) {
        if (toDictionary != dictionaryTab && tabLockedHeight == 0.dp && lastMeasuredHeight > 0.dp) {
            tabLockedHeight = lastMeasuredHeight
        }
        if (!toDictionary) explanationRequested = true
        dictionaryTab = toDictionary
    }
    var dragged by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { dragged += it }
    val headerGesture = Modifier.draggable(
        state = drag,
        orientation = Orientation.Vertical,
        onDragStarted = { dragged = 0f },
        onDragStopped = { velocity ->
            val limit = with(density) { 22.dp.toPx() }
            when {
                !externalOverlay && (dragged < -limit || velocity < -650f) -> { tabLockedHeight = 0.dp; expanded = true }
                dragged > limit || velocity > 650f -> if (!externalOverlay && expanded) { tabLockedHeight = 0.dp; expanded = false } else { speech.stop(); onCancel() }
            }
        }
    )
    val popupShape = RoundedCornerShape(if (externalOverlay) 18.dp else 24.dp)
    val dark = isDarkTheme(settings.appTheme)
    val body: @Composable (Modifier) -> Unit = { frame ->
        Surface(
            modifier = frame
                .testTag("learning-popup")
                .pointerInput(activity) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed && !it.previousPressed }) activity?.onUserInteraction()
                        }
                    }
                }
                .liquidGlassSurface(
                    shape = popupShape,
                    strong = true,
                    modal = true,
                    elevation = if (externalOverlay) 4.dp else 12.dp
                ),
            shape = popupShape,
            color = Color.Transparent,
            contentColor = colors.onSurface
        ) {
            BoxWithConstraints {
                // Keep [Explain | Dictionary] + Close inline on Row 1 across all standard phone
                // widths (>= 320dp screen -> >= 300dp card) under normal font scales (< 1.35f).
                // Wrap to a compact 2nd row only for accessibility font scales or ultra-narrow widths.
                val cardWidth = maxWidth
                val inlineHeaderTabs = density.fontScale < 1.35f &&
                    cardWidth >= 300.dp &&
                    !context.selection.contains('\n')
                Column {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .testTag("learning-popup-header")
                            .then(headerGesture)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = contentInset,
                                    end = if (inlineHeaderTabs) 8.dp else 4.dp,
                                    top = if (inlineHeaderTabs) 10.dp else 6.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (inlineHeaderTabs) 4.dp else 4.dp)
                        ) {
                            Row(
                                Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (inlineHeaderTabs) 4.dp else 4.dp)
                            ) {
                                Text(
                                    context.selection,
                                    Modifier
                                        .weight(1f, fill = false)
                                        .heightIn(max = if (inlineHeaderTabs) 28.dp else if (centered) 68.dp else 88.dp)
                                        .then(if (inlineHeaderTabs) Modifier else Modifier.verticalScroll(rememberScrollState())),
                                    fontFamily = serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = when {
                                        inlineHeaderTabs && cardWidth < 360.dp -> 19.sp
                                        inlineHeaderTabs -> 20.sp
                                        compactHeader -> 22.sp
                                        else -> 23.sp
                                    },
                                    lineHeight = when {
                                        inlineHeaderTabs && cardWidth < 360.dp -> 23.sp
                                        inlineHeaderTabs -> 24.sp
                                        compactHeader -> 27.sp
                                        else -> 28.sp
                                    },
                                    maxLines = if (inlineHeaderTabs) 1 else Int.MAX_VALUE,
                                    overflow = if (inlineHeaderTabs) TextOverflow.Ellipsis else TextOverflow.Clip,
                                    color = colors.onSurface
                                )
                                SpeakButton(
                                    text = context.selection,
                                    speech = speech,
                                    playingText = playback.text,
                                    playing = playback.playing,
                                    compact = inlineHeaderTabs
                                ) {
                                    speech.speakSelection(context.selection, settings.accent, settings.sentenceSpeechProvider)
                                }
                            }
                            if (inlineHeaderTabs) {
                                Row(
                                    Modifier
                                        .background(glass.glassFillSubtle, CircleShape)
                                        .border(BorderStroke(1.dp, glass.specularBottomRim), CircleShape)
                                        .padding(2.dp)
                                        .selectableGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LookupTab(
                                        label = stringResource(R.string.reader_lookup_tab_explain),
                                        selected = !dictionaryTab,
                                        modifier = Modifier,
                                        compact = true
                                    ) {
                                        switchTab(false)
                                    }
                                    LookupTab(
                                        label = stringResource(R.string.reader_lookup_tab_dictionary),
                                        selected = dictionaryTab,
                                        modifier = Modifier,
                                        compact = true
                                    ) {
                                        switchTab(true)
                                    }
                                }
                            }
                            if (inlineHeaderTabs) {
                                Box(
                                    Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(glass.glassFillSubtle, CircleShape)
                                        .border(BorderStroke(0.75.dp, glass.specularBottomRim), CircleShape)
                                        .clickable(role = Role.Button) { speech.stop(); onClose() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        PeekturnIcons.Close,
                                        stringResource(R.string.reader_lookup_close_description),
                                        Modifier.size(13.dp),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            } else {
                                IconButton(onClick = { speech.stop(); onClose() }, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        PeekturnIcons.Close,
                                        stringResource(R.string.reader_lookup_close_description),
                                        Modifier.size(19.dp),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        // Keep pronunciation and part of speech anchored on one stable line across both tabs,
                        // including while results stream or when no pronunciation data exists.
                        Text(
                            details,
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = contentInset,
                                    end = contentInset,
                                    top = if (inlineHeaderTabs) 2.dp else 0.dp,
                                    bottom = if (inlineHeaderTabs) 7.dp else 2.dp
                                ),
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariant,
                            minLines = 1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!inlineHeaderTabs) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = contentInset, vertical = 4.dp)
                                .background(glass.glassFillSubtle, CircleShape)
                                .border(BorderStroke(1.dp, glass.specularBottomRim), CircleShape)
                                .padding(2.dp)
                                .selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LookupTab(stringResource(R.string.reader_lookup_tab_explain), !dictionaryTab, Modifier.weight(1f)) {
                                switchTab(false)
                            }
                            LookupTab(stringResource(R.string.reader_lookup_tab_dictionary), dictionaryTab, Modifier.weight(1f)) {
                                switchTab(true)
                            }
                        }
                    }
                    HorizontalDivider(color = colors.onSurface.copy(alpha = if (dark) 0.10f else 0.08f))
                    key(context, dictionaryTab) {
                        Column(
                            Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .testTag("learning-popup-scroll")
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = contentInset,
                                    vertical = 8.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (needsModelSetup) {
                                Text(
                                    stringResource(R.string.reader_lookup_explanation_failure_configuration),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { switchTab(true) }) {
                                        Text(stringResource(R.string.reader_lookup_use_offline_dictionary))
                                    }
                                    if (onOpenSettings != null) {
                                        TextButton(onClick = { speech.stop(); onOpenSettings() }) {
                                            Text(stringResource(R.string.floating_lookup_open_settings))
                                        }
                                    }
                                }
                            }
                            val meaning = if (dictionaryTab) entry?.meaning.orEmpty() else answer.meaning
                            if (meaning.isNotBlank()) {
                                Text(
                                    meaning,
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = if (dictionaryTab) FontWeight.Normal else FontWeight.SemiBold
                                )
                            }
                            if (!dictionaryTab && answer.context.isNotBlank()) {
                                val contextShape = RoundedCornerShape(
                                    topStart = 2.dp,
                                    bottomStart = 2.dp,
                                    topEnd = 9.dp,
                                    bottomEnd = 9.dp
                                )
                                val accentColor = colors.primary
                                val contextTint = colors.primary.copy(
                                    alpha = if (dark) 0.14f else 0.06f
                                )
                                val contextLabel = stringResource(R.string.reader_lookup_section_context)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(contextShape)
                                        .background(contextTint, contextShape)
                                        .drawBehind {
                                            val barWidth = 2.5.dp.toPx()
                                            drawRoundRect(
                                                color = accentColor,
                                                topLeft = Offset.Zero,
                                                size = Size(barWidth, size.height),
                                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                            )
                                        }
                                        .padding(start = 10.dp, end = 9.dp, top = 5.dp, bottom = 5.dp)
                                ) {
                                    Text(
                                        buildAnnotatedString {
                                            withStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.Bold)) {
                                                append(contextLabel)
                                                append(" ")
                                            }
                                            append(answer.context)
                                        },
                                        color = colors.onSurface,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                            if (!dictionaryTab && answer.examples.isNotEmpty()) {
                                val exampleCardShape = RoundedCornerShape(10.dp)
                                val exampleCardFill = if (dark) {
                                    glass.glassFillSubtle
                                } else {
                                    glass.glassFillSubtle.copy(alpha = 0.65f)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    answer.examples.forEach { example ->
                                        val active = playback.playing && playback.text == example.spokenText
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(exampleCardShape)
                                                .background(exampleCardFill, exampleCardShape)
                                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                        ) {
                                            ExplanationExampleRow(example, language, active, tight = true) {
                                                if (active) speech.stop()
                                                else speech.speakExample(example.spokenText, settings.accent, settings.sentenceSpeechProvider)
                                            }
                                        }
                                    }
                                }
                            }
                            val showSynonyms = !dictionaryTab && (answer.synonyms.isNotBlank() || (explanation.complete && answer.antonyms.isNotBlank()))
                            val showAntonyms = !dictionaryTab && (answer.antonyms.isNotBlank() || (explanation.complete && answer.synonyms.isNotBlank()))
                            val hasRelations = showSynonyms || showAntonyms
                            val hasSource = !dictionaryTab && (context.before.isNotBlank() || context.after.isNotBlank())
                            val hasTrailingActions = !dictionaryTab && (hasSource || onReplay != null || (onAdjust != null && hasSource))
                            if (hasRelations || hasTrailingActions) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    HorizontalDivider(color = colors.onSurface.copy(alpha = 0.08f))
                                    CompactFooterLayout(
                                        hasTrailingActions = hasTrailingActions,
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                                    ) {
                                        if (showSynonyms) {
                                            RelationText(
                                                resId = R.string.reader_lookup_synonyms,
                                                value = answer.synonyms,
                                                labelColor = colors.onSurface.copy(alpha = 0.80f),
                                                valueColor = colors.onSurfaceVariant,
                                                tight = true
                                            )
                                        }
                                        if (showAntonyms) {
                                            RelationText(
                                                resId = R.string.reader_lookup_antonyms,
                                                value = answer.antonyms,
                                                labelColor = colors.onSurface.copy(alpha = 0.80f),
                                                valueColor = colors.onSurfaceVariant,
                                                tight = true
                                            )
                                        }
                                        if (hasTrailingActions) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (hasSource) {
                                                    Row(
                                                        Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable(role = Role.Button) {
                                                                tabLockedHeight = 0.dp
                                                                showOriginal = !showOriginal
                                                            }
                                                            .heightIn(min = 26.dp)
                                                            .padding(end = 4.dp, top = 2.dp, bottom = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            stringResource(R.string.design_source),
                                                            fontSize = 11.5.sp,
                                                            lineHeight = 15.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.primary
                                                        )
                                                        Icon(
                                                            if (showOriginal) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown,
                                                            null,
                                                            Modifier.size(13.dp),
                                                            tint = colors.primary
                                                        )
                                                    }
                                                }
                                                if (onReplay != null) {
                                                    Box(
                                                        Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .clickable(role = Role.Button) { speech.stop(); onReplay() },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            PeekturnIcons.Replay,
                                                            stringResource(R.string.learning_popup_replay_sentence),
                                                            Modifier.size(15.dp),
                                                            tint = colors.primary
                                                        )
                                                    }
                                                }
                                                if (onAdjust != null && hasSource) {
                                                    Text(
                                                        stringResource(R.string.design_adjust),
                                                        fontSize = 11.5.sp,
                                                        lineHeight = 15.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.primary,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable(role = Role.Button) { speech.stop(); onAdjust() }
                                                            .heightIn(min = 26.dp)
                                                            .wrapContentHeight(Alignment.CenterVertically)
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (hasSource && showOriginal) {
                                        val before = remember(context) { adjacentWords(context.before, before = true) }
                                        val after = remember(context) { adjacentWords(context.after, before = false) }
                                        val quote = buildAnnotatedString {
                                            if (before.isNotEmpty()) { append(before); append(" ") }
                                            val start = length
                                            append(context.selection)
                                            addStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold), start, length)
                                            if (after.isNotEmpty()) {
                                                if (after.first() !in ".,!?;:") append(" ")
                                                append(after)
                                            }
                                        }
                                        Text(
                                            quote,
                                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                                            fontFamily = serif,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (loading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        stringResource(
                                            if (dictionaryTab) R.string.reader_lookup_loading_dictionary
                                            else R.string.reader_lookup_loading_explanation
                                        ),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            if (dictionaryTab && !loading && entry == null && error == null) {
                                Text(
                                    stringResource(R.string.reader_lookup_empty_dictionary),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            error?.takeUnless { needsModelSetup }?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.error)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            if (dictionaryTab) dictionaryRetry++
                                            else session.retry(context, latestSettings.activeProfileId, latestSettings.model, language)
                                        },
                                        enabled = !loading
                                    ) {
                                        Text(stringResource(R.string.reader_lookup_retry))
                                    }
                                }
                            }
                            LookupSpeechFailure(playback, speech::dismissFailure)
                            if (onAdjust != null && (dictionaryTab || !hasSource)) {
                                TextButton(onClick = { speech.stop(); onAdjust() }) {
                                    Text(stringResource(R.string.design_adjust))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (externalOverlay) {
        body(modifier.fillMaxWidth())
    } else {
        Popup(
            alignment = Alignment.Center,
            onDismissRequest = { speech.stop(); onCancel() },
            properties = PopupProperties(focusable = true, clippingEnabled = true)
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(colors.scrim.copy(alpha = .18f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            speech.stop(); onCancel()
                        }
                        .clearAndSetSemantics { }
                )
                val align = if (centered) Alignment.Center else Alignment.BottomCenter
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(
                            start = if (centered) 14.dp else 10.dp,
                            end = if (centered) 14.dp else 10.dp,
                            top = 6.dp,
                            bottom = if (centered) 6.dp else 8.dp
                        ),
                    contentAlignment = align
                ) {
                    val width = when {
                        compactVideo -> 460.dp
                        centered -> 640.dp
                        else -> 520.dp
                    }
                    val maxSheetHeight = when {
                        expanded || showOriginal -> maxHeight * .92f
                        landscape -> maxHeight * .86f
                        centered -> maxHeight * .72f
                        else -> maxHeight * .58f
                    }
                    // Hug natural content tightly by default (zero dead bottom whitespace).
                    // Only lock height across Explain <-> Dictionary tab switches to keep the tabs anchored.
                    val lockedTarget = tabLockedHeight.coerceAtMost(maxSheetHeight)
                    val sizeModifier = when {
                        tabLockedHeight >= 200.dp && !expanded && !showOriginal -> Modifier.height(lockedTarget)
                        tabLockedHeight > 0.dp && !expanded && !showOriginal -> Modifier.heightIn(min = lockedTarget, max = maxSheetHeight)
                        else -> Modifier.wrapContentHeight().heightIn(max = maxSheetHeight)
                    }.onSizeChanged { measured ->
                        lastMeasuredHeight = with(density) { measured.height.toDp() }
                    }
                    body(
                        modifier
                            .widthIn(max = width)
                            .fillMaxWidth()
                            .then(sizeModifier)
                    )
                }
            }
        }
    }
}

/** Use only adjacent words supplied by the caller, with no inferred or generated source text. */
private fun adjacentWords(text: String, before: Boolean): String {
    val cleaned = text.trim().replace(Regex("\\s+"), " ")
    if (cleaned.isEmpty()) return ""
    val words = cleaned.split(' ')
    if (words.size <= 24) return cleaned
    return if (before) "…" + words.takeLast(24).joinToString(" ")
    else words.take(24).joinToString(" ") + "…"
}

/**
 * Maps the app-owned failure category to localized, actionable copy. Providers can return text in
 * any language, so no provider message is placed into either interface.
 */
internal fun explanationFailureMessage(category: ExplanationFailureCategory): Int = when (category) {
    ExplanationFailureCategory.Configuration -> R.string.reader_lookup_explanation_failure_configuration
    ExplanationFailureCategory.Authentication -> R.string.reader_lookup_explanation_failure_authentication
    ExplanationFailureCategory.Balance -> R.string.reader_lookup_explanation_failure_balance
    ExplanationFailureCategory.Quota -> R.string.reader_lookup_explanation_failure_quota
    ExplanationFailureCategory.InvalidRequest -> R.string.reader_lookup_explanation_failure_invalid_request
    ExplanationFailureCategory.Connectivity -> R.string.reader_lookup_explanation_failure_connectivity
    ExplanationFailureCategory.Protocol -> R.string.reader_lookup_explanation_failure_protocol
    ExplanationFailureCategory.MalformedResponse -> R.string.reader_lookup_explanation_failure_malformed
    ExplanationFailureCategory.IncompleteResponse -> R.string.reader_lookup_explanation_failure_incomplete
    ExplanationFailureCategory.Refusal -> R.string.reader_lookup_explanation_failure_refusal
    ExplanationFailureCategory.ProviderRejected -> R.string.reader_lookup_explanation_failure_rejected
    ExplanationFailureCategory.Unknown -> R.string.reader_lookup_explanation_failure_unknown
}

@Composable
private fun LookupTab(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pillModifier = modifier
        .heightIn(min = if (compact) 28.dp else 34.dp)
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
    val fontSize = if (compact) 11.sp else 13.sp
    val lineHeight = if (compact) 14.sp else 17.sp
    val hPad = if (compact) 8.dp else 10.dp
    val vPad = 4.dp
    if (selected) {
        LiquidGlassPill(
            modifier = pillModifier,
            selected = true,
            elevation = if (compact) 1.dp else 2.dp
        ) {
            Box(
                Modifier.then(if (compact) Modifier else Modifier.fillMaxWidth()).padding(horizontal = hPad, vertical = vPad),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    modifier = if (compact) Modifier else Modifier.fillMaxWidth(),
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = if (compact) 1 else Int.MAX_VALUE,
                    softWrap = !compact
                )
            }
        }
    } else {
        Box(
            modifier = pillModifier,
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.then(if (compact) Modifier else Modifier.fillMaxWidth()).padding(horizontal = hPad, vertical = vPad),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    modifier = if (compact) Modifier else Modifier.fillMaxWidth(),
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = if (compact) 1 else Int.MAX_VALUE,
                    softWrap = !compact
                )
            }
        }
    }
}

/** Learning content stays quiet on success; route/engine evidence belongs to failures or Settings. */
@Composable
internal fun LookupSpeechFailure(playback: SpeechState, onDismiss: () -> Unit) {
    val error = playback.error ?: return
    Column {
        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 14.sp, lineHeight = 20.sp)
        playback.diagnostic?.let { SpeechReport(it) }
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.reader_lookup_dismiss_failure)) }
    }
}

@Composable
private fun SpeakButton(
    text: String,
    speech: PronunciationPlayer,
    playingText: String,
    playing: Boolean,
    compact: Boolean = false,
    onSpeak: () -> Unit
) {
    val active = playing && playingText == text
    val colors = MaterialTheme.colorScheme
    val description = stringResource(
        if (active) R.string.reader_lookup_stop_pronouncing else R.string.reader_lookup_pronounce
    )
    if (compact) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (active) colors.primary else colors.primaryContainer.copy(alpha = 0.72f), CircleShape)
                .clickable(role = Role.Button) { if (active) speech.stop() else onSpeak() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (active) PeekturnIcons.Stop else PeekturnIcons.Speaker,
                contentDescription = description,
                modifier = Modifier.size(14.dp),
                tint = if (active) colors.onPrimary else colors.primary
            )
        }
    } else {
        IconButton(onClick = { if (active) speech.stop() else onSpeak() }, modifier = Modifier.size(48.dp)) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (active) colors.primary else colors.primaryContainer.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (active) PeekturnIcons.Stop else PeekturnIcons.Speaker,
                    contentDescription = description,
                    modifier = Modifier.size(16.dp),
                    tint = if (active) colors.onPrimary else colors.primary
                )
            }
        }
    }
}
