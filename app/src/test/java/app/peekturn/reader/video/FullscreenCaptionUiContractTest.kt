package app.peekturn.reader.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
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
class FullscreenCaptionUiContractTest {
    @get:Rule val compose = createComposeRule()

    @Test fun togglingControlsKeepsTheSameCueInPlaceInBothOrientations() {
        val cue = CaptionCue(1, 0, 5_000,
            "You can read a long subtitle at your own pace and open the playback controls without losing your place in the sentence.")
        val state = VideoPlaybackState(positionMs = 500, aspectRatio = 16f / 9f,
            captions = CaptionDocument("video", "en", "en", false, "hash", listOf(cue)))
        val portrait = mutableStateOf(true)
        val controls = mutableStateOf(false)
        var density = 1f
        var safeBottom = 0
        compose.setContent {
            val currentDensity = LocalDensity.current
            density = currentDensity.density
            safeBottom = WindowInsets.safeDrawing.getBottom(currentDensity)
            PeekturnTheme {
                val frame = if (portrait.value) Modifier.size(320.dp, 620.dp) else Modifier.size(660.dp, 360.dp)
                Box(frame.testTag("picture")) {
                    FullscreenCaptions(state.copy(toolsVisible = controls.value)) { _, _ -> }
                }
            }
        }

        fun caption() = if (portrait.value) compose.onNodeWithText(cue.text, useUnmergedTree = true)
            else compose.onNodeWithTag("landscape-caption-page", useUnmergedTree = true)
        fun lineCount(): Int {
            val results = mutableListOf<TextLayoutResult>()
            caption().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            return results.single().lineCount
        }
        for (isPortrait in listOf(true, false)) {
            compose.runOnIdle { portrait.value = isPortrait; controls.value = false }
            val viewingBounds = caption().fetchSemanticsNode().boundsInRoot
            val viewingLines = lineCount()
            assertTrue("The cue must wrap to test the caption layout", viewingLines > 1)
            if (!isPortrait) {
                val picture = compose.onNodeWithTag("picture").fetchSemanticsNode().boundsInRoot
                val pictureBottom = picture.center.y + minOf(picture.height, picture.width / state.aspectRatio) / 2
                val bottomGap = (pictureBottom - viewingBounds.bottom) / density
                assertEquals("Landscape caption has no added gap from the FIT picture", 0f, bottomGap, 1f)
                assertEquals("A long landscape cue is paged into two measured lines", 2, viewingLines)
            }
            compose.runOnIdle { controls.value = true }
            assertEquals(viewingBounds, caption().fetchSemanticsNode().boundsInRoot)
            assertEquals(viewingLines, lineCount())
        }
    }
}
