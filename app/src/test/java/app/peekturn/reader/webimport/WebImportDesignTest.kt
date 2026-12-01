package app.peekturn.reader.webimport

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.peekturn.reader.R
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w700dp-h850dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WebImportDesignTest {
    @get:Rule val compose = createComposeRule()

    @Test fun largeTextKeepsTheFullRecoveryMessageAboveItsActionOnAPhone() {
        var density = 1f
        var reloaded = 0
        compose.setContent { PeekturnTheme {
            density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.6f)) {
                Box(Modifier.size(320.dp, 600.dp)) {
                    WebImportStatusBar(ImportUi().pageFailed(R.string.web_import_load_failed, canReload = true), { reloaded++ })
                }
            }
        } }
        val message = compose.onNodeWithText("The page couldn’t load. Check your connection or reload the page.")
        val action = compose.onNodeWithText("Reload page")
        val textBounds = message.fetchSemanticsNode().boundsInRoot
        val buttonBounds = action.fetchSemanticsNode().boundsInRoot
        assertTrue("The full status must be above the action", textBounds.bottom <= buttonBounds.top)
        assertTrue("Recovery action must fill the available phone width", buttonBounds.width >= textBounds.width - 1)
        assertTrue("Recovery target must stay comfortable to touch", buttonBounds.height >= 48 * density - 1)
        action.performClick()
        compose.runOnIdle { assertEquals(1, reloaded) }
    }

    @Test fun workInProgressIsVisibleAndCannotSubmitASecondImport() {
        val ui = mutableStateOf(ImportUi(status = R.string.web_import_saving, action = ImportPageAction.Import, working = true))
        var imported = 0
        compose.setContent { PeekturnTheme {
            Box(Modifier.size(360.dp, 600.dp)) { WebImportStatusBar(ui.value, { imported++ }) }
        } }
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
        compose.onNodeWithText("Import this page").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(0, imported); ui.value = ui.value.copy(working = false) }
        compose.onNodeWithText("Import this page").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, imported) }
    }
}
