package app.peekturn.reader.video

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.SystemClock
import android.view.ViewGroup
import android.view.Window
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.peekturn.reader.MainActivity
import app.peekturn.reader.R
import app.peekturn.reader.learning.LearningPopup
import app.peekturn.reader.learning.LearningPopupPlacement
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.FullscreenCaptionLength
import app.peekturn.reader.model.FullscreenCaptionSize
import app.peekturn.reader.model.ReaderPreferences
import app.peekturn.reader.reader.ReaderTextMetrics
import app.peekturn.reader.reader.ReaderTypographySheet
import app.peekturn.reader.reader.readerTextMetrics
import app.peekturn.reader.reader.rememberReaderFontFamily
import app.peekturn.reader.speech.PronunciationPlayer
import app.peekturn.reader.ui.LiquidGlassCard
import app.peekturn.reader.ui.LiquidGlassPill
import app.peekturn.reader.ui.LocalLiquidGlass
import app.peekturn.reader.ui.PeekturnIconButton
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.ui.SettingsDisclosure
import app.peekturn.reader.ui.activeSentenceBackground
import app.peekturn.reader.ui.liquidGlassSurface
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val VideoScrim = Color(0xFF0F141E).copy(alpha = 0.74f)
private val VideoScrimStrong = Color(0xFF121824).copy(alpha = 0.84f)
private val VideoScrimRim = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.10f))
)
private val VideoBarRim = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.10f))
)
private val CaptionScrim = Color.Black.copy(alpha = 0.66f)
private val FullscreenPlaySize = 64.dp
private val FullscreenFooterHeight = 56.dp
private val LandscapeFullscreenFooterHeight = 48.dp
private val LandscapeTimelineBottomPadding = 14.dp
private val LandscapeTimelineSafeBottomGap = 8.dp
private val LandscapeTimelineHorizontalMargin = 16.dp
private val LandscapeCaptionRestingBottom = 26.dp
private val LandscapeCaptionControlsGap = 10.dp
private val CaptionControlsGap = 8.dp
// Two 48dp touch rows; the system navigation inset is added separately.
internal val PortraitToolsHeight = 96.dp
internal val ReadingToolsHeight = 56.dp

internal fun landscapeTimelineBottomPadding(safeBottom: Dp): Dp =
    maxOf(safeBottom + LandscapeTimelineSafeBottomGap, LandscapeTimelineBottomPadding)

internal fun landscapeCaptionRestingBottom(safeBottom: Dp): Dp =
    safeBottom + LandscapeCaptionRestingBottom

internal fun landscapeCaptionLiftedBottom(safeBottom: Dp): Dp =
    landscapeTimelineBottomPadding(safeBottom) + LandscapeFullscreenFooterHeight + LandscapeCaptionControlsGap

/**
 * A's native surface. The picture, the scrolling caption column and the bottom tools are three
 * independent layers: hiding tools never measures the video or the captions again, and a lookup is
 * a fourth layer owned by the learning package.
 */
@Composable
internal fun VideoScreen(
    window: Window,
    vm: VideoViewModel,
    state: VideoPlaybackState,
    fullscreen: Boolean,
    settings: AppSettings,
    speech: PronunciationPlayer,
    onBack: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    playlist: VideoPlaylist? = null,
    episodes: List<VideoItem> = emptyList(),
    onEpisode: (Long) -> Unit = {}
) {
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(fullscreen) { vm.onFullscreenChanged(fullscreen) }
    val inlineState = key(state.item?.id) { rememberSaveableStateHolder() }

    var choosingEpisode by rememberSaveable(playlist?.id) { mutableStateOf(false) }
    val onEpisodes: (() -> Unit)? = if (episodes.isEmpty()) null else { { choosingEpisode = true } }
    val snackbar = remember { SnackbarHostState() }
    val notice = state.cacheNotice
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var appearanceOpen by rememberSaveable { mutableStateOf(false) }
    var savingAppearance by remember { mutableStateOf(false) }
    var appearanceSaveFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val appearanceFailure = stringResource(R.string.video_ui_appearance_save_failed)
    val text = notice?.let { stringResource(it.messageResource()) }
    LaunchedEffect(notice, text, settingsOpen) {
        if (text != null && (notice != VideoCacheNotice.Failed || !settingsOpen)) {
            snackbar.showSnackbar(text)
            if (notice != VideoCacheNotice.Failed) vm.consumeCacheNotice()
        }
    }

    val resumeFailureText = stringResource(R.string.video_ui_resume_save_failed)
    LaunchedEffect(state.resumeSaveFailed) {
        if (state.resumeSaveFailed) {
            snackbar.showSnackbar(resumeFailureText)
            vm.dismissResumeSaveFailure()
        }
    }
    val watchSwitchFailure = state.watchSwitchFailure
    val watchFailureText = watchSwitchFailure?.let {
        stringResource(R.string.video_ui_watch_switch_failed, stringResource(videoFailureMessage(it)))
    }
    LaunchedEffect(watchSwitchFailure, watchFailureText) {
        if (watchFailureText != null) {
            snackbar.showSnackbar(watchFailureText)
            vm.dismissWatchSwitchFailure()
        }
    }
    val modeFailureText = stringResource(R.string.video_ui_audio_save_failed)
    LaunchedEffect(state.modeSaveFailed, settingsOpen) {
        if (state.modeSaveFailed && !settingsOpen) {
            snackbar.showSnackbar(modeFailureText)
            vm.dismissModeSaveFailure()
        }
    }

    Box(Modifier.fillMaxSize().background(if (fullscreen) Color.Black else MaterialTheme.colorScheme.background)) {
        if (fullscreen) {
            FullscreenPlayer(
                window = window,
                captionSize = settings.fullscreenCaptionSize,
                captionLength = settings.fullscreenCaptionLength,
                state = state,
                player = vm.player,
                vm = vm,
                onSettings = { settingsOpen = true },
                onEpisodes = onEpisodes,
                onExitFullscreen = onExitFullscreen
            )
        } else {
            inlineState.SaveableStateProvider("transcript") {
                PortraitPlayer(
                    state = state,
                    reading = settings.reading,
                    player = vm.player,
                    vm = vm,
                    onBack = onBack,
                    onSettings = { settingsOpen = true },
                    onEpisodes = onEpisodes,
                    onFullscreen = onEnterFullscreen.takeUnless { state.audioOnly }
                )
            }
        }
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (fullscreen) 8.dp else PortraitToolsHeight + CaptionControlsGap)
        )
    }

    if (choosingEpisode && playlist != null) {
        val context = LocalContext.current
        EpisodeSheet(playlist, episodes, state.item?.id, onSort = { vm.saveEpisodeSort(playlist.id, it) },
            onRefreshDates = vm::refreshEpisodeDates, onDismiss = { choosingEpisode = false },
            onOpenSource = { episode ->
                val position = if (episode.id == state.item?.id) state.positionMs else episode.positionMs
                if (openYouTubePage(context, episode.watchUri(position))) vm.pauseForYouTube()
            }) { id ->
            choosingEpisode = false
            if (id != state.item?.id) onEpisode(id)
        }
    }
    if (settingsOpen) {
        VideoSettingsSheet(
            state = state,
            captionSize = settings.fullscreenCaptionSize,
            captionLength = settings.fullscreenCaptionLength,
            compactCaption = LocalWindowInfo.current.containerDpSize.height < 360.dp,
            vm = vm,
            onDismiss = { settingsOpen = false },
            downloadState = downloads[state.item?.id],
            onReadingAppearance = if (state.readMode) ({ settingsOpen = false; appearanceSaveFailed = false; appearanceOpen = true }) else null
        )
    }
    if (appearanceOpen) {
        ReaderTypographySheet(
            settings = settings,
            previewText = state.displayedCues.getOrNull(activeCueIndex(state.displayedCues, state.positionMs) ?: 0)?.text.orEmpty(),
            saving = savingAppearance,
            saveError = if (appearanceSaveFailed) appearanceFailure else null,
            onApply = { reading, theme ->
                if (!savingAppearance) {
                    savingAppearance = true
                    appearanceSaveFailed = false
                    scope.launch {
                        try {
                            if (vm.saveReadingAppearance(reading, theme)) appearanceOpen = false
                            else appearanceSaveFailed = true
                        } finally { savingAppearance = false }
                    }
                }
            },
            onDismiss = { if (!savingAppearance) appearanceOpen = false }
        )
    }

    val lookup = state.lookup
    if (lookup != null) {
        val context = LocalContext.current
        key(lookup.context) {
            LearningPopup(
                context = lookup.context,
                settings = settings,
                session = vm.learningSession,
                dictionary = vm.dictionary,
                speech = speech,
                onClose = vm::dismissLookup,
                onCancel = vm::dismissLookup,
                onAdjust = null,
                initialDictionary = (state.phase as? VideoPhase.Failed)?.kind == VideoFailureKind.Network,
                onReplay = if (state.phase == VideoPhase.Ready) vm::replayLookupCue else null,
                onDictionaryFailure = vm::recordDictionaryFailure,
                placement = if (landscape || fullscreen) LearningPopupPlacement.Center else LearningPopupPlacement.Bottom,
                onOpenSettings = {
                    // Leaving the player closes the lookup and keeps playback paused.
                    context.startActivity(MainActivity.modelSettingsIntent(context).setFlags(0))
                },
                onReadableContent = { readable -> vm.onLookupReadable(lookup.context, readable) }
            )
        }
    }
}

@Composable
private fun PortraitPlayer(
    state: VideoPlaybackState,
    reading: ReaderPreferences,
    player: Player,
    vm: VideoViewModel,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onEpisodes: (() -> Unit)?,
    onFullscreen: (() -> Unit)?
) {
    var locateRequest by rememberSaveable(state.item?.id) { mutableIntStateOf(0) }
    fun locateCaption() { locateRequest++ }
    val previous = { vm.previousCue(); locateCaption() }
    val next = { vm.nextCue(); locateCaption() }
    Box(Modifier.fillMaxSize()) {
        val ready = state.phase == VideoPhase.Ready
        when {
            state.phase is VideoPhase.Failed -> {
                Column(Modifier.fillMaxSize()) {
                    VideoTopBar(state.item?.title.orEmpty(), onBack, onSettings, true, onEpisodes = onEpisodes,
                        modeMenu = { VideoModeMenu(state, { vm.setReadMode(false) }, { vm.setReadMode(true) }) },
                        hasItem = state.item != null, landscape = false,
                        trailingIcon = PeekturnIcons.Fullscreen,
                        trailingDescription = stringResource(R.string.video_ui_fullscreen),
                        onTrailing = onFullscreen)
                    FailureContent(state, state.phase.kind, vm, landscape = false, Modifier.weight(1f).fillMaxWidth())
                }
            }
            !ready && state.item == null -> {
                Column(Modifier.fillMaxSize()) {
                    VideoTopBar("", onBack, onSettings, true, onEpisodes = onEpisodes,
                        modeMenu = { VideoModeMenu(state, { vm.setReadMode(false) }, { vm.setReadMode(true) }) },
                        hasItem = false, landscape = false,
                        trailingIcon = PeekturnIcons.Fullscreen,
                        trailingDescription = stringResource(R.string.video_ui_fullscreen),
                        onTrailing = onFullscreen)
                    LoadingPanel(Modifier.weight(1f).fillMaxWidth())
                }
            }
            else -> {
                val configuration = LocalConfiguration.current
                val videoHeight = minOf(
                    (configuration.screenWidthDp.dp - 24.dp).coerceAtLeast(1.dp) / state.aspectRatio.coerceAtLeast(0.2f),
                    (configuration.screenHeightDp * 0.45f).dp
                )
                val topBar: @Composable (Boolean) -> Unit = { applyInsets ->
                    VideoTopBar(state.item?.title.orEmpty(), onBack, onSettings, true, onEpisodes = onEpisodes,
                        modeMenu = { VideoModeMenu(state, { vm.setReadMode(false) }, { vm.setReadMode(true) }) },
                        hasItem = ready, landscape = false,
                        trailingIcon = PeekturnIcons.Fullscreen,
                        trailingDescription = stringResource(R.string.video_ui_fullscreen),
                        onTrailing = onFullscreen,
                        trailingEnabled = !state.modeSaving, trailingBusy = state.modeSaving,
                        applySystemInsets = applyInsets)
                }
                val captions: @Composable (Modifier) -> Unit = { modifier ->
                    CaptionPanel(state, reading, vm, locateRequest,
                        onPlayCue = { index -> vm.playCue(index); locateCaption() }, modifier = modifier)
                }
                val transport: @Composable (Boolean) -> Unit = { applyInsets ->
                    PortraitTools(state, { vm.seekTo(it); locateCaption() }, previous, vm::togglePlay, next, vm::setSpeed,
                        onLocate = ::locateCaption,
                        applyNavigationInsets = applyInsets)
                }
                if (state.readMode) {
                    VideoReadingLayout(
                        immersive = reading.immersive,
                        toolsVisible = !ready || state.toolsVisible,
                        onToggleTools = vm::toggleTools,
                        content = { captions(Modifier.fillMaxSize()) },
                        topBar = { topBar(false) },
                        expandedTransport = {
                            if (ready) transport(false) else LinearProgressIndicator(Modifier.fillMaxWidth())
                        },
                        compactTransport = { if (ready) VideoCompactTransport(state, previous, vm::togglePlay, next) }
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        topBar(true)
                        if (!state.audioOnly) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .height(videoHeight)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black)
                            ) {
                                if (ready) PlayerSurface(player, Modifier.matchParentSize())
                                if (!ready || state.awaitingFirstFrame) OpeningPicture(state, Modifier.matchParentSize())
                                if (ready) PictureTapLayer(vm, Modifier.matchParentSize())
                            }
                        }
                        if (state.audioOnly && !ready) LinearProgressIndicator(Modifier.fillMaxWidth())
                        captions(Modifier.weight(1f).fillMaxWidth())
                    }
                    if (ready && (state.toolsVisible || state.audioOnly)) {
                        Box(Modifier.align(Alignment.BottomCenter)) { transport(true) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenPlayer(
    window: Window,
    captionSize: FullscreenCaptionSize,
    captionLength: FullscreenCaptionLength,
    state: VideoPlaybackState,
    player: Player,
    vm: VideoViewModel,
    onSettings: () -> Unit,
    onEpisodes: (() -> Unit)?,
    onExitFullscreen: () -> Unit
) {
    DisposableEffect(window) {
        val original = window.attributes.screenBrightness
        onDispose {
            if (window.attributes.screenBrightness != original) {
                window.attributes = window.attributes.apply { screenBrightness = original }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (val phase = state.phase) {
            VideoPhase.Idle, VideoPhase.Loading -> {
                if (state.item == null) LoadingPanel(Modifier.fillMaxSize(), onBlack = true)
                else OpeningPicture(state, Modifier.fillMaxSize())
            }
            is VideoPhase.Failed -> {
                FailureContent(state, phase.kind, vm, landscape = true, Modifier.fillMaxSize())
            }
            VideoPhase.Ready -> {
                PlayerSurface(player, Modifier.matchParentSize())
                if (state.awaitingFirstFrame) OpeningPicture(state, Modifier.matchParentSize())
                FullscreenPictureGestures(window, vm::toggleTools, vm::seekBy, Modifier.matchParentSize())
                FullscreenOverlay(
                    state = state,
                    captionSize = captionSize,
                    captionLength = captionLength,
                    onSeek = vm::seekTo,
                    onPrevious = vm::previousCue,
                    onTogglePlay = vm::togglePlay,
                    onNext = vm::nextCue,
                    onReplayCue = vm::playCue,
                    onSpeed = vm::setSpeed,
                    onReadMode = vm::setReadMode,
                    onSettings = onSettings,
                    onEpisodes = onEpisodes,
                    onExitFullscreen = onExitFullscreen,
                    onLookup = vm::openLookup
                )
            }
        }
        if (state.phase !is VideoPhase.Ready) {
            VideoTopBar(state.item?.title.orEmpty(), onExitFullscreen, onSettings, true, onEpisodes = onEpisodes,
                modeMenu = { VideoModeMenu(state, { vm.setReadMode(false) }, { vm.setReadMode(true) }, onDark = true) },
                hasItem = state.item != null, landscape = true,
                trailingIcon = PeekturnIcons.ExitFullscreen,
                trailingDescription = stringResource(R.string.video_ui_exit_fullscreen),
                onTrailing = onExitFullscreen)
        }
    }
}

@Composable
internal fun VideoTopBar(
    title: String,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    controlsVisible: Boolean,
    hasItem: Boolean,
    landscape: Boolean,
    trailingIcon: ImageVector,
    trailingDescription: String,
    onTrailing: (() -> Unit)?,
    trailingEnabled: Boolean = true,
    trailingBusy: Boolean = false,
    applySystemInsets: Boolean = true,
    onEpisodes: (() -> Unit)? = null,
    modeMenu: (@Composable () -> Unit)? = null,
    safeDrawingInsets: WindowInsets = WindowInsets.safeDrawing
) {
    if (!controlsVisible) return
    val foreground = if (landscape) Color.White else MaterialTheme.colorScheme.onSurface
    val glass = LocalLiquidGlass.current
    var showingTitle by rememberSaveable(title) { mutableStateOf(false) }
    val safePadding = safeDrawingInsets.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val symmetricSafeHorizontal = maxOf(
        safePadding.calculateLeftPadding(layoutDirection),
        safePadding.calculateRightPadding(layoutDirection)
    )
    val titleAction = when {
        onEpisodes != null -> Modifier
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.playlist_episodes), onClick = onEpisodes)
            .heightIn(min = 48.dp)
        title.isNotBlank() -> Modifier
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.video_ui_full_title)) { showingTitle = true }
            .heightIn(min = 48.dp)
        else -> Modifier
    }
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (landscape) {
                    Modifier
                        .background(VideoScrim)
                        .padding(
                            top = safePadding.calculateTopPadding(),
                            start = symmetricSafeHorizontal,
                            end = symmetricSafeHorizontal
                        )
                } else {
                    Modifier
                        .background(glass.glassFillStrong)
                        .then(if (applySystemInsets) Modifier.statusBarsPadding() else Modifier)
                }
            )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(
                    start = if (landscape) 8.dp else 4.dp,
                    end = if (landscape) 8.dp else 4.dp,
                    top = if (landscape) 0.dp else 4.dp,
                    bottom = if (landscape) 0.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    PeekturnIcons.Back,
                    contentDescription = stringResource(R.string.video_ui_back),
                    tint = foreground
                )
            }
            Column(
                Modifier.weight(1f).then(titleAction),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    title.ifBlank { stringResource(R.string.video_ui_title) },
                    style = MaterialTheme.typography.titleMedium,
                    color = foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onEpisodes != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.playlist_episodes),
                        style = MaterialTheme.typography.labelMedium,
                        color = foreground
                    )
                    Icon(PeekturnIcons.ChevronDown, null, Modifier.size(16.dp), tint = foreground)
                }
            }
            modeMenu?.invoke()
            IconButton(onClick = onSettings, enabled = hasItem, modifier = Modifier.size(48.dp)) {
                Icon(
                    PeekturnIcons.Sliders,
                    contentDescription = stringResource(R.string.video_ui_settings),
                    tint = if (hasItem) foreground else foreground.copy(alpha = 0.38f)
                )
            }
            if (onTrailing != null) IconButton(onClick = onTrailing, enabled = trailingEnabled, modifier = Modifier.size(48.dp)) {
                if (trailingBusy) CircularProgressIndicator(
                    Modifier.size(20.dp).semantics { contentDescription = trailingDescription },
                    strokeWidth = 2.dp
                )
                else Icon(trailingIcon, contentDescription = trailingDescription, tint = foreground)
            }
        }
    }
    if (showingTitle) VideoTitleDialog(title, onDismiss = { showingTitle = false })
}

@Composable
private fun PictureTapLayer(vm: VideoViewModel, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val description = stringResource(R.string.video_ui_toggle_controls)
    Box(
        modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = description
            ) { vm.toggleTools() }
            .semantics { contentDescription = description }
    )
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerSurface(player: Player, modifier: Modifier) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShutterBackgroundColor(android.graphics.Color.BLACK)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
            }
        },
        update = { view -> view.player = player },
        onRelease = { view -> view.player = null },
        modifier = modifier
    )
}

@Composable
private fun OpeningPicture(state: VideoPlaybackState, modifier: Modifier) {
    val poster = rememberVideoThumbnail(videoThumbnailUrls(state.item?.videoId, state.item?.thumbnailUrl))
    val loading = stringResource(R.string.video_ui_loading)
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (poster != null) {
            Image(poster, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            Spacer(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.25f)))
        }
        CircularProgressIndicator(
            Modifier.size(24.dp).semantics { contentDescription = loading },
            color = Color.White,
            strokeWidth = 2.dp
        )
        if (state.positionMs > 0) {
            Surface(
                Modifier.align(Alignment.BottomStart).padding(8.dp),
                shape = RoundedCornerShape(6.dp),
                color = VideoScrim,
                contentColor = Color.White
            ) {
                Text(
                    formatClock(state.positionMs),
                    Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun LoadingPanel(modifier: Modifier, onBlack: Boolean = false) {
    val color = if (onBlack) Color.White else MaterialTheme.colorScheme.onBackground
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = if (onBlack) Color.White else MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.video_ui_loading), color = color, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * A media failure is never dressed as a playable surface. The stored title and any readable cached
 * subtitles remain; there is no transport, no seek and no synthetic progress.
 */
@Composable
private fun FailureContent(
    state: VideoPlaybackState,
    kind: VideoFailureKind,
    vm: VideoViewModel,
    landscape: Boolean,
    modifier: Modifier
) {
    val cues = state.displayedCues
    val frame = if (landscape) {
        modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(start = 24.dp, end = 24.dp, top = 72.dp, bottom = 16.dp)
    } else {
        modifier.fillMaxWidth().padding(24.dp)
    }
    val recovery: @Composable () -> Unit = {
        if (state.audioOnly && !state.audioAvailable && kind == VideoFailureKind.Unsupported) {
            Text(stringResource(R.string.video_ui_audio_unavailable))
            TextButton(onClick = { vm.setAudioOnly(false) }) { Text(stringResource(R.string.video_ui_watch_video)) }
        } else {
            FailureMessage(kind, vm.recoveryVideoLink(), showSource = state.item?.title.isNullOrBlank(), onRetry = vm::retryLoad)
        }
    }
    if (cues.isEmpty()) {
        BoxWithConstraints(frame, contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                content = { recovery() }
            )
        }
    } else {
        Column(frame, horizontalAlignment = Alignment.CenterHorizontally) {
            recovery()
            val document = state.captions
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.video_ui_cached_captions_notice), style = MaterialTheme.typography.labelMedium)
                if (document != null) Text(
                    stringResource(
                        R.string.video_ui_track_label,
                        localizedLanguageName(document.language, LocalConfiguration.current.locales[0])
                            ?: stringResource(R.string.video_ui_unknown_language),
                        stringResource(if (document.automatic) R.string.video_ui_track_auto else R.string.video_ui_track_manual)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            val active = activeCueIndex(cues, state.positionMs)
            val list = key(state.item?.id, state.selectedTrackId) {
                rememberCaptionListState(
                    active ?: navigationCueIndex(cues, state.positionMs) ?: 0,
                    playRequested = false,
                    lookupOpen = state.lookup != null,
                    locateRequest = 0
                )
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                itemsIndexed(cues, key = { _, cue -> cue.id }) { index, cue ->
                    VideoTranscriptRow(
                        cue,
                        state.lookup?.takeIf { it.cueId == cue.id }?.selection,
                        current = active == index,
                        onPlay = null,
                        onLookup = { vm.openLookup(cue.id, it) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun FailureMessage(
    kind: VideoFailureKind,
    link: VideoLink?,
    showSource: Boolean = true,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val verify = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) onRetry()
    }
    val externalSignIn = kind == VideoFailureKind.SignInRequired && link != null
    LiquidGlassCard(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        strong = true,
        elevation = 4.dp
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.video_ui_playback_failure_title), style = MaterialTheme.typography.titleMedium)
            if (link != null && showSource) {
                Text(
                    "youtu.be/${link.videoId}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(stringResource(videoFailureMessage(kind)), style = MaterialTheme.typography.bodyMedium)
            if (kind != VideoFailureKind.InvalidLink) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (link != null && externalSignIn) {
                        Button(
                            onClick = { openYouTubePage(context, link.watchUri()) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.video_ui_open_youtube))
                        }
                    } else if (link != null && kind == VideoFailureKind.Verification) {
                        Button(
                            onClick = {
                                verify.launch(Intent(context, VideoVerificationActivity::class.java).apply {
                                    data = link.watchUri()
                                })
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.video_ui_verify_youtube)) }
                    }
                    TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(if (externalSignIn) R.string.video_ui_retry_here else R.string.video_ui_retry))
                    }
                }
            }
        }
    }
}

internal fun videoFailureMessage(kind: VideoFailureKind): Int = when (kind) {
    VideoFailureKind.InvalidLink -> R.string.video_ui_error_invalid_link
    VideoFailureKind.Network -> R.string.video_ui_error_network
    VideoFailureKind.Unavailable -> R.string.video_ui_error_unavailable
    VideoFailureKind.Restricted -> R.string.video_ui_error_restricted
    VideoFailureKind.Unsupported -> R.string.video_ui_error_unsupported
    VideoFailureKind.Captions -> R.string.video_ui_error_captions
    VideoFailureKind.Provider -> R.string.video_ui_error_provider
    VideoFailureKind.Storage -> R.string.video_ui_error_storage
    VideoFailureKind.SignInRequired -> R.string.video_ui_error_sign_in
    VideoFailureKind.Verification -> R.string.video_ui_error_verification
}

@Composable
internal fun PortraitTools(
    state: VideoPlaybackState,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onLocate: () -> Unit = {},
    applyNavigationInsets: Boolean = true
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        strong = true,
        elevation = 6.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (applyNavigationInsets) Modifier.navigationBarsPadding() else Modifier)
                .height(if (state.readMode) ReadingToolsHeight else PortraitToolsHeight)
                .padding(horizontal = 12.dp)
        ) {
            if (!state.readMode) Row(
                Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactClock(formatClock(state.positionMs))
                SeekBar(state, onSeek, compact = true, modifier = Modifier.weight(1f))
                CompactClock(if (state.durationMs > 0L) formatClock(state.durationMs) else "--:--")
            }
            Row(
                Modifier.fillMaxWidth().height(if (state.readMode) ReadingToolsHeight else 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Equal side slots keep play centred, with separate hit areas for all five actions.
                Box(Modifier.width(56.dp)) {
                    PeekturnIconButton(
                        icon = PeekturnIcons.Follow,
                        description = stringResource(R.string.video_ui_locate_caption),
                        onClick = onLocate,
                        enabled = state.displayedCues.isNotEmpty()
                    )
                }
                CueButton(
                    PeekturnIcons.Previous,
                    stringResource(R.string.video_ui_previous_subtitle),
                    enabled = previousCueIndex(state.displayedCues, state.positionMs) != null,
                    onClick = onPrevious
                )
                PlayButton(state, onTogglePlay, size = 48.dp)
                CueButton(
                    PeekturnIcons.Next,
                    stringResource(R.string.video_ui_next_subtitle),
                    enabled = nextCueIndex(state.displayedCues, state.positionMs) != null,
                    onClick = onNext
                )
                SpeedControl(state.speed, onSpeed, compact = true)
            }
        }
    }
}

@Composable
internal fun VideoCompactTransport(
    state: VideoPlaybackState,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier
            .padding(bottom = 4.dp)
            .liquidGlassSurface(CircleShape, strong = true, elevation = 4.dp)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CueButton(
            PeekturnIcons.Previous,
            stringResource(R.string.video_ui_previous_subtitle),
            enabled = previousCueIndex(state.displayedCues, state.positionMs) != null,
            onClick = onPrevious
        )
        PlayButton(state, onTogglePlay, size = 48.dp)
        CueButton(
            PeekturnIcons.Next,
            stringResource(R.string.video_ui_next_subtitle),
            enabled = nextCueIndex(state.displayedCues, state.positionMs) != null,
            onClick = onNext
        )
    }
}

@Composable
internal fun FullscreenOverlay(
    state: VideoPlaybackState,
    captionSize: FullscreenCaptionSize = FullscreenCaptionSize.MEDIUM,
    captionLength: FullscreenCaptionLength = FullscreenCaptionLength.STANDARD,
    onSeek: (Long) -> Unit = {},
    onPrevious: () -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onReplayCue: (Int) -> Unit = {},
    onSpeed: (Float) -> Unit = {},
    onReadMode: (Boolean) -> Unit = {},
    onSettings: () -> Unit = {},
    onEpisodes: (() -> Unit)? = null,
    onExitFullscreen: () -> Unit = {},
    onLookup: (Int, CaptionSelection) -> Unit = { _, _ -> },
    safeDrawingInsets: WindowInsets = WindowInsets.safeDrawing
) {
    val safeBottom = safeDrawingInsets.asPaddingValues().calculateBottomPadding()
    val landscapeBottomClearance by animateDpAsState(
        targetValue = if (state.toolsVisible) {
            landscapeCaptionLiftedBottom(safeBottom)
        } else {
            landscapeCaptionRestingBottom(safeBottom)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "landscapeCaptionBottomClearance"
    )
    Box(Modifier.fillMaxSize()) {
        FullscreenCaptions(
            state = state,
            size = captionSize,
            length = captionLength,
            landscapeBottomClearance = landscapeBottomClearance,
            safeDrawingInsets = safeDrawingInsets,
            onLookup = onLookup
        )
        if (state.toolsVisible) {
            FullscreenChrome(
                state = state,
                captionSize = captionSize,
                onSeek = onSeek,
                onPrevious = onPrevious,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onReplayCue = onReplayCue,
                onSpeed = onSpeed,
                onReadMode = onReadMode,
                onSettings = onSettings,
                onEpisodes = onEpisodes,
                onExitFullscreen = onExitFullscreen,
                safeDrawingInsets = safeDrawingInsets
            )
        }
    }
}

@Composable
private fun FullscreenChrome(
    state: VideoPlaybackState,
    captionSize: FullscreenCaptionSize,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onReplayCue: (Int) -> Unit,
    onSpeed: (Float) -> Unit,
    onReadMode: (Boolean) -> Unit,
    onSettings: () -> Unit,
    onEpisodes: (() -> Unit)?,
    onExitFullscreen: () -> Unit,
    safeDrawingInsets: WindowInsets = WindowInsets.safeDrawing
) {
    // Bottom timeline bar anchors cleanly at the bottom (YouTube-style), while landscape captions
    // lift above it via bottomClearance. Center transport clears the lifted 2-line caption band.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = maxHeight > maxWidth
        val footerHeight = if (portrait) FullscreenFooterHeight else LandscapeFullscreenFooterHeight
        val safePadding = safeDrawingInsets.asPaddingValues()
        val safeBottom = safePadding.calculateBottomPadding()
        val safeTop = safePadding.calculateTopPadding()
        val layoutDirection = LocalLayoutDirection.current
        val symmetricSafeHorizontal = maxOf(
            safePadding.calculateLeftPadding(layoutDirection),
            safePadding.calculateRightPadding(layoutDirection)
        )
        val liftedCaptionBottom = if (portrait) 0.dp else {
            val pictureHeight = minOf(maxHeight, maxWidth / state.aspectRatio)
            val bottomBand = (maxHeight - pictureHeight) / 2
            maxOf(bottomBand, landscapeCaptionLiftedBottom(safeBottom))
        }
        val captionTopReserve = if (portrait) 0.dp else {
            val line = with(LocalDensity.current) {
                fullscreenCaptionStyle(captionSize, maxHeight < 360.dp).lineHeight.toDp()
            }
            liftedCaptionBottom + line * 2 + CaptionControlsGap
        }
        val transportY = if (portrait) 0.dp else {
            val minCenterY = safeTop + 56.dp + FullscreenPlaySize / 2 + CaptionControlsGap
            val maxCenterY = maxHeight - captionTopReserve - FullscreenPlaySize / 2
            minOf(maxHeight / 2, maxCenterY.coerceAtLeast(minCenterY)) - maxHeight / 2
        }
        val timelineShape = RoundedCornerShape(24.dp)
        val timelineTapBlocker = remember { MutableInteractionSource() }
        val timelineOuterHorizontal = symmetricSafeHorizontal + if (portrait) 12.dp else LandscapeTimelineHorizontalMargin
        val timelineOuterBottom = if (portrait) safeBottom else landscapeTimelineBottomPadding(safeBottom)
        Box(Modifier.fillMaxWidth().align(Alignment.TopCenter).testTag("fullscreen-top-bar")) {
            VideoTopBar(
                title = state.item?.title.orEmpty(),
                onBack = onExitFullscreen,
                onSettings = onSettings,
                onEpisodes = onEpisodes,
                modeMenu = { VideoModeMenu(state, { onReadMode(false) }, { onReadMode(true) }, onDark = true) },
                controlsVisible = true,
                hasItem = state.item != null,
                landscape = true,
                trailingIcon = PeekturnIcons.ExitFullscreen,
                trailingDescription = stringResource(R.string.video_ui_exit_fullscreen),
                onTrailing = onExitFullscreen,
                safeDrawingInsets = safeDrawingInsets
            )
        }
        Row(
            Modifier
                .align(Alignment.Center)
                .offset(y = transportY)
                .testTag("fullscreen-transport"),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CueButton(
                PeekturnIcons.Previous,
                stringResource(R.string.video_ui_previous_subtitle),
                enabled = previousCueIndex(state.displayedCues, state.positionMs) != null,
                onDark = true,
                onClick = onPrevious
            )
            PlayButton(state, onTogglePlay, size = FullscreenPlaySize, overlay = true)
            CueButton(
                PeekturnIcons.Next,
                stringResource(R.string.video_ui_next_subtitle),
                enabled = nextCueIndex(state.displayedCues, state.positionMs) != null,
                onDark = true,
                onClick = onNext
            )
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = timelineOuterHorizontal,
                    end = timelineOuterHorizontal,
                    bottom = timelineOuterBottom
                )
                .testTag("fullscreen-timeline-bar")
                .height(footerHeight)
                .clip(timelineShape)
                .background(VideoScrim, timelineShape)
                .border(BorderStroke(1.dp, VideoBarRim), timelineShape)
                .clickable(interactionSource = timelineTapBlocker, indication = null) {}
                .padding(start = if (portrait) 14.dp else 18.dp, end = if (portrait) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimeText(state.positionMs, state.durationMs, color = Color.White)
            Box(Modifier.weight(1f)) { SeekBar(state, onSeek, light = true, compact = true) }
            val cues = state.displayedCues
            if (cues.isNotEmpty()) {
                val current = activeCueIndex(cues, state.positionMs)
                IconButton(onClick = { current?.let(onReplayCue) }, enabled = current != null, modifier = Modifier.size(48.dp)) {
                    Icon(
                        PeekturnIcons.Replay,
                        stringResource(R.string.learning_popup_replay_sentence),
                        Modifier.size(20.dp),
                        tint = Color.White.copy(alpha = if (current != null) 1f else .32f)
                    )
                }
            }
            SpeedControl(state.speed, onSpeed, light = true, compact = true)
        }
    }
}

@Composable
internal fun VideoModeMenu(
    state: VideoPlaybackState,
    onWatch: () -> Unit,
    onRead: () -> Unit,
    onDark: Boolean = false
) {
    val modeLabel = stringResource(R.string.video_ui_mode_title)
    val watchLabel = stringResource(R.string.video_ui_mode_watch)
    val readLabel = stringResource(R.string.video_ui_read)
    val ready = state.phase is VideoPhase.Ready
    val watchSelected = !state.readMode
    val readSelected = state.readMode
    val watchEnabled = !state.modeSaving && state.item != null && (ready || state.readMode || state.audioOnly)
    val readEnabled = !state.modeSaving && ready && state.audioAvailable && state.displayedCues.isNotEmpty()
    val pillModifier = if (onDark) {
        Modifier
            .clip(CircleShape)
            .background(VideoScrimStrong, CircleShape)
            .border(BorderStroke(1.dp, VideoScrimRim), CircleShape)
    } else {
        Modifier.liquidGlassSurface(CircleShape, strong = false, elevation = 1.dp)
    }
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .padding(horizontal = 2.dp)
            .semantics { contentDescription = modeLabel },
        contentAlignment = Alignment.Center
    ) {
        Row(
            pillModifier
                .height(34.dp)
                .padding(3.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            VideoModeSegment(
                icon = if (watchSelected) PeekturnIcons.VideoFilled else PeekturnIcons.Video,
                description = watchLabel,
                selected = watchSelected,
                enabled = watchEnabled,
                onDark = onDark,
                onClick = onWatch
            )
            VideoModeSegment(
                icon = if (readSelected) PeekturnIcons.BookOpenFilled else PeekturnIcons.BookOpen,
                description = readLabel,
                selected = readSelected,
                enabled = readEnabled,
                onDark = onDark,
                onClick = onRead
            )
        }
    }
}

@Composable
private fun VideoModeSegment(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    enabled: Boolean,
    onDark: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val activeBg = if (onDark) Color.White else colors.primary
    val tint = when {
        selected && onDark -> Color(0xFF0F141E)
        selected -> colors.onPrimary
        onDark -> Color.White.copy(alpha = if (enabled) 0.80f else 0.32f)
        else -> colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.36f)
    }
    Box(
        Modifier
            .width(34.dp)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(if (selected) activeBg else Color.Transparent, CircleShape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
            tint = tint
        )
    }
}

@Composable
private fun CompactClock(value: String) {
    Text(
        value,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false
    )
}

@Composable
private fun TimeText(positionMs: Long, durationMs: Long, color: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    Text(
        stringResource(
            R.string.video_ui_time_position,
            formatClock(positionMs),
            if (durationMs > 0L) formatClock(durationMs) else "--:--"
        ),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(
    state: VideoPlaybackState,
    onSeek: (Long) -> Unit,
    light: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs
    val enabled = duration > 0L
    val value = (scrub ?: state.positionMs.toFloat()).coerceIn(0f, duration.coerceAtLeast(1L).toFloat())
    val interaction = remember { MutableInteractionSource() }
    val thumbColor = if (light) Color.White else MaterialTheme.colorScheme.onSurface
    val colors = SliderDefaults.colors(
        thumbColor = thumbColor,
        activeTrackColor = if (light) Color.White else MaterialTheme.colorScheme.primary,
        inactiveTrackColor = if (light) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
    Slider(
        value = if (enabled) value else 0f,
        onValueChange = { if (enabled) scrub = it },
        onValueChangeFinished = {
            scrub?.let { onSeek(it.toLong()) }
            scrub = null
        },
        enabled = enabled,
        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
        modifier = modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 36.dp),
        colors = colors,
        interactionSource = interaction,
        thumb = {
            // Fill the bounded touch row so Material's thumb slot cannot top-align the circle.
            if (compact) Box(Modifier.width(10.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(10.dp).background(thumbColor.copy(alpha = if (enabled) 1f else 0.38f), CircleShape))
            } else SliderDefaults.Thumb(interactionSource = interaction, colors = colors, enabled = enabled)
        },
        track = { slider ->
            if (compact) SliderDefaults.Track(
                sliderState = slider,
                modifier = Modifier.height(3.dp),
                colors = colors,
                enabled = enabled,
                thumbTrackGapSize = 0.dp,
                drawStopIndicator = null
            ) else SliderDefaults.Track(sliderState = slider, colors = colors, enabled = enabled)
        }
    )
}

@Composable
private fun SpeedControl(speed: Float, onSpeed: (Float) -> Unit, light: Boolean = false, compact: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    val label = speedText(speed)
    val description = stringResource(R.string.video_ui_speed)
    Box {
        TextButton(
            onClick = { open = true },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .then(if (compact) Modifier.width(56.dp) else Modifier)
                .semantics { contentDescription = "$description, $label" },
            contentPadding = if (compact) PaddingValues(horizontal = 4.dp) else ButtonDefaults.TextButtonContentPadding
        ) {
            Text(
                label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                color = if (light) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            videoSpeeds.forEach { option ->
                DropdownMenuItem(
                    text = { Text(speedText(option)) },
                    onClick = { open = false; onSpeed(option) },
                    trailingIcon = if (option == speed) {
                        { Icon(PeekturnIcons.Check, contentDescription = null) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun CueButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onDark: Boolean = false,
    onClick: () -> Unit
) {
    val base = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp)
    ) {
        Box(
            Modifier.then(
                if (onDark) {
                    Modifier
                        .size(38.dp)
                        .background(VideoScrimStrong, CircleShape)
                        .border(BorderStroke(1.dp, VideoScrimRim), CircleShape)
                } else Modifier
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = description,
                modifier = Modifier.size(if (onDark) 20.dp else 23.dp),
                tint = if (enabled) base else base.copy(alpha = 0.32f)
            )
        }
    }
}

@Composable
private fun PlayButton(state: VideoPlaybackState, onTogglePlay: () -> Unit, size: Dp, overlay: Boolean = false) {
    val ended = state.ended
    val playing = state.playRequested && !ended
    val icon = if (playing) PeekturnIcons.PauseFilled else PeekturnIcons.PlayFilled
    val description = stringResource(
        when {
            ended -> R.string.video_ui_replay
            playing -> R.string.video_ui_pause
            else -> R.string.video_ui_play
        }
    )
    if (overlay) {
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .size(size)
                .background(VideoScrimStrong, CircleShape)
                .border(BorderStroke(1.dp, VideoScrimRim), CircleShape)
        ) {
            Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(size * 0.44f))
        }
    } else {
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(size)) {
            LiquidGlassPill(selected = true, elevation = 2.dp, modifier = Modifier.size(40.dp)) {
                Icon(
                    icon,
                    contentDescription = description,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

/** A drag gives the reader the list until they resume playback or request the current cue. */
@Composable
internal fun rememberCaptionListState(
    currentIndex: Int?,
    playRequested: Boolean,
    lookupOpen: Boolean,
    locateRequest: Int
): LazyListState {
    val list = rememberLazyListState()
    var browsing by rememberSaveable(locateRequest) { mutableStateOf(false) }
    var initiallyLocated by remember(list) { mutableStateOf(false) }
    val dragging by list.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragging) { if (dragging) browsing = true }
    // Returning from fullscreen restores a browsed transcript unless playback actually resumed.
    val followingPlayback = playRequested && !lookupOpen
    var previouslyPlaying by rememberSaveable { mutableStateOf(followingPlayback) }
    LaunchedEffect(followingPlayback) {
        if (followingPlayback && !previouslyPlaying) browsing = false
        previouslyPlaying = followingPlayback
    }
    val height by remember { derivedStateOf { list.layoutInfo.viewportSize.height } }
    val count by remember { derivedStateOf { list.layoutInfo.totalItemsCount } }
    val tracking = !browsing && !dragging && !lookupOpen
    LaunchedEffect(currentIndex, tracking, locateRequest, height, count) {
        if (tracking && currentIndex != null && currentIndex in 0 until count && height > 0) {
            val offset = -(height * 0.26f).toInt()
            if (initiallyLocated) list.animateScrollToItem(currentIndex, scrollOffset = offset)
            else list.scrollToItem(currentIndex, scrollOffset = offset)
            initiallyLocated = true
        }
    }
    return list
}

@Composable
private fun CaptionPanel(
    state: VideoPlaybackState,
    reading: ReaderPreferences,
    vm: VideoViewModel,
    locateRequest: Int,
    onPlayCue: (Int) -> Unit,
    modifier: Modifier
) {
    val cues = state.displayedCues
    val configuration = LocalConfiguration.current
    val actionsEnabled = state.phase is VideoPhase.Ready
    val density = LocalDensity.current
    val metrics = readerTextMetrics(reading, configuration.screenWidthDp.toFloat())
    val readingFamily = rememberReaderFontFamily(reading.fontFamily)
    val paragraphGap = with(density) { metrics.paragraphGapSp.sp.toDp() }
    val maximumTextWidth = with(density) { metrics.maximumWidthSp.sp.toDp() }
    val activeIndex = activeCueIndex(cues, state.positionMs)
    // Gaps have no highlighted cue, but a seek still brings the nearby transcript into view.
    val followIndex = activeIndex ?: navigationCueIndex(cues, state.positionMs)
        ?: 0.takeIf { cues.isNotEmpty() }
    val navigationBottom = if (state.readMode) 0.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = key(state.item?.id, state.selectedTrackId, state.readMode) {
        rememberCaptionListState(followIndex, state.playRequested, state.lookup != null, locateRequest)
    }
    Column(modifier) {
        when {
            state.phase == VideoPhase.Loading && cues.isEmpty() -> Spacer(Modifier.weight(1f))
            state.captionStatus == VideoCaptionStatus.Loading -> CaptionNotice(
                text = stringResource(R.string.video_ui_caption_loading),
                loading = true,
                modifier = Modifier.weight(1f)
            )
            state.captionStatus == VideoCaptionStatus.NoEnglish -> CaptionNotice(
                text = stringResource(R.string.video_ui_no_english_captions),
                loading = false,
                modifier = Modifier.weight(1f)
            )
            state.captionStatus == VideoCaptionStatus.Absent || cues.isEmpty() && state.captionStatus == VideoCaptionStatus.Ready ->
                CaptionNotice(
                    text = stringResource(R.string.video_ui_no_captions),
                    loading = false,
                    modifier = Modifier.weight(1f)
                )
            state.captionStatus == VideoCaptionStatus.Failed -> CaptionFailure(
                text = stringResource(R.string.video_ui_caption_failed),
                onRetry = vm::retryCaptions,
                modifier = Modifier.weight(1f)
            )
            cues.isEmpty() -> CaptionNotice(
                text = stringResource(R.string.video_ui_caption_loading),
                loading = true,
                modifier = Modifier.weight(1f)
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .then(if (state.readMode) Modifier.widthIn(max = maximumTextWidth).align(Alignment.CenterHorizontally) else Modifier)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = if (state.readMode) metrics.sidePaddingDp.dp else 12.dp,
                    end = if (state.readMode) metrics.sidePaddingDp.dp else 12.dp,
                    top = if (state.readMode) metrics.topPaddingDp.dp else 6.dp,
                    bottom = if (state.readMode) metrics.bottomPaddingDp.dp + navigationBottom
                    else PortraitToolsHeight + CaptionControlsGap + navigationBottom
                ),
                verticalArrangement = Arrangement.spacedBy(if (state.readMode) paragraphGap else 6.dp)
            ) {
                itemsIndexed(cues, key = { _, cue -> cue.id }) { index, cue ->
                    val current = index == activeIndex
                    val selection = state.lookup?.takeIf { it.cueId == cue.id }?.selection
                    if (state.readMode) {
                        VideoReadingParagraph(
                            cue = cue,
                            selected = selection,
                            current = current,
                            gesturesEnabled = actionsEnabled,
                            onLookup = { vm.openLookup(cue.id, it) },
                            preferences = reading,
                            fontFamily = readingFamily,
                            metrics = metrics,
                            onBlankTap = vm::toggleTools
                        )
                    } else {
                        VideoTranscriptRow(
                            cue = cue,
                            selected = selection,
                            current = current,
                            enabled = actionsEnabled,
                            onPlay = { onPlayCue(index) },
                            onLookup = { vm.openLookup(cue.id, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VideoTranscriptRow(
    cue: CaptionCue,
    selected: CaptionSelection?,
    current: Boolean,
    enabled: Boolean = true,
    onPlay: (() -> Unit)?,
    onLookup: (CaptionSelection) -> Unit
) {
    val replay = current && enabled && onPlay != null
    val playLabel = stringResource(if (replay) R.string.learning_popup_replay_sentence else R.string.video_ui_seek)
    val rowShape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(
                if (current) {
                    Modifier
                        .background(MaterialTheme.colorScheme.activeSentenceBackground, rowShape)
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)), rowShape)
                } else {
                    Modifier
                }
            )
            .then(
                if (onPlay == null) Modifier else Modifier.clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = playLabel,
                    onClick = onPlay
                )
            )
            .heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            (if (cue.timingApproximate) "~ " else "") + formatClock(cue.startMs),
            modifier = Modifier.widthIn(min = 52.dp).alignByBaseline().padding(end = 8.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        CaptionText(
            cue = cue,
            selected = selected,
            highlight = MaterialTheme.colorScheme.primaryContainer,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).alignByBaseline(),
            gesturesEnabled = enabled,
            onLookup = onLookup,
            onBlankTap = null
        )
    }
}

@Composable
private fun CaptionNotice(text: String, loading: Boolean, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.height(12.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CaptionFailure(text: String, onRetry: () -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.video_ui_retry_captions))
        }
    }
}

@Composable
internal fun FullscreenCaptions(
    state: VideoPlaybackState,
    size: FullscreenCaptionSize = FullscreenCaptionSize.MEDIUM,
    length: FullscreenCaptionLength = FullscreenCaptionLength.STANDARD,
    landscapeBottomClearance: Dp? = null,
    safeDrawingInsets: WindowInsets = WindowInsets.safeDrawing,
    onLookup: (Int, CaptionSelection) -> Unit
) {
    val cues = state.displayedCues
    val tapBlocker = remember { MutableInteractionSource() }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val portrait = maxHeight > maxWidth
        // A landscape lookup owns its cue through replay's exact end, a gap and the next cue.
        // Portrait deliberately retains its original clock-based rendering path.
        val index = if (portrait) activeCueIndex(cues, state.positionMs) else
            state.lookup?.let { lookup -> cues.indexOfFirst { it.id == lookup.cueId }.takeIf { it >= 0 } }
                ?: activeCueIndex(cues, state.positionMs)
        val cue = index?.let(cues::getOrNull) ?: return@BoxWithConstraints
        val selection = state.lookup?.takeIf { it.cueId == cue.id }?.selection
        val safePadding = safeDrawingInsets.asPaddingValues()
        val safeBottom = safePadding.calculateBottomPadding()
        if (!portrait) {
            LandscapeFullscreenCaption(
                state = state,
                cue = cue,
                cueIndex = index,
                size = size,
                length = length,
                viewportWidth = maxWidth,
                viewportHeight = maxHeight,
                bottomClearance = landscapeBottomClearance ?: landscapeCaptionRestingBottom(safeBottom),
                safeDrawingInsets = safeDrawingInsets,
                modifier = Modifier.align(Alignment.BottomCenter),
                onLookup = onLookup
            )
            return@BoxWithConstraints
        }
        val horizontalInsets = Modifier.windowInsetsPadding(safeDrawingInsets.only(WindowInsetsSides.Horizontal))
        // Reserve the same space for chrome whether it is currently visible or hidden.
        val footer = safeBottom + FullscreenFooterHeight + CaptionControlsGap
        val captionWidth = 760.dp
        val captionStyle = fullscreenCaptionStyle(size, compact = maxHeight < 360.dp)

        // PlayerView uses FIT and centers the decoded picture in this same viewport.
        val pictureHeight = minOf(maxHeight, maxWidth / state.aspectRatio)
        val bottomBand = (maxHeight - pictureHeight) / 2
        val transportEnd = maxHeight / 2 + FullscreenPlaySize / 2 + CaptionControlsGap
        val bandStart = maxOf(maxHeight - bottomBand + 8.dp, transportEnd)
        val bandSpace = maxHeight - bandStart - footer
        val line = with(LocalDensity.current) { captionStyle.lineHeight.toDp() }
        val belowPicture = bandSpace >= line + 10.dp
        val position: Modifier
        val captionHeight: Dp
        if (belowPicture) {
            // Anchor the first line to the picture edge. Long captions scroll within the black band.
            position = Modifier.align(Alignment.TopCenter).padding(top = bandStart)
            captionHeight = bandSpace
        } else {
            val bottom = maxOf(bottomBand + (pictureHeight * .09f).coerceIn(12.dp, 64.dp), footer)
            position = Modifier.align(Alignment.BottomCenter).padding(bottom = bottom)
            captionHeight = (maxHeight - transportEnd - bottom).coerceAtLeast(1.dp)
        }
        Surface(
            modifier = position
                .then(horizontalInsets)
                .padding(horizontal = 16.dp)
                .widthIn(max = captionWidth)
                .heightIn(max = captionHeight)
                .clickable(interactionSource = tapBlocker, indication = null) { },
            shape = RoundedCornerShape(8.dp),
            color = CaptionScrim,
            contentColor = Color.White
        ) {
            // Long cues scroll within the space below the central transport.
            key(state.selectedTrackId, cue.id, cue.text) {
                CaptionText(
                    cue = cue,
                    selected = selection,
                    highlight = Color.White.copy(alpha = 0.24f),
                    color = Color.White,
                    fontSize = captionStyle.fontSize,
                    lineHeight = captionStyle.lineHeight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        .verticalScroll(rememberScrollState()),
                    onLookup = { onLookup(cue.id, it) },
                    onBlankTap = null
                )
            }
        }
    }
}

@Composable
private fun LandscapeFullscreenCaption(
    state: VideoPlaybackState,
    cue: CaptionCue,
    cueIndex: Int,
    size: FullscreenCaptionSize,
    length: FullscreenCaptionLength,
    viewportWidth: Dp,
    viewportHeight: Dp,
    bottomClearance: Dp,
    safeDrawingInsets: WindowInsets,
    modifier: Modifier,
    onLookup: (Int, CaptionSelection) -> Unit
) {
    val allSegments = remember(state.captions, state.displayedCues, length) {
        watchingCaptionSegments(state.captions, state.displayedCues, length.watchBudget())
    }
    val segments = allSegments.getOrNull(cueIndex).orEmpty()
    val selection = state.lookup?.takeIf { it.cueId == cue.id }?.selection
    val segmentIndex = (selection?.let { selected ->
        segments.indexOfFirst { selected.start in it.sourceStart until it.sourceEnd }.takeIf { it >= 0 }
    } ?: segments.indexOfLast { it.startMs <= state.positionMs }.coerceAtLeast(0))
    val segment = segments.getOrNull(segmentIndex) ?: return
    val flowing = remember(segment.text) { VideoReadingText.from(segment.text) }
    if (flowing.text.isEmpty()) return
    val density = LocalDensity.current
    val safe = safeDrawingInsets.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val safeHorizontal = maxOf(safe.calculateLeftPadding(direction), safe.calculateRightPadding(direction))
    val pictureHeight = minOf(viewportHeight, viewportWidth / state.aspectRatio)
    val pictureWidth = minOf(viewportWidth, viewportHeight * state.aspectRatio)
    val width = minOf(pictureWidth, (viewportWidth - safeHorizontal * 2).coerceAtLeast(1.dp))
    val bottomBand = (viewportHeight - pictureHeight) / 2
    val bottomPadding = maxOf(bottomBand, bottomClearance)
    val style = LocalTextStyle.current.merge(fullscreenCaptionStyle(size, viewportHeight < 360.dp)).copy(
        textAlign = TextAlign.Center,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))
    val measurer = rememberTextMeasurer()
    val textWidth = with(density) { (width.roundToPx() - 2 * 12.dp.roundToPx()).coerceAtLeast(1) }
    val pages = remember(flowing.text, style, textWidth, measurer) {
        landscapeCaptionPages(flowing.text, measurer, style, textWidth)
    }
    if (pages.isEmpty()) return
    val displayAnchors = remember(segment.anchors, flowing) {
        segment.anchors.map { it.copy(textOffset = flowing.toDisplayOffset(it.textOffset)) }
    }
    val displayEndMs = minOf(segment.endMs, captionDisplayEndMs(state.displayedCues, cueIndex))
    val clockPage = captionPageAtPosition(pages, segment.startMs, displayEndMs, state.positionMs, displayAnchors)
    var manualPage by remember(state.selectedTrackId, cue.id, cue.text, segment.sourceStart, pages) {
        mutableStateOf<Int?>(null)
    }
    var lookupPage by remember(state.selectedTrackId, cue.id, cue.text, segment.sourceStart, pages) {
        mutableStateOf<Int?>(null)
    }
    var previousPosition by remember(state.selectedTrackId, cue.id, cue.text, segment.sourceStart, pages) {
        mutableLongStateOf(state.positionMs)
    }
    LaunchedEffect(state.positionMs, state.isPlaying, selection) {
        if (selection != null) {
            if (lookupPage == null) lookupPage = manualPage ?: clockPage
        } else if (lookupPage != null) {
            manualPage = lookupPage
            lookupPage = null
            if (state.isPlaying) manualPage = null
        } else if (state.isPlaying || previousPosition != state.positionMs) {
            manualPage = null
        }
        previousPosition = state.positionMs
    }
    val pageIndex = (lookupPage ?: manualPage ?: clockPage).coerceIn(0, pages.lastIndex)
    val page = pages[pageIndex]
    val displayText = flowing.text.substring(page.start, page.end)
    val displaySelection = selection?.let {
        val start = maxOf(it.start, segment.sourceStart) - segment.sourceStart
        val end = minOf(it.end, segment.sourceEnd) - segment.sourceStart
        if (start < end) flowing.toDisplay(CaptionSelection(start, end, "")) else null
    }?.let {
        val start = maxOf(it.start, page.start)
        val end = minOf(it.end, page.end)
        if (start < end) CaptionSelection(start - page.start, end - page.start, flowing.text.substring(start, end)) else null
    }
    val previousLabel = stringResource(R.string.video_ui_caption_previous_page)
    val nextLabel = stringResource(R.string.video_ui_caption_next_page)
    val partLabel = stringResource(R.string.video_ui_caption_page, pageIndex + 1, pages.size)
    val canPage = !state.isPlaying && selection == null
    fun turnPage(delta: Int): Boolean {
        val next = (pageIndex + delta).coerceIn(0, pages.lastIndex)
        if (!canPage || next == pageIndex) return false
        manualPage = next
        return true
    }
    Surface(
        modifier = modifier.padding(bottom = bottomPadding).width(width).testTag("landscape-caption-surface")
            .semantics {
                stateDescription = partLabel
                customActions = buildList {
                    if (canPage && pageIndex > 0) add(CustomAccessibilityAction(previousLabel) { turnPage(-1) })
                    if (canPage && pageIndex < pages.lastIndex) add(CustomAccessibilityAction(nextLabel) { turnPage(1) })
                }
            }
            // Match manualPage identity so a paused cue seek cannot retain its old state holder.
            .pointerInput(state.selectedTrackId, cue.id, cue.text, segment.sourceStart, pages, canPage, pageIndex) {
                if (!canPage) return@pointerInput
                var distance = 0f
                detectHorizontalDragGestures(
                    onDragStart = { distance = 0f },
                    onHorizontalDrag = { change, amount -> distance += amount; change.consume() },
                    onDragEnd = { if (kotlin.math.abs(distance) > viewConfiguration.touchSlop) turnPage(if (distance < 0) 1 else -1) })
            },
        shape = RoundedCornerShape(8.dp), color = CaptionScrim, contentColor = Color.White
    ) {
        CaptionText(
            cue = cue.copy(text = displayText), selected = displaySelection,
            highlight = Color.White.copy(alpha = 0.24f), color = Color.White,
            fontSize = style.fontSize, lineHeight = style.lineHeight, textAlign = TextAlign.Center,
            maxLines = 2, trimLineHeight = true, textStyle = style,
            modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().testTag("landscape-caption-page"),
            onLookup = { selected ->
                flowing.toSource(selected.copy(start = selected.start + page.start, end = selected.end + page.start))
                    ?.let { completeCaptionWords(cue.text, it.copy(start = it.start + segment.sourceStart, end = it.end + segment.sourceStart)) }
                    ?.let { original -> lookupPage = pageIndex; manualPage = pageIndex; onLookup(cue.id, original) }
            },
            onBlankTap = null)
    }
}

private fun fullscreenCaptionStyle(size: FullscreenCaptionSize, compact: Boolean) = TextStyle(
    fontSize = (if (compact) 16.sp else 19.sp) * size.scale,
    lineHeight = (if (compact) 19.sp else 26.sp) * size.scale
)

/**
 * One caption line. Tap resolves the word under the finger and looks it up; a blank tap seeks only
 * when the caller says so. Long press selects the word, and dragging extends the phrase; the gesture
 * consumes the selection so a lookup can never also seek or toggle the player chrome.
 */
@Composable
internal fun VideoReadingParagraph(
    cue: CaptionCue,
    selected: CaptionSelection? = null,
    current: Boolean,
    onLookup: (CaptionSelection) -> Unit,
    gesturesEnabled: Boolean = true,
    preferences: ReaderPreferences = ReaderPreferences(),
    fontFamily: FontFamily = rememberReaderFontFamily(preferences.fontFamily),
    metrics: ReaderTextMetrics = readerTextMetrics(preferences, LocalConfiguration.current.screenWidthDp.toFloat()),
    onBlankTap: (() -> Unit)? = null
) {
    val flowing = remember(cue.text) { VideoReadingText.from(cue.text) }
    val displayCue = remember(cue, flowing) { cue.copy(text = flowing.text) }
    CaptionText(
        cue = displayCue,
        selected = flowing.toDisplay(selected),
        highlight = MaterialTheme.colorScheme.primaryContainer,
        color = MaterialTheme.colorScheme.onBackground,
        fontFamily = fontFamily,
        fontSize = metrics.fontSizeSp.sp,
        lineHeight = metrics.lineHeightSp.sp,
        letterSpacing = metrics.letterSpacingEm.em,
        activeBackground = if (current) MaterialTheme.colorScheme.activeSentenceBackground else Color.Unspecified,
        modifier = Modifier.fillMaxWidth(),
        gesturesEnabled = gesturesEnabled,
        onLookup = { flowing.toSource(it)?.let(onLookup) },
        onBlankTap = onBlankTap
    )
}

@Composable
private fun CaptionText(
    cue: CaptionCue,
    selected: CaptionSelection?,
    highlight: Color,
    /** Explicit, because a bare Box does not carry Material's LocalContentColor. */
    color: Color,
    fontSize: TextUnit = 15.sp,
    fontFamily: FontFamily? = null,
    lineHeight: TextUnit = 23.sp,
    textAlign: TextAlign = TextAlign.Start,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    activeBackground: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    trimLineHeight: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier,
    gesturesEnabled: Boolean = true,
    onLookup: (CaptionSelection) -> Unit,
    onBlankTap: (() -> Unit)?
) {
    var layout by remember(cue.id, cue.text) { mutableStateOf<TextLayoutResult?>(null) }
    val currentLayout by rememberUpdatedState(layout)
    val currentLookup by rememberUpdatedState(onLookup)
    val currentBlankTap by rememberUpdatedState(onBlankTap)
    var dragging by remember(cue.id, cue.text) { mutableStateOf<CaptionSelection?>(null) }
    val shown = dragging ?: selected
    val text = remember(cue.text, shown, highlight, activeBackground) {
        buildAnnotatedString {
            append(cue.text)
            if (activeBackground != Color.Unspecified && cue.text.isNotEmpty()) {
                addStyle(SpanStyle(background = activeBackground), 0, cue.text.length)
            }
            if (shown != null && shown.start in 0..shown.end && shown.end <= cue.text.length) {
                addStyle(SpanStyle(background = highlight), shown.start, shown.end)
            }
        }
    }
    Text(
        text,
        modifier = modifier.pointerInput(cue.id, cue.text, gesturesEnabled) {
            if (!gesturesEnabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val layoutResult = currentLayout ?: return@awaitEachGesture
                val anchorOffset = layoutResult.getOffsetForPosition(down.position)
                var longPressed = false
                var moved = false
                var released = false
                var releasedChange: androidx.compose.ui.input.pointer.PointerInputChange? = null
                var selection: CaptionSelection? = null
                val deadline = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
                while (true) {
                    val remaining = deadline - SystemClock.uptimeMillis()
                    val event = if (!longPressed && remaining > 0L) {
                        withTimeoutOrNull(remaining) { awaitPointerEvent() }
                    } else {
                        awaitPointerEvent()
                    }
                    if (event == null) {
                        longPressed = true
                        selection = wordSelectionAt(cue.text, anchorOffset)
                        dragging = selection
                        continue
                    }
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        released = true
                        releasedChange = change
                        break
                    }
                    if (!longPressed && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        moved = true
                        break
                    }
                    if (longPressed) {
                        val focus = layoutResult.getOffsetForPosition(change.position)
                        selection = phraseSelection(cue.text, anchorOffset, focus)
                        dragging = selection
                        change.consume()
                    }
                }
                dragging = null
                when {
                    longPressed -> selection?.let { releasedChange?.consume(); currentLookup(it) }
                    released && !moved -> {
                        val candidate = wordSelectionAt(
                            cue.text,
                            layoutResult.getOffsetForPosition(down.position)
                        )
                        // Compose clamps a tap past the end of a short line to the nearest
                        // character; only a point inside a rendered glyph may open a lookup.
                        val glyphs = candidate?.let { selection ->
                            (selection.start until selection.end).map { layoutResult.getBoundingBox(it) }
                        }.orEmpty()
                        val word = wordHit(candidate, glyphs, down.position)
                        if (word != null) {
                            releasedChange?.consume()
                            currentLookup(word)
                        } else if (currentBlankTap != null) {
                            releasedChange?.consume()
                            currentBlankTap?.invoke()
                        }
                    }
                }
            }
        },
        color = color,
        fontSize = fontSize,
        fontFamily = fontFamily,
        lineHeight = lineHeight,
        textAlign = textAlign,
        letterSpacing = letterSpacing,
        maxLines = maxLines,
        overflow = if (trimLineHeight) TextOverflow.Clip else TextOverflow.Ellipsis,
        style = if (trimLineHeight) textStyle.copy(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
        ) else textStyle,
        onTextLayout = { layout = it }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoSettingsSheet(
    state: VideoPlaybackState,
    captionSize: FullscreenCaptionSize,
    captionLength: FullscreenCaptionLength,
    compactCaption: Boolean,
    vm: VideoViewModel,
    onDismiss: () -> Unit,
    onReadingAppearance: (() -> Unit)? = null,
    downloadState: VideoDownloadState? = null
) {
    var confirmClearAll by remember { mutableStateOf(false) }
    val uiLocale = LocalConfiguration.current.locales[0]
    val glass = LocalLiquidGlass.current
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val sizeLabel = stringResource(
        when (captionSize) {
            FullscreenCaptionSize.SMALL -> R.string.reader_preset_small
            FullscreenCaptionSize.MEDIUM -> R.string.reader_preset_medium
            FullscreenCaptionSize.LARGE -> R.string.reader_preset_large
        }
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.glassFillStrong
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(stringResource(R.string.video_ui_settings), style = MaterialTheme.typography.titleLarge)
                state.item?.title?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        Modifier.padding(top = 6.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (onReadingAppearance != null) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    strong = false,
                    elevation = 2.dp
                ) {
                    SettingsDisclosure(
                        stringResource(R.string.reader_typography_title),
                        stringResource(R.string.video_ui_shared_reading_appearance),
                        icon = PeekturnIcons.Typography,
                        onClick = onReadingAppearance
                    )
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(RoundedCornerShape(20.dp), strong = false, elevation = 2.dp)
                    .padding(horizontal = 16.dp)
            ) {
                val lengthLabel = stringResource(
                    if (captionLength == FullscreenCaptionLength.SHORT)
                        R.string.video_ui_caption_length_short else R.string.video_ui_caption_length_standard
                )
                VideoSettingsGroup(stringResource(R.string.video_ui_caption_presentation), "$sizeLabel · $lengthLabel") {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        FullscreenCaptionSize.entries.forEachIndexed { index, choice ->
                            SegmentedButton(
                                selected = choice == captionSize,
                                onClick = { vm.setFullscreenCaptionSize(choice) },
                                enabled = !state.captionSizeSaving,
                                shape = SegmentedButtonDefaults.itemShape(index, FullscreenCaptionSize.entries.size)
                            ) {
                                Text(
                                    stringResource(
                                        when (choice) {
                                            FullscreenCaptionSize.SMALL -> R.string.reader_preset_small
                                            FullscreenCaptionSize.MEDIUM -> R.string.reader_preset_medium
                                            FullscreenCaptionSize.LARGE -> R.string.reader_preset_large
                                        }
                                    )
                                )
                            }
                        }
                    }
                    Surface(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF202124),
                        contentColor = Color.White
                    ) {
                        Text(
                            stringResource(R.string.video_ui_caption_size_preview),
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            style = fullscreenCaptionStyle(captionSize, compactCaption),
                            textAlign = TextAlign.Center
                        )
                    }
                    if (state.captionSizeSaveFailed) Text(
                        stringResource(R.string.video_ui_caption_size_save_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        stringResource(R.string.video_ui_caption_length),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        FullscreenCaptionLength.entries.forEachIndexed { index, choice ->
                            SegmentedButton(
                                selected = choice == captionLength,
                                onClick = { vm.setFullscreenCaptionLength(choice) },
                                enabled = !state.captionLengthSaving,
                                shape = SegmentedButtonDefaults.itemShape(index, FullscreenCaptionLength.entries.size)
                            ) {
                                Text(
                                    stringResource(
                                        if (choice == FullscreenCaptionLength.SHORT)
                                            R.string.video_ui_caption_length_short else R.string.video_ui_caption_length_standard
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.video_ui_caption_length_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (state.captionLengthSaveFailed) Text(
                        stringResource(R.string.video_ui_caption_length_save_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Column(Modifier.padding(vertical = 8.dp)) {
                    MergeSettings(state, vm)
                }
                HorizontalDivider(color = dividerColor)
                val selectedTrack = state.tracks.firstOrNull { it.id == state.selectedTrackId }
                VideoSettingsGroup(
                    stringResource(R.string.video_ui_subtitle_track),
                    selectedTrack?.let { localizedLanguageName(it.language, uiLocale) }
                        ?: stringResource(R.string.video_ui_option_not_selected)
                ) {
                    Column(Modifier.fillMaxWidth().selectableGroup()) {
                        state.tracks.forEach { track ->
                            val selected = track.id == state.selectedTrackId
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(selected, role = Role.RadioButton) { vm.selectTrack(track) }
                                    .heightIn(min = 56.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        localizedLanguageName(track.language, uiLocale)
                                            ?: stringResource(R.string.video_ui_unknown_language),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        when {
                                            track.translatedFrom != null -> stringResource(
                                                R.string.video_ui_track_translated,
                                                localizedLanguageName(track.translatedFrom, uiLocale)
                                                    ?: stringResource(R.string.video_ui_unknown_language)
                                            )
                                            track.automatic -> stringResource(R.string.video_ui_track_auto)
                                            else -> stringResource(R.string.video_ui_track_manual)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                val heights = (state.knownQualityHeights + state.qualities.map { it.height }).distinct().sortedDescending()
                val qualityBusy = state.qualityChanging || state.refreshingQualities || state.modeSaving
                if (heights.isNotEmpty()) {
                    val current = state.qualities.firstOrNull { it.id == state.selectedQualityId }?.height
                    VideoSettingsGroup(
                        stringResource(R.string.video_ui_quality_title),
                        current?.let { stringResource(R.string.video_ui_quality_label, it) }
                            ?: stringResource(R.string.video_ui_option_not_selected)
                    ) {
                        Column(Modifier.fillMaxWidth().selectableGroup()) {
                            heights.forEach { height ->
                                val quality = state.qualities.find { it.height == height }
                                val selected = quality != null && quality.id == state.selectedQualityId
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .selectable(selected, enabled = !qualityBusy, role = Role.RadioButton) {
                                            vm.selectKnownQuality(height)
                                        }
                                        .heightIn(min = 52.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected, onClick = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (height > 0) stringResource(R.string.video_ui_quality_label, height) else quality?.id.orEmpty(),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (quality == null) Text(
                                        stringResource(R.string.video_ui_quality_online),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (state.qualityUnavailable) Text(
                            stringResource(R.string.video_ui_quality_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        if (heights.size == 1 || state.qualityUnavailable || state.refreshingQualities) {
                            TextButton(onClick = { vm.refreshQualities() }, enabled = !qualityBusy) {
                                Text(
                                    stringResource(
                                        if (state.refreshingQualities) R.string.video_ui_quality_loading
                                        else R.string.video_ui_quality_refresh
                                    )
                                )
                            }
                        }
                        if (state.qualityChanging) Text(
                            stringResource(R.string.video_ui_quality_switching),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                VideoSettingsGroup(
                    stringResource(R.string.video_download_title),
                    downloadState?.let { videoDownloadLabel(it) }.orEmpty()
                ) {
                    VideoDownloadControls(downloadState, vm::downloadCurrentVideo, vm::removeDownload, vm::downloadPicture, showTitle = false)
                    if (state.offlinePlayback) TextButton(onClick = { onDismiss(); vm.streamInstead() }) {
                        Text(stringResource(R.string.video_download_stream_instead))
                    }
                    if (state.qualities.isEmpty() && state.audioOnly && state.phase is VideoPhase.Ready) {
                        Text(
                            stringResource(R.string.video_download_audio_only_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                VideoSettingsGroup(
                    stringResource(R.string.video_ui_cache_title),
                    formatCacheBytes(state.cacheAllBytes),
                    showDivider = false
                ) {
                    Text(
                        stringResource(R.string.video_ui_cache_merged, formatCacheBytes(state.cacheMergedBytes)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(R.string.video_ui_cache_all, formatCacheBytes(state.cacheAllBytes)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    state.cacheNotice?.let { notice ->
                        Text(
                            stringResource(notice.messageResource()),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (notice == VideoCacheNotice.Failed) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { vm.clearCaptionCache(mergedOnly = true) },
                            enabled = state.cacheMergedBytes > 0L,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.video_ui_clear_merged)) }
                        TextButton(
                            onClick = { confirmClearAll = true },
                            enabled = state.cacheAllBytes > 0L,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.video_ui_clear_all)) }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.video_ui_done))
            }
        }
    }
    if (confirmClearAll) AlertDialog(
        onDismissRequest = { confirmClearAll = false },
        shape = MaterialTheme.shapes.large,
        containerColor = glass.glassFillStrong,
        title = { Text(stringResource(R.string.video_ui_clear_all_title)) },
        text = { Text(stringResource(R.string.video_ui_clear_all_message)) },
        confirmButton = {
            TextButton(onClick = { confirmClearAll = false; vm.clearCaptionCache(mergedOnly = false) }) {
                Text(stringResource(R.string.video_ui_clear))
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmClearAll = false }) { Text(stringResource(R.string.video_ui_cancel)) }
        }
    )
}

@Composable
internal fun VideoSettingsGroup(
    title: String,
    value: String,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .heightIn(min = 64.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (value.isNotBlank()) Text(
                    value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(PeekturnIcons.ChevronDown, null, Modifier.size(20.dp).rotate(if (expanded) 180f else 0f))
        }
        if (expanded) Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), content = content)
        if (showDivider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }
}

@Composable
private fun MergeSettings(state: VideoPlaybackState, vm: VideoViewModel) {
    val hasSubtitles = state.captions != null && state.phase is VideoPhase.Ready
    val regenerate: (() -> Unit)? = if (hasSubtitles) vm::regenerateMerged else null
    val regenerateLabel = if (hasSubtitles) stringResource(R.string.video_ui_merge_regenerate) else null
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.video_ui_merge_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.video_ui_merge_detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        val sentenceLabel = stringResource(R.string.video_ui_merge_title)
        Switch(
            modifier = Modifier.semantics { contentDescription = sentenceLabel },
            checked = state.mergeEnabled,
            onCheckedChange = vm::setMergeEnabled,
            enabled = hasSubtitles
        )
    }
    if (!hasSubtitles) {
        Text(
            stringResource(R.string.video_ui_merge_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    when (state.mergePhase) {
        VideoMergePhase.ReadingCache -> MergeStatus(stringResource(R.string.video_ui_merge_reading))
        VideoMergePhase.Generating -> {
            val progress = state.mergeProgress
            MergeStatus(
                if (progress != null) {
                    stringResource(R.string.video_ui_merge_generating, progress.first, progress.second)
                } else {
                    stringResource(R.string.video_ui_merge_generating, 0, 0)
                },
                loading = true
            )
        }
        VideoMergePhase.Available -> MergeStatus(
            stringResource(
                if (state.mergedUnchanged) R.string.video_ui_merge_unchanged
                else R.string.video_ui_merge_available
            ),
            action = regenerateLabel,
            onAction = regenerate
        )
        VideoMergePhase.Failed -> {
            MergeStatus(
                stringResource(R.string.video_ui_merge_failed),
                error = true,
                action = regenerateLabel,
                onAction = regenerate
            )
        }
        VideoMergePhase.Stale -> {
            MergeStatus(
                stringResource(R.string.video_ui_merge_stale),
                action = regenerateLabel,
                onAction = regenerate
            )
        }
        VideoMergePhase.Off -> Unit
    }
}

@Composable
private fun MergeStatus(
    text: String,
    loading: Boolean = false,
    error: Boolean = false,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (action != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(action) }
        }
    }
}

private fun VideoCacheNotice.messageResource(): Int = when (this) {
    VideoCacheNotice.MergedCleared -> R.string.video_ui_cache_merged_cleared
    VideoCacheNotice.AllCleared -> R.string.video_ui_cache_all_cleared
    VideoCacheNotice.Failed -> R.string.video_ui_cache_clear_failed
}
