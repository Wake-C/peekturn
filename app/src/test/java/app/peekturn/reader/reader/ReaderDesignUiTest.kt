package app.peekturn.reader.reader

import androidx.compose.foundation.layout.WindowInsets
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
    private fun choosePreset(rowTitleId: Int, optionLabelId: Int) {
        compose.onNode(
            hasText(label(optionLabelId)) and
                hasAnyAncestor(hasContentDescription(label(rowTitleId)))
        ).performScrollTo().performClick()
    }
    private fun chooseLargeText() {
        choosePreset(R.string.reader_typography_size, R.string.reader_size_large)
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

    @Test fun typographySheetSupportsThemeFontPickerAndExpandedLayoutPresetsBeforeApply() {
        var applied: Pair<ReaderPreferences, String>? = null
        val initial = AppSettings()
        compose.setContent {
            PeekturnTheme {
                ReaderTypographySheet(
                    initial,
                    onApply = { reading, theme -> applied = reading to theme },
                    onDismiss = {}
                )
            }
        }

        // Select Warm Paper theme via ThemeChoices.
        compose.onNode(hasText(label(R.string.settings_theme_warm)) and isSelectable())
            .performScrollTo()
            .performClick()
            .assertIsSelected()

        // Open font picker dialog and select Literata.
        compose.onNodeWithText(label(R.string.reader_typography_font)).performScrollTo().performClick()
        compose.onNode(hasText("Literata") and isSelectable()).performScrollTo().performClick()
        compose.onNodeWithText("Literata").assertExists()

        // Configure primary layout presets: FONT_SIZE, LINE_HEIGHT, SIDE_MARGINS.
        choosePreset(R.string.reader_typography_size, R.string.reader_size_extra_large)
        choosePreset(R.string.reader_typography_line_height, R.string.reader_preset_large)
        choosePreset(R.string.reader_typography_side_margins, R.string.reader_preset_small)

        // Secondary spacing presets stay folded behind More until expanded.
        compose.onNodeWithContentDescription(label(R.string.reader_typography_paragraph_spacing)).assertDoesNotExist()
        compose.onNodeWithContentDescription(label(R.string.reader_typography_letter_spacing)).assertDoesNotExist()
        compose.onNodeWithContentDescription(label(R.string.reader_typography_vertical_padding)).assertDoesNotExist()

        compose.onNodeWithText(label(R.string.reader_typography_more)).performScrollTo().performClick()
        compose.onNodeWithText(label(R.string.reader_typography_less)).performScrollTo().assertIsDisplayed()

        // Configure secondary presets: PARAGRAPH_SPACING, LETTER_SPACING, VERTICAL_PADDING.
        choosePreset(R.string.reader_typography_paragraph_spacing, R.string.reader_preset_large)
        choosePreset(R.string.reader_typography_letter_spacing, R.string.reader_preset_medium)
        choosePreset(R.string.reader_typography_vertical_padding, R.string.reader_preset_large)

        compose.runOnIdle { assertNull(applied) }
        compose.onNodeWithText(label(R.string.reader_typography_apply)).performClick()
        compose.runOnIdle {
            assertEquals(
                initial.reading.copy(
                    fontFamily = "literata",
                    fontSize = 150.0,
                    lineHeight = 1.9,
                    pageMargins = 0.6,
                    paragraphSpacing = 1.1,
                    letterSpacing = 0.05,
                    topPaddingDp = 56.0,
                    bottomPaddingDp = 80.0
                ) to "warm",
                applied
            )
        }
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

    @Test fun compactNarrationRendersOnlyThreeTransportControlsWithNoPersistentMenuLabel() {
        val events = mutableListOf<String>()
        val state = mutableStateOf(NarrationState(active = true, playing = true, speed = 1f))
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            PeekturnTheme {
                ReaderPosition(
                    chapter = "Chapter 1",
                    progress = "12%",
                    theme = "crystal",
                    stableInsets = WindowInsets(0, 0, 0, 0)
                )
                ReaderCompactNarration(
                    theme = "crystal",
                    immersive = true,
                    state = state.value,
                    onPlayPause = {
                        events += if (state.value.playing) "pause" else "play"
                        state.value = state.value.copy(playing = !state.value.playing)
                    },
                    onPrevious = { events += "previous" },
                    onNext = { events += "next" }
                )
            }
        }

        // Passive immersive reading position labels display without adding any corner Menu button.
        compose.onNodeWithText("Chapter 1").assertIsDisplayed()
        compose.onNodeWithText("12%").assertIsDisplayed()
        compose.onNodeWithText("Menu", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("菜单").assertDoesNotExist()
        compose.onNodeWithText(label(R.string.reader_control_contents)).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.reader_control_typography)).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.reader_control_options)).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.reader_control_read_aloud)).assertDoesNotExist()
        compose.onNodeWithContentDescription(label(R.string.reader_narration_next_paragraph)).assertDoesNotExist()
        compose.onNodeWithContentDescription(label(R.string.reader_narration_stop)).assertDoesNotExist()

        // Only the 3 collapsed transport actions exist, each with >= 48dp touch bounds.
        compose.onAllNodes(hasClickAction()).assertCountEquals(3)
        listOf(
            R.string.reader_narration_previous,
            R.string.reader_narration_pause,
            R.string.reader_narration_next
        ).forEach { id ->
            val node = compose.onNodeWithContentDescription(label(id))
            node.assertIsDisplayed()
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue("Compact transport height >= 48dp: $bounds", bounds.height / density >= 47.9f)
            assertTrue("Compact transport width >= 48dp: $bounds", bounds.width / density >= 47.9f)
        }

        compose.onNodeWithContentDescription(label(R.string.reader_narration_previous)).performClick()
        compose.onNodeWithContentDescription(label(R.string.reader_narration_pause)).performClick()
        compose.onNodeWithContentDescription(label(R.string.reader_narration_play)).assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription(label(R.string.reader_narration_next)).performClick()
        compose.runOnIdle {
            assertEquals(listOf("previous", "pause", "play", "next"), events)
        }
    }
}
