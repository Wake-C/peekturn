package app.peekturn.reader.reader

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.ReaderPreferences
import app.peekturn.reader.narration.NarrationState
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderDesignUiTest {
    @get:Rule val compose = createComposeRule()
    private fun label(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private fun previewLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithTag("reader-preview-paragraph-0")
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }
    private fun chooseLargeText() {
        compose.onNode(hasText(label(R.string.reader_size_large)) and
            hasAnyAncestor(hasContentDescription(label(R.string.reader_typography_size))))
            .performScrollTo().performClick()
    }

    @Test fun previewShowsTheDraftAndOnlyApplyCommitsItsPreferences() {
        var applied: Pair<ReaderPreferences, String>? = null
        val initial = AppSettings()
        compose.setContent {
            PeekturnTheme {
                ReaderTypographySheet(initial, { reading, theme -> applied = reading to theme }, {},
                    previewText = "A passage to preview.\n\nThe next paragraph.")
            }
        }
        val before = previewLayout().layoutInput.style.fontSize.value
        chooseLargeText()
        val after = previewLayout().layoutInput.style.fontSize.value
        assertTrue("Draft font size must change the actual preview layout", after > before)
        compose.runOnIdle { assertNull(applied) }
        compose.onNodeWithText(label(R.string.reader_typography_apply)).performClick()
        compose.runOnIdle {
            assertEquals(initial.reading.copy(fontSize = 120.0) to initial.appTheme, applied)
        }
    }

    @Test fun cancellingThePreviewLeavesTheSavedCustomTypographyUntouched() {
        var applied: Pair<ReaderPreferences, String>? = null
        var dismissed = false
        val visible = mutableStateOf(true)
        val custom = ReaderPreferences(fontSize = 113.7, lineHeight = 1.73, pageMargins = 1.27,
            paragraphSpacing = 0.91, letterSpacing = 0.037, topPaddingDp = 43.0, bottomPaddingDp = 67.0)
        compose.setContent {
            PeekturnTheme {
                if (visible.value) ReaderTypographySheet(AppSettings(reading = custom),
                    { reading, theme -> applied = reading to theme },
                    { dismissed = true; visible.value = false })
            }
        }
        chooseLargeText()
        compose.onNodeWithText(label(R.string.settings_theme_warm)).performScrollTo().performClick()
        compose.onNodeWithText(label(R.string.reader_typography_cancel)).performClick()
        compose.runOnIdle { assertTrue(dismissed); assertNull(applied) }
    }

    @Test fun liveContentChangesDoNotReplaceTheSampleUntilTheSheetReopens() {
        val source = mutableStateOf("The first passage.")
        val showing = mutableStateOf(true)
        compose.setContent {
            PeekturnTheme {
                if (showing.value) ReaderTypographySheet(AppSettings(), { _, _ -> }, {}, previewText = source.value)
            }
        }
        compose.onNodeWithText("The first passage.").assertExists()
        compose.runOnIdle { source.value = "A later passage." }
        compose.onNodeWithText("The first passage.").assertExists()
        compose.onNodeWithText("A later passage.").assertDoesNotExist()
        compose.runOnIdle { showing.value = false }
        compose.waitForIdle()
        compose.runOnIdle { showing.value = true }
        compose.onNodeWithText("A later passage.").assertExists()
    }

    @Test fun narrationOffersExplicitSpeedChoicesWithoutDispatchingOtherControls() {
        val events = mutableListOf<String>()
        val state = mutableStateOf(NarrationState(active = true, playing = true, speed = 1f))
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            PeekturnTheme {
                ReaderNarrationCard(state.value,
                    onPlayPause = { events += "pause" }, onPrevious = { events += "previous" },
                    onNext = { events += "next" }, onNextParagraph = { events += "paragraph" },
                    onSpeed = { events += "speed:$it"; state.value = state.value.copy(speed = it) },
                    onStop = { events += "stop" }, onRetry = { events += "retry" })
            }
        }
        val descriptions = listOf(R.string.reader_narration_previous, R.string.reader_narration_pause,
            R.string.reader_narration_next, R.string.reader_narration_next_paragraph, R.string.reader_narration_stop)
        descriptions.forEach { id ->
            val bounds = compose.onNodeWithContentDescription(label(id)).fetchSemanticsNode().boundsInRoot
            assertTrue("Transport target must be at least 48 dp", bounds.height / density >= 47.9f)
            assertTrue("Transport target must be at least 48 dp", bounds.width / density >= 47.9f)
        }
        compose.onNodeWithContentDescription("${label(R.string.reader_narration_speed)}, 1×").performClick()
        compose.runOnIdle { assertTrue(events.isEmpty()) }
        listOf("0.75×", "1.25×", "1.5×", "2×").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("1.25×").performClick()
        compose.runOnIdle { assertEquals(listOf("speed:1.25"), events) }
        descriptions.forEach { compose.onNodeWithContentDescription(label(it)).performClick() }
        compose.runOnIdle { assertEquals(listOf("speed:1.25", "previous", "pause", "next", "paragraph", "stop"), events) }
    }
}
