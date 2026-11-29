package com.iptvplayer.shared.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.iptvplayer.shared.resources.*
import org.jetbrains.compose.resources.StringResource

// Accent colours, gradients and the colour scheme of StreamWatch, shared by Android and iOS.
// Moved unchanged from the Android app (AccentChoice from MainActivity.kt, AccentGradients.kt).

/** "#RRGGBB" of a colour (for the phone page). */
fun hexColor(color: Color): String = "#" + (color.toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** Accent colours, saved by name (new colours may be added in any order). */
enum class AccentChoice(val label: StringResource, val color: Color) {
    RED(Res.string.accent_red, Color(0xFFE50914)),
    WINE(Res.string.accent_wine, Color(0xFFB0123A)),
    CORAL(Res.string.accent_coral, Color(0xFFFF5A4E)),
    PINK(Res.string.accent_pink, Color(0xFFFF4D8D)),
    MAGENTA(Res.string.accent_magenta, Color(0xFFD63AF9)),
    PURPLE(Res.string.accent_purple, Color(0xFF9B59D0)),
    VIOLET(Res.string.accent_violet, Color(0xFF7C4DFF)),
    INDIGO(Res.string.accent_indigo, Color(0xFF5C6BC0)),
    BLUE(Res.string.accent_blue, Color(0xFF1689D4)),
    SKY(Res.string.accent_sky, Color(0xFF29B6F6)),
    CYAN(Res.string.accent_cyan, Color(0xFF00BCD4)),
    TEAL(Res.string.accent_teal, Color(0xFF14A89A)),
    GREEN(Res.string.accent_green, Color(0xFF2EAD68)),
    LIME(Res.string.accent_lime, Color(0xFF8BC34A)),
    YELLOW(Res.string.accent_yellow, Color(0xFFF5C518)),
    AMBER(Res.string.accent_amber, Color(0xFFFFB300)),
    ORANGE(Res.string.accent_orange, Color(0xFFFF8A24)),
    BRONZE(Res.string.accent_bronze, Color(0xFFC8783C)),
    BROWN(Res.string.accent_brown, Color(0xFF8D6E63)),
    GREY(Res.string.accent_grey, Color(0xFF90A4AE)),
    // Added in 1.0.93, below the first 20 so the palette keeps its width.
    CRIMSON(Res.string.accent_crimson, Color(0xFFC62828)),
    RASPBERRY(Res.string.accent_raspberry, Color(0xFFD81B60)),
    SALMON(Res.string.accent_salmon, Color(0xFFFF8A80)),
    ROSE(Res.string.accent_rose, Color(0xFFF48FB1)),
    ORCHID(Res.string.accent_orchid, Color(0xFFBA68C8)),
    LAVENDER(Res.string.accent_lavender, Color(0xFFB39DDB)),
    NAVY(Res.string.accent_navy, Color(0xFF3949AB)),
    ROYAL(Res.string.accent_royal, Color(0xFF2962FF)),
    ICE(Res.string.accent_ice, Color(0xFF81D4FA)),
    TURQUOISE(Res.string.accent_turquoise, Color(0xFF1DE9B6)),
    PETROL(Res.string.accent_petrol, Color(0xFF00796B)),
    MINT(Res.string.accent_mint, Color(0xFF69F0AE)),
    EMERALD(Res.string.accent_emerald, Color(0xFF00C853)),
    OLIVE(Res.string.accent_olive, Color(0xFF9E9D24)),
    CHARTREUSE(Res.string.accent_chartreuse, Color(0xFFC6FF00)),
    LEMON(Res.string.accent_lemon, Color(0xFFFFEB3B)),
    GOLD(Res.string.accent_gold, Color(0xFFD4A017)),
    APRICOT(Res.string.accent_apricot, Color(0xFFFFAB76)),
    RUST(Res.string.accent_rust, Color(0xFFD84315)),
    SAND(Res.string.accent_sand, Color(0xFFBCAAA4));

    /** Darker shade for filled areas such as the selected row. */
    val container: Color get() = lerp(color, Color.Black, 0.35f)
    /** Text colour on the accent: black on light colours, white otherwise. */
    val onColor: Color get() = if (color.luminance() > 0.45f) Color(0xFF111111) else Color.White
    /** "#RRGGBB" for the phone page. */
    val hex: String get() = hexColor(color)
}

fun playerColors(accent: AccentChoice) = playerColors(accent.color, accent.onColor, accent.container)

fun playerColors(color: Color, onColor: Color, container: Color) = darkColorScheme(
    primary = color,
    onPrimary = onColor,
    primaryContainer = container,
    onPrimaryContainer = Color(0xFFFFDADB),
    secondary = Color(0xFFF5C451),
    onSecondary = Color(0xFF241900),
    secondaryContainer = Color(0xFF302818),
    onSecondaryContainer = Color(0xFFFFEFC4),
    tertiary = color,
    surface = Color(0xFF080808),
    surfaceContainerLowest = Color(0xFF050505),
    surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1E1E1E),
    surfaceContainerHighest = Color(0xFF292929),
    onSurface = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFFB3B3B3),
    outline = Color(0xFF646464),
    outlineVariant = Color(0xFF383838),
    tertiaryContainer = container,
    onTertiaryContainer = Color(0xFFFFFFFF)
)

/**
 * Accent colours with a colour gradient (second palette). Surfaces in the accent colour (focus
 * frames, selection bars, switches) show the gradient; text and thin lines use its middle colour.
 */
enum class AccentGradient(val label: StringResource, val start: Color, val end: Color, private val middle: Color? = null) {
    SUNSET(Res.string.gradient_sunset, Color(0xFFFF512F), Color(0xFFDD2476)),
    FIRE(Res.string.gradient_fire, Color(0xFFF12711), Color(0xFFF5AF19)),
    EMBER(Res.string.gradient_ember, Color(0xFFE52D27), Color(0xFFB31217)),
    PEACH(Res.string.gradient_peach, Color(0xFFFF5F6D), Color(0xFFFFC371)),
    CHERRY(Res.string.gradient_cherry, Color(0xFFEB3349), Color(0xFFF45C43)),
    CANDY(Res.string.gradient_candy, Color(0xFFFC67FA), Color(0xFFF4C4F3)),
    MAGENTA_DREAM(Res.string.gradient_magenta_dream, Color(0xFFEC008C), Color(0xFFFC6767)),
    NEON_PINK(Res.string.gradient_neon_pink, Color(0xFFFF0080), Color(0xFF7928CA)),
    BERRY(Res.string.gradient_berry, Color(0xFF8E2DE2), Color(0xFF4A00E0)),
    PURPLE_RAIN(Res.string.gradient_purple_rain, Color(0xFF7F00FF), Color(0xFFE100FF)),
    LILAC(Res.string.gradient_lilac, Color(0xFFA18CD1), Color(0xFFFBC2EB)),
    LAVENDER_GLOW(Res.string.gradient_lavender_glow, Color(0xFF9D50BB), Color(0xFF6E48AA)),
    COSMOS(Res.string.gradient_cosmos, Color(0xFF654EA3), Color(0xFFEAAFC8)),
    ROYAL_NIGHT(Res.string.gradient_royal_night, Color(0xFF4776E6), Color(0xFF8E54E9)),
    INDIGO_WAVE(Res.string.gradient_indigo_wave, Color(0xFF5B3AA8), Color(0xFFD76D77)),
    OCEAN(Res.string.gradient_ocean, Color(0xFF2193B0), Color(0xFF6DD5ED)),
    DEEP_SEA(Res.string.gradient_deep_sea, Color(0xFF2A3BAF), Color(0xFF26D0CE)),
    SKYLINE(Res.string.gradient_skyline, Color(0xFF1488CC), Color(0xFF2B32B2)),
    GLACIER(Res.string.gradient_glacier, Color(0xFF74EBD5), Color(0xFFACB6E5)),
    LAGOON(Res.string.gradient_lagoon, Color(0xFF1C7AA8), Color(0xFF80D0C7)),
    TURQUOISE_WAVE(Res.string.gradient_turquoise_wave, Color(0xFF00C9FF), Color(0xFF92FE9D)),
    MINT_FRESH(Res.string.gradient_mint_fresh, Color(0xFF00B09B), Color(0xFF96C93D)),
    EMERALD_GLOW(Res.string.gradient_emerald_glow, Color(0xFF11998E), Color(0xFF38EF7D)),
    FOREST(Res.string.gradient_forest, Color(0xFF1F6B7E), Color(0xFF71B280)),
    LIME_PUNCH(Res.string.gradient_lime_punch, Color(0xFFA8E063), Color(0xFF56AB2F)),
    SPRING(Res.string.gradient_spring, Color(0xFF43E97B), Color(0xFF38F9D7)),
    MEADOW(Res.string.gradient_meadow, Color(0xFF76B852), Color(0xFF8DC26F)),
    SUMMER(Res.string.gradient_summer, Color(0xFFF7971E), Color(0xFFFFD200)),
    SUNSHINE(Res.string.gradient_sunshine, Color(0xFFFDC830), Color(0xFFF37335)),
    LEMONGRASS(Res.string.gradient_lemongrass, Color(0xFFFFE000), Color(0xFF799F0C)),
    GOLD_RUSH(Res.string.gradient_gold_rush, Color(0xFFFFB75E), Color(0xFFED8F03)),
    CITRUS(Res.string.gradient_citrus, Color(0xFFF09819), Color(0xFFEDDE5D)),
    AUTUMN(Res.string.gradient_autumn, Color(0xFFD38312), Color(0xFFA83279)),
    COPPER(Res.string.gradient_copper, Color(0xFFB79891), Color(0xFF94716B)),
    MOCHA(Res.string.gradient_mocha, Color(0xFFA77044), Color(0xFF7A4B2A)),
    STEEL(Res.string.gradient_steel, Color(0xFF8E9EAB), Color(0xFF5D6D7E)),
    SILVER_MOON(Res.string.gradient_silver_moon, Color(0xFFBDC3C7), Color(0xFF4A6278)),
    AURORA(Res.string.gradient_aurora, Color(0xFF43C6AC), Color(0xFFF8FFAE)),
    DAWN(Res.string.gradient_dawn, Color(0xFFFF9A9E), Color(0xFFFAD0C4)),
    CARIBBEAN(Res.string.gradient_caribbean, Color(0xFF1CB5E0), Color(0xFF0B8793)),

    // Three-colour gradients. The first is the one of the iOS app and the app icon (marked with an apple).
    BETA_IOS(Res.string.gradient_beta_ios, Color(0xFF3B82F6), Color(0xFFFF4D8D), Color(0xFFA855F7)),
    SUNSET_BOULEVARD(Res.string.gradient_sunset_boulevard, Color(0xFFFF512F), Color(0xFFFFD200), Color(0xFFF09819)),
    TROPICAL(Res.string.gradient_tropical, Color(0xFF00C9FF), Color(0xFF92FE9D), Color(0xFF00E0B0)),
    COTTON_CANDY(Res.string.gradient_cotton_candy, Color(0xFFFF9A9E), Color(0xFFA18CD1), Color(0xFFFAD0C4)),
    ELECTRIC_VIOLET(Res.string.gradient_electric_violet, Color(0xFF4776E6), Color(0xFFE100FF), Color(0xFF8E54E9)),
    FLAMINGO(Res.string.gradient_flamingo, Color(0xFFF857A6), Color(0xFFFFB199), Color(0xFFFF5858)),
    OCEAN_BREEZE(Res.string.gradient_ocean_breeze, Color(0xFF2193B0), Color(0xFFB2FEFA), Color(0xFF6DD5ED)),
    FIRESTORM(Res.string.gradient_firestorm, Color(0xFFF12711), Color(0xFFFFE259), Color(0xFFF5AF19)),
    NEON_NIGHT(Res.string.gradient_neon_night, Color(0xFFFF0080), Color(0xFF2AFADF), Color(0xFF7928CA)),
    PEACOCK(Res.string.gradient_peacock, Color(0xFF12C2E9), Color(0xFFF64F59), Color(0xFFC471ED)),
    RAINBOW_SHERBET(Res.string.gradient_rainbow_sherbet, Color(0xFFFF6B6B), Color(0xFF6BCB77), Color(0xFFFFD93D)),
    BERRY_SMOOTHIE(Res.string.gradient_berry_smoothie, Color(0xFF8E2DE2), Color(0xFFFF6F91), Color(0xFFC33764)),
    NORTHERN_LIGHTS(Res.string.gradient_northern_lights, Color(0xFF00F260), Color(0xFF9D50BB), Color(0xFF0575E6)),
    CANDY_SHOP(Res.string.gradient_candy_shop, Color(0xFFFC67FA), Color(0xFF72EDF2), Color(0xFFF4C4F3)),
    LAVA(Res.string.gradient_lava, Color(0xFFE52D27), Color(0xFFFFB347), Color(0xFFFF6A00)),
    LAGOON_GLOW(Res.string.gradient_lagoon_glow, Color(0xFF1CB5E0), Color(0xFF1E9600), Color(0xFF00C6A7)),
    TWILIGHT(Res.string.gradient_twilight, Color(0xFF3A1C71), Color(0xFFFFAF7B), Color(0xFFD76D77)),
    MANGO_TANGO(Res.string.gradient_mango_tango, Color(0xFFFFE259), Color(0xFFF857A6), Color(0xFFFFA751)),
    MERMAID(Res.string.gradient_mermaid, Color(0xFF4FACFE), Color(0xFF43E97B), Color(0xFF00F2FE)),
    PLUM_WINE(Res.string.gradient_plum_wine, Color(0xFF642B73), Color(0xFFF7797D), Color(0xFFC6426E)),
    CITRUS_BURST(Res.string.gradient_citrus_burst, Color(0xFFF7971E), Color(0xFFA8E063), Color(0xFFFFD200)),
    DEEP_SPACE(Res.string.gradient_deep_space, Color(0xFF4568DC), Color(0xFFF8B500), Color(0xFFB06AB3)),
    ROSE_GOLD(Res.string.gradient_rose_gold, Color(0xFFED4264), Color(0xFFB79891), Color(0xFFFFEDBC)),
    CYBERPUNK(Res.string.gradient_cyberpunk, Color(0xFFF72585), Color(0xFF4CC9F0), Color(0xFF7209B7)),
    SPRING_MEADOW(Res.string.gradient_spring_meadow, Color(0xFF76B852), Color(0xFFFFE259), Color(0xFF8DC26F)),
    CORAL_REEF(Res.string.gradient_coral_reef, Color(0xFFFF7E5F), Color(0xFF86E3CE), Color(0xFFFEB47B)),
    ROYAL_VELVET(Res.string.gradient_royal_velvet, Color(0xFF5F2C82), Color(0xFFA8E6CF), Color(0xFF49A09D)),
    GLACIER_LAKE(Res.string.gradient_glacier_lake, Color(0xFF74EBD5), Color(0xFFACB6E5), Color(0xFF9FACE6)),
    DRAGON_FRUIT(Res.string.gradient_dragon_fruit, Color(0xFFFF0844), Color(0xFFC471F5), Color(0xFFFFB199)),
    EMERALD_CITY(Res.string.gradient_emerald_city, Color(0xFF11998E), Color(0xFFB4EC51), Color(0xFF38EF7D)),
    HIBISCUS(Res.string.gradient_hibiscus, Color(0xFFEB3349), Color(0xFFFF8C94), Color(0xFFF45C43)),
    BLUEBERRY(Res.string.gradient_blueberry, Color(0xFF2B5876), Color(0xFF8E54E9), Color(0xFF4E4376)),
    SAKURA(Res.string.gradient_sakura, Color(0xFFFBC2EB), Color(0xFFFFD1FF), Color(0xFFA6C1EE)),
    VOLCANO(Res.string.gradient_volcano, Color(0xFF870000), Color(0xFFFF8008), Color(0xFFE52D27)),
    SEA_GLASS(Res.string.gradient_sea_glass, Color(0xFF43CEA2), Color(0xFF7F7FD5), Color(0xFF185A9D)),
    GOLDEN_HOUR(Res.string.gradient_golden_hour, Color(0xFFF2994A), Color(0xFFFF6B6B), Color(0xFFF2C94C)),
    ULTRAVIOLET(Res.string.gradient_ultraviolet, Color(0xFF654EA3), Color(0xFF9733EE), Color(0xFFDA22FF)),
    FIESTA(Res.string.gradient_fiesta, Color(0xFFFF416C), Color(0xFFFFC837), Color(0xFFFF4B2B)),
    DISCO(Res.string.gradient_disco, Color(0xFF6A82FB), Color(0xFFFDBB2D), Color(0xFFFC5C7D)),
    NEON_LIME(Res.string.gradient_neon_lime, Color(0xFF00F5A0), Color(0xFFA8FF78), Color(0xFF00D9F5));


    /** Middle colour: text, thin lines and everything that cannot show a gradient. */
    /** Three colours (start, middle, end) instead of two. */
    val threeColours: Boolean get() = middle != null
    /** All colours of the gradient (two or three), for platforms that draw it themselves. */
    val colors: List<Color> get() = listOfNotNull(start, middle, end)
    val color: Color get() = middle ?: lerp(start, end, 0.5f)
    val brush: Brush get() = Brush.linearGradient(listOfNotNull(start, middle, end))
    val onColor: Color get() = if (color.luminance() > 0.45f) Color(0xFF111111) else Color.White
    val container: Color get() = lerp(color, Color.Black, 0.35f)
    val hex: String get() = hexColor(color)

    companion object {
        /** Saved per account next to the plain colour; a gradient wins when one is set. */
        fun key(kids: Boolean) = if (kids) "accent_gradient_kids" else "accent_gradient"
        fun parse(name: String?) = entries.firstOrNull { it.name == name }
    }
}

/** The gradient of the chosen accent, or null for a plain colour. */
val LocalAccentGradient = staticCompositionLocalOf<AccentGradient?> { null }

/** Brush for surfaces in the accent colour: the gradient if one is chosen, otherwise the colour. */
@Composable
fun accentBrush(): Brush = LocalAccentGradient.current?.brush ?: SolidColor(MaterialTheme.colorScheme.primary)

/** Colour scheme for a gradient accent (built on its middle colour). */
fun playerColors(gradient: AccentGradient) =
    playerColors(gradient.color, gradient.onColor, gradient.container)
