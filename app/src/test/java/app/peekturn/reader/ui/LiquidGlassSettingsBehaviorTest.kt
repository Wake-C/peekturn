package app.peekturn.reader.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.learning.ExplanationLanguage
import app.peekturn.reader.learning.defaultExplanationPrompt
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.LlmProfile
import app.peekturn.reader.model.ModelConfig
import app.peekturn.reader.speech.PronunciationPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Verifies Liquid Glass progressive disclosure in [SettingsScreen]:
 * collapsed Appearance summary by default, inline ThemeChoices expansion/selection/collapse,
 * and hidden raw AI model credentials/endpoints until opening a profile or clicking Add.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiquidGlassSettingsBehaviorTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun label(id: Int) = context.getString(id)
    private fun field(id: Int) = compose.onNode(hasSetTextAction() and hasText(label(id)))

    @Test fun appearanceStartsCollapsedWithActiveThemeSummaryAndHidesInactiveTiles() {
        val speech = PronunciationPlayer(context)
        val logUpdates = MutableStateFlow(0L)
        try {
            compose.setContent {
                PeekturnTheme {
                    SettingsScreen(
                        settings = AppSettings(),
                        onSave = {},
                        onTestConnection = { Result.success("Connected") },
                        speech = speech,
                        onExplanationCacheBytes = { 0L },
                        onClearExplanationCache = {},
                        onNarrationCacheBytes = { 0L },
                        onClearNarrationCache = {},
                        onDeveloperLogExport = { "" },
                        onDeveloperLogClear = {},
                        developerLogUpdates = logUpdates,
                        floatingLookupActive = false,
                        onFloatingLookup = {}
                    )
                }
            }

            // Collapsed header displays Appearance and the default Crystal Glass summary.
            compose.onNodeWithText(label(R.string.settings_appearance)).assertIsDisplayed()
            compose.onNodeWithText(label(R.string.settings_theme_crystal)).assertIsDisplayed()

            // ThemeChoices radio tiles are not expanded on screen initially.
            compose.onNode(hasText(label(R.string.settings_theme_crystal)) and isSelectable()).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_theme_frost)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_theme_warm)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_theme_oled)).assertDoesNotExist()
        } finally {
            compose.runOnIdle { speech.shutdown() }
        }
    }

    @Test fun appearanceExpandsToSelectFrostOrWarmAndCollapsesBackDown() {
        val settingsState = mutableStateOf(AppSettings())
        val speech = PronunciationPlayer(context)
        val logUpdates = MutableStateFlow(0L)
        try {
            compose.setContent {
                PeekturnTheme(settingsState.value.appTheme) {
                    SettingsScreen(
                        settings = settingsState.value,
                        onSave = { transform -> settingsState.value = transform(settingsState.value) },
                        onTestConnection = { Result.success("Connected") },
                        speech = speech,
                        onExplanationCacheBytes = { 0L },
                        onClearExplanationCache = {},
                        onNarrationCacheBytes = { 0L },
                        onClearNarrationCache = {},
                        onDeveloperLogExport = { "" },
                        onDeveloperLogClear = {},
                        developerLogUpdates = logUpdates,
                        floatingLookupActive = false,
                        onFloatingLookup = {}
                    )
                }
            }

            // Tap Appearance row to expand ThemeChoices.
            compose.onNodeWithText(label(R.string.settings_appearance)).performClick()
            compose.onNode(hasText(label(R.string.settings_theme_crystal)) and isSelectable()).assertIsSelected()
            compose.onNode(hasText(label(R.string.settings_theme_oled)) and isSelectable()).assertExists()

            // Select Satin Frost ("frost") and verify onSave updates appTheme.
            compose.onNode(hasText(label(R.string.settings_theme_frost)) and isSelectable())
                .performScrollTo()
                .performClick()
                .assertIsSelected()
            compose.runOnIdle { assertEquals("frost", settingsState.value.appTheme) }

            // Select Warm Paper ("warm") and verify onSave updates appTheme.
            compose.onNode(hasText(label(R.string.settings_theme_warm)) and isSelectable())
                .performScrollTo()
                .performClick()
                .assertIsSelected()
            compose.runOnIdle { assertEquals("warm", settingsState.value.appTheme) }

            // Tap Appearance header row again to collapse ThemeChoices back down.
            compose.onNodeWithText(label(R.string.settings_appearance)).performScrollTo().performClick()
            compose.onNode(hasText(label(R.string.settings_theme_warm)) and isSelectable()).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_theme_frost)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_theme_oled)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_theme_warm)).assertIsDisplayed()
        } finally {
            compose.runOnIdle { speech.shutdown() }
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "zh-rCN-w400dp-h900dp")
    fun chineseLocaleAppearanceShowsCollapsedCrystalSummaryAndExpandsOnTap() {
        val settingsState = mutableStateOf(AppSettings())
        val speech = PronunciationPlayer(context)
        val logUpdates = MutableStateFlow(0L)
        try {
            compose.setContent {
                PeekturnTheme(settingsState.value.appTheme) {
                    SettingsScreen(
                        settings = settingsState.value,
                        onSave = { transform -> settingsState.value = transform(settingsState.value) },
                        onTestConnection = { Result.success("Connected") },
                        speech = speech,
                        onExplanationCacheBytes = { 0L },
                        onClearExplanationCache = {},
                        onNarrationCacheBytes = { 0L },
                        onClearNarrationCache = {},
                        onDeveloperLogExport = { "" },
                        onDeveloperLogClear = {},
                        developerLogUpdates = logUpdates,
                        floatingLookupActive = false,
                        onFloatingLookup = {}
                    )
                }
            }

            compose.onNodeWithText("外观").assertIsDisplayed()
            compose.onNodeWithText("冰晶清透").assertIsDisplayed()
            compose.onNodeWithText("曜石柔雾").assertDoesNotExist()
            compose.onNodeWithText("午夜黑").assertDoesNotExist()

            compose.onNodeWithText("外观").performClick()
            compose.onNode(hasText("曜石柔雾") and isSelectable()).performScrollTo().performClick().assertIsSelected()
            compose.runOnIdle { assertEquals("frost", settingsState.value.appTheme) }
        } finally {
            compose.runOnIdle { speech.shutdown() }
        }
    }

    @Test fun topLevelSettingsHidesRawModelFieldsUntilEditingProfileOrClickingAdd() {
        val configured = LlmProfile(
            id = "deepseek-main",
            config = ModelConfig(
                name = "DeepSeek",
                endpoint = "https://api.deepseek.com",
                model = "deepseek-chat",
                apiKey = "sk-configured"
            )
        )
        val settingsState = mutableStateOf(
            AppSettings(profiles = listOf(configured), activeProfileId = configured.id)
        )
        val speech = PronunciationPlayer(context)
        val logUpdates = MutableStateFlow(0L)
        try {
            compose.setContent {
                PeekturnTheme {
                    SettingsScreen(
                        settings = settingsState.value,
                        onSave = { transform -> settingsState.value = transform(settingsState.value) },
                        onTestConnection = { Result.success("Connected") },
                        speech = speech,
                        onExplanationCacheBytes = { 0L },
                        onClearExplanationCache = {},
                        onNarrationCacheBytes = { 0L },
                        onClearNarrationCache = {},
                        onDeveloperLogExport = { "" },
                        onDeveloperLogClear = {},
                        developerLogUpdates = logUpdates,
                        floatingLookupActive = false,
                        onFloatingLookup = {}
                    )
                }
            }

            // Top-level Settings shows concise profile identity without exposing raw form fields.
            compose.onNodeWithText("DeepSeek").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("deepseek-chat").assertIsDisplayed()
            compose.onNodeWithText(label(R.string.settings_api_key)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_base_url)).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.settings_model_identifier)).assertDoesNotExist()
            field(R.string.settings_api_key).assertDoesNotExist()
            field(R.string.settings_base_url).assertDoesNotExist()
            field(R.string.settings_model_identifier).assertDoesNotExist()

            // Tapping into the profile opens ModelConfigurationDialog with API key and expandable advanced fields.
            val editLabel = context.getString(R.string.settings_edit_profile, configured.config.name)
            compose.onNodeWithContentDescription(editLabel).performScrollTo().performClick()
            compose.onNodeWithText(editLabel).performClick()

            field(R.string.settings_api_key).assertIsDisplayed()
            field(R.string.settings_base_url).assertDoesNotExist()
            field(R.string.settings_model_identifier).assertDoesNotExist()
            compose.onNodeWithText(label(R.string.model_advanced_settings)).performClick()
            field(R.string.settings_base_url).performScrollTo().assertTextContains(configured.config.endpoint)
            field(R.string.settings_model_identifier).performScrollTo().assertTextContains(configured.config.model)

            // Closing the dialog returns to the clean top-level Settings surface.
            compose.onNodeWithText(label(R.string.settings_cancel)).performClick()
            field(R.string.settings_api_key).assertDoesNotExist()
            field(R.string.settings_base_url).assertDoesNotExist()
            field(R.string.settings_model_identifier).assertDoesNotExist()

            // Clicking Add opens an expanded new-profile dialog exposing API key, Base URL, and Model ID.
            compose.onNodeWithText(label(R.string.settings_add)).performScrollTo().performClick()
            field(R.string.settings_api_key).assertIsDisplayed()
            field(R.string.settings_base_url).performScrollTo().assertExists()
            field(R.string.settings_model_identifier).performScrollTo().assertExists()
        } finally {
            compose.runOnIdle { speech.shutdown() }
        }
    }

    @Test fun darkAndOledLiquidGlassContainersProvideHighContrastLocalContentColor() {
        fun contrast(fg: Color, bg: Color): Double {
            val l1 = maxOf(fg.luminance(), bg.luminance()).toDouble()
            val l2 = minOf(fg.luminance(), bg.luminance()).toDouble()
            return (l1 + 0.05) / (l2 + 0.05)
        }

        val activeTheme = mutableStateOf("dark")
        var backdropColor = Color.Unspecified
        var scaffoldColor = Color.Unspecified
        var cardColor = Color.Unspecified

        compose.setContent {
            PeekturnTheme(activeTheme.value) {
                LiquidGlassBackdrop {
                    backdropColor = LocalContentColor.current
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) { padding ->
                        Box(Modifier.padding(padding)) {
                            scaffoldColor = LocalContentColor.current
                            LiquidGlassCard(modal = true) {
                                cardColor = LocalContentColor.current
                            }
                        }
                    }
                }
            }
        }

        listOf("dark", "oled").forEach { theme ->
            compose.runOnIdle { activeTheme.value = theme }
            compose.waitForIdle()
            val scheme = peekturnColorScheme(theme)
            assertEquals("$theme backdrop LocalContentColor", scheme.onBackground, backdropColor)
            assertEquals("$theme scaffold LocalContentColor", scheme.onBackground, scaffoldColor)
            assertEquals("$theme card LocalContentColor", scheme.onSurface, cardColor)
            assertNotEquals("$theme backdrop must not fall back to black", Color.Black, backdropColor)
            assertNotEquals("$theme scaffold must not fall back to black", Color.Black, scaffoldColor)
            assertNotEquals("$theme card must not fall back to black", Color.Black, cardColor)
            assertTrue("$theme backdrop contrast", contrast(backdropColor, scheme.background) >= 4.5)
            assertTrue("$theme card contrast", contrast(cardColor, scheme.surface) >= 4.5)
        }
    }

    @Test fun appearanceExpandedStateRestoresAcrossConfigurationChange() {
        val restorationTester = StateRestorationTester(compose)
        val themeState = mutableStateOf("crystal")

        restorationTester.setContent {
            PeekturnTheme(themeState.value) {
                AppearancePreference(
                    selected = themeState.value,
                    onSelect = { themeState.value = it }
                )
            }
        }

        // Starts collapsed.
        compose.onNodeWithText(label(R.string.settings_theme_frost)).assertDoesNotExist()

        // Expand and simulate configuration change / activity recreation.
        compose.onNodeWithText(label(R.string.settings_appearance)).performClick()
        compose.onNode(hasText(label(R.string.settings_theme_frost)) and isSelectable()).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        compose.onNode(hasText(label(R.string.settings_theme_frost)) and isSelectable()).assertExists()

        // Collapse and simulate another configuration change.
        compose.onNodeWithText(label(R.string.settings_appearance)).performClick()
        compose.onNodeWithText(label(R.string.settings_theme_frost)).assertDoesNotExist()

        restorationTester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(label(R.string.settings_theme_frost)).assertDoesNotExist()
    }

    @Test fun advancedCustomSystemPromptOpensEditsSavesAndRestoresDefaultInLightTheme() {
        verifyAdvancedCustomSystemPromptFlow("crystal")
    }

    @Test fun advancedCustomSystemPromptOpensEditsSavesAndRestoresDefaultInDarkTheme() {
        verifyAdvancedCustomSystemPromptFlow("dark")
    }

    private fun verifyAdvancedCustomSystemPromptFlow(theme: String) {
        val settingsState = mutableStateOf(AppSettings(appTheme = theme))
        val speech = PronunciationPlayer(context)
        val logUpdates = MutableStateFlow(0L)
        try {
            compose.setContent {
                PeekturnTheme(settingsState.value.appTheme) {
                    SettingsScreen(
                        settings = settingsState.value,
                        onSave = { transform -> settingsState.value = transform(settingsState.value) },
                        onTestConnection = { Result.success("Connected") },
                        speech = speech,
                        onExplanationCacheBytes = { 0L },
                        onClearExplanationCache = {},
                        onNarrationCacheBytes = { 0L },
                        onClearNarrationCache = {},
                        onDeveloperLogExport = { "" },
                        onDeveloperLogClear = {},
                        developerLogUpdates = logUpdates,
                        floatingLookupActive = false,
                        onFloatingLookup = {}
                    )
                }
            }

            // Expand Advanced -> open Custom System Prompt dialog.
            compose.onNodeWithText(label(R.string.settings_advanced)).performScrollTo().performClick()
            compose.onNodeWithText(label(R.string.settings_custom_prompt_default)).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(label(R.string.settings_custom_prompt)).performScrollTo().performClick()

            // Pre-filled with built-in SP-7 English prompt.
            compose.onNode(hasSetTextAction()).assertTextContains(
                "Content Delivery Network (CDN)",
                substring = true
            )
            compose.onNodeWithText(label(R.string.settings_custom_prompt_restore_default)).assertIsNotEnabled()

            // Edit English prompt, switch to Chinese tab and verify SP-7 ZH default, edit Chinese prompt.
            val customEn = "Custom English prompt ($theme)"
            val customZh = "自定义中文提示词 ($theme)"
            compose.onNode(hasSetTextAction()).performTextReplacement(customEn)
            compose.onNodeWithText(label(R.string.settings_custom_prompt_custom)).assertIsDisplayed()
            compose.onNodeWithText(label(R.string.settings_custom_prompt_zh)).performClick()
            compose.onNode(hasSetTextAction()).assertTextContains(
                "Content Delivery Network，CDN",
                substring = true
            )
            compose.onNode(hasSetTextAction()).performTextReplacement(customZh)

            // Save persists both overrides.
            compose.onNodeWithText(label(R.string.settings_custom_prompt_save)).performClick()
            compose.runOnIdle {
                assertEquals(customEn, settingsState.value.customExplanationPromptEn)
                assertEquals(customZh, settingsState.value.customExplanationPromptZh)
            }
            compose.onNodeWithText(
                context.getString(R.string.settings_custom_prompt_custom_langs, "EN, ZH")
            ).assertIsDisplayed()

            // Reopen and restore English default; Chinese stays custom.
            compose.onNodeWithText(label(R.string.settings_custom_prompt)).performClick()
            compose.onNode(hasSetTextAction()).assertTextContains(customEn)
            compose.onNodeWithText(label(R.string.settings_custom_prompt_restore_default))
                .assertIsEnabled()
                .performClick()
            compose.onNode(hasSetTextAction()).assertTextContains(
                defaultExplanationPrompt(ExplanationLanguage.English).take(32),
                substring = true
            )
            compose.runOnIdle {
                assertEquals("", settingsState.value.customExplanationPromptEn)
                assertEquals(customZh, settingsState.value.customExplanationPromptZh)
            }

            // Switch to Chinese and restore default back to "".
            compose.onNodeWithText(label(R.string.settings_custom_prompt_zh)).performClick()
            compose.onNodeWithText(label(R.string.settings_custom_prompt_restore_default))
                .assertIsEnabled()
                .performClick()
            compose.runOnIdle {
                assertEquals("", settingsState.value.customExplanationPromptEn)
                assertEquals("", settingsState.value.customExplanationPromptZh)
            }

            // Close returns cleanly to Settings showing Default.
            compose.onNodeWithText(label(R.string.settings_cancel)).performClick()
            compose.onNodeWithText(label(R.string.settings_custom_prompt_default)).assertIsDisplayed()
        } finally {
            compose.runOnIdle { speech.shutdown() }
        }
    }
}
