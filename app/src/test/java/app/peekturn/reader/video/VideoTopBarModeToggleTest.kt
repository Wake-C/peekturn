package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.ui.PeekturnIcons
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
class VideoTopBarModeToggleTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun label(id: Int) = context.getString(id)

    private val readyWithCaptions = VideoPlaybackState(
        phase = VideoPhase.Ready,
        item = VideoItem(1L, "vid-1", "Walking Along the Quiet River", "Field Notes", 600_000L, null),
        audioAvailable = true,
        captions = CaptionDocument(
            videoId = "vid-1",
            trackId = "en",
            language = "en",
            automatic = false,
            sourceHash = "hash",
            cues = listOf(CaptionCue(1, 0L, 5_000L, "She let her steps become unhurried."))
        )
    )

    @Test fun topBarModeToggleExposesOnlyWatchAndReadWithoutAudioOnly() {
        val state = mutableStateOf(readyWithCaptions)
        var watchClicks = 0
        var readClicks = 0

        compose.setContent {
            PeekturnTheme {
                Box(Modifier.width(360.dp)) {
                    VideoTopBar(
                        title = state.value.item?.title.orEmpty(),
                        onBack = {},
                        onSettings = {},
                        controlsVisible = true,
                        hasItem = true,
                        landscape = false,
                        trailingIcon = PeekturnIcons.Fullscreen,
                        trailingDescription = label(R.string.video_ui_fullscreen),
                        onTrailing = {},
                        modeMenu = {
                            VideoModeMenu(
                                state = state.value,
                                onWatch = {
                                    watchClicks++
                                    state.value = state.value.copy(readMode = false, audioOnly = false)
                                },
                                onRead = {
                                    readClicks++
                                    state.value = state.value.copy(readMode = true, audioOnly = true)
                                }
                            )
                        }
                    )
                }
            }
        }

        // Container exposes mode title semantics, and Audio Only is removed from the top bar.
        compose.onNodeWithContentDescription(label(R.string.video_ui_mode_title)).assertIsDisplayed()
        compose.onNodeWithText(label(R.string.video_ui_mode_audio)).assertDoesNotExist()
        compose.onNodeWithContentDescription(label(R.string.video_ui_mode_audio)).assertDoesNotExist()

        val watchTab = compose.onNodeWithContentDescription(label(R.string.video_ui_mode_watch))
        val readTab = compose.onNodeWithContentDescription(label(R.string.video_ui_read))

        watchTab.assertIsDisplayed().assertIsSelected()
        readTab.assertIsDisplayed().assertIsNotSelected().assertIsEnabled().performClick()

        compose.runOnIdle { assertEquals(1, readClicks) }
        readTab.assertIsSelected()
        watchTab.assertIsNotSelected().performClick()

        compose.runOnIdle { assertEquals(1, watchClicks) }
        watchTab.assertIsSelected()
    }

    @Test fun readSegmentDisablesWhenNoCaptionsAreAvailable() {
        val noCaptions = readyWithCaptions.copy(captions = null)
        compose.setContent {
            PeekturnTheme {
                VideoModeMenu(state = noCaptions, onWatch = {}, onRead = {})
            }
        }

        compose.onNodeWithContentDescription(label(R.string.video_ui_mode_watch)).assertIsSelected().assertIsEnabled()
        compose.onNodeWithContentDescription(label(R.string.video_ui_read)).assertIsNotSelected().assertIsNotEnabled()
    }
}
