package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VideoLibraryDesignTest {
    @get:Rule val compose = createComposeRule()
    private val video = VideoItem(1, "video-id", "The sea", "Blue channel", 60_000, null, lastWatchedAt = 100)

    @Test fun emptyLibraryOffersAVisibleImportAction() {
        var imported = 0
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) {
                VideoLibraryScreen(emptyList(), {}, { imported++ }, {})
            }
        } }
        compose.onNodeWithText("Add a video or playlist").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, imported) }
    }

    @Test fun theOnlyContinueEntryKeepsSourceDownloadAndRemovalActions() {
        var downloaded: VideoItem? = null
        var removed: VideoItem? = null
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) {
                VideoLibraryScreen(listOf(video), {}, {}, { removed = it }, onDownload = { downloaded = it })
            }
        } }
        compose.onAllNodesWithText(video.title).assertCountEquals(1)
        compose.onNodeWithContentDescription("Continue watching options for The sea").performClick()
        compose.onNodeWithText("Full title").assertIsDisplayed()
        compose.onNodeWithText("Open in YouTube").assertIsDisplayed()
        compose.onNodeWithText("Download").performClick()
        compose.runOnIdle { assertEquals(video, downloaded) }
        compose.onNodeWithContentDescription("Continue watching options for The sea").performClick()
        compose.onNodeWithText("Remove").performClick()
        compose.onNodeWithText("Remove video?").assertIsDisplayed()
        compose.onNodeWithText("Remove").performClick()
        compose.runOnIdle { assertEquals(video, removed) }
    }

    @Test fun searchMatchesChannelsPlaylistsAndTheirMemberTitles() {
        val member = VideoItem(2, "episode", "Algebra lesson", "Math channel", 90_000, null, isStandalone = false)
        val playlist = VideoPlaylist("playlist-id", "Learning series", listOf(2))
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) {
                VideoLibraryScreen(listOf(video, member), {}, {}, {}, playlists = listOf(playlist))
            }
        } }
        compose.onNodeWithContentDescription("Search videos and playlists").performClick()
        val search = compose.onNode(hasSetTextAction())
        for (query in listOf("Math channel", "Algebra", "Learning series")) {
            search.performTextReplacement(query)
            compose.onNode(hasText("Learning series") and !hasSetTextAction()).assertIsDisplayed()
            compose.onNodeWithText(video.title).assertDoesNotExist()
        }
        search.performTextReplacement("Blue channel")
        compose.onNodeWithText(video.title).assertIsDisplayed()
        compose.onNodeWithText("Learning series").assertDoesNotExist()
        search.performTextReplacement("missing")
        compose.onNodeWithText("No matching videos or playlists").assertIsDisplayed()
        compose.onNodeWithText("Show all videos").performClick()
        compose.onNodeWithText(video.title).assertIsDisplayed()
        compose.onNodeWithText("Learning series").assertIsDisplayed()
    }

    @Test fun completedContinueEntryNamesTheActionWithoutChangingItsIdentity() {
        val current = mutableStateOf(video.copy(watchState = VideoWatchState.COMPLETED))
        var opened: VideoItem? = null
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) {
                VideoLibraryScreen(listOf(current.value), { opened = it }, {}, {})
            }
        } }
        compose.onNodeWithText("Watch again").assertIsDisplayed()
        compose.runOnIdle { current.value = current.value.copy(readMode = true) }
        compose.onNodeWithText("Read again").assertIsDisplayed()
        compose.onNodeWithText(video.title).performClick()
        compose.runOnIdle { assertEquals(current.value, opened) }
    }

    @Test fun aDeduplicatedPlaylistKeepsItsProgressDownloadStatusAndActions() {
        val first = video.copy(isStandalone = false, watchState = VideoWatchState.COMPLETED)
        val second = VideoItem(2, "second-id", "Second episode", "Blue channel", 60_000, null, isStandalone = false)
        val playlist = VideoPlaylist("playlist-id", "Ocean series", listOf(1, 2))
        val downloads = mapOf(
            1L to VideoDownloadState(VideoDownloadPhase.Complete, audioOnly = false),
            2L to VideoDownloadState(VideoDownloadPhase.Failed, audioOnly = false)
        )
        var queued: List<VideoItem> = emptyList()
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 720.dp)) {
                VideoLibraryScreen(listOf(first, second), {}, {}, {}, downloads = downloads, playlists = listOf(playlist),
                    onDownloadPlaylist = { items, _ -> queued = items })
            }
        } }
        compose.onAllNodesWithText("Ocean series").assertCountEquals(1)
        compose.onNodeWithText("Playlist · 1 of 2 watched").assertIsDisplayed()
        compose.onNodeWithText("1/2 downloaded · 1 failed").assertIsDisplayed()
        compose.onNodeWithContentDescription("Options for playlist Ocean series").performClick()
        compose.onNodeWithText("Open in YouTube").assertIsDisplayed()
        compose.onNodeWithText("Remove playlist").assertIsDisplayed()
        compose.onNodeWithText("Download playlist").performClick()
        compose.onNodeWithText("1 episode to download").assertIsDisplayed()
        compose.onNodeWithText("Download").performClick()
        compose.runOnIdle { assertEquals(listOf(second), queued) }
    }

    @Test fun shelfCardsRenderProgressDurationAndMetadataCleanlyAcrossContinueAndShelfRows() {
        val resumed = VideoItem(
            id = 1,
            videoId = "vid-1",
            title = "Deep Ocean Documentary",
            author = "Marine Lab",
            durationMs = 300_000,
            thumbnailUrl = null,
            positionMs = 95_000,
            lastWatchedAt = 300,
            watchState = VideoWatchState.IN_PROGRESS
        )
        val shelfInProgress = VideoItem(
            id = 2,
            videoId = "vid-2",
            title = "Coral Reefs",
            author = "Oceanic",
            durationMs = 120_000,
            thumbnailUrl = null,
            positionMs = 45_000,
            lastWatchedAt = 100,
            watchState = VideoWatchState.IN_PROGRESS
        )
        val shelfUnwatched = VideoItem(
            id = 3,
            videoId = "vid-3",
            title = "Tidal Pools",
            author = "",
            durationMs = 180_000,
            thumbnailUrl = null,
            positionMs = 0,
            lastWatchedAt = 0,
            watchState = VideoWatchState.UNWATCHED
        )
        val downloads = mapOf(
            1L to VideoDownloadState(VideoDownloadPhase.Complete, audioOnly = false)
        )
        var opened: VideoItem? = null

        compose.setContent {
            PeekturnTheme {
                Box(Modifier.size(360.dp, 720.dp)) {
                    VideoLibraryScreen(
                        items = listOf(resumed, shelfInProgress, shelfUnwatched),
                        onOpen = { opened = it },
                        onImport = {},
                        onDelete = {},
                        downloads = downloads
                    )
                }
            }
        }

        // Continue watching hero card displays title, channel, duration badge, watched clock, and download status.
        compose.onNodeWithText("Continue watching").assertIsDisplayed()
        compose.onNodeWithText("Deep Ocean Documentary").assertIsDisplayed()
        compose.onNodeWithText("Marine Lab").assertIsDisplayed()
        compose.onNodeWithText("05:00").assertIsDisplayed()
        compose.onNodeWithText("01:35 / 05:00").assertIsDisplayed()
        compose.onNodeWithText("Video downloaded").assertIsDisplayed()

        // All videos shelf section renders item count and per-card progress, duration, and fallback channel metadata.
        compose.onNodeWithText("All videos").assertIsDisplayed()
        compose.onNodeWithText("2 videos").assertIsDisplayed()
        compose.onNodeWithText("Coral Reefs").assertIsDisplayed()
        compose.onNodeWithText("Oceanic").assertIsDisplayed()
        compose.onNodeWithText("02:00").assertIsDisplayed()
        compose.onNodeWithText("00:45 / 02:00").assertIsDisplayed()

        compose.onNodeWithText("Tidal Pools").assertIsDisplayed()
        compose.onNodeWithText("Unknown channel").assertIsDisplayed()
        compose.onNodeWithText("03:00").assertIsDisplayed()
        compose.onNodeWithText("Not started").assertIsDisplayed()

        // Shelf card exposes Role.Button open action independently of its trailing overflow menu.
        val coralCard = compose.onNode(hasText("Coral Reefs") and hasClickAction())
        assertEquals(Role.Button, coralCard.fetchSemanticsNode().config[SemanticsProperties.Role])
        compose.onNodeWithContentDescription("Options for Coral Reefs").assertIsDisplayed()
        coralCard.performClick()
        compose.runOnIdle { assertEquals(shelfInProgress, opened) }
    }
}
