package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.model.FullscreenCaptionSize
import app.peekturn.reader.model.LookupContext
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Native text-layout, pointer-dispatch and playback-boundary regressions. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LandscapeCaptionBoundaryRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun measuredPagesRespectAnInternalSourceAnchorBeforeAndAfterBackwardSeek() {
        val text = "We keep speaking these same opening words until the pause " +
            "and then we finish this entire sentence with the ending."
        val initialCue = CaptionCue(71, 0, 8_000, text)
        val state = mutableStateOf(VideoPlaybackState(
            phase = VideoPhase.Ready, positionMs = 1, aspectRatio = 9f / 16f,
            captions = document(listOf(initialCue))))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                PeekturnTheme {
                    Box(Modifier.size(800.dp, 320.dp)) {
                        FullscreenCaptions(state.value) { _, _ -> }
                    }
                }
            }
        }
        // Derive the source split from real layout instead of hard-coding glyph widths.
        val firstPage = layout(page()).layoutInput.text.text
        assertTrue("The real narrow FIT picture must require several pages", nextPage())
        val secondPage = layout(page()).layoutInput.text.text
        val split = text.indexOf(secondPage)
        assertTrue("The page boundary must be inside the original cue", split in 1 until text.length)
        assertEquals(firstPage.trimEnd(), text.substring(0, split).trimEnd())
        val source = document(listOf(
            CaptionCue(1, 0, 7_500, text.substring(0, split).trimEnd()),
            CaptionCue(2, 7_500, 8_000, text.substring(split))))
        val merged = sentenceCaptions(source)
        assertEquals(1, merged.size)
        compose.runOnIdle {
            state.value = state.value.copy(captions = source, mergedCues = merged,
                positionMs = 4_200, isPlaying = true)
        }
        assertEquals("The first source block has not ended; its only page must remain visible",
            firstPage, layout(page()).layoutInput.text.text)
        compose.runOnIdle { state.value = state.value.copy(positionMs = 7_499) }
        assertEquals(firstPage, layout(page()).layoutInput.text.text)
        compose.runOnIdle { state.value = state.value.copy(positionMs = 7_500) }
        assertNotEquals("The real source anchor starts the next page", firstPage,
            layout(page()).layoutInput.text.text)
        compose.runOnIdle { state.value = state.value.copy(positionMs = 4_200) }
        assertEquals("Backward seek uses the same source anchors", firstPage,
            layout(page()).layoutInput.text.text)
    }

    @Test fun tappingAndLongPressingAWrappedWordLooksUpTheWholeOriginalWord() {
        val word = "pneumonoultramicroscopicsilicovolcanoconiosis"
        val source = "  \n🌙\t$word."
        var selected: CaptionSelection? = null
        var selectedCue: Int? = null
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                PeekturnTheme {
                    Box(Modifier.size(800.dp, 320.dp)) {
                        FullscreenCaptions(VideoPlaybackState(phase = VideoPhase.Ready,
                            positionMs = 1, aspectRatio = 9f / 16f,
                            captions = document(listOf(CaptionCue(71, 0, 8_000, source)))),
                            size = FullscreenCaptionSize.LARGE) { cue, selection ->
                            selectedCue = cue
                            selected = selection
                        }
                    }
                }
            }
        }
        // A whitespace page before the unbroken word is allowed. Reach its first visible letters.
        var measured = layout(page())
        var attempts = 0
        while (measured.layoutInput.text.text.none { it.isLetter() }) {
            assertTrue("The original word must remain reachable", nextPage())
            measured = layout(page())
            assertTrue(++attempts < 10)
        }
        val visible = measured.layoutInput.text.text
        assertTrue("The narrow picture deliberately splits one word across pages", !visible.contains(word))
        val letter = visible.indexOfFirst { it.isLetter() }
        val target = measured.getBoundingBox(letter).center
        page().performTouchInput { click(target) }
        compose.runOnIdle {
            assertEquals(71, selectedCue)
            assertEquals("A display fragment is not a dictionary query", word, selected?.term)
            assertEquals(source.indexOf(word), selected?.start)
            assertEquals(source.indexOf(word) + word.length, selected?.end)
        }
        compose.runOnIdle { selected = null }
        page().performTouchInput { longClick(target) }
        compose.runOnIdle {
            assertEquals("Long press uses the same original-word boundary", word, selected?.term)
            assertEquals(source.indexOf(word), selected?.start)
            assertEquals(source.indexOf(word) + word.length, selected?.end)
        }
    }

    @Test fun measuredPagesKeepTheCurrentlyTimedWordVisibleAcrossAnInternalPause() {
        val words = listOf(
            CaptionWord("Wait", 0), CaptionWord("here", 400), CaptionWord("while", 6_000),
            CaptionWord("I", 6_500), CaptionWord("open", 7_000),
            CaptionWord("the", 7_300), CaptionWord("door.", 7_600)
        )
        val cue = CaptionCue(1, 0, 8_000, words.joinToString(" ") { it.text }, words)
        val document = CaptionDocument("probe", "en", "en", false, "fixture", listOf(cue))
        val reading = sentenceCaptions(document)
        val segments = watchingCaptionSegments(document, reading).single()
        assertEquals(1, segments.size)
        assertTrue(segments.single().hasInternalTiming)
        val position = mutableStateOf(500L)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                PeekturnTheme {
                    Box(Modifier.size(800.dp, 320.dp)) {
                        FullscreenCaptions(VideoPlaybackState(
                            captions = document,
                            mergedCues = reading,
                            positionMs = position.value,
                            aspectRatio = 9f / 16f,
                            isPlaying = true
                        ), size = FullscreenCaptionSize.LARGE) { _, _ -> }
                    }
                }
            }
        }
        assertTrue(layout(page()).layoutInput.text.text.contains("here"))
        for (at in listOf(3_000L, 5_999L)) {
            compose.runOnIdle { position.value = at }
            assertTrue("The real word anchor keeps 'here' current until 6000 ms; a visual page must not " +
                "discard it at $at ms. Visible=${layout(page()).layoutInput.text.text}",
                layout(page()).layoutInput.text.text.contains("here"))
        }
        compose.runOnIdle { position.value = 7_050L }
        assertTrue("An exact later word anchor must select its containing page",
            layout(page()).layoutInput.text.text.contains("open"))
    }

    @Test fun lookupPinsTheChosenPageThroughReplayEndGapAndNextCueUntilPlaybackResumes() {
        val cue = CaptionCue(71, 0, 8_000, "The speaker explains a long sentence while every word remains available. ".repeat(6))
        val source = document(listOf(cue, CaptionCue(72, 9_000, 12_000, "The following cue.")))
        val state = mutableStateOf(VideoPlaybackState(phase = VideoPhase.Ready,
            captions = source, positionMs = 1, aspectRatio = 9f / 16f))
        compose.setContent {
            PeekturnTheme {
                Box(Modifier.size(800.dp, 320.dp)) {
                    FullscreenCaptions(state.value) { id, selection ->
                        state.value = state.value.copy(isPlaying = false, lookup = VideoLookupRequest(
                            LookupContext(selection.term), id, selection, cue.startMs, cue.endMs,
                            returnPositionMs = 1, resumeOnDismiss = false))
                    }
                }
            }
        }
        val firstPage = layout(page()).layoutInput.text.text
        assertTrue(nextPage())
        val chosen = layout(page())
        val chosenPage = chosen.layoutInput.text.text
        assertNotEquals(firstPage, chosenPage)
        val letter = chosenPage.indexOfFirst { it.isLetter() }
        page().performTouchInput { click(chosen.getBoundingBox(letter).center) }
        compose.runOnIdle { assertTrue(state.value.lookup != null) }
        for (position in listOf(4_000L, 8_000L, 8_500L, 9_500L)) {
            compose.runOnIdle { state.value = state.value.copy(positionMs = position, isPlaying = position < cue.endMs) }
            val rendered = layout(page())
            assertEquals("Lookup retains its page at $position ms", chosenPage, rendered.layoutInput.text.text)
            assertTrue("The source selection remains highlighted", rendered.layoutInput.text.spanStyles.isNotEmpty())
        }
        // The player restores lookup.returnPositionMs when the sheet closes.
        compose.runOnIdle { state.value = state.value.copy(lookup = null, positionMs = 1, isPlaying = false) }
        assertEquals("Closing a paused lookup retains the page the user was reading", chosenPage,
            layout(page()).layoutInput.text.text)
        compose.runOnIdle { state.value = state.value.copy(isPlaying = true) }
        assertEquals("Resuming playback follows the real clock again", firstPage, layout(page()).layoutInput.text.text)
    }

    private fun document(cues: List<CaptionCue>) =
        CaptionDocument("sample", "en", "en", false, "fixture", cues)

    private fun page() = compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)

    private fun layout(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private fun nextPage(): Boolean {
        val label = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(R.string.video_ui_caption_next_page)
        val next = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions),
            useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { it.config[SemanticsActions.CustomActions] }.firstOrNull { it.label == label }
            ?: return false
        compose.runOnIdle { assertTrue(next.action()) }
        return true
    }
}
