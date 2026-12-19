package app.peekturn.reader.learning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.data.OfflineDictionary
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.Explanation
import app.peekturn.reader.model.ExplanationExample
import app.peekturn.reader.model.LookupContext
import app.peekturn.reader.speech.PronunciationPlayer
import app.peekturn.reader.ui.PeekturnTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class ExplanationRelationsUiTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun label(id: Int, value: String) = context.getString(id, value)

    @Test fun completedRelationsAreTwoSeparateLinesAtNarrowWidth() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                PeekturnTheme {
                    Box(Modifier.width(320.dp)) {
                        ExplanationRelations(Explanation(synonyms = "refuse, reject", antonyms = "accept"), true)
                    }
                }
            }
        }
        val synonyms = compose.onNodeWithText(label(R.string.reader_lookup_synonyms, "refuse, reject"))
        val antonyms = compose.onNodeWithText(label(R.string.reader_lookup_antonyms, "accept"))
        synonyms.assertIsDisplayed()
        antonyms.assertIsDisplayed()
        assertTrue(synonyms.fetchSemanticsNode().boundsInRoot.bottom <= antonyms.fetchSemanticsNode().boundsInRoot.top)
    }

    @Test fun untranslatedExamplesDoNotReserveTheTranslationRows() {
        var language by mutableStateOf(ExplanationLanguage.English)
        var density = 1f
        val example = ExplanationExample("She refused.", "她拒绝了这个邀请，因为她当天已经有别的安排，也不想改变计划。")
        compose.setContent {
            density = LocalDensity.current.density
            PeekturnTheme {
                Box(Modifier.width(320.dp).testTag("example")) {
                    ExplanationExampleRow(example, language, false) {}
                }
            }
        }
        compose.onNodeWithText(example.translation).assertDoesNotExist()
        val englishHeight = compose.onNodeWithTag("example").fetchSemanticsNode().boundsInRoot.height
        org.junit.Assert.assertEquals(44f * density, englishHeight, 1f)
        compose.runOnIdle { language = ExplanationLanguage.Chinese }
        compose.onNodeWithText(example.translation).assertIsDisplayed()
        val chineseHeight = compose.onNodeWithTag("example").fetchSemanticsNode().boundsInRoot.height
        assertTrue("English=$englishHeight Chinese=$chineseHeight", chineseHeight > englishHeight)
    }

    @Test fun longEnglishExamplesExpandWithoutClippingAndSpeechStaysOnFirstLine() {
        var speaks = 0
        val example = ExplanationExample("She refused the invitation because she had already promised to spend the afternoon helping her family.")
        compose.setContent {
            PeekturnTheme {
                Box(Modifier.width(240.dp).testTag("example")) {
                    ExplanationExampleRow(example, ExplanationLanguage.English, false) { speaks++ }
                }
            }
        }
        compose.onNodeWithText(example.text).assertIsDisplayed()
        val text = compose.onNodeWithText(example.text).fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithContentDescription(context.getString(R.string.reader_lookup_pronounce))
        assertTrue(text.height > button.fetchSemanticsNode().boundsInRoot.height)
        button.performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(1, speaks) }
    }

    @Test fun partialAnswerDoesNotInventAnAbsentRelation() {
        var complete by mutableStateOf(false)
        compose.setContent { PeekturnTheme { ExplanationRelations(Explanation(), complete) } }
        val empty = context.getString(R.string.reader_lookup_no_relation)
        compose.onNodeWithText(label(R.string.reader_lookup_synonyms, empty)).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.reader_lookup_antonyms, empty)).assertDoesNotExist()
        compose.runOnIdle { complete = true }
        compose.onNodeWithText(label(R.string.reader_lookup_synonyms, empty)).assertIsDisplayed()
        compose.onNodeWithText(label(R.string.reader_lookup_antonyms, empty)).assertIsDisplayed()
    }

    @Test fun explanationPopupPlacesRelationsAfterExamples() {
        val answer = Explanation(term = "refuse", partOfSpeech = "verb", meaning = "Say no.",
            context = "She says no to the offer.", examples = listOf(
                ExplanationExample("She refused the offer."), ExplanationExample("He refused to help.")),
            synonyms = "reject", antonyms = "accept")
        val session = LearningSession(source = ExplanationSource { _, _, _ -> flowOf(ExplanationEvent.Complete(answer)) })
        val speech = PronunciationPlayer(context)
        try {
            compose.setContent {
                PeekturnTheme {
                    LearningPopup(LookupContext("refuse", before = "She will ", after = " the offer."),
                        AppSettings(autoPronounce = false), session, OfflineDictionary(context), speech,
                        language = ExplanationLanguage.English, onClose = {}, onCancel = {})
                }
            }
            compose.waitUntil(5_000) { session.state.value.complete }
            val synonym = compose.onNodeWithText(label(R.string.reader_lookup_synonyms, "reject"))
            synonym.performScrollTo().assertIsDisplayed()
            val example = compose.onNodeWithText("He refused to help.").fetchSemanticsNode().boundsInRoot
            assertTrue(example.bottom <= synonym.fetchSemanticsNode().boundsInRoot.top)
            compose.onNodeWithText(label(R.string.reader_lookup_antonyms, "accept")).performScrollTo().assertIsDisplayed()
            val speechButtons = compose.onAllNodesWithContentDescription(context.getString(R.string.reader_lookup_pronounce))
                .fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.top }.takeLast(2)
            assertTrue(speechButtons[1].center.y - speechButtons[0].center.y >= 48f * context.resources.displayMetrics.density)
            if (InstrumentationRegistry.getArguments().getString("captureUi") == "true") {
                val file = java.io.File(context.getExternalFilesDir("ui-checks"), "explanation-relations.png")
                file.outputStream().use { output ->
                    InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                        .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)
                }
            }
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun normalPortraitShowsTheCompleteExplanationBeforeAnyScrolling() {
        val answer = Explanation(term = "corollary", partOfSpeech = "noun", usIpa = "/ˈkɔːrəleri/",
            meaning = "Something that naturally follows from something else.",
            context = "The point that follows from what was just said is brutal. Hiding how smart you are may help you succeed.",
            examples = listOf(
                ExplanationExample("A corollary of the new rule is that everyone must arrive earlier.", "新规定的一个自然结果是每个人都要早点到。"),
                ExplanationExample("Higher prices had one corollary: fewer people bought the product.", "价格上涨带来的一个结果是购买这种产品的人少了。")),
            synonyms = "consequence, result, outcome", antonyms = "cause, origin")
        val session = LearningSession(source = ExplanationSource { _, _, _ -> flowOf(ExplanationEvent.Complete(answer)) })
        val speech = PronunciationPlayer(context)
        var language by mutableStateOf(ExplanationLanguage.English)
        try {
            compose.setContent {
                PeekturnTheme {
                    Box(Modifier.width(340.dp)) {
                        LearningPopup(LookupContext(answer.term, before = "And the ", after = " he adds is brutal."),
                            AppSettings(), session, OfflineDictionary(context), speech,
                            language = language, onClose = {}, onCancel = {}, externalOverlay = true,
                            modifier = Modifier.heightIn(max = 630.dp))
                    }
                }
            }
            for (choice in listOf(ExplanationLanguage.English, ExplanationLanguage.Chinese)) {
                compose.runOnIdle { language = choice }
                compose.waitUntil(5_000) { session.state.value.complete }
                val inlineContext = "${context.getString(R.string.reader_lookup_section_context)} ${answer.context}"
                val texts = listOf(answer.meaning, inlineContext,
                    label(R.string.reader_lookup_synonyms, answer.synonyms),
                    label(R.string.reader_lookup_antonyms, answer.antonyms)) + answer.examples.flatMap { example ->
                    if (choice == ExplanationLanguage.Chinese) listOf(example.text, example.translation) else listOf(example.text)
                }
                texts.forEach { value ->
                    val node = compose.onNodeWithText(value, useUnmergedTree = true).assertIsDisplayed()
                    val layouts = mutableListOf<TextLayoutResult>()
                    node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                    val layout = layouts.single()
                    assertTrue("Clipped text in $choice: $value",
                        node.fetchSemanticsNode().boundsInRoot.height >= layout.getLineBottom(layout.lineCount - 1) - 1)
                }
                if (choice == ExplanationLanguage.English) {
                    answer.examples.forEach { compose.onNodeWithText(it.translation).assertDoesNotExist() }
                }
            }
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }

    @Test fun realDevicePrototypeVisualsStayInlineTightAndOpaque() {
        val videoLookup = LookupContext(
            selection = "immediately",
            before = "Send word ",
            after = " to every sultanate, every ruler, every throne."
        )
        val videoAnswer = Explanation(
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
        val readerLookup = LookupContext(
            selection = "seer",
            before = "The old ",
            after = " warned the king before the storm broke."
        )
        val readerAnswer = Explanation(
            term = "seer",
            partOfSpeech = "noun",
            usIpa = "/sɪr/",
            meaning = "先知；预言家",
            context = "指能预见未来或洞察隐秘真相的人，带有古老神秘色彩。",
            examples = listOf(
                ExplanationExample(
                    "The ancient seer foretold the fall of the kingdom.",
                    "古老的先知预言了王国的覆灭。"
                ),
                ExplanationExample(
                    "Villagers traveled miles to ask the seer for advice.",
                    "村民们跋涉数里去向先知求教。"
                )
            ),
            synonyms = "prophet, oracle",
            antonyms = "skeptic"
        )

        var scenario by mutableStateOf(0)
        val session = LearningSession(source = ExplanationSource { _, lookup, _ ->
            flowOf(ExplanationEvent.Complete(if (lookup.selection == "seer") readerAnswer else videoAnswer))
        })
        val speech = PronunciationPlayer(context)
        val capture = InstrumentationRegistry.getArguments().getString("captureUi") == "true"
        fun saveShot(name: String) {
            if (!capture) return
            val dir = context.getExternalFilesDir("ui-checks") ?: return
            dir.mkdirs()
            val file = java.io.File(dir, name)
            file.outputStream().use { output ->
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                    .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)
            }
        }

        try {
            compose.setContent {
                val dark = scenario == 2
                val readerMode = scenario == 1
                val theme = if (dark) "dark" else "crystal"
                PeekturnTheme(theme) {
                    val colors = MaterialTheme.colorScheme
                    Box(Modifier.fillMaxSize().background(colors.background)) {
                        if (readerMode) {
                            Column(
                                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 56.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    "Chapter IV · The Watchtower",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = colors.onBackground
                                )
                                repeat(4) {
                                    Text(
                                        "The old seer warned the king before the storm broke across the northern valley, speaking quietly of embers buried beneath the ash and of ships that would not return before dawn.",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 17.sp,
                                        lineHeight = 28.sp,
                                        color = colors.onBackground
                                    )
                                }
                            }
                        } else {
                            Column(
                                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 48.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF1F1A17))
                                )
                                Spacer(Modifier.height(6.dp))
                                listOf(
                                    "34:44   We need to get the lamp back.",
                                    "34:56   My Sultan.",
                                    "35:00   You summoned me?",
                                    "35:04   Send word immediately to every sultanate, every ruler, every throne.",
                                    "35:09   I am hosting a grand gathering.",
                                    "35:12   All Sultan shall attend.",
                                    "35:18   Guards, seal the palace gates at once.",
                                    "35:23   Bring the royal vizier before the council.",
                                    "35:29   No one leaves Agrabah until the lamp is found.",
                                    "35:35   Every lantern in the courtyard shall stay lit.",
                                    "35:41   Prepare the messengers to ride before sundown."
                                ).forEach { line ->
                                    Text(
                                        line,
                                        fontSize = 17.sp,
                                        lineHeight = 24.sp,
                                        color = colors.onBackground
                                    )
                                }
                            }
                        }

                        val activeLookup = if (readerMode) readerLookup else videoLookup
                        key(scenario) {
                            LearningPopup(
                                context = activeLookup,
                                settings = AppSettings(appTheme = theme, autoPronounce = false),
                                session = session,
                                dictionary = OfflineDictionary(context),
                                speech = speech,
                                language = if (readerMode) ExplanationLanguage.Chinese else ExplanationLanguage.English,
                                onClose = {},
                                onCancel = {},
                                onAdjust = if (readerMode) ({}) else null,
                                onReplay = if (readerMode) null else ({}),
                                placement = LearningPopupPlacement.Bottom
                            )
                        }
                    }
                }
            }

            val density = context.resources.displayMetrics.density
            val scenarios = listOf(
                Triple(0, "immediately", "01_video_long_word_immediately.png"),
                Triple(1, "seer", "02_reader_short_word_seer.png"),
                Triple(2, "immediately", "03_video_long_word_dark.png")
            )
            for ((index, word, fileName) in scenarios) {
                compose.runOnIdle { scenario = index }
                compose.waitUntil(5_000) {
                    session.state.value.complete && session.state.value.answer.term == word
                }
                compose.waitForIdle()
                val headerBounds = compose.onNodeWithTag("learning-popup-header").fetchSemanticsNode().boundsInRoot
                assertTrue("[$fileName] Header <= 82dp, was ${headerBounds.height / density}dp", headerBounds.height <= 82f * density + 1f)
                val wordNode = compose.onNodeWithText(word).assertIsDisplayed()
                val layouts = mutableListOf<TextLayoutResult>()
                wordNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                assertFalse("[$fileName] Headword must not ellipsize", layouts.single().isLineEllipsized(0))
                val explainTab = compose.onNodeWithText(context.getString(R.string.reader_lookup_tab_explain)).assertIsDisplayed()
                assertTrue(
                    "[$fileName] Explain tab stays on Row 1",
                    abs(explainTab.fetchSemanticsNode().boundsInRoot.center.y - wordNode.fetchSemanticsNode().boundsInRoot.center.y) <= 8f * density
                )
                saveShot(fileName)
            }
        } finally {
            compose.runOnIdle { session.close(); speech.shutdown() }
        }
    }
}
