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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import app.peekturn.reader.ui.liquidGlassSurface
import kotlinx.coroutines.CancellationException

/**
 * Where the answer layer sits. [Bottom] is the reader's docked sheet above the text edge; [Center]
 * is a screen-centered overlay for video, independent of the video and caption containers.
 */
enum class LearningPopupPlacement { Bottom, Center }

/** Text determines height. Compact rows plus the divider gap keep 48dp speech hit targets apart. */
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
    val actionSize = if (translated) 48.dp else 44.dp
    var singleLine by remember(example.text, language) { mutableStateOf(false) }
    val centerShortLine = !translated && singleLine
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = if (centerShortLine) Alignment.CenterVertically else Alignment.Top
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    onTextLayout = { if (index == 0) singleLine = it.lineCount == 1 },
                    color = if (index == 0) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Keep the icon on the first text line, rather than centering it in a tall translation.
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides actionSize) {
            IconButton(onClick = onSpeech, modifier = Modifier.width(48.dp).height(actionSize)) {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = if (centerShortLine) Alignment.Center else Alignment.TopCenter
                ) {
                    Icon(
                        if (playing) PeekturnIcons.Stop else PeekturnIcons.Speaker,
                        contentDescription = stringResource(
                            if (playing) R.string.reader_lookup_stop_pronouncing else R.string.reader_lookup_pronounce
                        ),
                        modifier = Modifier.size(20.dp),
                        tint = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Compact side-by-side Synonyms & Antonyms pills on one horizontal row when space permits,
 * wrapping cleanly on narrow widths or 2x accessibility font scale. Never claims a relation is
 * absent while streaming (!complete).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExplanationRelations(answer: Explanation, complete: Boolean, tight: Boolean = false) {
    if (answer.synonyms.isBlank() && answer.antonyms.isBlank() && !complete) return
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val showSynonyms = answer.synonyms.isNotBlank() || complete
    val showAntonyms = answer.antonyms.isNotBlank() || complete
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (showSynonyms) {
            Box(
                Modifier
                    .background(glass.glassFillSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    stringResource(
                        R.string.reader_lookup_synonyms,
                        answer.synonyms.ifBlank { stringResource(R.string.reader_lookup_no_relation) }
                    ),
                    fontSize = if (tight) 12.sp else 13.sp,
                    lineHeight = if (tight) 17.sp else 19.sp,
                    color = colors.onSurfaceVariant
                )
            }
        }
        if (showAntonyms) {
            Box(
                Modifier
                    .background(glass.glassFillSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    stringResource(
                        R.string.reader_lookup_antonyms,
                        answer.antonyms.ifBlank { stringResource(R.string.reader_lookup_no_relation) }
                    ),
                    fontSize = if (tight) 12.sp else 13.sp,
                    lineHeight = if (tight) 17.sp else 19.sp,
                    color = colors.onSurfaceVariant
                )
            }
        }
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
    val compactEnglish = !dictionaryTab && language == ExplanationLanguage.English
    val compactHeader = externalOverlay || compactVideo
    val contentInset = if (compactEnglish || externalOverlay) 14.dp else 16.dp
    val density = LocalDensity.current
    var dragged by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { dragged += it }
    val expandLabel = stringResource(if (expanded) R.string.design_collapse else R.string.design_expand)
    val headerGesture = if (externalOverlay) Modifier else Modifier.draggable(
        state = drag,
        orientation = Orientation.Vertical,
        onDragStarted = { dragged = 0f },
        onDragStopped = { velocity ->
            val limit = with(density) { 22.dp.toPx() }
            when {
                dragged < -limit || velocity < -650f -> expanded = true
                dragged > limit || velocity > 650f -> if (expanded) expanded = false else { speech.stop(); onCancel() }
            }
        }
    )
    val popupShape = RoundedCornerShape(if (externalOverlay) 18.dp else 24.dp)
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
                    elevation = if (externalOverlay) 2.dp else 8.dp
                ),
            shape = popupShape,
            color = Color.Transparent,
            contentColor = colors.onSurface
        ) {
            Column {
                Column(Modifier.fillMaxWidth().then(headerGesture)) {
                    if (!externalOverlay && !centered) {
                        Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(34.dp, 3.5.dp)
                                    .background(colors.onSurfaceVariant.copy(alpha = 0.28f), CircleShape)
                            )
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 14.dp,
                                end = 4.dp,
                                top = if (centered || externalOverlay) 6.dp else 0.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            context.selection,
                            Modifier
                                .weight(1f)
                                .heightIn(max = if (centered) 68.dp else 88.dp)
                                .verticalScroll(rememberScrollState()),
                            fontFamily = serif,
                            fontSize = if (compactHeader) 24.sp else 27.sp,
                            lineHeight = if (compactHeader) 29.sp else 32.sp,
                            color = colors.onSurface
                        )
                        SpeakButton(context.selection, speech, playback.text, playback.playing) {
                            speech.speakSelection(context.selection, settings.accent, settings.sentenceSpeechProvider)
                        }
                        if (!externalOverlay) {
                            IconButton(onClick = { expanded = !expanded }) {
                                Icon(
                                    if (expanded) PeekturnIcons.ChevronDown else PeekturnIcons.ChevronUp,
                                    expandLabel,
                                    Modifier.size(18.dp),
                                    tint = colors.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { speech.stop(); onClose() }) {
                            Icon(
                                PeekturnIcons.Close,
                                stringResource(R.string.reader_lookup_close_description),
                                Modifier.size(19.dp),
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }
                    // Keep pronunciation and part of speech anchored on one stable line across both tabs,
                    // including while results stream or when no pronunciation data exists.
                    Text(
                        details,
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        minLines = 1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .background(glass.glassFillSubtle, CircleShape)
                        .border(BorderStroke(1.dp, glass.specularBottomRim), CircleShape)
                        .padding(3.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LookupTab(stringResource(R.string.reader_lookup_tab_explain), !dictionaryTab, Modifier.weight(1f)) {
                        explanationRequested = true; dictionaryTab = false
                    }
                    LookupTab(stringResource(R.string.reader_lookup_tab_dictionary), dictionaryTab, Modifier.weight(1f)) {
                        dictionaryTab = true
                    }
                }
                HorizontalDivider(color = glass.specularBottomRim)
                key(context, dictionaryTab) {
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .testTag("learning-popup-scroll")
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = contentInset,
                                vertical = when {
                                    compactEnglish || compactVideo -> 9.dp
                                    externalOverlay -> 10.dp
                                    else -> 12.dp
                                }
                            ),
                        verticalArrangement = Arrangement.spacedBy(
                            when {
                                compactEnglish || compactVideo -> 8.dp
                                externalOverlay -> 9.dp
                                else -> 10.dp
                            }
                        )
                    ) {
                        if (needsModelSetup) {
                            Text(
                                stringResource(R.string.reader_lookup_explanation_failure_configuration),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { dictionaryTab = true }) {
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
                                fontSize = when {
                                    dictionaryTab -> 16.sp
                                    compactEnglish -> 17.sp
                                    else -> 18.sp
                                },
                                lineHeight = if (compactEnglish || dictionaryTab) 23.sp else 25.sp,
                                fontWeight = if (dictionaryTab) FontWeight.Normal else FontWeight.Medium
                            )
                        }
                        if (!dictionaryTab && answer.context.isNotBlank()) {
                            val contextShape = RoundedCornerShape(12.dp)
                            val accentColor = colors.primary
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(contextShape)
                                    .background(glass.glassFillSubtle, contextShape)
                                    .border(BorderStroke(1.dp, glass.specularBottomRim), contextShape)
                                    .drawBehind {
                                        val barWidth = 3.dp.toPx()
                                        drawRoundRect(
                                            color = accentColor,
                                            topLeft = Offset.Zero,
                                            size = Size(barWidth, size.height),
                                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                        )
                                    }
                                    .padding(start = 13.dp, end = 10.dp, top = 7.dp, bottom = 7.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        stringResource(R.string.reader_lookup_section_context),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary
                                    )
                                    Text(
                                        answer.context,
                                        color = colors.onSurface,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            lineHeight = if (compactEnglish) 19.sp else 21.sp
                                        )
                                    )
                                }
                            }
                        }
                        if (!dictionaryTab && answer.examples.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(if (compactEnglish) 4.dp else 5.dp)) {
                                Text(
                                    stringResource(R.string.reader_lookup_section_examples),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                                answer.examples.forEachIndexed { index, example ->
                                    val active = playback.playing && playback.text == example.spokenText
                                    ExplanationExampleRow(example, language, active, tight = compactEnglish || externalOverlay) {
                                        if (active) speech.stop()
                                        else speech.speakExample(example.spokenText, settings.accent, settings.sentenceSpeechProvider)
                                    }
                                    if (index < answer.examples.lastIndex) {
                                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
                                    }
                                }
                            }
                        }
                        if (!dictionaryTab && (answer.synonyms.isNotBlank() || answer.antonyms.isNotBlank())) {
                            ExplanationRelations(answer, explanation.complete, tight = compactEnglish || externalOverlay)
                        }
                        if (!dictionaryTab && (context.before.isNotBlank() || context.after.isNotBlank())) {
                            val sourceShape = RoundedCornerShape(12.dp)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(sourceShape)
                                    .background(glass.glassFillSubtle, sourceShape)
                                    .border(BorderStroke(1.dp, glass.specularBottomRim), sourceShape)
                            ) {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 10.dp,
                                            end = 8.dp,
                                            top = 2.dp,
                                            bottom = if (showOriginal) 10.dp else 2.dp
                                        )
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 36.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { showOriginal = !showOriginal },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.design_source),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Icon(
                                                    if (showOriginal) PeekturnIcons.ChevronUp else PeekturnIcons.ChevronDown,
                                                    null,
                                                    Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        if (onReplay != null) {
                                            IconButton(onClick = { speech.stop(); onReplay() }) {
                                                Icon(
                                                    PeekturnIcons.Replay,
                                                    stringResource(R.string.learning_popup_replay_sentence),
                                                    Modifier.size(18.dp),
                                                    tint = colors.primary
                                                )
                                            }
                                        }
                                        if (onAdjust != null) {
                                            TextButton(
                                                onClick = { speech.stop(); onAdjust() },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.design_adjust),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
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
                                    if (showOriginal) {
                                        Text(
                                            quote,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontFamily = serif,
                                            fontSize = 16.sp,
                                            lineHeight = 23.sp,
                                            color = colors.onSurface
                                        )
                                    }
                                }
                            }
                        } else if (!dictionaryTab && onReplay != null) {
                            TextButton(onClick = { speech.stop(); onReplay() }) {
                                Text(stringResource(R.string.learning_popup_replay_sentence))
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
                        if (onAdjust != null && (dictionaryTab || (context.before.isBlank() && context.after.isBlank()))) {
                            TextButton(onClick = { speech.stop(); onAdjust() }) {
                                Text(stringResource(R.string.design_adjust))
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
                    val sheetHeight = when {
                        expanded -> maxHeight * .94f
                        compactVideo -> maxHeight * .90f
                        landscape -> maxHeight * .82f
                        centered -> maxOf(360.dp, maxHeight * .64f).coerceAtMost(maxHeight)
                        else -> maxOf(360.dp, maxHeight * .50f).coerceAtMost(maxHeight)
                    }
                    body(
                        modifier
                            .widthIn(max = width)
                            .fillMaxWidth()
                            .height(sheetHeight)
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
private fun LookupTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pillModifier = modifier
        .heightIn(min = 36.dp)
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
    if (selected) {
        LiquidGlassPill(
            modifier = pillModifier,
            selected = true,
            elevation = 2.dp
        ) {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        Box(
            modifier = pillModifier,
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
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
    onSpeak: () -> Unit
) {
    val active = playing && playingText == text
    IconButton(onClick = { if (active) speech.stop() else onSpeak() }, modifier = Modifier.size(48.dp)) {
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (active) PeekturnIcons.Stop else PeekturnIcons.Speaker,
                contentDescription = stringResource(
                    if (active) R.string.reader_lookup_stop_pronouncing else R.string.reader_lookup_pronounce
                ),
                modifier = Modifier.size(20.dp),
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
