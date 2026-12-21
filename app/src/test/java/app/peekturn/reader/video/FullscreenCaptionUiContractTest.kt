package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.model.FullscreenCaptionSize
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FullscreenCaptionUiContractTest {
    @get:Rule val compose = createComposeRule()

    @Test fun landscapeCaptionsRestOneLineAboveBottomAndLiftAboveTimelineWithoutReflow() {
        val cue = CaptionCue(
            1, 0, 5_000,
            "You can read a long subtitle at your own pace and open the playback controls without losing your place in the sentence."
        )
        val item = VideoItem(1L, "vid-1", "ALADDIN | A Thousand and One Nights", "Channel", 12_699_000L, null)
        val state = VideoPlaybackState(
            phase = VideoPhase.Ready,
            item = item,
            positionMs = 500,
            durationMs = 12_699_000L,
            aspectRatio = 16f / 9f,
            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue))
        )
        val controls = mutableStateOf(false)
        val captionSize = mutableStateOf(FullscreenCaptionSize.MEDIUM)
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            PeekturnTheme {
                Box(Modifier.size(800.dp, 360.dp).testTag("picture")) {
                    FullscreenOverlay(
                        state = state.copy(toolsVisible = controls.value),
                        captionSize = captionSize.value,
                        safeDrawingInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                    )
                }
            }
        }

        fun captionNode() = compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)
        fun captionLayout(): TextLayoutResult {
            val results = mutableListOf<TextLayoutResult>()
            captionNode().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            return results.single()
        }

        val frame = compose.onNodeWithTag("picture").fetchSemanticsNode().boundsInRoot
        val restingBounds = captionNode().fetchSemanticsNode().boundsInRoot
        val restingLayout = captionLayout()
        val restingBottomGapDp = (frame.bottom - restingBounds.bottom) / density
        assertTrue(
            "Resting landscape caption must sit ~1 line above the bottom edge (20..40dp), was ${restingBottomGapDp}dp",
            restingBottomGapDp in 20f..40f
        )
        assertEquals("A long landscape cue is paged into two measured lines", 2, restingLayout.lineCount)

        // Show controls: timeline sits at bottom, captions lift cleanly above it with zero text reflow.
        compose.runOnIdle { controls.value = true }
        compose.waitForIdle()
        val liftedBounds = captionNode().fetchSemanticsNode().boundsInRoot
        val liftedLayout = captionLayout()
        val timelineBounds = compose.onNodeWithTag("fullscreen-timeline-bar", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val transportBounds = compose.onNodeWithTag("fullscreen-transport", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        assertEquals("Caption text must not change when controls open", restingLayout.layoutInput.text.text, liftedLayout.layoutInput.text.text)
        assertEquals("Caption line count must not change when controls open", restingLayout.lineCount, liftedLayout.lineCount)
        assertEquals("Caption horizontal width must remain identical", restingBounds.width, liftedBounds.width, 0.5f)
        assertEquals("Caption horizontal center must remain identical", restingBounds.center.x, liftedBounds.center.x, 0.5f)
        assertTrue("Caption must lift upward when controls open", liftedBounds.bottom < restingBounds.bottom)
        assertTrue(
            "Caption bottom (${liftedBounds.bottom}) must sit cleanly above timeline top (${timelineBounds.top})",
            liftedBounds.bottom < timelineBounds.top
        )
        val captionToTimelineGapDp = (timelineBounds.top - liftedBounds.bottom) / density
        assertTrue("Gap above timeline should be 8..16dp, was ${captionToTimelineGapDp}dp", captionToTimelineGapDp in 8f..16f)
        assertTrue(
            "Center transport bottom (${transportBounds.bottom}) must not overlap lifted 2-line caption top (${liftedBounds.top})",
            transportBounds.bottom < liftedBounds.top
        )
        val leftMarginDp = (timelineBounds.left - frame.left) / density
        val rightMarginDp = (frame.right - timelineBounds.right) / density
        assertEquals("Timeline bar horizontal margins must be symmetric", leftMarginDp, rightMarginDp, 1f)
        assertTrue("Timeline bar must have non-zero horizontal margin", leftMarginDp >= 12f)

        // Even with LARGE 2-line captions, transport and timeline must remain non-overlapping.
        compose.runOnIdle { captionSize.value = FullscreenCaptionSize.LARGE }
        compose.waitForIdle()
        val largeBounds = captionNode().fetchSemanticsNode().boundsInRoot
        val largeTransport = compose.onNodeWithTag("fullscreen-transport", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val largeTimeline = compose.onNodeWithTag("fullscreen-timeline-bar", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("LARGE 2-line caption must sit above timeline", largeBounds.bottom < largeTimeline.top)
        assertTrue("LARGE 2-line caption must not overlap center transport", largeTransport.bottom < largeBounds.top)

        // Hide controls: caption returns to its resting position with identical text/width.
        compose.runOnIdle { captionSize.value = FullscreenCaptionSize.MEDIUM; controls.value = false }
        compose.waitForIdle()
        val restoredBounds = captionNode().fetchSemanticsNode().boundsInRoot
        assertEquals(restingBounds.bottom, restoredBounds.bottom, 1f)
        assertEquals(restingBounds.width, restoredBounds.width, 0.5f)
        assertEquals(restingLayout.layoutInput.text.text, captionLayout().layoutInput.text.text)
    }

    @Test fun asymmetricDisplayCutoutKeepsTimelineAndTopBarSymmetricallyInsideSafeBounds() {
        val cue = CaptionCue(1, 1_290_000L, 1_300_000L, "The lamp master.")
        val item = VideoItem(1L, "vid-1", "ALADDIN | A Thousand and One Nights", "Channel", 12_699_000L, null)
        val state = VideoPlaybackState(
            phase = VideoPhase.Ready,
            item = item,
            positionMs = 1_294_000L,
            durationMs = 12_699_000L,
            aspectRatio = 16f / 9f,
            toolsVisible = true,
            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue))
        )
        val safeLeftDp = 44.dp
        val safeBottomDp = 20.dp
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            PeekturnTheme {
                Box(Modifier.size(800.dp, 360.dp).testTag("frame")) {
                    FullscreenOverlay(
                        state = state,
                        safeDrawingInsets = WindowInsets(left = safeLeftDp, top = 0.dp, right = 0.dp, bottom = safeBottomDp)
                    )
                }
            }
        }
        compose.waitForIdle()
        val frame = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
        val timeline = compose.onNodeWithTag("fullscreen-timeline-bar", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val caption = compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val transport = compose.onNodeWithTag("fullscreen-transport", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        val leftMarginDp = (timeline.left - frame.left) / density
        val rightMarginDp = (frame.right - timeline.right) / density
        val bottomMarginDp = (frame.bottom - timeline.bottom) / density
        assertTrue("Timeline left margin (${leftMarginDp}dp) must clear left display cutout (${safeLeftDp.value}dp)", leftMarginDp >= safeLeftDp.value)
        assertTrue("Timeline right margin (${rightMarginDp}dp) must symmetrically clear right edge (>= ${safeLeftDp.value}dp)", rightMarginDp >= safeLeftDp.value)
        assertEquals("Timeline left and right margins must be symmetric under asymmetric cutout", leftMarginDp, rightMarginDp, 1f)
        assertTrue("Timeline bottom margin (${bottomMarginDp}dp) must clear bottom safe inset (${safeBottomDp.value}dp)", bottomMarginDp >= safeBottomDp.value)
        assertTrue("Caption must stay cleanly above timeline bar", caption.bottom < timeline.top)
        assertTrue("Transport must stay cleanly above caption", transport.bottom < caption.top)

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val backBounds = compose.onNodeWithContentDescription(context.getString(R.string.video_ui_back))
            .fetchSemanticsNode().boundsInRoot
        val exitBounds = compose.onNodeWithContentDescription(context.getString(R.string.video_ui_exit_fullscreen))
            .fetchSemanticsNode().boundsInRoot
        val topLeftInsetDp = (backBounds.left - frame.left) / density
        val topRightInsetDp = (frame.right - exitBounds.right) / density
        assertTrue("Top bar back button must clear left cutout", topLeftInsetDp >= safeLeftDp.value)
        assertTrue("Top bar exit button must symmetrically clear right edge", topRightInsetDp >= safeLeftDp.value)
        assertEquals("Top bar outer controls must be symmetric", topLeftInsetDp, topRightInsetDp, 1f)
    }

    @Test fun portraitFullscreenKeepsCaptionInPlaceWhenControlsToggle() {
        val cue = CaptionCue(
            1, 0, 5_000,
            "You can read a long subtitle at your own pace and open the playback controls without losing your place in the sentence."
        )
        val state = VideoPlaybackState(
            phase = VideoPhase.Ready,
            positionMs = 500,
            durationMs = 5_000L,
            aspectRatio = 16f / 9f,
            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue))
        )
        val controls = mutableStateOf(false)
        compose.setContent {
            PeekturnTheme {
                Box(Modifier.size(320.dp, 620.dp).testTag("picture")) {
                    FullscreenOverlay(
                        state = state.copy(toolsVisible = controls.value),
                        safeDrawingInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                    )
                }
            }
        }
        fun caption() = compose.onNodeWithText(cue.text, useUnmergedTree = true)
        fun lineCount(): Int {
            val results = mutableListOf<TextLayoutResult>()
            caption().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            return results.single().lineCount
        }
        val viewingBounds = caption().fetchSemanticsNode().boundsInRoot
        val viewingLines = lineCount()
        assertTrue("The cue must wrap to test portrait caption layout", viewingLines > 1)
        compose.runOnIdle { controls.value = true }
        compose.waitForIdle()
        assertEquals(viewingBounds, caption().fetchSemanticsNode().boundsInRoot)
        assertEquals(viewingLines, lineCount())
        val timeline = compose.onNodeWithTag("fullscreen-timeline-bar", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Portrait caption must sit above the bottom timeline bar", viewingBounds.bottom < timeline.top)
    }
}
