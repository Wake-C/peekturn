package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import app.peekturn.reader.model.FullscreenCaptionSize
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FullscreenCaptionsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun landscapeCaptionsRestOneLineAboveBottomAndLiftAboveTimelineWhenControlsShow() {
        val cue = CaptionCue(1, 0, 5_000, "A short sentence.")
        val state = VideoPlaybackState(
            phase = VideoPhase.Ready,
            positionMs = 500,
            durationMs = 5_000L,
            aspectRatio = 386f / 320f,
            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue))
        )
        var controls by mutableStateOf(false)
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            PeekturnTheme {
                Box(Modifier.size(386.dp, 320.dp).testTag("frame")) {
                    FullscreenOverlay(
                        state = state.copy(toolsVisible = controls),
                        safeDrawingInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                    )
                }
            }
        }
        val frame = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
        fun captionBounds() = compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        val resting = captionBounds()
        val restingGapDp = (frame.bottom - resting.bottom) / density
        assertTrue("Resting caption should sit ~1 line above bottom (20..40dp), was ${restingGapDp}dp", restingGapDp in 20f..40f)

        compose.runOnIdle { controls = true }
        compose.waitForIdle()
        val lifted = captionBounds()
        val timeline = compose.onNodeWithTag("fullscreen-timeline-bar", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val transport = compose.onNodeWithTag("fullscreen-transport", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Caption lifts upward when controls open", lifted.bottom < resting.bottom)
        assertTrue("Caption clears timeline bar", lifted.bottom < timeline.top)
        assertTrue("Center transport clears lifted caption", transport.bottom < lifted.top)
        assertEquals("Caption width stays identical", resting.width, lifted.width, 0.5f)
        assertEquals(
            "Timeline horizontal margins are symmetric",
            timeline.left - frame.left,
            frame.right - timeline.right,
            2f
        )

        compose.runOnIdle { controls = false }
        compose.waitForIdle()
        assertEquals(resting.bottom, captionBounds().bottom, 1f)
    }

    @Test fun portraitCaptionSitsJustBelowAWidePictureAndFallsBackForATallPicture() {
        val cue = CaptionCue(3, 2000, 6000, "A word in context explains the longer story behind what happened in the next chapter.")
        val state = VideoPlaybackState(positionMs = 3500, captions = CaptionDocument(
            "video", "en", "en", false, "hash", listOf(cue)))
        var aspect by mutableStateOf(16f / 9f)
        var controls by mutableStateOf(false)
        var selected: CaptionSelection? = null
        var density = 1f
        var safeBottom = 0
        compose.setContent {
            density = LocalDensity.current.density
            safeBottom = WindowInsets.safeDrawing.getBottom(LocalDensity.current)
            PeekturnTheme {
                Box(Modifier.size(300.dp, 560.dp).testTag("portrait-frame")) {
                    FullscreenCaptions(state.copy(aspectRatio = aspect, toolsVisible = controls)) { _, word -> selected = word }
                }
            }
        }
        val frame = compose.onNodeWithTag("portrait-frame").fetchSemanticsNode().boundsInRoot
        val sentence = compose.onNodeWithText(cue.text, useUnmergedTree = true)
        val widePictureBottom = frame.center.y + frame.width / aspect / 2
        fun assertBelowPicture() {
            val text = sentence.fetchSemanticsNode().boundsInRoot
            assertEquals(frame.center.x, text.center.x, 2f)
            // 8dp from the picture to the caption surface, then 5dp of text padding.
            assertEquals(widePictureBottom + 13 * density, text.top, 2f)
        }
        assertBelowPicture()
        val viewingBounds = sentence.fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { controls = true }
        assertBelowPicture()
        assertEquals(viewingBounds, sentence.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithText("00:02").assertDoesNotExist()
        val layouts = mutableListOf<TextLayoutResult>()
        sentence.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        sentence.performTouchInput { click(layouts.single().getBoundingBox(2).center) }
        compose.runOnIdle {
            assertEquals("word", selected?.term)
            controls = false
            aspect = 9f / 16f
        }
        val text = sentence.fetchSemanticsNode().boundsInRoot
        val pictureHeight = minOf(frame.height, frame.width / aspect)
        val pictureBottomMargin = (frame.height - pictureHeight) / 2 + (pictureHeight * .09f).coerceIn(12 * density, 64 * density)
        val bottomMargin = maxOf(pictureBottomMargin, safeBottom + 64 * density)
        assertEquals(frame.bottom - bottomMargin - 5 * density, text.bottom, 2f)
    }

    @Test fun longLargeCaptionsScrollInTheBandAboveTheFooter() {
        val cue = CaptionCue(1, 0, 5000, "A long subtitle with many words. ".repeat(24))
        val state = VideoPlaybackState(positionMs = 500, aspectRatio = 16f / 9f, toolsVisible = true,
            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue)))
        var density = 1f
        var inset = 0
        compose.setContent {
            density = LocalDensity.current.density
            inset = WindowInsets.safeDrawing.getBottom(LocalDensity.current)
            PeekturnTheme {
                Box(Modifier.size(300.dp, 560.dp).testTag("frame")) {
                    FullscreenCaptions(state, FullscreenCaptionSize.LARGE) { _, _ -> }
                }
            }
        }
        val frame = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
        val scrolling = compose.onNode(hasScrollAction(), useUnmergedTree = true)
        val viewport = scrolling.fetchSemanticsNode().boundsInRoot
        val pictureBottom = frame.center.y + frame.width / state.aspectRatio / 2
        assertTrue(viewport.top > pictureBottom)
        assertTrue(viewport.bottom <= frame.bottom - inset - 56 * density)
        scrolling.performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> scroll(0f, viewport.height) }
        val scrollAxis = scrolling.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        compose.runOnIdle { assertTrue(scrollAxis.value() > 0f) }
    }

    @Test fun fullscreenSizeChangesTextAndLineHeightInBothOrientations() {
        val cue = CaptionCue(1, 0, 5000, "A short subtitle.")
        val state = VideoPlaybackState(positionMs = 500, captions = CaptionDocument(
            "video", "en", "en", false, "hash", listOf(cue)))
        var portrait by mutableStateOf(true)
        var size by mutableStateOf(FullscreenCaptionSize.MEDIUM)
        compose.setContent {
            PeekturnTheme {
                Box(if (portrait) Modifier.size(280.dp, 480.dp) else Modifier.size(300.dp, 240.dp)) {
                    FullscreenCaptions(state, size) { _, _ -> }
                }
            }
        }
        val sentence = compose.onNodeWithText(cue.text, useUnmergedTree = true)
        for (upright in listOf(true, false)) {
            for (choice in FullscreenCaptionSize.entries) {
                compose.runOnIdle { portrait = upright; size = choice }
                val layouts = mutableListOf<TextLayoutResult>()
                sentence.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val style = layouts.single().layoutInput.style
                assertEquals((if (upright) 19f else 16f) * choice.scale, style.fontSize.value, .01f)
                assertEquals((if (upright) 26f else 19f) * choice.scale, style.lineHeight.value, .01f)
            }
        }
    }

    @Test fun landscapeCaptionsCenterShortAndWrappedLinesOnTheSameBottomEdge() {
        val short = CaptionCue(1, 0, 5_000, "A few words in the middle.")
        val long = short.copy(id = 2, text = "A longer sentence wraps at the edge of the centered subtitle area, and stays in the middle on the next line.")
        var cue by mutableStateOf(short)
        var controls by mutableStateOf(false)
        var selected: CaptionSelection? = null
        compose.setContent {
            PeekturnTheme {
                Box(Modifier.size(386.dp, 320.dp).testTag("landscape-frame")) {
                    FullscreenOverlay(
                        state = VideoPlaybackState(
                            phase = VideoPhase.Ready,
                            positionMs = 500,
                            durationMs = 5_000L,
                            toolsVisible = controls,
                            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue))
                        ),
                        captionSize = FullscreenCaptionSize.SMALL,
                        onLookup = { _, word -> selected = word },
                        safeDrawingInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                    )
                }
            }
        }
        val frame = compose.onNodeWithTag("landscape-frame").fetchSemanticsNode().boundsInRoot
        val bottomEdges = mutableMapOf<Boolean, Float>()
        for (sentence in listOf(short, long)) {
            var viewingBounds: androidx.compose.ui.geometry.Rect? = null
            for (showControls in listOf(false, true)) {
                compose.runOnIdle { cue = sentence; controls = showControls }
                compose.waitForIdle()
                val text = compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)
                val layouts = mutableListOf<TextLayoutResult>()
                text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val layout = layouts.single()
                val bounds = text.fetchSemanticsNode().boundsInRoot
                assertEquals(TextAlign.Center, layout.layoutInput.style.textAlign)
                assertEquals(frame.center.x, bounds.center.x, 2f)
                if (showControls) {
                    assertEquals("Caption width stays identical across control toggles", viewingBounds!!.width, bounds.width, 1f)
                    assertEquals("Caption height stays identical across control toggles", viewingBounds!!.height, bounds.height, 1f)
                    assertTrue("Caption lifts above timeline when controls show", bounds.bottom < viewingBounds!!.bottom)
                    val timeline = compose.onNodeWithTag("fullscreen-timeline-bar", useUnmergedTree = true)
                        .fetchSemanticsNode().boundsInRoot
                    assertTrue("Caption sits above timeline bar", bounds.bottom < timeline.top)
                } else {
                    viewingBounds = bounds
                }
                if (sentence == short) bottomEdges[showControls] = bounds.bottom
                else assertEquals(bottomEdges.getValue(showControls), bounds.bottom, 2f)
                assertTrue(bounds.width <= frame.width)
                assertTrue(if (sentence == short) layout.lineCount == 1 else layout.lineCount == 2)
                val lineCenter = (layout.getLineLeft(0) + layout.getLineRight(0)) / 2f
                assertEquals(frame.center.x, bounds.left + lineCenter, 2f)
            }
        }
        compose.runOnIdle { controls = false; cue = short }
        compose.waitForIdle()
        val text = compose.onNodeWithText(short.text, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        text.performTouchInput { click(layouts.single().getBoundingBox(3).center) }
        compose.runOnIdle { assertEquals("few", selected?.term) }
    }
}
