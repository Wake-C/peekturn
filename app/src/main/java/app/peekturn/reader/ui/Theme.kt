package app.peekturn.reader.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.model.DEFAULT_APP_THEME

/**
 * Legacy dark token export kept intact for external callers and tests.
 */
object FocusColors {
    val Background = Color(0xFF1D1E20)
    val Surface = Color(0xFF292B2E)
    val Text = Color(0xFFD5D6D3)
    val Muted = Color(0xFFA2A6A8)
    val Accent = Color(0xFF8AB1F5)
    val Border = Color(0xFF7A8087)
}

/**
 * Optical Liquid Glass material tokens adapted to each active theme stock.
 * Controls, sheets, floating capsules and shelf cards draw translucent specular layers from here,
 * while reading canvases and text roles preserve WCAG >= 4.5:1 legibility.
 */
@Immutable
data class LiquidGlassPalette(
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassFillSubtle: Color,
    val specularTopRim: Color,
    val specularBottomRim: Color,
    val sheenStart: Color,
    val sheenEnd: Color,
    val ambientPrimary: Color,
    val ambientSecondary: Color,
    val dropShadowColor: Color
)

internal val LocalLiquidGlass = staticCompositionLocalOf {
    liquidGlassPalette(DEFAULT_APP_THEME)
}

/**
 * Glass Edition A (default): Crystal Liquid Glass ("crystal").
 * Cool ice-blue translucent aura with cobalt accents and crisp >= 4.5:1 ink hierarchy.
 */
private val crystalScheme = lightColorScheme(
    primary = Color(0xFF0066DC), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9EAFF), onPrimaryContainer = Color(0xFF05244C),
    secondary = Color(0xFF3E5B7A), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE7F4), onSecondaryContainer = Color(0xFF14273D),
    tertiary = Color(0xFF47627D), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDEAF6), onTertiaryContainer = Color(0xFF15293E),
    background = Color(0xFFEEF5FC), onBackground = Color(0xFF0C1829),
    surface = Color(0xFFF9FCFF), onSurface = Color(0xFF0C1829),
    surfaceVariant = Color(0xFFE1ECF7), onSurfaceVariant = Color(0xFF425268),
    surfaceTint = Color(0xFF0066DC), outline = Color(0xFF73859C), outlineVariant = Color(0xFFD2E0EE),
    error = Color(0xFFA93530), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6), onErrorContainer = Color(0xFF5F1512),
    inverseSurface = Color(0xFF132033), inverseOnSurface = Color(0xFFF2F7FC), inversePrimary = Color(0xFF7CC0FF), scrim = Color.Black,
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFDFEAF5),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF3F8FD),
    surfaceContainer = Color(0xFFE7F0FA), surfaceContainerHigh = Color(0xFFDCE8F5), surfaceContainerHighest = Color(0xFFD1E0F0)
)

/**
 * Glass Edition C: Tahoe Satin Frost ("frost").
 * Pearl-slate frosted acrylic palette with deep slate-indigo accents and fine optical hairlines.
 */
private val frostScheme = lightColorScheme(
    primary = Color(0xFF2454C6), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FB), onPrimaryContainer = Color(0xFF0D2357),
    secondary = Color(0xFF475569), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E6F0), onSecondaryContainer = Color(0xFF182232),
    tertiary = Color(0xFF516075), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3E8F2), onTertiaryContainer = Color(0xFF1D2738),
    background = Color(0xFFECEFF4), onBackground = Color(0xFF111827),
    surface = Color(0xFFF7F9FC), onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFDFE5EE), onSurfaceVariant = Color(0xFF475467),
    surfaceTint = Color(0xFF2454C6), outline = Color(0xFF768396), outlineVariant = Color(0xFFD3DAE6),
    error = Color(0xFFA93530), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6), onErrorContainer = Color(0xFF5F1512),
    inverseSurface = Color(0xFF1E2533), inverseOnSurface = Color(0xFFF4F6FA), inversePrimary = Color(0xFF93B4FF), scrim = Color.Black,
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFDDE3EC),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF2F5F9),
    surfaceContainer = Color(0xFFE6EBF2), surfaceContainerHigh = Color(0xFFDCE2EC), surfaceContainerHighest = Color(0xFFD1D9E6)
)

/** Charcoal ("dark"): preserved dark reading stock with dark Liquid Glass chrome tokens. */
private val focusScheme = darkColorScheme(
    primary = Color(0xFF8AB1F5), onPrimary = Color(0xFF0B1220),
    primaryContainer = Color(0xFF293B54), onPrimaryContainer = Color(0xFFDBE7FF),
    secondary = Color(0xFFAAB9D6), onSecondary = Color(0xFF15202F),
    secondaryContainer = Color(0xFF2F3B4C), onSecondaryContainer = Color(0xFFDDE5F2),
    tertiary = Color(0xFFB7C3CF), onTertiary = Color(0xFF101820),
    tertiaryContainer = Color(0xFF333E49), onTertiaryContainer = Color(0xFFE2E8ED),
    background = Color(0xFF1D1E20), onBackground = Color(0xFFD5D6D3),
    surface = Color(0xFF292B2E), onSurface = Color(0xFFD5D6D3),
    surfaceVariant = Color(0xFF303337), onSurfaceVariant = Color(0xFFA2A6A8),
    surfaceTint = Color(0xFF8AB1F5), outline = Color(0xFF7A8087), outlineVariant = Color(0xFF3D4145),
    error = Color(0xFFEDAAA4), onError = Color(0xFF3F0505),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFD5D6D3), inverseOnSurface = Color(0xFF1D1E20), inversePrimary = Color(0xFF3267C8), scrim = Color.Black,
    surfaceBright = Color(0xFF3D4145), surfaceDim = Color(0xFF151618),
    surfaceContainerLowest = Color(0xFF151618), surfaceContainerLow = Color(0xFF202225),
    surfaceContainer = Color(0xFF292B2E), surfaceContainerHigh = Color(0xFF303337), surfaceContainerHighest = Color(0xFF3A3D42)
)

/** Classic White ("light"): preserved neutral white paper stock. */
private val classicScheme = lightColorScheme(
    primary = Color(0xFF3267C8), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8EFFB), onPrimaryContainer = Color(0xFF0D2A52),
    secondary = Color(0xFF4F6178), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3E9F0), onSecondaryContainer = Color(0xFF1B2A3A),
    tertiary = Color(0xFF596572), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE7EBEF), onTertiaryContainer = Color(0xFF232B33),
    background = Color(0xFFFAFAFA), onBackground = Color(0xFF282C31),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF282C31),
    surfaceVariant = Color(0xFFF0F2F4), onSurfaceVariant = Color(0xFF656A70),
    surfaceTint = Color(0xFF3267C8), outline = Color(0xFF8A9096), outlineVariant = Color(0xFFE5E7E9),
    error = Color(0xFFB3423D), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6), onErrorContainer = Color(0xFF5F1512),
    inverseSurface = Color(0xFF282C31), inverseOnSurface = Color(0xFFFAFAFA), inversePrimary = Color(0xFF8AB1F5), scrim = Color.Black,
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFEBEDEF),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF5F6F7),
    surfaceContainer = Color(0xFFF0F2F4), surfaceContainerHigh = Color(0xFFEAECEF), surfaceContainerHighest = Color(0xFFE4E7EA)
)

/** Warm Paper ("warm"): preserved warm parchment paper stock. */
private val warmScheme = lightColorScheme(
    primary = Color(0xFF3267C8), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E7EC), onPrimaryContainer = Color(0xFF0D2A52),
    secondary = Color(0xFF6B5B45), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9DFCC), onSecondaryContainer = Color(0xFF33291B),
    tertiary = Color(0xFF6B604F), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEFE7D8), onTertiaryContainer = Color(0xFF30271A),
    background = Color(0xFFF5F0E5), onBackground = Color(0xFF38352F),
    surface = Color(0xFFFFFAF1), onSurface = Color(0xFF38352F),
    surfaceVariant = Color(0xFFEEE7DA), onSurfaceVariant = Color(0xFF6E675C),
    surfaceTint = Color(0xFF3267C8), outline = Color(0xFF8B8377), outlineVariant = Color(0xFFE0D9CD),
    error = Color(0xFFB3423D), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF8E3DE), onErrorContainer = Color(0xFF5C1612),
    inverseSurface = Color(0xFF38352F), inverseOnSurface = Color(0xFFFFFAF1), inversePrimary = Color(0xFF8AB1F5), scrim = Color.Black,
    surfaceBright = Color(0xFFFFFAF1), surfaceDim = Color(0xFFE7DFD0),
    surfaceContainerLowest = Color(0xFFFFFAF1), surfaceContainerLow = Color(0xFFF8F2E6),
    surfaceContainer = Color(0xFFEEE7DA), surfaceContainerHigh = Color(0xFFE7DFD0), surfaceContainerHighest = Color(0xFFDFD6C6)
)

/** Sage ("sage"): preserved soft vegetal paper stock. */
private val sageScheme = lightColorScheme(
    primary = Color(0xFF3166C7), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5ED), onPrimaryContainer = Color(0xFF0D2A52),
    secondary = Color(0xFF526049), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E6D5), onSecondaryContainer = Color(0xFF1F271B),
    tertiary = Color(0xFF596357), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE4E9DF), onTertiaryContainer = Color(0xFF1E241B),
    background = Color(0xFFE6EDDF), onBackground = Color(0xFF303A2E),
    surface = Color(0xFFF3F7EE), onSurface = Color(0xFF303A2E),
    surfaceVariant = Color(0xFFDBE5D4), onSurfaceVariant = Color(0xFF5B6756),
    surfaceTint = Color(0xFF3166C7), outline = Color(0xFF7B8678), outlineVariant = Color(0xFFCFDAC8),
    error = Color(0xFFB3423D), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF6E0DD), onErrorContainer = Color(0xFF5B1512),
    inverseSurface = Color(0xFF303A2E), inverseOnSurface = Color(0xFFF3F7EE), inversePrimary = Color(0xFF8AB1F5), scrim = Color.Black,
    surfaceBright = Color(0xFFF9FCF5), surfaceDim = Color(0xFFDCE5D6),
    surfaceContainerLowest = Color(0xFFF9FCF5), surfaceContainerLow = Color(0xFFEDF3E7),
    surfaceContainer = Color(0xFFDBE5D4), surfaceContainerHigh = Color(0xFFD3DECB), surfaceContainerHighest = Color(0xFFCBD7C3)
)

/** Midnight OLED ("oled"): preserved true black canvas. */
private val oledScheme = darkColorScheme(
    primary = Color(0xFF8AB1F5), onPrimary = Color(0xFF0B1220),
    primaryContainer = Color(0xFF1D2B40), onPrimaryContainer = Color(0xFFDBE7FF),
    secondary = Color(0xFFAAB9D6), onSecondary = Color(0xFF0C1523),
    secondaryContainer = Color(0xFF243244), onSecondaryContainer = Color(0xFFDDE5F2),
    tertiary = Color(0xFFB7C3CF), onTertiary = Color(0xFF0C141B),
    tertiaryContainer = Color(0xFF29323B), onTertiaryContainer = Color(0xFFE2E8ED),
    background = Color(0xFF000000), onBackground = Color(0xFFD5D6D3),
    surface = Color(0xFF111214), onSurface = Color(0xFFD5D6D3),
    surfaceVariant = Color(0xFF1B1C1E), onSurfaceVariant = Color(0xFFA2A6A8),
    surfaceTint = Color(0xFF8AB1F5), outline = Color(0xFF70767C), outlineVariant = Color(0xFF2C2E30),
    error = Color(0xFFEDAAA4), onError = Color(0xFF3F0505),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFD5D6D3), inverseOnSurface = Color(0xFF1D1E20), inversePrimary = Color(0xFF3267C8), scrim = Color.Black,
    surfaceBright = Color(0xFF2A2D31), surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF0A0B0C),
    surfaceContainer = Color(0xFF16181A), surfaceContainerHigh = Color(0xFF1E2022), surfaceContainerHighest = Color(0xFF26292C)
)

internal fun peekturnColorScheme(theme: String = DEFAULT_APP_THEME): ColorScheme = when (theme) {
    "crystal" -> crystalScheme
    "frost" -> frostScheme
    "light" -> classicScheme
    "dark" -> focusScheme
    "warm" -> warmScheme
    "oled" -> oledScheme
    "sage" -> sageScheme
    else -> crystalScheme
}

internal fun liquidGlassPalette(theme: String = DEFAULT_APP_THEME): LiquidGlassPalette = when (theme) {
    "dark" -> LiquidGlassPalette(
        glassFill = Color(0xFF262A32).copy(alpha = 0.72f),
        glassFillStrong = Color(0xFF22262E).copy(alpha = 0.88f),
        glassFillSubtle = Color(0xFFFFFFFF).copy(alpha = 0.07f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.28f),
        specularBottomRim = Color(0xFFFFFFFF).copy(alpha = 0.08f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.12f),
        sheenEnd = Color(0xFFFFFFFF).copy(alpha = 0.02f),
        ambientPrimary = Color(0xFF38bdf8).copy(alpha = 0.14f),
        ambientSecondary = Color(0xFF6366f1).copy(alpha = 0.12f),
        dropShadowColor = Color.Black.copy(alpha = 0.36f)
    )
    "oled" -> LiquidGlassPalette(
        glassFill = Color(0xFF151820).copy(alpha = 0.76f),
        glassFillStrong = Color(0xFF12151C).copy(alpha = 0.90f),
        glassFillSubtle = Color(0xFFFFFFFF).copy(alpha = 0.06f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.24f),
        specularBottomRim = Color(0xFFFFFFFF).copy(alpha = 0.07f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.10f),
        sheenEnd = Color(0xFFFFFFFF).copy(alpha = 0.02f),
        ambientPrimary = Color(0xFF38bdf8).copy(alpha = 0.10f),
        ambientSecondary = Color(0xFF818cf8).copy(alpha = 0.08f),
        dropShadowColor = Color.Black.copy(alpha = 0.50f)
    )
    "warm" -> LiquidGlassPalette(
        glassFill = Color(0xFFFFFAF1).copy(alpha = 0.72f),
        glassFillStrong = Color(0xFFFFFAF2).copy(alpha = 0.90f),
        glassFillSubtle = Color(0xFFEDE3D1).copy(alpha = 0.55f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.88f),
        specularBottomRim = Color(0xFFD6C8B4).copy(alpha = 0.45f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.48f),
        sheenEnd = Color(0xFFFFF8EC).copy(alpha = 0.12f),
        ambientPrimary = Color(0xFFF59E0B).copy(alpha = 0.13f),
        ambientSecondary = Color(0xFFEA580C).copy(alpha = 0.08f),
        dropShadowColor = Color(0xFF3A2814).copy(alpha = 0.09f)
    )
    "sage" -> LiquidGlassPalette(
        glassFill = Color(0xFFF5FAF0).copy(alpha = 0.72f),
        glassFillStrong = Color(0xFFF6FAF2).copy(alpha = 0.90f),
        glassFillSubtle = Color(0xFFD8E4D0).copy(alpha = 0.52f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.86f),
        specularBottomRim = Color(0xFFBDCBB5).copy(alpha = 0.45f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.46f),
        sheenEnd = Color(0xFFF3F8EE).copy(alpha = 0.12f),
        ambientPrimary = Color(0xFF34D399).copy(alpha = 0.13f),
        ambientSecondary = Color(0xFF38BDF8).copy(alpha = 0.09f),
        dropShadowColor = Color(0xFF1D2E1B).copy(alpha = 0.09f)
    )
    "frost" -> LiquidGlassPalette(
        glassFill = Color(0xFFFFFFFF).copy(alpha = 0.76f),
        glassFillStrong = Color(0xFFFAFCFF).copy(alpha = 0.92f),
        glassFillSubtle = Color(0xFFE2E8F0).copy(alpha = 0.56f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.94f),
        specularBottomRim = Color(0xFFCBD5E1).copy(alpha = 0.52f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.55f),
        sheenEnd = Color(0xFFF1F5F9).copy(alpha = 0.14f),
        ambientPrimary = Color(0xFF60A5FA).copy(alpha = 0.14f),
        ambientSecondary = Color(0xFF94A3B8).copy(alpha = 0.14f),
        dropShadowColor = Color(0xFF0F172A).copy(alpha = 0.08f)
    )
    "light" -> LiquidGlassPalette(
        glassFill = Color(0xFFFFFFFF).copy(alpha = 0.78f),
        glassFillStrong = Color(0xFFFFFFFF).copy(alpha = 0.92f),
        glassFillSubtle = Color(0xFFF1F4F8).copy(alpha = 0.65f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.92f),
        specularBottomRim = Color(0xFFD8DEE6).copy(alpha = 0.50f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.50f),
        sheenEnd = Color(0xFFFFFFFF).copy(alpha = 0.12f),
        ambientPrimary = Color(0xFF60A5FA).copy(alpha = 0.12f),
        ambientSecondary = Color(0xFFA5B4FC).copy(alpha = 0.10f),
        dropShadowColor = Color(0xFF0F172A).copy(alpha = 0.08f)
    )
    else -> LiquidGlassPalette(
        glassFill = Color(0xFFFFFFFF).copy(alpha = 0.64f),
        glassFillStrong = Color(0xFFF8FCFF).copy(alpha = 0.88f),
        glassFillSubtle = Color(0xFFDCEBFA).copy(alpha = 0.48f),
        specularTopRim = Color(0xFFFFFFFF).copy(alpha = 0.94f),
        specularBottomRim = Color(0xFFBAE6FD).copy(alpha = 0.48f),
        sheenStart = Color(0xFFFFFFFF).copy(alpha = 0.54f),
        sheenEnd = Color(0xFFE0F2FE).copy(alpha = 0.14f),
        ambientPrimary = Color(0xFF38BDF8).copy(alpha = 0.24f),
        ambientSecondary = Color(0xFF818CF8).copy(alpha = 0.18f),
        dropShadowColor = Color(0xFF0E2652).copy(alpha = 0.10f)
    )
}

/** Themes whose canvas is dark; system bar icons and reader chrome invert against these. */
internal fun isDarkTheme(theme: String) = theme == "dark" || theme == "oled"

private val focusTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 0.12.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
)

/** Liquid Glass squircle corner scale: smooth concentric radii for cards, capsules and inset sheets. */
private val peekturnShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PeekturnTheme(theme: String = DEFAULT_APP_THEME, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLiquidGlass provides liquidGlassPalette(theme)) {
        MaterialTheme(
            colorScheme = peekturnColorScheme(theme),
            typography = focusTypography,
            shapes = peekturnShapes,
            content = content
        )
    }
}
