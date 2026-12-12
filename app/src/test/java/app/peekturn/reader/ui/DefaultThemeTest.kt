package app.peekturn.reader.ui

import app.peekturn.reader.model.DEFAULT_APP_THEME
import app.peekturn.reader.model.SUPPORTED_APP_THEMES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultThemeTest {
    @Test fun defaultAndUnknownAppearanceResolveToCrystalLiquidGlass() {
        assertEquals("crystal", DEFAULT_APP_THEME)
        val crystal = peekturnColorScheme("crystal")
        assertEquals(crystal, peekturnColorScheme())
        assertEquals(crystal, peekturnColorScheme("unknown"))
        assertFalse(isDarkTheme("crystal"))
        assertFalse(isDarkTheme("unknown"))
    }

    @Test fun allSevenSupportedThemesResolveToDistinctSchemesWithExpectedDarkFlags() {
        val lightThemes = listOf("crystal", "frost", "light", "warm", "sage")
        val darkThemes = listOf("dark", "oled")
        val allThemes = lightThemes + darkThemes

        assertEquals(allThemes.toSet(), SUPPORTED_APP_THEMES)

        val resolvedSchemes = allThemes.associateWith(::peekturnColorScheme)
        assertEquals(7, resolvedSchemes.values.toSet().size)

        for (i in allThemes.indices) {
            for (j in i + 1 until allThemes.size) {
                val first = allThemes[i]
                val second = allThemes[j]
                assertNotEquals("$first vs $second", resolvedSchemes[first], resolvedSchemes[second])
            }
        }

        lightThemes.forEach { theme ->
            assertFalse("$theme should not be dark", isDarkTheme(theme))
        }
        darkThemes.forEach { theme ->
            assertTrue("$theme should be dark", isDarkTheme(theme))
        }
    }
}
