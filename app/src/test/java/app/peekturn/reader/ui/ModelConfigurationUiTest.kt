package app.peekturn.reader.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import app.peekturn.reader.R
import app.peekturn.reader.model.ModelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Native form interactions. Connection callbacks are controlled; no external service is called. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModelConfigurationUiTest {
    @get:Rule val compose = createComposeRule()
    private fun label(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private fun field(id: Int) = compose.onNode(hasSetTextAction() and hasText(label(id)))
    private val custom = ModelConfig(name = "GatewayQA", endpoint = "https://gateway.example/v1",
        model = "vendor/DeepSeek:R1", apiKey = "", temperature = 0.3)

    @Test fun completeProfileShowsKeyAndServiceSummaryWithEditableAdvancedSettings() {
        var saved: ModelConfig? = null
        compose.setContent {
            PeekturnTheme {
                ModelConfigurationDialog(custom, {}, { saved = it }, { Result.success("Connected") })
            }
        }
        compose.onNodeWithText(custom.name).assertIsDisplayed()
        compose.onNodeWithText(custom.model).assertIsDisplayed()
        compose.onNodeWithText(custom.endpoint, substring = true).assertIsDisplayed()
        field(R.string.settings_api_key).assertIsDisplayed()
        field(R.string.settings_base_url).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.settings_test_connection)).assertIsNotEnabled()
        compose.onNodeWithText(label(R.string.settings_save_profile)).assertIsEnabled()
        compose.onNodeWithText(label(R.string.model_advanced_settings)).performClick()
        field(R.string.settings_base_url).performScrollTo().assertTextContains(custom.endpoint)
        field(R.string.settings_model_identifier).performScrollTo().assertTextContains(custom.model)
        compose.onNodeWithText(label(R.string.settings_save_profile)).performClick()
        compose.runOnIdle { assertEquals(custom, saved) }
    }

    @Test fun incompleteProfileExpandsAndSavesCustomGatewayAliasWithoutAKey() {
        var saved: ModelConfig? = null
        compose.setContent {
            PeekturnTheme {
                ModelConfigurationDialog(ModelConfig(name = "", endpoint = "", model = ""), {},
                    { saved = it }, { Result.success("Connected") })
            }
        }
        field(R.string.settings_profile_name).assertExists()
        compose.onNodeWithText(label(R.string.settings_save_profile)).assertIsNotEnabled()
        field(R.string.settings_profile_name).performScrollTo().performTextReplacement("  GatewayQA  ")
        field(R.string.settings_base_url).performScrollTo().performTextReplacement("  https://gateway.example/v1/chat/completions  ")
        field(R.string.settings_model_identifier).performScrollTo().performTextReplacement("  vendor/DeepSeek:R1  ")
        field(R.string.settings_temperature).performScrollTo().performTextReplacement("1,2")
        compose.onNodeWithText(label(R.string.settings_save_profile)).performClick()
        compose.runOnIdle {
            assertEquals(custom.copy(endpoint = "https://gateway.example/v1/chat/completions", temperature = 1.2), saved)
        }
    }

    @Test fun connectionUsesTheCurrentDraftWithoutSavingAndRedactsItsKey() {
        var saved: ModelConfig? = null
        val tested = mutableListOf<ModelConfig>()
        compose.setContent {
            PeekturnTheme {
                ModelConfigurationDialog(custom, {}, { saved = it }, {
                    tested += it
                    Result.failure(IllegalStateException("Rejected test-secret"))
                })
            }
        }
        field(R.string.settings_api_key).performTextReplacement("test-secret")
        compose.onNodeWithText(label(R.string.model_advanced_settings)).performClick()
        field(R.string.settings_model_identifier).performScrollTo().performTextReplacement("other/DeepSeek:R1")
        compose.onNodeWithText(label(R.string.settings_test_connection)).performScrollTo().performClick()
        compose.onNodeWithText("Rejected [redacted]").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(custom.copy(apiKey = "test-secret", model = "other/DeepSeek:R1")), tested)
            assertNull(saved)
        }
    }
}
