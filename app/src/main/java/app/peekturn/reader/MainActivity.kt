package app.peekturn.reader

import android.content.Intent
import android.content.Context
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
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.peekturn.reader.R
import app.peekturn.reader.ui.PeekturnIcons
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.learning.FloatingLookupService
import app.peekturn.reader.narration.NarrationService
import app.peekturn.reader.reader.ReaderActivity
import app.peekturn.reader.ui.*
import app.peekturn.reader.webimport.WebImportActivity
import app.peekturn.reader.webimport.normalizeHttpUrl
import app.peekturn.reader.video.VideoActivity
import app.peekturn.reader.video.VideoLibraryScreen
import app.peekturn.reader.video.YouTubeUrls
import app.peekturn.reader.video.canQueuePicture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val graph get() = (application as PeekturnApp).graph
    private val vm: MainViewModel by viewModels { MainViewModel.Factory(graph) }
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
                    onFloatingLookup = ::toggleFloatingLookup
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
        if (intent.getBooleanExtra(EXTRA_SETTINGS_TAB, false)) vm.tab(3)
        else if (intent.getBooleanExtra(EXTRA_VIDEO_TAB, false)) vm.showVideos()
        intent.getStringExtra(EXTRA_PLAYLIST_LINK)?.let(vm::importPlaylistLink)
    }

    companion object {
        private const val EXTRA_PLAYLIST_LINK = "playlist_link"
        fun playlistIntent(context: Context, url: String) = videoIntent(context).putExtra(EXTRA_PLAYLIST_LINK, url)
        private const val EXTRA_VIDEO_TAB = "video_tab"
        private const val EXTRA_SETTINGS_TAB = "settings_tab"
        fun settingsIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_SETTINGS_TAB, true)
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
    onFloatingLookup: () -> Unit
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
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            // The bar is a plinth, not a shadow: a luminance step from the page plus one hairline marks
            // where the scrolling content ends, so a row clipped at the fold reads as "more below"
            // instead of being cut by an invisible edge. The selected pill keeps its theme role.
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    listOf(
                        stringResource(R.string.shell_library_title),
                        stringResource(R.string.video_shell_title),
                        stringResource(R.string.shell_statistics_title),
                        stringResource(R.string.settings_title)
                    ).forEachIndexed { index, label ->
                        NavigationBarItem(selected = state.tab == index, onClick = { vm.tab(index) },
                            icon = { Icon(when(index) { 0 -> PeekturnIcons.BookOpen; 1 -> PeekturnIcons.Video; 2 -> PeekturnIcons.Statistics; else -> PeekturnIcons.Settings }, label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary))
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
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
                    onFloatingLookup
                )
            }
            if (state.busy) Surface(color = MaterialTheme.colorScheme.background.copy(alpha = .96f), modifier = Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.shell_opening_book), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.shell_original_preserved), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (urlDialog) {
        AlertDialog(
            onDismissRequest = { urlDialog = false },
            title = { Text(stringResource(if (videoUrlDialog) R.string.video_shell_import_title else R.string.shell_import_from_url)) },
            text = {
                OutlinedTextField(
                    value = urlText, modifier = Modifier.fillMaxWidth(),
                    onValueChange = { urlText = it; urlInvalid = false },
                    singleLine = true,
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
