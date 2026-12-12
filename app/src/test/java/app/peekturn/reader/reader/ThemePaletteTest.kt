@file:OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)

package app.peekturn.reader.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import app.peekturn.reader.model.ReaderPreferences
import app.peekturn.reader.model.SUPPORTED_APP_THEMES
import app.peekturn.reader.ui.peekturnColorScheme
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.navigator.preferences.Color as ReadiumColor
import org.readium.r2.navigator.preferences.Theme as ReadiumTheme
import org.robolectric.RobolectricTestRunner

/** The schemes are a contract: any theme added here must stay readable and reach the reader page. */
@RunWith(RobolectricTestRunner::class)
class ThemePaletteTest {
    private val themes = listOf("crystal", "frost", "dark", "light", "warm", "oled", "sage")

    private fun contrast(first: Color, second: Color): Double {
        val a = first.luminance().toDouble()
        val b = second.luminance().toDouble()
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    @Test fun `palette test covers all supported app themes`() {
        assertEquals(SUPPORTED_APP_THEMES, themes.toSet())
    }

    @Test fun `body text clears 4_5 to 1 on background and surface in every theme`() {
        themes.forEach { theme ->
            val scheme = peekturnColorScheme(theme)
            assertTrue("$theme onBackground", contrast(scheme.onBackground, scheme.background) >= 4.5)
            assertTrue("$theme onSurface", contrast(scheme.onSurface, scheme.surface) >= 4.5)
        }
    }

    @Test fun `muted text still carries meaning in every theme`() {
        themes.forEach { theme ->
            val scheme = peekturnColorScheme(theme)
            assertTrue("$theme variant on surface", contrast(scheme.onSurfaceVariant, scheme.surface) >= 4.5)
            assertTrue("$theme variant on variant", contrast(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 4.5)
        }
    }

    @Test fun `whole themes keep accent, container and error roles`() {
        themes.forEach { theme ->
            val scheme = peekturnColorScheme(theme)
            assertTrue("$theme primary container", contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5)
            assertTrue("$theme secondary container", contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5)
            assertTrue("$theme error", contrast(scheme.error, scheme.background) >= 4.5)
        }
    }

    @Test fun `midnight is a true black canvas with stepping surfaces`() {
        val midnight = peekturnColorScheme("oled")
        assertEquals(Color(0xFF000000), midnight.background)
        assertTrue(midnight.surface.luminance() > 0f)
        assertTrue(midnight.surfaceContainerHigh.luminance() > midnight.surfaceContainer.luminance())
        assertTrue(midnight.surfaceContainer.luminance() > midnight.background.luminance())
    }

    @Test fun `reader paper and ink use the scheme instead of a per-theme list`() {
        themes.forEach { theme ->
            val scheme = peekturnColorScheme(theme)
            assertEquals(scheme.background, readerPaper(theme))
            val epub = ReaderPreferences().toEpub(theme)
            assertEquals(ReadiumColor(scheme.background.toArgb()), epub.backgroundColor)
            assertEquals(ReadiumColor(scheme.onBackground.toArgb()), epub.textColor)
            val expectedReadiumTheme = when (theme) {
                "warm" -> ReadiumTheme.SEPIA
                "dark", "oled" -> ReadiumTheme.DARK
                else -> ReadiumTheme.LIGHT
            }
            assertEquals("$theme Readium base theme", expectedReadiumTheme, epub.theme)
        }
    }
}
