package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.model.FullscreenCaptionLength
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Measured caption ownership and real pointer-dispatch regressions, including paused transport. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LandscapeCaptionOwnershipRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun overlappingUntimedCueShowsEveryMeasuredPageBeforeTheNextCueStarts() {
        val cue = CaptionCue(71, 0, 8_000,
            "The speaker explains why every opening word and every later word must remain " +
                "visible before the following caption takes ownership of the picture.")
        val next = CaptionCue(72, 2_000, 10_000, "The following cue.")
        val source = document(listOf(cue, next))
        val originalKey = captionSectionKey(source, source.cues, 0)
        val state = mutableStateOf(VideoPlaybackState(phase = VideoPhase.Ready,
            captions = source, positionMs = cue.startMs, aspectRatio = 9f / 16f))
        var selectedCue: Int? = null
        var selected: CaptionSelection? = null
        show(state) { id, selection -> selectedCue = id; selected = selection }

        val measuredPages = readAllPages()
        assertTrue("The native FIT picture must require several pages", measuredPages.size >= 3)
        val fullText = VideoReadingText.from(cue.text).text
        assertEquals("Manual pages retain the complete source text", fullText, measuredPages.joinToString(""))
        var from = 0
        measuredPages.forEachIndexed { index, expected ->
            // A page's measured text midpoint lies inside its share of the actual ownership window.
            val at = ((from + expected.length / 2.0) * next.startMs / fullText.length).toLong()
            compose.runOnIdle { state.value = state.value.copy(positionMs = at, isPlaying = true) }
            assertEquals("Measured page ${index + 1}/${measuredPages.size} must be visible at $at ms " +
                "before cue ${next.id} takes over at ${next.startMs} ms", expected, renderedText())
            assertEquals(0, activeCueIndex(state.value.displayedCues, at))
            from += expected.length
        }
        compose.runOnIdle { state.value = state.value.copy(positionMs = next.startMs - 1, isPlaying = false) }
        assertEquals("The tail is reachable before ownership changes", measuredPages.last(), renderedText())
        tapFirstWord()
        compose.runOnIdle {
            assertEquals(cue.id, selectedCue)
            assertTrue(selected!!.start >= fullText.length - measuredPages.last().length)
            assertEquals(selected!!.term, cue.text.substring(selected!!.start, selected!!.end))
            // The same source cue still supplies the lookup and replay interval and section key.
            assertEquals(listOf(cue, next), state.value.displayedCues)
            assertEquals(0L, state.value.displayedCues[0].startMs)
            assertEquals(8_000L, state.value.displayedCues[0].endMs)
            assertEquals(originalKey, captionSectionKey(source, state.value.displayedCues, 0))
        }
        compose.runOnIdle { state.value = state.value.copy(positionMs = next.startMs, isPlaying = true) }
        assertEquals(next.text, renderedText())
        assertEquals(1, activeCueIndex(state.value.displayedCues, next.startMs))
        compose.runOnIdle { state.value = state.value.copy(positionMs = 0) }
        assertEquals("Backward seek restores the first measured page", measuredPages.first(), renderedText())
        assertEquals(source, state.value.captions)
    }

    @Test fun timedSlicesStartingOutsideTheOwnershipWindowKeepTheirTextAndAnchors() {
        val words = List(36) { index -> CaptionWord("word${index.toString().padStart(2, '0')}", index * 200L) }
        val cue = CaptionCue(81, 0, 8_000, words.joinToString(" ") { it.text }, words)
        val next = CaptionCue(82, 2_000, 10_000, "The next cue owns this picture.")
        val source = document(listOf(cue, next))
        val unbounded = watchingCaptionSegments(document(listOf(cue)), listOf(cue),
            FullscreenCaptionLength.SHORT.watchBudget()).single()
        assertTrue("The fixture must contain a source slice that starts after ownership ends",
            unbounded.any { it.startMs >= next.startMs })
        val state = mutableStateOf(VideoPlaybackState(phase = VideoPhase.Ready,
            captions = source, positionMs = 0, aspectRatio = 9f / 16f))
        var selectedCue: Int? = null
        var selected: CaptionSelection? = null
        show(state, FullscreenCaptionLength.SHORT) { id, selection -> selectedCue = id; selected = selection }

        val measuredPages = readAllPages()
        assertTrue(measuredPages.size > 1)
        assertEquals("Slices beyond the next cue's start must stay in reachable measured pages",
            VideoReadingText.from(cue.text).text, measuredPages.joinToString(""))
        compose.runOnIdle { state.value = state.value.copy(positionMs = next.startMs - 1, isPlaying = true) }
        assertEquals("The original final words appear before the next cue", measuredPages.last(), renderedText())
        tapFirstWord()
        compose.runOnIdle {
            assertEquals(cue.id, selectedCue)
            assertEquals(selected!!.term, cue.text.substring(selected!!.start, selected!!.end))
        }
        val bounded = watchingCaptionSegments(source, source.cues,
            FullscreenCaptionLength.SHORT.watchBudget()).first()
        assertTrue(bounded.all { it.startMs < next.startMs })
        assertEquals(cue.text, bounded.joinToString("") { it.text })
        fun anchors(parts: List<CaptionWatchSegment>) = parts.flatMap { part ->
            part.anchors.map { (part.sourceStart + it.textOffset) to it.startMs }
        }
        assertEquals("Display ownership must not rewrite or remove source anchors", anchors(unbounded), anchors(bounded))
        assertEquals(cue.endMs, bounded.last().endMs)
        assertEquals(words, source.cues.first().words)
        compose.runOnIdle { state.value = state.value.copy(positionMs = next.startMs) }
        assertEquals(1, activeCueIndex(state.value.displayedCues, next.startMs))
        assertTrue(next.text.startsWith(renderedText().trimEnd()))
        compose.runOnIdle { state.value = state.value.copy(positionMs = 0) }
        assertEquals(measuredPages.first(), renderedText())
    }

    @Test fun realSwipesAfterPausedNextUseTheNewCuesPageStateAndLookupOffsets() {
        // Repeated source text deliberately guarantees identical measured page counts and indices.
        val text = "We follow the same repeated explanation while every caption keeps its own identity " +
            "and every later word remains available to select."
        val first = CaptionCue(91, 0, 8_000, text)
        val second = CaptionCue(92, 9_000, 17_000, text)
        val source = document(listOf(first, second))
        val state = mutableStateOf(VideoPlaybackState(phase = VideoPhase.Ready,
            captions = source, positionMs = 0, aspectRatio = 9f / 16f))
        var selectedCue: Int? = null
        var selected: CaptionSelection? = null
        show(state, transport = true) { id, selection -> selectedCue = id; selected = selection }

        val firstPage = renderedText()
        assertTrue(firstPage.length < text.length)
        val pageDescription = pageDescription()
        // Pointer input starts lazily. A real boundary swipe starts the old cue's handler without
        // changing pageIndex, which would otherwise restart it and conceal the stale callback.
        page().performTouchInput { swipeRight() }
        assertEquals(firstPage, renderedText())
        val nextLabel = context().getString(R.string.video_ui_next_subtitle)
        compose.onNodeWithContentDescription(nextLabel).performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(second.startMs, state.value.positionMs)
            assertFalse("Next subtitle is a seek and preserves pause", state.value.isPlaying)
            assertEquals(1, activeCueIndex(state.value.displayedCues, state.value.positionMs))
            assertNull(selected)
        }
        assertEquals("The new cue has the same page index and count", pageDescription, pageDescription())
        assertEquals(firstPage, renderedText())

        // This must dispatch touch events. Accessibility custom actions have fresh callbacks and
        // cannot reproduce the pointer coroutine retaining the previous cue's detached state.
        page().performTouchInput { swipeLeft() }
        val secondPage = renderedText()
        assertNotEquals("A real left swipe after paused Next must turn the current cue's page",
            firstPage, secondPage)
        assertTrue(text.startsWith(firstPage + secondPage))
        tapFirstWord()
        compose.runOnIdle {
            assertEquals(second.id, selectedCue)
            assertTrue(selected!!.start >= firstPage.length)
            assertEquals(selected!!.term, second.text.substring(selected!!.start, selected!!.end))
            assertEquals(listOf(first, second), state.value.displayedCues)
        }
    }

    private fun show(
        state: MutableState<VideoPlaybackState>,
        length: FullscreenCaptionLength = FullscreenCaptionLength.STANDARD,
        transport: Boolean = false,
        onLookup: (Int, CaptionSelection) -> Unit
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                PeekturnTheme {
                    Box(Modifier.size(800.dp, 320.dp)) {
                        FullscreenCaptions(state.value, length = length, onLookup = onLookup)
                        if (transport) Box(Modifier.align(Alignment.TopCenter)) {
                            VideoCompactTransport(state.value, onPrevious = {}, onTogglePlay = {}, onNext = {
                                val cues = state.value.displayedCues
                                nextCueIndex(cues, state.value.positionMs)?.let { index ->
                                    state.value = state.value.copy(positionMs = cues[index].startMs)
                                }
                            })
                        }
                    }
                }
            }
        }
    }

    private fun readAllPages(): List<String> {
        val result = mutableListOf<String>()
        do {
            val measured = layout(page())
            assertTrue("The native page uses at most two lines", measured.lineCount <= 2)
            assertFalse("The native page is not visually clipped", measured.hasVisualOverflow)
            result += measured.layoutInput.text.text
            assertTrue("The finite source must have a finite measured partition", result.size < 100)
        } while (nextPage())
        return result
    }

    private fun nextPage(): Boolean {
        val label = context().getString(R.string.video_ui_caption_next_page)
        val action = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions),
            useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { it.config[SemanticsActions.CustomActions] }.firstOrNull { it.label == label }
            ?: return false
        compose.runOnIdle { assertTrue(action.action()) }
        return true
    }

    private fun pageDescription(): String = generateSequence(page().fetchSemanticsNode()) { it.parent }
        .first { it.config.contains(SemanticsProperties.StateDescription) }
        .config[SemanticsProperties.StateDescription]

    private fun tapFirstWord() {
        val measured = layout(page())
        val letter = measured.layoutInput.text.text.indexOfFirst { it.isLetter() }
        assertTrue(letter >= 0)
        page().performTouchInput { click(measured.getBoundingBox(letter).center) }
    }

    private fun renderedText() = layout(page()).layoutInput.text.text
    private fun page() = compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)
    private fun context() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun document(cues: List<CaptionCue>) = CaptionDocument("ownership", "en", "en", false, "fixture", cues)

    private fun layout(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }
}
