package app.peekturn.reader.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.peekturn.reader.model.AppSettings
import app.peekturn.reader.model.DEFAULT_APP_THEME
import app.peekturn.reader.model.FullscreenCaptionLength
import app.peekturn.reader.model.FullscreenCaptionSize
import app.peekturn.reader.model.LlmProfile
import app.peekturn.reader.model.ModelConfig
import app.peekturn.reader.model.ReaderPreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [28])
class ThemePreferencesTest {
    private lateinit var context: Context

    @Before fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("peekturn", Context.MODE_PRIVATE).edit().clear().commit()
        context.deleteDatabase("peekturn.db")
    }

    @Test fun newSettingsDefaultToCrystalAndGroupedVideoSentences() {
        val defaults = AppSettings()
        val stored = PeekturnStore(context).settings.value
        assertEquals("crystal", DEFAULT_APP_THEME)
        assertEquals(DEFAULT_APP_THEME, defaults.appTheme)
        assertTrue(defaults.videoMergeCaptions)
        assertEquals(DEFAULT_APP_THEME, stored.appTheme)
        assertTrue(stored.videoMergeCaptions)
    }

    @Test fun explicitDarkAndUngroupedChoicesSurviveReloadAndUnrelatedEdits() = runBlocking {
        val store = PeekturnStore(context)
        store.updateSettings { it.copy(appTheme = "dark", videoMergeCaptions = false) }
        val restored = PeekturnStore(context)
        assertEquals("dark", restored.settings.value.appTheme)
        assertFalse(restored.settings.value.videoMergeCaptions)

        restored.updateSettings { it.copy(quickExplain = true) }
        val reloaded = PeekturnStore(context).settings.value
        assertEquals("dark", reloaded.appTheme)
        assertFalse(reloaded.videoMergeCaptions)
        assertTrue(reloaded.quickExplain)
    }

    @Test fun fullscreenSubtitleSizeSurvivesReloadAndRejectsAnUnknownChoice() = runBlocking {
        val store = PeekturnStore(context)
        val original = store.settings.value
        assertEquals(FullscreenCaptionSize.MEDIUM, original.fullscreenCaptionSize)
        for (size in listOf(FullscreenCaptionSize.SMALL, FullscreenCaptionSize.LARGE)) {
            store.updateSettings { it.copy(fullscreenCaptionSize = size) }
            assertEquals(original.copy(fullscreenCaptionSize = size), PeekturnStore(context).settings.value)
        }
        context.getSharedPreferences("peekturn", Context.MODE_PRIVATE).edit().putString(
            "settings", """{"fullscreenCaptionSize":"unknown","accent":"UK"}"""
        ).commit()
        val repaired = PeekturnStore(context).settings.value
        assertEquals(FullscreenCaptionSize.MEDIUM, repaired.fullscreenCaptionSize)
        assertEquals("UK", repaired.accent)
    }

    @Test fun landscapeCaptionLengthPersistsIndependentlyOfTypographyAndRepairsInvalidValues() = runBlocking {
        val store = PeekturnStore(context)
        assertEquals(FullscreenCaptionLength.STANDARD, store.settings.value.fullscreenCaptionLength)
        store.updateSettings { it.copy(fullscreenCaptionLength = FullscreenCaptionLength.SHORT,
            fullscreenCaptionSize = FullscreenCaptionSize.LARGE, reading = ReaderPreferences(fontSize = 140.0)) }
        val restored = PeekturnStore(context)
        assertEquals(FullscreenCaptionLength.SHORT, restored.settings.value.fullscreenCaptionLength)
        assertEquals(FullscreenCaptionSize.LARGE, restored.settings.value.fullscreenCaptionSize)
        assertEquals(140.0, restored.settings.value.reading.fontSize, 0.0)
        restored.updateSettings { it.copy(quickExplain = true) }
        assertEquals(FullscreenCaptionLength.SHORT, PeekturnStore(context).settings.value.fullscreenCaptionLength)
        for (invalid in listOf("\"unknown\"", "null", "12", "{}")) {
            context.getSharedPreferences("peekturn", Context.MODE_PRIVATE).edit().putString(
                "settings", """{"fullscreenCaptionLength":$invalid,"accent":"UK"}""").commit()
            val repaired = PeekturnStore(context).settings.value
            assertEquals(FullscreenCaptionLength.STANDARD, repaired.fullscreenCaptionLength)
            assertEquals("UK", repaired.accent)
        }
    }

    @Test fun invalidAppearanceUsesCrystalWithoutResettingOtherChoices() = runBlocking {
        val store = PeekturnStore(context)
        store.updateSettings { it.copy(appTheme = "unknown", videoMergeCaptions = false) }
        val restored = PeekturnStore(context).settings.value
        assertEquals("crystal", restored.appTheme)
        assertFalse(restored.videoMergeCaptions)
    }

    @Test fun oneAppAppearancePersistsWithoutReplacingReadingOrModelPreferences() = runBlocking {
        val initial = AppSettings(
            quickExplain = true, autoPronounce = true, accent = "UK",
            profiles = listOf(LlmProfile("default", ModelConfig(name = "My provider", endpoint = "https://example.org/v1", model = "my-model", temperature = 1.2))),
            reading = ReaderPreferences(fontSize = 135.0, lineHeight = 1.9, pageMargins = 1.2, scroll = true, topPaddingDp = 40.0)
        )
        val store = PeekturnStore(context)
        store.updateSettings { initial }
        store.updateSettings { latest -> latest.copy(appTheme = "light") }
        val restored = PeekturnStore(context)
        assertEquals(initial.copy(appTheme = "light"), restored.settings.value)

        restored.updateSettings { latest -> latest.copy(appTheme = "warm") }
        assertEquals(initial.copy(appTheme = "warm"), PeekturnStore(context).settings.value)
    }

    @Test fun crystalAndFrostPersistAcrossReloadsAndInvalidThemeRepairsToCrystalWithoutDisturbingPreferences() = runBlocking {
        val customReading = ReaderPreferences(
            fontSize = 130.0,
            fontFamily = "literata",
            lineHeight = 1.8,
            letterSpacing = 0.05,
            pageMargins = 1.15,
            paragraphSpacing = 0.85,
            scroll = true,
            topPaddingDp = 28.0,
            bottomPaddingDp = 32.0,
            immersive = false
        )
        val customProfile = LlmProfile(
            "custom-llm",
            ModelConfig(
                name = "Custom Glass Provider",
                endpoint = "https://llm.example.com/v1",
                model = "glass-chat-v2",
                temperature = 0.6
            )
        )
        val baseline = AppSettings(
            quickExplain = true,
            autoPronounce = true,
            accent = "UK",
            profiles = listOf(customProfile),
            activeProfileId = "custom-llm",
            reading = customReading,
            appTheme = "frost",
            videoMergeCaptions = false
        )

        val store = PeekturnStore(context)
        store.updateSettings { baseline }
        val afterFrost = PeekturnStore(context)
        assertEquals("frost", afterFrost.settings.value.appTheme)
        assertEquals(customReading, afterFrost.settings.value.reading)
        assertEquals(customProfile.config, afterFrost.settings.value.model)

        afterFrost.updateSettings { it.copy(appTheme = "crystal") }
        val afterCrystal = PeekturnStore(context)
        assertEquals("crystal", afterCrystal.settings.value.appTheme)
        assertEquals(baseline.copy(appTheme = "crystal"), afterCrystal.settings.value)

        afterCrystal.updateSettings { it.copy(appTheme = "obsolete-neon-theme") }
        val repairedFromUpdate = PeekturnStore(context).settings.value
        assertEquals("crystal", repairedFromUpdate.appTheme)
        assertEquals(customReading, repairedFromUpdate.reading)
        assertEquals(customProfile.config, repairedFromUpdate.model)
        assertFalse(repairedFromUpdate.videoMergeCaptions)

        val prefs = context.getSharedPreferences("peekturn", Context.MODE_PRIVATE)
        val corruptedJson = prefs.getString("settings", null)!!
            .replace("\"appTheme\":\"crystal\"", "\"appTheme\":\"corrupted-theme\"")
        prefs.edit().putString("settings", corruptedJson).commit()

        val repairedFromStorage = PeekturnStore(context).settings.value
        assertEquals("crystal", repairedFromStorage.appTheme)
        assertEquals(customReading, repairedFromStorage.reading)
        assertEquals(customProfile.config, repairedFromStorage.model)
        assertTrue(repairedFromStorage.quickExplain)
        assertEquals("UK", repairedFromStorage.accent)
    }

    @Test fun midnightAndSageSurviveAReload() = runBlocking {
        val store = PeekturnStore(context)
        listOf("oled", "sage").forEach { theme ->
            store.updateSettings { latest -> latest.copy(appTheme = theme) }
            assertEquals(theme, PeekturnStore(context).settings.value.appTheme)
        }
    }

    @Test fun languageChoiceDefaultsToSystemPersistsAndRejectsUnknownValues() = runBlocking {
        assertEquals("system", PeekturnStore(context).settings.value.uiLanguage)
        val store = PeekturnStore(context)
        store.updateSettings { latest -> latest.copy(uiLanguage = "zh") }
        assertEquals("zh", PeekturnStore(context).settings.value.uiLanguage)
        store.updateSettings { latest -> latest.copy(uiLanguage = "fr") }
        assertEquals("system", PeekturnStore(context).settings.value.uiLanguage)
    }

    @Test fun existingSettingsWithoutAppearanceOrGroupingUseDefaultsAndIgnoreObsoleteReaderPaper() {
        context.getSharedPreferences("peekturn", Context.MODE_PRIVATE).edit().putString(
            "settings",
            """{"quickExplain":true,"accent":"UK","model":{"name":"Existing provider","model":"existing-model"},"reading":{"theme":"light","fontSize":125}}"""
        ).commit()
        val restored = PeekturnStore(context).settings.value
        assertEquals("crystal", restored.appTheme)
        assertTrue(restored.videoMergeCaptions)
        assertEquals(FullscreenCaptionSize.MEDIUM, restored.fullscreenCaptionSize)
        assertEquals(ReaderPreferences(fontSize = 125.0), restored.reading)
        assertEquals(ModelConfig(name = "Existing provider", model = "existing-model"), restored.model)
        assertEquals(true, restored.quickExplain)
        assertEquals("UK", restored.accent)
    }

    @Test fun legacyBarsMigrateToOneImmersiveChoiceWithoutChangingTypography() {
        listOf(true to true, true to false, false to true, false to false).forEach { (status, navigation) ->
            context.getSharedPreferences("peekturn", Context.MODE_PRIVATE).edit().clear().putString(
                "settings",
                """{"reading":{"fontSize":145,"hideStatusBar":$status,"hideNavigationBar":$navigation}}"""
            ).commit()
            val reading = PeekturnStore(context).settings.value.reading
            assertEquals(status && navigation, reading.immersive)
            assertEquals(145.0, reading.fontSize, 0.0)
            assertEquals(16.0, reading.topPaddingDp, 0.0)
            assertEquals(24.0, reading.bottomPaddingDp, 0.0)
        }
    }
}
