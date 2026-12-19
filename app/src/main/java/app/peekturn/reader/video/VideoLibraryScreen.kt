package app.peekturn.reader.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import app.peekturn.reader.R
import app.peekturn.reader.model.DEFAULT_VIDEO_QUALITY_HEIGHT
import app.peekturn.reader.ui.LiquidGlassCard
import app.peekturn.reader.ui.LiquidGlassPill
import app.peekturn.reader.ui.LocalLiquidGlass
import app.peekturn.reader.ui.PeekturnIcons
import kotlinx.coroutines.launch

private sealed interface ShelfEntry {
    val title: String
    val key: String
    val resumeVideo: VideoItem?

    data class Single(val item: VideoItem) : ShelfEntry {
        override val title get() = item.title
        override val key get() = "video-${item.id}"
        override val resumeVideo get() = item
    }

    data class Playlist(
        val playlist: VideoPlaylist,
        val episodes: List<VideoItem>,
        val covers: List<String>,
        val completed: Int,
        override val resumeVideo: VideoItem?
    ) : ShelfEntry {
        override val title get() = playlist.title
        override val key get() = "playlist-${playlist.id}"
    }
}

@Composable
internal fun VideoLibraryScreen(
    items: List<VideoItem>,
    onOpen: (VideoItem) -> Unit,
    onImport: () -> Unit,
    onDelete: (VideoItem) -> Unit,
    downloads: Map<Long, VideoDownloadState> = emptyMap(),
    onDownload: (VideoItem) -> Unit = {},
    onRemoveDownload: (VideoItem) -> Unit = {},
    onDownloadVideo: (VideoItem) -> Unit = {},
    playlists: List<VideoPlaylist> = emptyList(),
    onOpenPlaylist: (VideoPlaylist, VideoItem) -> Unit = { _, _ -> },
    onRemovePlaylist: (String) -> Unit = {},
    lastPlaylistId: String? = null,
    preferredDownloadHeight: Int = DEFAULT_VIDEO_QUALITY_HEIGHT,
    onDownloadPlaylist: (List<VideoItem>, Int) -> Unit = { _, _ -> }
) {
    val ordered = remember(items, playlists) {
        val byId = items.associateBy(VideoItem::id)
        buildList {
            playlists.forEach { playlist ->
                val members = playlist.videoIds.mapNotNull(byId::get)
                val representative = members.firstOrNull { !it.thumbnailUrl.isNullOrBlank() } ?: members.firstOrNull()
                val covers = videoThumbnailUrls(representative?.videoId, playlist.thumbnailUrl, representative?.thumbnailUrl)
                val recent = members.maxByOrNull { it.lastWatchedAt }?.takeIf { it.lastWatchedAt > 0 }
                val resume = recent ?: orderedEpisodes(members, playlist.sortOrder).firstOrNull()?.value
                add(ShelfEntry.Playlist(playlist, members, covers, members.count { it.watchState == VideoWatchState.COMPLETED }, resume))
            }
            items.filter(VideoItem::isStandalone).forEach { add(ShelfEntry.Single(it)) }
        }.sortedWith(compareByDescending<ShelfEntry> { it.resumeVideo?.lastWatchedAt ?: 0 }
            .thenBy { it.title.lowercase() })
    }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var downloadingPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    val recent = remember(ordered, lastPlaylistId) {
        val latest = ordered.firstOrNull()?.resumeVideo?.lastWatchedAt ?: 0L
        if (latest == 0L) null else {
            val recent = ordered.takeWhile { it.resumeVideo?.lastWatchedAt == latest }
            recent.firstOrNull { it is ShelfEntry.Playlist && it.playlist.id == lastPlaylistId }
                ?: recent.firstOrNull { it is ShelfEntry.Single }
                ?: recent.first()
        }
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val shelfScroll = rememberLazyListState()
    val searchScroll = rememberLazyListState()
    val glass = LocalLiquidGlass.current
    var requestSearchFocus by remember { mutableStateOf(false) }
    LaunchedEffect(requestSearchFocus) {
        if (requestSearchFocus) {
            searchFocus.requestFocus()
            keyboard?.show()
            requestSearchFocus = false
        }
    }
    val updateQuery: (String) -> Unit = { value ->
        query = value
        scope.launch { searchScroll.scrollToItem(0) }
    }
    val matches = remember(ordered, query) {
        val term = query.trim()
        ordered.filter { entry ->
            entry.title.contains(term, ignoreCase = true) || when (entry) {
                is ShelfEntry.Single -> entry.item.author.contains(term, ignoreCase = true)
                is ShelfEntry.Playlist -> entry.episodes.any {
                    it.title.contains(term, ignoreCase = true) || it.author.contains(term, ignoreCase = true)
                }
            }
        }
    }
    val focus = recent.takeUnless { searchOpen }
    val shelf = matches.filter { it.key != focus?.key }
    val narrow = LocalWindowInfo.current.containerDpSize.width / LocalDensity.current.fontScale < 340.dp

    Column(Modifier.fillMaxSize().padding(start = 20.dp, top = 16.dp, end = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                stringResource(R.string.video_shell_title),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium
            )
            if (ordered.isNotEmpty()) {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (searchOpen) requestSearchFocus = true else {
                            query = ""
                            focusManager.clearFocus()
                            keyboard?.hide()
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    LiquidGlassPill(selected = searchOpen, elevation = 2.dp, modifier = Modifier.size(40.dp)) {
                        Icon(
                            if (searchOpen) PeekturnIcons.Close else PeekturnIcons.Search,
                            contentDescription = stringResource(
                                if (searchOpen) R.string.video_design_close_search else R.string.video_design_search
                            ),
                            modifier = Modifier.size(20.dp),
                            tint = if (searchOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            VideoImportButton(onImport)
        }
        if (searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = updateQuery,
                modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).padding(bottom = 14.dp),
                label = { Text(stringResource(R.string.video_design_search)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glass.glassFillStrong,
                    unfocusedContainerColor = glass.glassFill,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                leadingIcon = { Icon(PeekturnIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { updateQuery("") }) {
                        Icon(PeekturnIcons.Close, stringResource(R.string.video_design_clear_search))
                    }
                }
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = if (searchOpen) searchScroll else shelfScroll,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            if (ordered.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        shape = RoundedCornerShape(24.dp),
                        strong = true,
                        elevation = 4.dp
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(stringResource(R.string.video_ui_empty_title), style = MaterialTheme.typography.headlineSmall)
                            Text(
                                stringResource(R.string.video_ui_empty_detail),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onImport,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 20.dp)
                            ) {
                                Icon(PeekturnIcons.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.video_ui_import_video))
                            }
                        }
                    }
                }
            } else {
                if (focus != null) {
                    item(key = "continue-${focus.key}") {
                        Column {
                            Text(
                                stringResource(
                                    when {
                                        focus.resumeVideo?.watchState == VideoWatchState.COMPLETED ->
                                            if (focus.resumeVideo?.readMode == true) R.string.video_design_read_again
                                            else R.string.video_design_watch_again
                                        focus.resumeVideo?.readMode == true -> R.string.design_continue_book
                                        else -> R.string.design_continue_video
                                    }
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            when (focus) {
                                is ShelfEntry.Single -> ContinueRow(
                                    item = focus.item,
                                    narrow = narrow,
                                    onOpen = { onOpen(focus.item) },
                                    menu = {
                                        VideoOptions(
                                            focus.item,
                                            onRemove = { deleting = focus.key },
                                            download = downloads[focus.item.id],
                                            onDownload = { onDownload(focus.item) },
                                            onRemoveDownload = { onRemoveDownload(focus.item) },
                                            onDownloadVideo = { onDownloadVideo(focus.item) },
                                            description = stringResource(R.string.video_ui_continue_options, focus.title)
                                        )
                                    },
                                    details = {
                                        downloads[focus.item.id]?.let { download ->
                                            Text(
                                                videoDownloadLabel(download),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (download.phase == VideoDownloadPhase.Failed) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                )
                                is ShelfEntry.Playlist -> focus.resumeVideo?.let { episode ->
                                    val index = focus.playlist.videoIds.indexOf(episode.id) + 1
                                    ContinueRow(
                                        item = episode,
                                        narrow = narrow,
                                        title = focus.title,
                                        subtitle = stringResource(R.string.playlist_library_episode, index, episode.title),
                                        onOpen = { onOpenPlaylist(focus.playlist, episode) },
                                        menu = {
                                            PlaylistOptions(
                                                focus,
                                                downloads,
                                                onDownload = { downloadingPlaylistId = focus.playlist.id },
                                                onRemove = { deleting = focus.key }
                                            )
                                        },
                                        details = {
                                            PlaylistProgress(focus)
                                            PlaylistDownloadStatus(focus, downloads)
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
                if (shelf.isNotEmpty() || searchOpen) item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(if (searchOpen) R.string.video_design_results else R.string.video_ui_all_videos),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (playlists.isEmpty()) stringResource(R.string.video_ui_video_count, shelf.size)
                            else pluralStringResource(R.plurals.playlist_library_count, shelf.size, shelf.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (searchOpen && shelf.isEmpty()) item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        strong = false,
                        elevation = 2.dp
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(stringResource(R.string.video_design_no_matches), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(
                                onClick = { updateQuery(""); focusManager.clearFocus(); keyboard?.hide() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(stringResource(R.string.video_design_show_all)) }
                        }
                    }
                }
                items(shelf, key = ShelfEntry::key) { entry ->
                    when (entry) {
                        is ShelfEntry.Single -> {
                            val item = entry.item
                            VideoRow(
                                item = item,
                                narrow = narrow,
                                onOpen = { onOpen(item) },
                                onRemove = { deleting = entry.key },
                                download = downloads[item.id],
                                onDownload = { onDownload(item) },
                                onRemoveDownload = { onRemoveDownload(item) },
                                onDownloadVideo = { onDownloadVideo(item) }
                            )
                        }
                        is ShelfEntry.Playlist -> PlaylistRow(
                            entry = entry,
                            narrow = narrow,
                            downloads = downloads,
                            onOpen = { episode -> onOpenPlaylist(entry.playlist, episode) },
                            onDownload = { downloadingPlaylistId = entry.playlist.id },
                            onRemove = { deleting = entry.key }
                        )
                    }
                }
            }
        }
    }

    ordered.filterIsInstance<ShelfEntry.Playlist>().firstOrNull { it.playlist.id == downloadingPlaylistId }?.let { entry ->
        val pending = entry.episodes.filter { downloads[it.id].canQueuePicture() }
        PlaylistDownloadDialog(
            entry.title,
            pending.size,
            preferredDownloadHeight,
            onDismiss = { downloadingPlaylistId = null },
            onConfirm = { height ->
                downloadingPlaylistId = null
                onDownloadPlaylist(pending, height)
            }
        )
    }

    ordered.firstOrNull { it.key == deleting }?.let { entry ->
        val isPlaylist = entry is ShelfEntry.Playlist
        val removeMessage = when {
            entry is ShelfEntry.Playlist -> R.string.playlist_library_remove_message
            entry is ShelfEntry.Single && playlists.any { entry.item.id in it.videoIds } -> R.string.playlist_library_remove_single
            else -> R.string.video_ui_remove_video_message
        }
        AlertDialog(
            onDismissRequest = { deleting = null },
            shape = MaterialTheme.shapes.large,
            containerColor = glass.glassFillStrong,
            title = {
                Text(
                    stringResource(if (isPlaylist) R.string.playlist_library_remove_title else R.string.video_ui_remove_video_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    stringResource(removeMessage, entry.title),
                    Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = null
                        when (entry) {
                            is ShelfEntry.Single -> onDelete(entry.item)
                            is ShelfEntry.Playlist -> onRemovePlaylist(entry.playlist.id)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.video_ui_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.video_ui_keep))
                }
            }
        )
    }
}

@Composable
private fun PlaylistRow(
    entry: ShelfEntry.Playlist,
    narrow: Boolean,
    downloads: Map<Long, VideoDownloadState>,
    onOpen: (VideoItem) -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit
) {
    val playlist = entry.playlist
    val totalCount = playlist.videoIds.size
    val playlistFraction = if (totalCount > 0) (entry.completed.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        strong = false,
        elevation = 2.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(enabled = entry.resumeVideo != null, role = Role.Button) { entry.resumeVideo?.let(onOpen) },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VideoThumbnail(
                    entry.covers,
                    0L,
                    Modifier.width(if (narrow) 84.dp else 104.dp).aspectRatio(16f / 9f),
                    progressFraction = playlistFraction
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        playlist.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    PlaylistProgress(entry)
                    entry.resumeVideo?.takeIf { it.lastWatchedAt > 0 }?.let { episode ->
                        Text(
                            stringResource(
                                R.string.playlist_library_episode,
                                playlist.videoIds.indexOf(episode.id) + 1,
                                episode.title
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PlaylistDownloadStatus(entry, downloads)
                }
            }
            PlaylistOptions(entry, downloads, onDownload, onRemove)
        }
    }
}

@Composable
private fun PlaylistProgress(entry: ShelfEntry.Playlist) {
    val playlist = entry.playlist
    Text(
        if (entry.completed == 0)
            pluralStringResource(R.plurals.playlist_library_episodes, playlist.videoIds.size, playlist.videoIds.size)
        else stringResource(R.string.playlist_completed_count, entry.completed, playlist.videoIds.size),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PlaylistDownloadStatus(entry: ShelfEntry.Playlist, downloads: Map<Long, VideoDownloadState>) {
    val downloadStates = entry.episodes.mapNotNull { downloads[it.id] }
    val saved = downloadStates.count { it.phase == VideoDownloadPhase.Complete && !it.audioOnly }
    val pending = downloadStates.count { it.active && !it.audioOnly }
    val failed = downloadStates.count { it.phase == VideoDownloadPhase.Failed && !it.audioOnly }
    if (saved + pending + failed > 0) {
        val status = when {
            pending > 0 -> stringResource(R.string.video_download_playlist_pending, pending)
            failed > 0 -> stringResource(R.string.video_download_playlist_failed, failed)
            else -> null
        }
        val offlineCount = stringResource(R.string.video_download_playlist_saved, saved, entry.episodes.size)
        Text(
            listOfNotNull(offlineCount, status).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (pending == 0 && failed > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlaylistOptions(
    entry: ShelfEntry.Playlist,
    downloads: Map<Long, VideoDownloadState>,
    onDownload: () -> Unit,
    onRemove: () -> Unit
) {
    val playlist = entry.playlist
    val context = LocalContext.current
    VideoEntryMenu(
        title = playlist.title,
        onOpenSource = { openYouTubePage(context, YouTubeUrls.playlistUrl(playlist.id).toUri()) },
        description = stringResource(R.string.playlist_library_options, playlist.title)
    ) { dismiss ->
        if (entry.episodes.any { downloads[it.id].canQueuePicture() }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.video_download_playlist_title)) },
                onClick = { dismiss(); onDownload() }
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.playlist_library_remove)) },
            onClick = { dismiss(); onRemove() }
        )
    }
}

@Composable
private fun PlaylistDownloadDialog(
    title: String,
    count: Int,
    preferredHeight: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val heights = remember(preferredHeight) { listOf(360, 480, 720, 1080, preferredHeight).distinct().sortedDescending() }
    var height by rememberSaveable(title, preferredHeight) { mutableIntStateOf(preferredHeight) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (LocalWindowInfo.current.containerDpSize.width <= 360.dp) Modifier.padding(horizontal = 12.dp) else Modifier,
        shape = MaterialTheme.shapes.large,
        containerColor = LocalLiquidGlass.current.glassFillStrong,
        title = { Text(stringResource(R.string.video_download_playlist_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.video_download_playlist_count, count, count),
                    Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).selectableGroup()) {
                    heights.forEach { choice ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(height == choice, role = Role.RadioButton) { height = choice },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected = height == choice, onClick = null)
                            Text(stringResource(R.string.video_ui_quality_label, choice))
                        }
                    }
                }
                Text(
                    stringResource(R.string.video_download_playlist_quality_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(height) }, enabled = count > 0, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.video_download_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.shell_cancel))
            }
        }
    )
}

@Composable
private fun VideoImportButton(onImport: () -> Unit) {
    IconButton(onClick = onImport, modifier = Modifier.size(48.dp)) {
        LiquidGlassPill(selected = true, elevation = 3.dp, modifier = Modifier.size(40.dp)) {
            Icon(
                PeekturnIcons.Add,
                contentDescription = stringResource(R.string.video_ui_import_video),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ContinueRow(
    item: VideoItem,
    narrow: Boolean,
    title: String = item.title,
    subtitle: String = item.author,
    onOpen: () -> Unit,
    menu: @Composable () -> Unit,
    details: @Composable () -> Unit = {}
) {
    val openLabel = stringResource(R.string.video_ui_open_video, title)
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        strong = true,
        elevation = 5.dp
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (narrow) 128.dp else 148.dp)
                    .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen)
            ) {
                VideoThumbnail(
                    urls = videoThumbnailUrls(item.videoId, item.thumbnailUrl),
                    durationMs = item.durationMs,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(0.dp)
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.42f)
                            )
                        )
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 23.sp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            subtitle.ifBlank { stringResource(R.string.video_ui_unknown_channel) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    menu()
                }
                Column(
                    Modifier.fillMaxWidth().padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProgressLine(item)
                    details()
                }
            }
        }
    }
}

@Composable
private fun VideoRow(
    item: VideoItem,
    narrow: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    download: VideoDownloadState?,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onDownloadVideo: () -> Unit
) {
    val fraction = videoProgressFraction(item)
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        strong = false,
        elevation = 2.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.video_ui_open_video, item.title)) {
                        onOpen()
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VideoThumbnail(
                    urls = videoThumbnailUrls(item.videoId, item.thumbnailUrl),
                    durationMs = item.durationMs,
                    modifier = Modifier.width(if (narrow) 84.dp else 104.dp).aspectRatio(16f / 9f),
                    progressFraction = fraction
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.author.ifBlank { stringResource(R.string.video_ui_unknown_channel) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        positionText(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.watchState == VideoWatchState.COMPLETED) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (download != null) {
                        Text(
                            videoDownloadLabel(download),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (download.phase == VideoDownloadPhase.Failed) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            VideoOptions(item, onRemove, download, onDownload, onRemoveDownload, onDownloadVideo)
        }
    }
}

private fun videoProgressFraction(item: VideoItem): Float = when {
    item.watchState == VideoWatchState.COMPLETED -> 1f
    item.durationMs > 0L -> (item.positionMs.toDouble() / item.durationMs).coerceIn(0.0, 1.0).toFloat()
    item.watchState == VideoWatchState.IN_PROGRESS -> 0.04f
    else -> 0f
}

@Composable
private fun HorizontalProgressTrack(fraction: Float, modifier: Modifier = Modifier) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), CircleShape)
    ) {
        if (clamped > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(clamped)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}

@Composable
private fun ProgressLine(item: VideoItem) {
    val fraction = videoProgressFraction(item)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalProgressTrack(fraction)
        Text(
            positionText(item),
            style = MaterialTheme.typography.bodySmall,
            color = if (item.watchState == VideoWatchState.COMPLETED) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun positionText(item: VideoItem): String {
    if (item.watchState == VideoWatchState.COMPLETED) return stringResource(R.string.playlist_watched)
    if (item.positionMs <= 0L) return stringResource(
        if (item.watchState == VideoWatchState.IN_PROGRESS) R.string.playlist_in_progress else R.string.video_ui_not_started
    )
    if (item.durationMs <= 0L) return formatClock(item.positionMs)
    return stringResource(
        R.string.video_ui_watched_position,
        formatClock(item.positionMs),
        formatClock(item.durationMs)
    )
}

@Composable
private fun VideoOptions(
    item: VideoItem,
    onRemove: () -> Unit,
    download: VideoDownloadState?,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onDownloadVideo: () -> Unit,
    description: String = stringResource(R.string.video_ui_video_options, item.title)
) {
    val openSource = rememberOpenYouTubeVideo()
    VideoEntryMenu(title = item.title, onOpenSource = { openSource(item) }, description = description) { dismiss ->
        if (download == null || download.phase == VideoDownloadPhase.Failed) DropdownMenuItem(
            text = { Text(stringResource(if (download == null) R.string.video_download_action else R.string.video_download_retry)) },
            onClick = { dismiss(); onDownload() }
        )
        if (download?.phase == VideoDownloadPhase.Complete && download.audioOnly) DropdownMenuItem(
            text = { Text(stringResource(R.string.video_download_add_video)) },
            onClick = { dismiss(); onDownloadVideo() }
        )
        if (download != null && download.phase != VideoDownloadPhase.Removing) DropdownMenuItem(
            text = { Text(stringResource(if (download.active) R.string.video_download_cancel else R.string.video_download_remove)) },
            onClick = { dismiss(); onRemoveDownload() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.video_ui_remove)) },
            onClick = { dismiss(); onRemove() }
        )
    }
}
