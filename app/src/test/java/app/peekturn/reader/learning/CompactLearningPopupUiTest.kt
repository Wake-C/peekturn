package app.peekturn.reader.learning

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.data.OfflineDictionary
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.Explanation
import app.peekturn.reader.model.ExplanationExample
import app.peekturn.reader.model.LookupContext
import app.peekturn.reader.speech.AudioClip
import app.peekturn.reader.speech.PronunciationPlayer
import app.peekturn.reader.speech.RouteOutcome
import app.peekturn.reader.speech.SentenceAudioSource
import app.peekturn.reader.speech.WordAudioSource
import app.peekturn.reader.ui.PeekturnTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** Uses the real popup with deterministic content, not a network model or real audio service. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w720dp-h320dp-land")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CompactLearningPopupUiTest {
    @Target(AnnotationTarget.FUNCTION)
    @Retention(AnnotationRetention.RUNTIME)
    private annotation class DefaultSystemFont

    private val compose = createComposeRule()
    private val largeSystemFont = TestRule { base, description ->
        object : Statement() {
            override fun evaluate() {
                val originalScale = RuntimeEnvironment.getFontScale()
                val targetScale = if (description.getAnnotation(DefaultSystemFont::class.java) != null) 1f else 2f
                RuntimeEnvironment.setFontScale(targetScale)
                try {
                    base.evaluate()
                } finally {
                    RuntimeEnvironment.setFontScale(originalScale)
                }
            }
        }
    }
    // Popup owns a separate Android window and obtains density from its resources. Set the actual
    // system font scale before Compose creates its Activity, not just a parent CompositionLocal.
    @get:Rule val rules: RuleChain = RuleChain.outerRule(largeSystemFont).around(compose)
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun label(id: Int) = context.getString(id)
    private val lookup = LookupContext("refuse", before = "She will ", after = " the offer.")
    private val answer = Explanation(
        term = "refuse", partOfSpeech = "verb", ukIpa = "/rɪˈfjuːz/", usIpa = "/rɪˈfjuːz/",
        meaning = "To say that you will not accept or do something.",
        context = "The speaker does not accept the invitation and wants to make that choice clear.",
        examples = (1..8).map { ExplanationExample("Example $it: she refused the invitation and explained why.") },
        synonyms = "reject, decline", antonyms = "accept"
    )

    @Composable
    private fun ShortLandscape(content: @Composable () -> Unit) {
        val original = LocalWindowInfo.current
        val density = LocalDensity.current
        assertEquals("Host must use the actual large system font", 2f, density.fontScale, 0.001f)
        val size = with(density) { IntSize(720.dp.roundToPx(), 320.dp.roundToPx()) }
        val shortWindow = remember(original, size) {
            object : WindowInfo by original { override val containerSize: IntSize = size }
        }
        CompositionLocalProvider(LocalWindowInfo provides shortWindow) {
            PeekturnTheme(theme = "light", content = content)
        }
    }

    private fun layoutDiagnostics(layout: TextLayoutResult, node: SemanticsNodeInteraction): String = buildString {
        append("size=${layout.size}, constraints=${layout.layoutInput.constraints}, ")
        append("fontSize=${layout.layoutInput.style.fontSize}, lineHeight=${layout.layoutInput.style.lineHeight}, ")
        append("density=${layout.layoutInput.density.density}, fontScale=${layout.layoutInput.density.fontScale}, ")
        append("maxLines=${layout.layoutInput.maxLines}, ")
        append("softWrap=${layout.layoutInput.softWrap}, overflow=${layout.layoutInput.overflow}, ")
        append("didOverflowWidth=${layout.didOverflowWidth}, didOverflowHeight=${layout.didOverflowHeight}, ")
        append("lineCount=${layout.lineCount}, multiParagraphWidth=${layout.multiParagraph.width}, ")
        append("multiParagraphHeight=${layout.multiParagraph.height}, ")
        if (layout.lineCount > 0) {
            append("line0=[top=${layout.getLineTop(0)}, bottom=${layout.getLineBottom(0)}, ")
            append("left=${layout.getLineLeft(0)}, right=${layout.getLineRight(0)}, ")
            append("baseline=${layout.getLineBaseline(0)}, ellipsized=${layout.isLineEllipsized(0)}], ")
        }
        append("bounds=${node.fetchSemanticsNode().boundsInRoot}")
    }

    private fun assertTextFits(text: String, layout: TextLayoutResult, node: SemanticsNodeInteraction) {
        val diagnostics = layoutDiagnostics(layout, node)
        assertEquals("Popup text must use 2x system font: $text $diagnostics",
            2f, layout.layoutInput.density.fontScale, 0.001f)
        assertFalse("Text height or maxLines clips content: $text $diagnostics", layout.didOverflowHeight)
        assertTrue("No lines rendered: $text $diagnostics", layout.lineCount > 0)
        assertEquals("Some text was not laid out: $text $diagnostics",
            layout.layoutInput.text.length, layout.getLineEnd(layout.lineCount - 1))
        // didOverflowWidth compares a paragraph's allocated layout width to the smaller text-node
        // width. Native Robolectric can retain the larger allocation although every glyph fits.
        // Inspect each rendered line/glyph and the visible node instead; do not ignore clipping.
        val visible = node.fetchSemanticsNode().boundsInRoot
        assertTrue("Text viewport is vertically clipped: $text $diagnostics",
            visible.height + 1 >= layout.getLineBottom(layout.lineCount - 1) - layout.getLineTop(0))
        for (line in 0 until layout.lineCount) {
            assertFalse("Ellipsized line $line: $text $diagnostics", layout.isLineEllipsized(line))
            assertTrue("Line $line extends left of text viewport: $text $diagnostics", layout.getLineLeft(line) >= -1f)
            assertTrue("Line $line extends right of text viewport: $text $diagnostics",
                layout.getLineRight(line) <= layout.size.width + 1f)
            assertTrue("Line $line is wider than its visible viewport: $text $diagnostics",
                layout.getLineRight(line) - layout.getLineLeft(line) <= visible.width + 1f)
        }
        for (offset in layout.layoutInput.text.indices) {
            val glyph = layout.getBoundingBox(offset)
            assertTrue("Glyph $offset is horizontally clipped: $text $diagnostics",
                glyph.left >= -1f && glyph.right <= layout.size.width + 1f &&
                    glyph.width <= visible.width + 1f)
        }
    }

    private fun assertTabLabelFits(text: String) {
        // Inspect the actual Text bounds, not the merged tab's larger touch-target bounds.
        val tabText = compose.onNodeWithText(text, useUnmergedTree = true)
        tabText.assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        tabText.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val diagnostics = layoutDiagnostics(layout, tabText)
        println("Tab layout: $text $diagnostics")
        assertTextFits(text, layout, tabText)
        val firstLine = layout.getLineBottom(0) - layout.getLineTop(0)
        assertTrue("Tab's first line is not fully visible: $text $diagnostics",
            tabText.fetchSemanticsNode().boundsInRoot.height + 1 >= firstLine)
    }

    private fun capturePopupIfRequested(name: String) {
        // Android's multi-window PixelCopy redraw fence can time out under Robolectric. Keep
        // screenshots explicitly opt-in; layout, clipping and interaction checks always run.
        if (!java.lang.Boolean.getBoolean("peekturn.captureUi")) {
            println("Screenshot check not run: set peekturn.captureUi=true only with a supported capture runtime.")
            return
        }
        val output = File("build/test-screenshots/$name.png")
        val directory = requireNotNull(output.parentFile)
        check(directory.mkdirs() || directory.isDirectory)
        val bitmap = compose.onNodeWithTag("learning-popup").captureToImage().asAndroidBitmap()
        output.outputStream().use { stream -> check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) }
    }

    @Test fun largeTypeKeepsTabsLongContentAndPlaybackActionsReachableByScrolling() {
        val session = LearningSession(source = ExplanationSource { _, _, _ -> flowOf(ExplanationEvent.Complete(answer)) })
        val speech = PronunciationPlayer(context)
        var replay = 0
        var close = 0
        val visible = mutableStateOf(true)
        val readable = mutableListOf<Boolean>()
        try {
            compose.setContent {
                ShortLandscape {
                    if (visible.value) LearningPopup(
                        lookup, AppSettings(autoPronounce = false), session, OfflineDictionary(context), speech,
                        language = ExplanationLanguage.English,
                        onClose = { close++; visible.value = false }, onCancel = { visible.value = false },
                        onReplay = { replay++ },
                        placement = LearningPopupPlacement.Center,
                        onReadableContent = { readable += it }
                    )
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            val popup = compose.onNodeWithTag("learning-popup").fetchSemanticsNode().boundsInRoot
            val density = context.resources.displayMetrics.density
            assertTrue("Video popup wider than compact cap", popup.width <= 460f * density + 1)
            assertTrue("Popup fills the short window", popup.height < 320f * density)
            compose.onNodeWithContentDescription(label(R.string.reader_lookup_close_description)).assertIsDisplayed()
            capturePopupIfRequested("compact-popup-large-type")
            val selectionLayouts = mutableListOf<TextLayoutResult>()
            val selection = compose.onNodeWithText(lookup.selection)
            selection.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(selectionLayouts) }
            assertEquals("Selected word must use the actual large system font",
                2f, selectionLayouts.single().layoutInput.density.fontScale, 0.001f)
            val firstLine = selectionLayouts.single().getLineBottom(0) - selectionLayouts.single().getLineTop(0)
            assertTrue("Selected word is vertically clipped at large type",
                selection.fetchSemanticsNode().boundsInRoot.height + 1 >= firstLine)
            assertTabLabelFits(label(R.string.reader_lookup_tab_explain))
            assertTabLabelFits(label(R.string.reader_lookup_tab_dictionary))
            compose.onNodeWithText(answer.examples.last().text).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.reader_lookup_antonyms, answer.antonyms))
                .performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription(label(R.string.learning_popup_replay_sentence)).performScrollTo().assertIsDisplayed()
                .performClick()
            compose.onNodeWithText("Continue watching").assertDoesNotExist()
            compose.runOnIdle { assertEquals(1, replay); assertTrue(readable.last()) }

            // Both tabs remain reachable after scrolling to the bottom of a long answer.
            compose.onNodeWithText(label(R.string.reader_lookup_tab_dictionary)).assertIsDisplayed().performClick()
            assertTabLabelFits(label(R.string.reader_lookup_tab_dictionary))
            compose.onNodeWithText(label(R.string.reader_lookup_tab_explain)).assertIsDisplayed().performClick()
            assertTabLabelFits(label(R.string.reader_lookup_tab_explain))
            compose.onNodeWithText(answer.meaning).performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription(label(R.string.reader_lookup_close_description)).performClick()
            compose.runOnIdle { assertEquals(1, close); assertFalse(readable.last()) }
            compose.onNodeWithTag("learning-popup").assertDoesNotExist()
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun externalConfigurationFailureOffersOfflineDictionaryAndSettingsWithoutRetry() {
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Failure("fixture config failure", ExplanationFailureCategory.Configuration))
        })
        val speech = PronunciationPlayer(context)
        var opened = 0
        try {
            compose.setContent {
                ShortLandscape {
                    LearningPopup(lookup, AppSettings(), session, OfflineDictionary(context), speech,
                        language = ExplanationLanguage.English, onClose = {}, onCancel = {},
                        externalOverlay = true, onOpenSettings = { opened++ })
                }
            }
            compose.waitUntil(5_000) { session.state.value.failure == ExplanationFailureCategory.Configuration }
            compose.onNodeWithText(label(R.string.reader_lookup_retry)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.floating_lookup_open_settings))
                .performScrollTo().assertIsDisplayed().performClick()
            compose.runOnIdle { assertEquals(1, opened) }
            compose.onNodeWithText(label(R.string.reader_lookup_use_offline_dictionary))
                .performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithText(label(R.string.reader_lookup_tab_dictionary)).assertIsSelected()
            compose.onNodeWithText(label(R.string.floating_lookup_open_settings)).assertDoesNotExist()
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun lookupTabsStayInPlaceAcrossExplainAndDictionary() {
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Failure("fixture config failure", ExplanationFailureCategory.Configuration))
        })
        val speech = PronunciationPlayer(context)
        try {
            compose.setContent {
                ShortLandscape {
                    LearningPopup(lookup, AppSettings(), session, OfflineDictionary(context), speech,
                        language = ExplanationLanguage.English, onClose = {}, onCancel = {},
                        placement = LearningPopupPlacement.Center)
                }
            }
            compose.waitUntil(5_000) { session.state.value.failure == ExplanationFailureCategory.Configuration }
            val explain = compose.onNodeWithText(label(R.string.reader_lookup_tab_explain))
            val dictionary = compose.onNodeWithText(label(R.string.reader_lookup_tab_dictionary))
            val initialExplain = explain.fetchSemanticsNode().boundsInRoot
            val initialDictionary = dictionary.fetchSemanticsNode().boundsInRoot
            dictionary.performClick().assertIsSelected()
            compose.waitForIdle()
            assertEquals(initialExplain, explain.fetchSemanticsNode().boundsInRoot)
            assertEquals(initialDictionary, dictionary.fetchSemanticsNode().boundsInRoot)
            explain.performClick().assertIsSelected()
            assertEquals(initialDictionary, dictionary.fetchSemanticsNode().boundsInRoot)
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun errorAndRetryKeepReplayReachable() {
        var requests = 0
        val session = LearningSession(source = ExplanationSource { _, _, _ -> flow {
            requests++
            if (requests == 1) emit(ExplanationEvent.Failure("fixture network failure", ExplanationFailureCategory.Connectivity))
            else emit(ExplanationEvent.Complete(answer))
        } })
        val speech = PronunciationPlayer(context)
        try {
            compose.setContent {
                ShortLandscape {
                    LearningPopup(lookup, AppSettings(), session, OfflineDictionary(context), speech,
                        language = ExplanationLanguage.English, onClose = {}, onCancel = {}, onReplay = {},
                        placement = LearningPopupPlacement.Center)
                }
            }
            compose.waitUntil(5_000) { session.state.value.failure != null }
            compose.onNodeWithText(label(R.string.floating_lookup_open_settings)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.reader_lookup_retry)).performScrollTo().assertIsDisplayed().performClick()
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.onNodeWithText(answer.meaning).performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription(label(R.string.learning_popup_replay_sentence)).performScrollTo().assertIsDisplayed()
            compose.runOnIdle { assertEquals(2, requests) }
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun bookSelectionOmitsSourceAndAdjustAndKeepsOneDismissAction() {
        val session = LearningSession(source = ExplanationSource { _, _, _ -> flowOf(ExplanationEvent.Complete(answer)) })
        val speech = PronunciationPlayer(context)
        try {
            compose.setContent {
                ShortLandscape {
                    LearningPopup(lookup, AppSettings(), session, OfflineDictionary(context), speech,
                        onClose = {}, onCancel = {}, onAdjust = {})
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.onNodeWithText(label(R.string.design_source)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.design_adjust)).assertDoesNotExist()
            compose.onNodeWithText("She will refuse the offer.").assertDoesNotExist()
            compose.onNodeWithContentDescription(label(R.string.reader_lookup_close_description)).assertIsDisplayed()
            compose.onNodeWithContentDescription(label(R.string.learning_popup_replay_sentence)).assertDoesNotExist()
            compose.onNodeWithText("Close").assertDoesNotExist()
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun headerSpeechAndCloseStayUsableWhenTheAnswerIsScrolledToItsEnd() {
        val session = LearningSession(source = ExplanationSource { _, _, _ -> flowOf(ExplanationEvent.Complete(answer)) })
        // Stay in a cancellable fake lookup so this check cannot contact an audio service or TTS.
        val speech = PronunciationPlayer(context, wordAudio = WordAudioSource { _, _ -> awaitCancellation() })
        var closed = false
        try {
            compose.setContent {
                ShortLandscape {
                    LearningPopup(lookup, AppSettings(autoPronounce = false), session, OfflineDictionary(context), speech,
                        language = ExplanationLanguage.English, onClose = { closed = true }, onCancel = {},
                        onReplay = {}, placement = LearningPopupPlacement.Center)
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.onNodeWithText(answer.examples.last().text).performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription(label(R.string.learning_popup_replay_sentence)).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Close").assertDoesNotExist()
            compose.onNodeWithText("Continue watching").assertDoesNotExist()
            val close = compose.onNodeWithContentDescription(label(R.string.reader_lookup_close_description))
            val pronounce = compose.onNode(hasContentDescription(label(R.string.reader_lookup_pronounce)) and
                !hasAnyAncestor(hasTestTag("learning-popup-scroll")))
            val density = context.resources.displayMetrics.density
            for (button in listOf(close, pronounce)) {
                button.assertIsDisplayed()
                val target = button.fetchSemanticsNode().touchBoundsInRoot
                assertTrue("Touch width: $target", target.width >= 48f * density - 1)
                assertTrue("Touch height: $target", target.height >= 48f * density - 1)
            }
            pronounce.performClick()
            compose.waitUntil(2_000) { speech.state.value.playing }
            compose.onNodeWithContentDescription(label(R.string.reader_lookup_stop_pronouncing))
                .assertIsDisplayed().performClick()
            compose.runOnIdle { assertFalse(speech.state.value.playing) }
            close.performClick()
            compose.runOnIdle { assertTrue(closed); assertFalse(speech.state.value.playing) }
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test
    @DefaultSystemFont
    @Config(sdk = [35], qualifiers = "w411dp-h891dp")
    fun twoBilingualExamplesPronounceIndependentlyAndRelationsShareOneHorizontalRow() {
        val bilingualExamples = listOf(
            ExplanationExample(
                text = "She politely refused the second cup of tea.",
                translation = "她礼貌地婉拒了第二杯茶。"
            ),
            ExplanationExample(
                text = "The committee refused his late application.",
                translation = "委员会拒绝了他迟交的申请。"
            )
        )
        val compactAnswer = Explanation(
            term = "refuse",
            partOfSpeech = "verb",
            ukIpa = "/rɪˈfjuːz/",
            usIpa = "/rɪˈfjuːz/",
            meaning = "拒绝；回绝",
            context = "此处指明确拒绝接受对方的提议。",
            examples = bilingualExamples,
            synonyms = "reject, decline",
            antonyms = "accept"
        )
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Complete(compactAnswer))
        })
        val spokenExamples = mutableListOf<String>()
        val fakeSentenceAudio = object : SentenceAudioSource {
            override val route: String = "bing"
            override suspend fun lookup(text: String, accent: String, failed: (RouteOutcome) -> Unit): AudioClip? {
                spokenExamples += text
                awaitCancellation()
            }
        }
        val speech = PronunciationPlayer(
            context,
            wordAudio = WordAudioSource { _, _ -> awaitCancellation() },
            sentenceAudio = listOf(fakeSentenceAudio)
        )
        try {
            compose.setContent {
                PeekturnTheme {
                    LearningPopup(
                        lookup,
                        AppSettings(autoPronounce = false),
                        session,
                        OfflineDictionary(context),
                        speech,
                        language = ExplanationLanguage.Chinese,
                        onClose = {},
                        onCancel = {}
                    )
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }

            val density = context.resources.displayMetrics.density
            val popupBounds = compose.onNodeWithTag("learning-popup").fetchSemanticsNode().boundsInRoot
            assertTrue("Portrait half-sheet stays compact: $popupBounds", popupBounds.height <= 891f * density * 0.58f)

            // Full explanation (meaning, context, both bilingual examples, and relations)
            // must be immediately visible on open WITHOUT scrolling, with no source/adjust controls.
            compose.onNodeWithText(compactAnswer.meaning).assertIsDisplayed()
            compose.onNodeWithText(compactAnswer.context, substring = true).assertIsDisplayed()
            bilingualExamples.forEach { example ->
                compose.onNodeWithText(example.text).assertIsDisplayed()
                compose.onNodeWithText(example.translation).assertIsDisplayed()
            }
            compose.onNodeWithText(label(R.string.design_source)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.design_adjust)).assertDoesNotExist()

            // Two independent example speaker controls with non-overlapping >= 48dp touch targets.
            val examplePronounceMatcher = hasContentDescription(label(R.string.reader_lookup_pronounce)) and
                hasAnyAncestor(hasTestTag("learning-popup-scroll"))
            val speakers = compose.onAllNodes(examplePronounceMatcher)
            speakers.assertCountEquals(2)
            val firstSpeakerBounds = speakers[0].fetchSemanticsNode().touchBoundsInRoot
            val secondSpeakerBounds = speakers[1].fetchSemanticsNode().touchBoundsInRoot
            assertTrue("First example speaker width: $firstSpeakerBounds", firstSpeakerBounds.width >= 48f * density - 1f)
            assertTrue("First example speaker height: $firstSpeakerBounds", firstSpeakerBounds.height >= 48f * density - 1f)
            assertTrue("Second example speaker width: $secondSpeakerBounds", secondSpeakerBounds.width >= 48f * density - 1f)
            assertTrue("Second example speaker height: $secondSpeakerBounds", secondSpeakerBounds.height >= 48f * density - 1f)
            assertTrue(
                "Example speaker hit targets must stay separated vertically: $firstSpeakerBounds vs $secondSpeakerBounds",
                firstSpeakerBounds.bottom <= secondSpeakerBounds.top + 1f
            )

            // Clicking example 1's speaker voices only example 1 while example 2 keeps its Pronounce button.
            speakers[0].performClick()
            compose.waitUntil(2_000) {
                speech.state.value.playing && speech.state.value.text == bilingualExamples[0].spokenText
            }
            compose.onAllNodes(
                hasContentDescription(label(R.string.reader_lookup_stop_pronouncing)) and
                    hasAnyAncestor(hasTestTag("learning-popup-scroll"))
            ).assertCountEquals(1)
            compose.onAllNodes(examplePronounceMatcher).assertCountEquals(1)

            // Clicking example 2's speaker switches playback cleanly to example 2's English sentence.
            compose.onNode(examplePronounceMatcher).performClick()
            compose.waitUntil(2_000) {
                speech.state.value.playing && speech.state.value.text == bilingualExamples[1].spokenText
            }
            compose.waitUntil(2_000) { spokenExamples.size == 2 }
            assertEquals(
                listOf(bilingualExamples[0].text, bilingualExamples[1].text),
                spokenExamples
            )
            compose.onNode(
                hasContentDescription(label(R.string.reader_lookup_stop_pronouncing)) and
                    hasAnyAncestor(hasTestTag("learning-popup-scroll"))
            ).performClick()
            compose.runOnIdle { assertFalse(speech.state.value.playing) }

            // Synonyms and antonyms share one horizontal row on a standard portrait phone width without scrolling.
            val synonymsNode = compose.onNodeWithText(
                context.getString(R.string.reader_lookup_synonyms, compactAnswer.synonyms)
            )
            val antonymsNode = compose.onNodeWithText(
                context.getString(R.string.reader_lookup_antonyms, compactAnswer.antonyms)
            )
            synonymsNode.assertIsDisplayed()
            antonymsNode.assertIsDisplayed()
            val synBounds = synonymsNode.fetchSemanticsNode().boundsInRoot
            val antBounds = antonymsNode.fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Synonyms and antonyms should align on the same horizontal row top: syn=$synBounds, ant=$antBounds",
                abs(synBounds.top - antBounds.top) <= 2f
            )
            assertTrue(
                "Synonyms and antonyms should align on the same horizontal row bottom: syn=$synBounds, ant=$antBounds",
                abs(synBounds.bottom - antBounds.bottom) <= 2f
            )
            assertTrue(
                "Synonyms pill should sit to the left of antonyms pill: syn=$synBounds, ant=$antBounds",
                synBounds.right < antBounds.left
            )

            // Toggling Explain <-> Dictionary keeps the inline header tabs anchored vertically on portrait.
            val explainTab = compose.onNodeWithText(label(R.string.reader_lookup_tab_explain))
            val dictTab = compose.onNodeWithText(label(R.string.reader_lookup_tab_dictionary))
            val initialExplainBounds = explainTab.fetchSemanticsNode().boundsInRoot
            val initialDictBounds = dictTab.fetchSemanticsNode().boundsInRoot
            dictTab.performClick().assertIsSelected()
            compose.waitForIdle()
            assertEquals(initialExplainBounds, explainTab.fetchSemanticsNode().boundsInRoot)
            assertEquals(initialDictBounds, dictTab.fetchSemanticsNode().boundsInRoot)
            explainTab.performClick().assertIsSelected()
            compose.waitForIdle()
            assertEquals(initialExplainBounds, explainTab.fetchSemanticsNode().boundsInRoot)
            assertEquals(initialDictBounds, dictTab.fetchSemanticsNode().boundsInRoot)
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test
    @DefaultSystemFont
    @Config(sdk = [35], qualifiers = "w390dp-h844dp")
    fun longWordImmediatelyStaysInlineWithTightHeightInVideoAndReaderModes() {
        val longLookup = LookupContext(
            selection = "immediately",
            before = "Send word ",
            after = " to every sultanate, every ruler, every throne."
        )
        val longAnswer = Explanation(
            term = "immediately",
            partOfSpeech = "adverb",
            ukIpa = "ɪˈmiːdiətli",
            usIpa = "ɪˈmiːdiətli",
            meaning = "right away, with no wait",
            context = "Send word right away to every ruler and throne.",
            examples = listOf(
                ExplanationExample("Come here immediately!"),
                ExplanationExample("She answered the phone immediately.")
            ),
            synonyms = "right away, at once, instantly",
            antonyms = "later, eventually"
        )
        val density = context.resources.displayMetrics.density
        val modes = listOf("video" to true, "reader" to false)
        val currentMode = mutableStateOf(0)
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flow {
                emit(ExplanationEvent.Content(longAnswer.copy(synonyms = "", antonyms = "")))
                emit(ExplanationEvent.Complete(longAnswer))
            }
        })
        val speech = PronunciationPlayer(context, wordAudio = WordAudioSource { _, _ -> awaitCancellation() })
        try {
            compose.setContent {
                val (_, videoMode) = modes[currentMode.value]
                PeekturnTheme {
                    LearningPopup(
                        context = longLookup,
                        settings = AppSettings(autoPronounce = false),
                        session = session,
                        dictionary = OfflineDictionary(context),
                        speech = speech,
                        language = ExplanationLanguage.English,
                        onClose = {},
                        onCancel = {},
                        onAdjust = if (videoMode) null else ({}),
                        onReplay = if (videoMode) ({}) else null,
                        placement = LearningPopupPlacement.Bottom
                    )
                }
            }

            modes.forEachIndexed { index, (modeName, videoMode) ->
                compose.runOnIdle { currentMode.value = index }
                compose.waitUntil(5_000) { session.state.value.complete }
                compose.waitForIdle()

                val popupBounds = compose.onNodeWithTag("learning-popup").fetchSemanticsNode().boundsInRoot
                val headerBounds = compose.onNodeWithTag("learning-popup-header").fetchSemanticsNode().boundsInRoot
                val headwordNode = compose.onNodeWithText("immediately")
                val explainTab = compose.onNodeWithText(label(R.string.reader_lookup_tab_explain))
                val dictTab = compose.onNodeWithText(label(R.string.reader_lookup_tab_dictionary))

                headwordNode.assertIsDisplayed()
                explainTab.assertIsDisplayed()
                dictTab.assertIsDisplayed()

                val headwordBounds = headwordNode.fetchSemanticsNode().boundsInRoot
                val explainBounds = explainTab.fetchSemanticsNode().boundsInRoot
                val dictBounds = dictTab.fetchSemanticsNode().boundsInRoot

                // [Explain | Dictionary] MUST sit inline on the exact same vertical row as "immediately".
                val headwordLayouts = mutableListOf<TextLayoutResult>()
                headwordNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(headwordLayouts) }
                assertFalse(
                    "[$modeName] 'immediately' must fit without ellipsis at 390dp: ${layoutDiagnostics(headwordLayouts.single(), headwordNode)}",
                    headwordLayouts.single().isLineEllipsized(0)
                )
                assertTrue(
                    "[$modeName] Header must stay compact (<= 82dp), was ${headerBounds.height / density}dp",
                    headerBounds.height <= 82f * density + 1f
                )
                assertTrue(
                    "[$modeName] Explain tab must align on Row 1 with headword: word=$headwordBounds, explain=$explainBounds",
                    abs(explainBounds.center.y - headwordBounds.center.y) <= 8f * density
                )
                assertTrue(
                    "[$modeName] Dictionary tab must align on Row 1 with Explain tab: explain=$explainBounds, dict=$dictBounds",
                    abs(dictBounds.center.y - explainBounds.center.y) <= 2f * density
                )
                assertTrue(
                    "[$modeName] Explain tab must sit to the right of headword: word=$headwordBounds, explain=$explainBounds",
                    explainBounds.left >= headwordBounds.right
                )

                // Full explanation must be immediately visible without scrolling.
                val inlineContext = "${label(R.string.reader_lookup_section_context)} ${longAnswer.context}"
                compose.onNodeWithText(longAnswer.meaning).assertIsDisplayed()
                compose.onNodeWithText(inlineContext).assertIsDisplayed()
                longAnswer.examples.forEach { compose.onNodeWithText(it.text).assertIsDisplayed() }
                val synNode = compose.onNodeWithText(
                    context.getString(R.string.reader_lookup_synonyms, longAnswer.synonyms)
                ).assertIsDisplayed()
                val antNode = compose.onNodeWithText(
                    context.getString(R.string.reader_lookup_antonyms, longAnswer.antonyms)
                ).assertIsDisplayed()
                compose.onNodeWithText(label(R.string.design_source)).assertDoesNotExist()
                compose.onNodeWithText(label(R.string.design_adjust)).assertDoesNotExist()
                if (videoMode) {
                    compose.onNodeWithContentDescription(label(R.string.learning_popup_replay_sentence)).assertIsDisplayed()
                } else {
                    compose.onNodeWithContentDescription(label(R.string.learning_popup_replay_sentence)).assertDoesNotExist()
                }

                // Popup must hug its content tightly with zero huge dead whitespace at the bottom.
                val lowestFooterBottom = maxOf(
                    synNode.fetchSemanticsNode().boundsInRoot.bottom,
                    antNode.fetchSemanticsNode().boundsInRoot.bottom
                )
                val deadBottomDp = (popupBounds.bottom - lowestFooterBottom) / density
                assertTrue(
                    "[$modeName] Popup must hug content without dead bottom whitespace (was ${deadBottomDp}dp): popup=$popupBounds",
                    deadBottomDp <= 24f
                )
                assertTrue(
                    "[$modeName] Compact portrait popup height must stay tight (was ${popupBounds.height / density}dp)",
                    popupBounds.height <= 420f * density
                )
            }
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test
    @DefaultSystemFont
    @Config(sdk = [35], qualifiers = "w360dp-h780dp")
    fun narrow360dpPhoneFitsImmediatelyInlineWithoutEllipsisInEnglish() {
        val longLookup = LookupContext("immediately", before = "Send word ", after = " to every ruler.")
        val longAnswer = Explanation(
            term = "immediately",
            partOfSpeech = "adverb",
            usIpa = "ɪˈmiːdiətli",
            meaning = "right away, with no wait",
            context = "Send word right away to every ruler and throne.",
            examples = listOf(
                ExplanationExample("Come here immediately!"),
                ExplanationExample("She answered the phone immediately.")
            ),
            synonyms = "right away, at once, instantly",
            antonyms = "later, eventually"
        )
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Complete(longAnswer))
        })
        val speech = PronunciationPlayer(context, wordAudio = WordAudioSource { _, _ -> awaitCancellation() })
        try {
            compose.setContent {
                PeekturnTheme {
                    LearningPopup(
                        context = longLookup,
                        settings = AppSettings(autoPronounce = false),
                        session = session,
                        dictionary = OfflineDictionary(context),
                        speech = speech,
                        language = ExplanationLanguage.English,
                        onClose = {},
                        onCancel = {},
                        onReplay = {},
                        placement = LearningPopupPlacement.Bottom
                    )
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.waitForIdle()

            val density = context.resources.displayMetrics.density
            val headwordNode = compose.onNodeWithText("immediately").assertIsDisplayed()
            val headwordLayouts = mutableListOf<TextLayoutResult>()
            headwordNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(headwordLayouts) }
            assertFalse(
                "At 360dp width in English, 'immediately' must not ellipsize: ${layoutDiagnostics(headwordLayouts.single(), headwordNode)}",
                headwordLayouts.single().isLineEllipsized(0)
            )
            val headerBounds = compose.onNodeWithTag("learning-popup-header").fetchSemanticsNode().boundsInRoot
            assertTrue("Header height <= 82dp on 360dp phone: ${headerBounds.height / density}dp", headerBounds.height <= 82f * density + 1f)
            val explainBounds = compose.onNodeWithText(label(R.string.reader_lookup_tab_explain)).fetchSemanticsNode().boundsInRoot
            val wordBounds = headwordNode.fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Explain tab must stay inline on Row 1 on 360dp phone: word=$wordBounds explain=$explainBounds",
                abs(explainBounds.center.y - wordBounds.center.y) <= 8f * density
            )
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test
    @DefaultSystemFont
    @Config(sdk = [35], qualifiers = "zh-rCN-w360dp-h780dp")
    fun narrow360dpPhoneFitsImmediatelyInlineWithoutEllipsisInChinese() {
        val longLookup = LookupContext("immediately", before = "Send word ", after = " to every ruler.")
        val longAnswer = Explanation(
            term = "immediately",
            partOfSpeech = "副词",
            usIpa = "ɪˈmiːdiətli",
            meaning = "立刻；马上",
            context = "此处表示毫不延迟地传信给所有统治者。",
            examples = listOf(
                ExplanationExample("Come here immediately!", "马上过来！"),
                ExplanationExample("She answered the phone immediately.", "她立刻接起了电话。")
            ),
            synonyms = "right away, instantly",
            antonyms = "later, eventually"
        )
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Complete(longAnswer))
        })
        val speech = PronunciationPlayer(context, wordAudio = WordAudioSource { _, _ -> awaitCancellation() })
        try {
            compose.setContent {
                PeekturnTheme {
                    LearningPopup(
                        context = longLookup,
                        settings = AppSettings(autoPronounce = false),
                        session = session,
                        dictionary = OfflineDictionary(context),
                        speech = speech,
                        language = ExplanationLanguage.Chinese,
                        onClose = {},
                        onCancel = {},
                        onReplay = {},
                        placement = LearningPopupPlacement.Bottom
                    )
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.waitForIdle()

            val density = context.resources.displayMetrics.density
            val headwordNode = compose.onNodeWithText("immediately").assertIsDisplayed()
            val headwordLayouts = mutableListOf<TextLayoutResult>()
            headwordNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(headwordLayouts) }
            assertFalse(
                "At 360dp width in Chinese, 'immediately' must not ellipsize: ${layoutDiagnostics(headwordLayouts.single(), headwordNode)}",
                headwordLayouts.single().isLineEllipsized(0)
            )
            val headerBounds = compose.onNodeWithTag("learning-popup-header").fetchSemanticsNode().boundsInRoot
            assertTrue("Header height <= 82dp on 360dp Chinese phone: ${headerBounds.height / density}dp", headerBounds.height <= 82f * density + 1f)
            val explainBounds = compose.onNodeWithText(label(R.string.reader_lookup_tab_explain)).fetchSemanticsNode().boundsInRoot
            val wordBounds = headwordNode.fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Explain tab must stay inline on Row 1 on 360dp Chinese phone: word=$wordBounds explain=$explainBounds",
                abs(explainBounds.center.y - wordBounds.center.y) <= 8f * density
            )
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test
    @DefaultSystemFont
    @Config(sdk = [35], qualifiers = "w844dp-h390dp-land")
    fun landscapeShortPopupHugsContentInsteadOfStretchingToFixedHeight() {
        val shortAnswer = Explanation(
            term = "seer",
            partOfSpeech = "noun",
            usIpa = "/sɪr/",
            meaning = "A person who claims to see future events.",
            context = "A prophet or visionary.",
            examples = emptyList(),
            synonyms = "",
            antonyms = ""
        )
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Complete(shortAnswer))
        })
        val speech = PronunciationPlayer(context, wordAudio = WordAudioSource { _, _ -> awaitCancellation() })
        try {
            compose.setContent {
                PeekturnTheme {
                    LearningPopup(
                        context = LookupContext("seer"),
                        settings = AppSettings(autoPronounce = false),
                        session = session,
                        dictionary = OfflineDictionary(context),
                        speech = speech,
                        language = ExplanationLanguage.English,
                        onClose = {},
                        onCancel = {},
                        placement = LearningPopupPlacement.Center
                    )
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.waitForIdle()

            val density = context.resources.displayMetrics.density
            val popupBounds = compose.onNodeWithTag("learning-popup").fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Short landscape popup must hug content (< 240dp), was ${popupBounds.height / density}dp",
                popupBounds.height < 240f * density
            )
            compose.onNodeWithText(label(R.string.design_source)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.design_adjust)).assertDoesNotExist()
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test
    @DefaultSystemFont
    @Config(sdk = [35], qualifiers = "w390dp-h844dp")
    fun explanationWithoutRelationsOrReplayOmitsFooterRowAndDivider() {
        val noRelationsAnswer = Explanation(
            term = "seer",
            partOfSpeech = "noun",
            usIpa = "/sɪr/",
            meaning = "A person who sees the future.",
            context = "A prophet or visionary.",
            examples = emptyList(),
            synonyms = "",
            antonyms = ""
        )
        val session = LearningSession(source = ExplanationSource { _, _, _ ->
            flowOf(ExplanationEvent.Complete(noRelationsAnswer))
        })
        val speech = PronunciationPlayer(context, wordAudio = WordAudioSource { _, _ -> awaitCancellation() })
        try {
            compose.setContent {
                PeekturnTheme {
                    LearningPopup(
                        context = LookupContext("seer", before = "The old ", after = " warned the king."),
                        settings = AppSettings(autoPronounce = false),
                        session = session,
                        dictionary = OfflineDictionary(context),
                        speech = speech,
                        language = ExplanationLanguage.English,
                        onClose = {},
                        onCancel = {},
                        onAdjust = {},
                        onReplay = null,
                        placement = LearningPopupPlacement.Bottom
                    )
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            compose.waitForIdle()

            compose.onNodeWithText(label(R.string.design_source)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.design_adjust)).assertDoesNotExist()
            val density = context.resources.displayMetrics.density
            val popupBounds = compose.onNodeWithTag("learning-popup").fetchSemanticsNode().boundsInRoot
            val contextBounds = compose.onNodeWithText(noRelationsAnswer.context, substring = true)
                .fetchSemanticsNode().boundsInRoot
            val bottomPaddingDp = (popupBounds.bottom - contextBounds.bottom) / density
            assertTrue(
                "Without relations or replay, footer row and divider must be omitted (bottom gap=${bottomPaddingDp}dp)",
                bottomPaddingDp <= 20f
            )
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }
}
