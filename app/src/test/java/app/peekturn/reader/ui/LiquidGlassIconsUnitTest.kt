package app.peekturn.reader.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.dp
import app.peekturn.reader.R
import app.peekturn.reader.model.DEFAULT_APP_THEME
import app.peekturn.reader.model.SUPPORTED_APP_THEMES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassIconsUnitTest {
    private val allIcons: List<Pair<String, ImageVector>> by lazy {
        listOf(
            "BookOpen" to PeekturnIcons.BookOpen,
            "BookOpenFilled" to PeekturnIcons.BookOpenFilled,
            "Video" to PeekturnIcons.Video,
            "VideoFilled" to PeekturnIcons.VideoFilled,
            "Statistics" to PeekturnIcons.Statistics,
            "StatisticsFilled" to PeekturnIcons.StatisticsFilled,
            "Settings" to PeekturnIcons.Settings,
            "SettingsFilled" to PeekturnIcons.SettingsFilled,
            "Sliders" to PeekturnIcons.Sliders,
            "Add" to PeekturnIcons.Add,
            "Search" to PeekturnIcons.Search,
            "More" to PeekturnIcons.More,
            "ChevronRight" to PeekturnIcons.ChevronRight,
            "ChevronUp" to PeekturnIcons.ChevronUp,
            "ChevronDown" to PeekturnIcons.ChevronDown,
            "Appearance" to PeekturnIcons.Appearance,
            "Language" to PeekturnIcons.Language,
            "FloatingLens" to PeekturnIcons.FloatingLens,
            "Headphones" to PeekturnIcons.Headphones,
            "Storage" to PeekturnIcons.Storage,
            "Audio" to PeekturnIcons.Audio,
            "Diagnostics" to PeekturnIcons.Diagnostics,
            "Check" to PeekturnIcons.Check,
            "Close" to PeekturnIcons.Close,
            "Contents" to PeekturnIcons.Contents,
            "Back" to PeekturnIcons.Back,
            "Fullscreen" to PeekturnIcons.Fullscreen,
            "ExitFullscreen" to PeekturnIcons.ExitFullscreen,
            "Watch" to PeekturnIcons.Watch,
            "Previous" to PeekturnIcons.Previous,
            "Next" to PeekturnIcons.Next,
            "Replay" to PeekturnIcons.Replay,
            "Play" to PeekturnIcons.Play,
            "PlayFilled" to PeekturnIcons.PlayFilled,
            "Pause" to PeekturnIcons.Pause,
            "PauseFilled" to PeekturnIcons.PauseFilled,
            "Stop" to PeekturnIcons.Stop,
            "Speaker" to PeekturnIcons.Speaker,
            "NextParagraph" to PeekturnIcons.NextParagraph,
            "Typography" to PeekturnIcons.Typography,
            "Follow" to PeekturnIcons.Follow
        )
    }

    @Test fun everyPeekturnPhosphorIconParsesSvgPathsInto24DpImageVectorWithVectorNodes() {
        assertEquals(41, allIcons.size)

        allIcons.forEach { (label, icon) ->
            assertNotNull("$label should build a non-null ImageVector", icon)
            assertTrue("$label should use Peekturn namespace", icon.name.startsWith("Peekturn"))
            assertEquals("$label width", 24.dp, icon.defaultWidth)
            assertEquals("$label height", 24.dp, icon.defaultHeight)
            assertEquals("$label viewportWidth", 256f, icon.viewportWidth, 0f)
            assertEquals("$label viewportHeight", 256f, icon.viewportHeight, 0f)
            assertTrue("$label root group must have vector path nodes", icon.root.size > 0)

            for (node in icon.root) {
                assertTrue("$label child should be a VectorPath", node is VectorPath)
                val path = node as VectorPath
                assertTrue("$label pathData must be non-empty", path.pathData.isNotEmpty())
                assertTrue(
                    "$label path must define a crisp vector fill",
                    path.fill != null
                )
            }
        }
    }

    @Test fun directionalNavigationMirrorsInRtlWhileMediaTransportRetainsPlaybackDirection() {
        val directional = listOf(
            "ChevronRight" to PeekturnIcons.ChevronRight,
            "Back" to PeekturnIcons.Back,
            "NextParagraph" to PeekturnIcons.NextParagraph
        )
        directional.forEach { (name, icon) ->
            assertTrue("$name should auto-mirror in RTL", icon.autoMirror)
        }

        val mediaTransport = listOf(
            "Play" to PeekturnIcons.Play,
            "PlayFilled" to PeekturnIcons.PlayFilled,
            "Pause" to PeekturnIcons.Pause,
            "PauseFilled" to PeekturnIcons.PauseFilled,
            "Previous" to PeekturnIcons.Previous,
            "Next" to PeekturnIcons.Next,
            "Replay" to PeekturnIcons.Replay,
            "Stop" to PeekturnIcons.Stop,
            "Speaker" to PeekturnIcons.Speaker
        )
        mediaTransport.forEach { (name, icon) ->
            assertFalse("$name media transport must not auto-mirror", icon.autoMirror)
        }

        val directionalNames = directional.map { it.first }.toSet()
        allIcons.filterNot { it.first in directionalNames }.forEach { (name, icon) ->
            assertFalse("$name should default to autoMirror == false", icon.autoMirror)
        }
    }

    @Test fun liquidGlassPaletteAndThemeLabelResourcesCoverAllSevenSupportedThemesCleanly() {
        val expectedOrder = listOf("crystal", "frost", "light", "warm", "sage", "dark", "oled")
        assertEquals(expectedOrder, appearanceThemes.map { it.first })
        assertEquals(SUPPORTED_APP_THEMES, appearanceThemes.map { it.first }.toSet())

        val crystalPalette = liquidGlassPalette("crystal")
        assertEquals(crystalPalette, liquidGlassPalette())
        assertEquals(crystalPalette, liquidGlassPalette(DEFAULT_APP_THEME))
        assertEquals(crystalPalette, liquidGlassPalette("unknown"))

        val palettes = SUPPORTED_APP_THEMES.associateWith(::liquidGlassPalette)
        assertEquals(7, palettes.values.toSet().size)
        palettes.forEach { (theme, palette) ->
            assertTrue("$theme glassFill alpha", palette.glassFill.alpha in 0.5f..0.95f)
            assertTrue("$theme strong fill more opaque than base", palette.glassFillStrong.alpha > palette.glassFill.alpha)
            assertTrue("$theme top specular brighter than bottom rim", palette.specularTopRim.alpha > palette.specularBottomRim.alpha)
            assertTrue("$theme sheen tapers from start to end", palette.sheenStart.alpha > palette.sheenEnd.alpha)
            assertTrue("$theme ambient primary visible", palette.ambientPrimary.alpha > 0f)
            assertTrue("$theme ambient secondary visible", palette.ambientSecondary.alpha > 0f)
            assertTrue("$theme drop shadow visible", palette.dropShadowColor.alpha > 0f)
        }

        val expectedLabels = mapOf(
            "crystal" to R.string.settings_theme_crystal,
            "frost" to R.string.settings_theme_frost,
            "light" to R.string.settings_theme_light,
            "warm" to R.string.settings_theme_warm,
            "sage" to R.string.settings_theme_sage,
            "dark" to R.string.settings_theme_dark,
            "oled" to R.string.settings_theme_oled
        )
        assertEquals(SUPPORTED_APP_THEMES, expectedLabels.keys)
        expectedLabels.forEach { (theme, expectedRes) ->
            val actualRes = themeLabelRes(theme)
            assertNotEquals("$theme string res must be non-zero", 0, actualRes)
            assertEquals("$theme string res", expectedRes, actualRes)
        }
        assertEquals(7, SUPPORTED_APP_THEMES.map(::themeLabelRes).toSet().size)
        assertEquals(R.string.settings_theme_crystal, themeLabelRes("unknown"))
    }

    @Test fun compositedSelectedPillAndHomeNavigationActiveTabMeetWcagAaAcrossAllSevenThemes() {
        fun contrast(fg: Color, bg: Color): Double {
            val l1 = maxOf(fg.luminance(), bg.luminance()).toDouble()
            val l2 = minOf(fg.luminance(), bg.luminance()).toDouble()
            return (l1 + 0.05) / (l2 + 0.05)
        }

        SUPPORTED_APP_THEMES.forEach { theme ->
            val scheme = peekturnColorScheme(theme)
            val glass = liquidGlassPalette(theme)

            // Selected LiquidGlassPill: onPrimary over primary with 8% top specular white sheen.
            val pillSurface = Color.White.copy(alpha = 0.08f).compositeOver(scheme.primary)
            val pillContrast = contrast(scheme.onPrimary, pillSurface)
            assertTrue(
                "$theme selected LiquidGlassPill contrast $pillContrast must be >= 4.5",
                pillContrast >= 4.5
            )

            // HomeNavigation active tab: onPrimaryContainer over 82% primaryContainer on frosted modal glass dock.
            val modalDock = glass.glassFillStrong.compositeOver(
                scheme.surface.copy(alpha = 0.96f).compositeOver(scheme.background)
            )
            val activeTabBg = scheme.primaryContainer.copy(alpha = 0.82f).compositeOver(modalDock)
            val tabContrast = contrast(scheme.onPrimaryContainer, activeTabBg)
            assertTrue(
                "$theme HomeNavigation active tab contrast $tabContrast must be >= 4.5",
                tabContrast >= 4.5
            )
            val inactiveTabContrast = contrast(scheme.onSurfaceVariant, modalDock)
            assertTrue(
                "$theme HomeNavigation inactive tab contrast $inactiveTabContrast must be >= 4.5",
                inactiveTabContrast >= 4.5
            )

            // Muted onSurfaceVariant text over top-left glass sheen on dark/oled cards.
            if (isDarkTheme(theme)) {
                val cardTopLeft = glass.sheenStart.compositeOver(glass.glassFill.compositeOver(scheme.background))
                val mutedContrast = contrast(scheme.onSurfaceVariant, cardTopLeft)
                assertTrue(
                    "$theme dark glass top-left muted contrast $mutedContrast must be >= 4.5",
                    mutedContrast >= 4.5
                )
            }
        }
    }
}
