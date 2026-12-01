package app.peekturn.reader.video

import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import app.peekturn.reader.ui.PeekturnTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LandscapeCaptionPagesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun actualGlyphMeasurementPartitionsEveryCharacterIntoAtMostTwoLines() {
        lateinit var measurer: TextMeasurer
        lateinit var inherited: TextStyle
        var density = 1f
        compose.setContent {
            PeekturnTheme {
                measurer = rememberTextMeasurer()
                inherited = LocalTextStyle.current
                density = LocalDensity.current.density
            }
        }
        val cases = listOf(
            "A short line.",
            "The subtitle retains every word through repeated measured pages, including the final words. ".repeat(4),
            "🌙 Internationalization pneumonoultramicroscopicsilicovolcanoconiosis 中文字幕，完整保留。 🧑‍💻 "
        )
        compose.runOnIdle {
            for (widthDp in listOf(88, 156, 600)) for (font in listOf(14, 26, 41)) for (text in cases) {
                val width = (widthDp * density).toInt()
                val style = inherited.copy(fontSize = font.sp, lineHeight = (font * 1.3f).sp,
                    textAlign = TextAlign.Center, platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))
                val pages = landscapeCaptionPages(text, measurer, style, width)
                assertEquals(0, pages.first().start)
                assertEquals(text.length, pages.last().end)
                assertEquals(text, pages.joinToString("") { text.substring(it.start, it.end) })
                pages.zipWithNext().forEach { (a, b) -> assertEquals(a.end, b.start) }
                for (page in pages) {
                    val fragment = text.substring(page.start, page.end)
                    assertFalse(Character.isLowSurrogate(fragment.first()))
                    assertFalse(Character.isHighSurrogate(fragment.last()))
                    val measured = measurer.measure(fragment, style = style, constraints = Constraints(maxWidth = width))
                    assertTrue("${font}sp, ${width}px: $fragment", measured.lineCount <= 2)
                    assertFalse(measured.hasVisualOverflow)
                }
            }
        }
    }
}
