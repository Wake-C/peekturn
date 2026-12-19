package app.peekturn.reader

import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.peekturn.reader.learning.FloatingLookupService
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.narration.NarrationService
import app.peekturn.reader.reader.ReaderActivity
import app.peekturn.reader.ui.*
import app.peekturn.reader.video.VideoActivity
import app.peekturn.reader.video.VideoLibraryScreen
import app.peekturn.reader.video.YouTubeUrls
import app.peekturn.reader.video.canQueuePicture
import app.peekturn.reader.webimport.WebImportActivity
import app.peekturn.reader.webimport.normalizeHttpUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val graph get() = (application as PeekturnApp).graph
    private val vm: MainViewModel by viewModels { MainViewModel.Factory(graph) }
    private var pendingModelSettings by mutableStateOf(false)
    private val pickEpub = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::importBook) }
    private val overlayGrant = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Settings.canDrawOverlays(this)) requestScreenCapture()
    }
    private val captureGrant = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null && Settings.canDrawOverlays(this)) {
            startForegroundService(FloatingLookupService.startIntent(this, result.resultCode, result.data!!))
        }
    }

    private fun toggleFloatingLookup() {
        if (FloatingLookupService.active.value) {
            startService(FloatingLookupService.stopIntent(this))
        } else if (!Settings.canDrawOverlays(this)) {
            overlayGrant.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
        } else requestScreenCapture()
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MediaProjectionManager::class.java)
        // On Android 14+ require the full display, not app-window sharing: OCR hit coordinates
        // must match the screen coordinate where the user released the icon.
        val request = if (Build.VERSION.SDK_INT >= 34)
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        else manager.createScreenCaptureIntent()
        captureGrant.launch(request)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLanguage.apply(this, graph.store.settings.value.uiLanguage)
        applyAppTheme(graph.store.settings.value.appTheme)
        val videoEntry = intent.getBooleanExtra(EXTRA_VIDEO_TAB, false)
        val settingsEntry = intent.getBooleanExtra(EXTRA_SETTINGS_TAB, false)
        pendingModelSettings = intent.getBooleanExtra(EXTRA_MODEL_SETTINGS, false)
        if (settingsEntry) vm.tab(3) else if (videoEntry) vm.showVideos()
        if (savedInstanceState == null) intent.getStringExtra(EXTRA_PLAYLIST_LINK)?.let(vm::importPlaylistLink)
        vm.initialize(reopen = savedInstanceState == null && !videoEntry && !settingsEntry)
        setContent {
            val settings by graph.store.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.uiLanguage) { AppLanguage.apply(this@MainActivity, settings.uiLanguage) }
            DisposableEffect(settings.appTheme) {
                applyAppTheme(settings.appTheme)
                onDispose { }
            }
            PeekturnTheme(theme = settings.appTheme) {
                PeekturnHome(vm, settings,
                    onImportFile = { pickEpub.launch(arrayOf("application/epub+zip", "application/zip", "application/octet-stream")) },
                    onImportUrl = { url ->
                        startActivity(if (YouTubeUrls.isYouTubeUrl(url)) VideoActivity.importIntent(this, url)
                            else WebImportActivity.intent(this, url))
                    },
                    onOpen = { id -> startActivity(ReaderActivity.intent(this, id)) },
                    onOpenVideo = { id, playlist -> startActivity(VideoActivity.intent(this, id, playlistId = playlist)) },
                    onResumeVideo = { id, playlist -> startActivity(VideoActivity.intent(this, id, resumeOnLaunch = true, playlistId = playlist)) },
                    onFloatingLookup = ::toggleFloatingLookup,
                    openModelSettings = pendingModelSettings,
                    onModelSettingsOpened = {
                        pendingModelSettings = false
                        intent.removeExtra(EXTRA_MODEL_SETTINGS)
                    }
                )
            }
        }
    }
    private fun applyAppTheme(theme: String) {
        val background = peekturnColorScheme(theme).background.toArgb()
        window.setBackgroundDrawable(ColorDrawable(background))
        val style = if (!isDarkTheme(theme)) {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
    override fun onPause() { graph.speech.stop(); super.onPause() }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingModelSettings = intent.getBooleanExtra(EXTRA_MODEL_SETTINGS, false)
        if (intent.getBooleanExtra(EXTRA_SETTINGS_TAB, false)) vm.tab(3)
        else if (intent.getBooleanExtra(EXTRA_VIDEO_TAB, false)) vm.showVideos()
        intent.getStringExtra(EXTRA_PLAYLIST_LINK)?.let(vm::importPlaylistLink)
    }

    companion object {
        private const val EXTRA_PLAYLIST_LINK = "playlist_link"
        fun playlistIntent(context: Context, url: String) = videoIntent(context).putExtra(EXTRA_PLAYLIST_LINK, url)
        private const val EXTRA_VIDEO_TAB = "video_tab"
        private const val EXTRA_SETTINGS_TAB = "settings_tab"
        private const val EXTRA_MODEL_SETTINGS = "model_settings"
        fun settingsIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_SETTINGS_TAB, true)
        fun modelSettingsIntent(context: Context): Intent = settingsIntent(context)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(EXTRA_MODEL_SETTINGS, true)
        fun videoIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_VIDEO_TAB, true)
    }
}

@Composable
private fun PeekturnHome(
    vm: MainViewModel,
    settings: AppSettings,
    onImportFile: () -> Unit,
    onImportUrl: (String) -> Unit,
    onOpen: (Long) -> Unit,
    onOpenVideo: (Long, String?) -> Unit,
    onResumeVideo: (Long, String?) -> Unit,
    onFloatingLookup: () -> Unit,
    openModelSettings: Boolean,
    onModelSettingsOpened: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val books by vm.graph.store.books.collectAsStateWithLifecycle()
    val videos by vm.graph.store.videos.collectAsStateWithLifecycle()
    val playlists by vm.graph.store.playlists.collectAsStateWithLifecycle()
    val downloads by vm.graph.videoDownloads.states.collectAsStateWithLifecycle()
    val floatingLookupActive by FloatingLookupService.active.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.graph.videoDownloads.initialize() }
    val stats by vm.graph.store.stats.collectAsStateWithLifecycle()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val videoDeleteFailure = stringResource(R.string.video_shell_delete_failed)
    val playlistRemoveFailed = stringResource(R.string.playlist_remove_failed)
    val scope = rememberCoroutineScope()
    var videoUrlDialog by rememberSaveable { mutableStateOf(false) }
    var urlDialog by rememberSaveable { mutableStateOf(false) }
    var urlText by rememberSaveable { mutableStateOf("") }
    var urlInvalid by remember { mutableStateOf(false) }
    val glass = LocalLiquidGlass.current
    LaunchedEffect(state.pendingBookId, lifecycle) {
        val id = state.pendingBookId
        if (id != null && lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
            vm.consumeOpen(id)
            onOpen(id)
        }
    }
    LaunchedEffect(state.pendingVideoId, lifecycle) {
        val id = state.pendingVideoId
        if (id != null && lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
            vm.consumeVideoOpen(id)
            onResumeVideo(id, state.resumePlaylistId)
        }
    }
    val savedMessage = state.savedPlaylistTitle?.let { stringResource(R.string.playlist_saved, it) }
    LaunchedEffect(savedMessage) {
        savedMessage?.let {
            snackbar.showSnackbar(it)
            vm.consumePlaylistSaved()
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
    }
    LiquidGlassBackdrop {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                if (!state.ready) CircularProgressIndicator(Modifier.align(Alignment.Center))
                else when (state.tab) {
                    0 -> LibraryScreen(books, vm::open, onImportFile, { videoUrlDialog = false; urlDialog = true }, vm::delete)
                    1 -> VideoLibraryScreen(videos,
                        onOpen = { onOpenVideo(it.id, null) },
                        onImport = { videoUrlDialog = true; urlDialog = true },
                        onDelete = { item ->
                            scope.launch {
                                try {
                                    if (vm.graph.store.removeStandaloneIfInPlaylist(item.id)) return@launch
                                    if (downloads[item.id] != null) vm.graph.videoDownloads.remove(item.id)
                                    vm.graph.videos.delete(item)
                                }
                                catch (cancelled: CancellationException) { throw cancelled }
                                catch (_: Exception) { snackbar.showSnackbar(videoDeleteFailure) }
                            }
                        },
                        playlists = playlists,
                        lastPlaylistId = vm.graph.store.lastVideoPlaylistId(),
                        onOpenPlaylist = { playlist, episode -> onOpenVideo(episode.id, playlist.id) },
                        onRemovePlaylist = { id ->
                            scope.launch {
                                try {
                                    vm.graph.store.removePlaylist(id)
                                } catch (e: CancellationException) { throw e }
                                catch (_: Exception) { snackbar.showSnackbar(playlistRemoveFailed) }
                            }
                        },
                        downloads = downloads,
                        preferredDownloadHeight = vm.graph.store.preferredVideoQualityHeight(),
                        onDownloadPlaylist = { episodes, height ->
                            val manager = vm.graph.videoDownloads
                            episodes.filter { manager.states.value[it.id].canQueuePicture() }.forEach {
                                manager.download(it, audioOnly = false, height = height)
                            }
                        },
                        onDownload = {
                            if (downloads[it.id]?.phase == app.peekturn.reader.video.VideoDownloadPhase.Failed) vm.graph.videoDownloads.retry(it.id)
                            else vm.graph.videoDownloads.download(it,
                                app.peekturn.reader.video.preferredAudioOnly(it, settings.videoAudioOnly),
                                vm.graph.store.preferredVideoQualityHeight())
                        },
                        onRemoveDownload = { vm.graph.videoDownloads.remove(it.id) },
                        onDownloadVideo = { vm.graph.videoDownloads.download(it, false, vm.graph.store.preferredVideoQualityHeight()) })
                    2 -> StatisticsScreen(stats, books, videos, vm::open, { video ->
                        onOpenVideo(video.id, playlists.firstOrNull { !video.isStandalone && video.id in it.videoIds }?.id)
                    })
                    else -> SettingsScreen(
                        settings, vm::save, vm.graph.explanations::testConnection, vm.graph.speech,
                        vm.graph.explanationCache::sizeBytes,
                        {
                            vm.graph.explanationCache.clear()
                            vm.graph.developerLog.recordEvent("cache", "explanation-clear")
                        },
                        vm.graph.sentenceAudio::sizeBytes,
                        {
                            NarrationService.clearCache(context)
                            vm.graph.developerLog.recordEvent("cache", "narration-clear")
                        },
                        vm.graph.developerLog::export,
                        vm.graph.developerLog::clear,
                        vm.graph.developerLog.updates,
                        floatingLookupActive,
                        onFloatingLookup,
                        openModelSettings = openModelSettings,
                        onModelSettingsOpened = onModelSettingsOpened
                    )
                }
                if (state.busy) Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.86f)),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.padding(24.dp),
                        shape = RoundedCornerShape(24.dp),
                        strong = true,
                        elevation = 8.dp
                    ) {
                        Column(
                            Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(18.dp))
                            Text(stringResource(R.string.shell_opening_book), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.shell_original_preserved),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            SnackbarHost(
                snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                    .padding(bottom = 80.dp)
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.35f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            1f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                        )
                    )
            ) {
                HomeNavigation(state.tab, vm::tab)
            }
        }
    }

    if (urlDialog) {
        AlertDialog(
            onDismissRequest = { urlDialog = false },
            shape = MaterialTheme.shapes.large,
            containerColor = glass.glassFillStrong,
            title = { Text(stringResource(if (videoUrlDialog) R.string.video_shell_import_title else R.string.shell_import_from_url)) },
            text = {
                OutlinedTextField(
                    value = urlText, modifier = Modifier.fillMaxWidth(),
                    onValueChange = { urlText = it; urlInvalid = false },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                        autoCorrectEnabled = false
                    ),
                    label = { Text(stringResource(if (videoUrlDialog) R.string.video_shell_url_hint else R.string.shell_import_url_hint)) },
                    isError = urlInvalid,
                    supportingText = if (urlInvalid) {
                        { Text(stringResource(if (videoUrlDialog) R.string.video_shell_url_error else R.string.shell_import_url_invalid)) }
                    } else null
                )
            },
            confirmButton = {
                Button(onClick = {
                    val isVideo = videoUrlDialog || YouTubeUrls.isYouTubeUrl(urlText)
                    val isPlaylist = YouTubeUrls.playlistId(urlText) != null
                    val url = if (isVideo) urlText.trim().takeIf { isPlaylist || YouTubeUrls.parse(it) != null }
                        else normalizeHttpUrl(urlText)
                    if (url == null) urlInvalid = true
                    else {
                        urlDialog = false
                        urlText = ""
                        if (isPlaylist) vm.importPlaylistLink(url) else onImportUrl(url)
                    }
                }) { Text(stringResource(R.string.shell_import_open)) }
            },
            dismissButton = {
                TextButton(onClick = { urlDialog = false }) { Text(stringResource(R.string.shell_cancel)) }
            }
        )
    }
    state.playlistImport?.let { import ->
        PlaylistImportDialog(import, updating = import is PlaylistImport.Preview && playlists.any { it.id == import.playlist.id },
            onDismiss = vm::cancelPlaylistImport, onLoad = vm::loadPlaylist, onSave = vm::savePlaylist,
            onOpenVideo = { vm.cancelPlaylistImport(); onImportUrl(it) })
    }
}

@Composable
private fun HomeNavigation(selectedTab: Int, onSelect: (Int) -> Unit) {
    val labels = listOf(
        stringResource(R.string.shell_library_title),
        stringResource(R.string.video_shell_title),
        stringResource(R.string.shell_statistics_title),
        stringResource(R.string.settings_title)
    )
    val icons = listOf(PeekturnIcons.BookOpen, PeekturnIcons.Video, PeekturnIcons.Statistics, PeekturnIcons.Settings)
    val activeIcons = listOf(
        PeekturnIcons.BookOpenFilled,
        PeekturnIcons.VideoFilled,
        PeekturnIcons.StatisticsFilled,
        PeekturnIcons.SettingsFilled
    )
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val labelStyle = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val activeBrush = Brush.linearGradient(listOf(glass.specularTopRim, Color.Transparent))
    val activeShape = RoundedCornerShape(22.dp)

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        val slotWidth = with(density) { ((maxWidth - 12.dp) / labels.size - 12.dp).roundToPx() }
        val needsTwoRows = labels.any { measurer.measure(it, style = labelStyle, maxLines = 1).size.width > slotWidth }
        if (needsTwoRows) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(RoundedCornerShape(28.dp), strong = true, modal = true, elevation = 8.dp)
                    .padding(6.dp)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                labels.indices.chunked(2).forEach { indices ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        indices.forEach { index ->
                            val selected = selectedTab == index
                            val contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                            Row(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(activeShape)
                                    .background(
                                        if (selected) colors.primaryContainer.copy(alpha = 0.82f) else Color.Transparent,
                                        activeShape
                                    )
                                    .then(if (selected) Modifier.border(BorderStroke(1.dp, activeBrush), activeShape) else Modifier)
                                    .selectable(selected, role = Role.Tab, onClick = { onSelect(index) })
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (selected) activeIcons[index] else icons[index],
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = contentColor
                                )
                                Text(
                                    labels[index],
                                    style = labelStyle,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = contentColor
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(RoundedCornerShape(28.dp), strong = true, modal = true, elevation = 8.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = selectedTab == index
                    val contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(activeShape)
                            .background(
                                if (selected) colors.primaryContainer.copy(alpha = 0.82f) else Color.Transparent,
                                activeShape
                            )
                            .then(if (selected) Modifier.border(BorderStroke(1.dp, activeBrush), activeShape) else Modifier)
                            .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            if (selected) activeIcons[index] else icons[index],
                            contentDescription = null,
                            modifier = Modifier.size(21.dp),
                            tint = contentColor
                        )
                        Text(
                            label,
                            style = labelStyle,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
