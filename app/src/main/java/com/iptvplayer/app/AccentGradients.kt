package com.iptvplayer.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * Accent colours with a colour gradient (second palette). Surfaces in the accent colour (focus
 * frames, selection bars, switches) show the gradient; text and thin lines use its middle colour.
 */
internal enum class AccentGradient(val label: Int, val start: Color, val end: Color, private val middle: Color? = null) {
    SUNSET(R.string.gradient_sunset, Color(0xFFFF512F), Color(0xFFDD2476)),
    FIRE(R.string.gradient_fire, Color(0xFFF12711), Color(0xFFF5AF19)),
    EMBER(R.string.gradient_ember, Color(0xFFE52D27), Color(0xFFB31217)),
    PEACH(R.string.gradient_peach, Color(0xFFFF5F6D), Color(0xFFFFC371)),
    CHERRY(R.string.gradient_cherry, Color(0xFFEB3349), Color(0xFFF45C43)),
    CANDY(R.string.gradient_candy, Color(0xFFFC67FA), Color(0xFFF4C4F3)),
    MAGENTA_DREAM(R.string.gradient_magenta_dream, Color(0xFFEC008C), Color(0xFFFC6767)),
    NEON_PINK(R.string.gradient_neon_pink, Color(0xFFFF0080), Color(0xFF7928CA)),
    BERRY(R.string.gradient_berry, Color(0xFF8E2DE2), Color(0xFF4A00E0)),
    PURPLE_RAIN(R.string.gradient_purple_rain, Color(0xFF7F00FF), Color(0xFFE100FF)),
    LILAC(R.string.gradient_lilac, Color(0xFFA18CD1), Color(0xFFFBC2EB)),
    LAVENDER_GLOW(R.string.gradient_lavender_glow, Color(0xFF9D50BB), Color(0xFF6E48AA)),
    COSMOS(R.string.gradient_cosmos, Color(0xFF654EA3), Color(0xFFEAAFC8)),
    ROYAL_NIGHT(R.string.gradient_royal_night, Color(0xFF4776E6), Color(0xFF8E54E9)),
    INDIGO_WAVE(R.string.gradient_indigo_wave, Color(0xFF5B3AA8), Color(0xFFD76D77)),
    OCEAN(R.string.gradient_ocean, Color(0xFF2193B0), Color(0xFF6DD5ED)),
    DEEP_SEA(R.string.gradient_deep_sea, Color(0xFF2A3BAF), Color(0xFF26D0CE)),
    SKYLINE(R.string.gradient_skyline, Color(0xFF1488CC), Color(0xFF2B32B2)),
    GLACIER(R.string.gradient_glacier, Color(0xFF74EBD5), Color(0xFFACB6E5)),
    LAGOON(R.string.gradient_lagoon, Color(0xFF1C7AA8), Color(0xFF80D0C7)),
    TURQUOISE_WAVE(R.string.gradient_turquoise_wave, Color(0xFF00C9FF), Color(0xFF92FE9D)),
    MINT_FRESH(R.string.gradient_mint_fresh, Color(0xFF00B09B), Color(0xFF96C93D)),
    EMERALD_GLOW(R.string.gradient_emerald_glow, Color(0xFF11998E), Color(0xFF38EF7D)),
    FOREST(R.string.gradient_forest, Color(0xFF1F6B7E), Color(0xFF71B280)),
    LIME_PUNCH(R.string.gradient_lime_punch, Color(0xFFA8E063), Color(0xFF56AB2F)),
    SPRING(R.string.gradient_spring, Color(0xFF43E97B), Color(0xFF38F9D7)),
    MEADOW(R.string.gradient_meadow, Color(0xFF76B852), Color(0xFF8DC26F)),
    SUMMER(R.string.gradient_summer, Color(0xFFF7971E), Color(0xFFFFD200)),
    SUNSHINE(R.string.gradient_sunshine, Color(0xFFFDC830), Color(0xFFF37335)),
    LEMONGRASS(R.string.gradient_lemongrass, Color(0xFFFFE000), Color(0xFF799F0C)),
    GOLD_RUSH(R.string.gradient_gold_rush, Color(0xFFFFB75E), Color(0xFFED8F03)),
    CITRUS(R.string.gradient_citrus, Color(0xFFF09819), Color(0xFFEDDE5D)),
    AUTUMN(R.string.gradient_autumn, Color(0xFFD38312), Color(0xFFA83279)),
    COPPER(R.string.gradient_copper, Color(0xFFB79891), Color(0xFF94716B)),
    MOCHA(R.string.gradient_mocha, Color(0xFFA77044), Color(0xFF7A4B2A)),
    STEEL(R.string.gradient_steel, Color(0xFF8E9EAB), Color(0xFF5D6D7E)),
    SILVER_MOON(R.string.gradient_silver_moon, Color(0xFFBDC3C7), Color(0xFF4A6278)),
    AURORA(R.string.gradient_aurora, Color(0xFF43C6AC), Color(0xFFF8FFAE)),
    DAWN(R.string.gradient_dawn, Color(0xFFFF9A9E), Color(0xFFFAD0C4)),
    CARIBBEAN(R.string.gradient_caribbean, Color(0xFF1CB5E0), Color(0xFF0B8793)),

    // Three-colour gradients. The first is the one of the iOS app and the app icon (marked with an apple).
    BETA_IOS(R.string.gradient_beta_ios, Color(0xFF3B82F6), Color(0xFFFF4D8D), Color(0xFFA855F7)),
    SUNSET_BOULEVARD(R.string.gradient_sunset_boulevard, Color(0xFFFF512F), Color(0xFFFFD200), Color(0xFFF09819)),
    TROPICAL(R.string.gradient_tropical, Color(0xFF00C9FF), Color(0xFF92FE9D), Color(0xFF00E0B0)),
    COTTON_CANDY(R.string.gradient_cotton_candy, Color(0xFFFF9A9E), Color(0xFFA18CD1), Color(0xFFFAD0C4)),
    ELECTRIC_VIOLET(R.string.gradient_electric_violet, Color(0xFF4776E6), Color(0xFFE100FF), Color(0xFF8E54E9)),
    FLAMINGO(R.string.gradient_flamingo, Color(0xFFF857A6), Color(0xFFFFB199), Color(0xFFFF5858)),
    OCEAN_BREEZE(R.string.gradient_ocean_breeze, Color(0xFF2193B0), Color(0xFFB2FEFA), Color(0xFF6DD5ED)),
    FIRESTORM(R.string.gradient_firestorm, Color(0xFFF12711), Color(0xFFFFE259), Color(0xFFF5AF19)),
    NEON_NIGHT(R.string.gradient_neon_night, Color(0xFFFF0080), Color(0xFF2AFADF), Color(0xFF7928CA)),
    PEACOCK(R.string.gradient_peacock, Color(0xFF12C2E9), Color(0xFFF64F59), Color(0xFFC471ED)),
    RAINBOW_SHERBET(R.string.gradient_rainbow_sherbet, Color(0xFFFF6B6B), Color(0xFF6BCB77), Color(0xFFFFD93D)),
    BERRY_SMOOTHIE(R.string.gradient_berry_smoothie, Color(0xFF8E2DE2), Color(0xFFFF6F91), Color(0xFFC33764)),
    NORTHERN_LIGHTS(R.string.gradient_northern_lights, Color(0xFF00F260), Color(0xFF9D50BB), Color(0xFF0575E6)),
    CANDY_SHOP(R.string.gradient_candy_shop, Color(0xFFFC67FA), Color(0xFF72EDF2), Color(0xFFF4C4F3)),
    LAVA(R.string.gradient_lava, Color(0xFFE52D27), Color(0xFFFFB347), Color(0xFFFF6A00)),
    LAGOON_GLOW(R.string.gradient_lagoon_glow, Color(0xFF1CB5E0), Color(0xFF1E9600), Color(0xFF00C6A7)),
    TWILIGHT(R.string.gradient_twilight, Color(0xFF3A1C71), Color(0xFFFFAF7B), Color(0xFFD76D77)),
    MANGO_TANGO(R.string.gradient_mango_tango, Color(0xFFFFE259), Color(0xFFF857A6), Color(0xFFFFA751)),
    MERMAID(R.string.gradient_mermaid, Color(0xFF4FACFE), Color(0xFF43E97B), Color(0xFF00F2FE)),
    PLUM_WINE(R.string.gradient_plum_wine, Color(0xFF642B73), Color(0xFFF7797D), Color(0xFFC6426E)),
    CITRUS_BURST(R.string.gradient_citrus_burst, Color(0xFFF7971E), Color(0xFFA8E063), Color(0xFFFFD200)),
    DEEP_SPACE(R.string.gradient_deep_space, Color(0xFF4568DC), Color(0xFFF8B500), Color(0xFFB06AB3)),
    ROSE_GOLD(R.string.gradient_rose_gold, Color(0xFFED4264), Color(0xFFB79891), Color(0xFFFFEDBC)),
    CYBERPUNK(R.string.gradient_cyberpunk, Color(0xFFF72585), Color(0xFF4CC9F0), Color(0xFF7209B7)),
    SPRING_MEADOW(R.string.gradient_spring_meadow, Color(0xFF76B852), Color(0xFFFFE259), Color(0xFF8DC26F)),
    CORAL_REEF(R.string.gradient_coral_reef, Color(0xFFFF7E5F), Color(0xFF86E3CE), Color(0xFFFEB47B)),
    ROYAL_VELVET(R.string.gradient_royal_velvet, Color(0xFF5F2C82), Color(0xFFA8E6CF), Color(0xFF49A09D)),
    GLACIER_LAKE(R.string.gradient_glacier_lake, Color(0xFF74EBD5), Color(0xFFACB6E5), Color(0xFF9FACE6)),
    DRAGON_FRUIT(R.string.gradient_dragon_fruit, Color(0xFFFF0844), Color(0xFFC471F5), Color(0xFFFFB199)),
    EMERALD_CITY(R.string.gradient_emerald_city, Color(0xFF11998E), Color(0xFFB4EC51), Color(0xFF38EF7D)),
    HIBISCUS(R.string.gradient_hibiscus, Color(0xFFEB3349), Color(0xFFFF8C94), Color(0xFFF45C43)),
    BLUEBERRY(R.string.gradient_blueberry, Color(0xFF2B5876), Color(0xFF8E54E9), Color(0xFF4E4376)),
    SAKURA(R.string.gradient_sakura, Color(0xFFFBC2EB), Color(0xFFFFD1FF), Color(0xFFA6C1EE)),
    VOLCANO(R.string.gradient_volcano, Color(0xFF870000), Color(0xFFFF8008), Color(0xFFE52D27)),
    SEA_GLASS(R.string.gradient_sea_glass, Color(0xFF43CEA2), Color(0xFF7F7FD5), Color(0xFF185A9D)),
    GOLDEN_HOUR(R.string.gradient_golden_hour, Color(0xFFF2994A), Color(0xFFFF6B6B), Color(0xFFF2C94C)),
    ULTRAVIOLET(R.string.gradient_ultraviolet, Color(0xFF654EA3), Color(0xFF9733EE), Color(0xFFDA22FF)),
    FIESTA(R.string.gradient_fiesta, Color(0xFFFF416C), Color(0xFFFFC837), Color(0xFFFF4B2B)),
    DISCO(R.string.gradient_disco, Color(0xFF6A82FB), Color(0xFFFDBB2D), Color(0xFFFC5C7D)),
    NEON_LIME(R.string.gradient_neon_lime, Color(0xFF00F5A0), Color(0xFFA8FF78), Color(0xFF00D9F5));


    /** Middle colour: text, thin lines and everything that cannot show a gradient. */
    /** Three colours (start, middle, end) instead of two. */
    val threeColours: Boolean get() = middle != null
    val color: Color get() = middle ?: lerp(start, end, 0.5f)
    val brush: Brush get() = Brush.linearGradient(listOfNotNull(start, middle, end))
    val onColor: Color get() = if (color.luminance() > 0.45f) Color(0xFF111111) else Color.White
    val container: Color get() = lerp(color, Color.Black, 0.35f)
    val hex: String get() = "#%06X".format(color.toArgb() and 0xFFFFFF)

    companion object {
        /** Saved per account next to the plain colour; a gradient wins when one is set. */
        fun key(kids: Boolean) = if (kids) "accent_gradient_kids" else "accent_gradient"
        fun parse(name: String?) = entries.firstOrNull { it.name == name }

        /** The saved gradient; without any colour chosen yet the "Beta iOS" gradient is the default. */
        fun saved(preferences: android.content.SharedPreferences?, kids: Boolean): AccentGradient? {
            val name = preferences?.getString(key(kids), null)
            if (name == null && preferences?.contains(UserProfiles.accentKey(kids)) != true) return BETA_IOS
            return parse(name)
        }
    }
}

/** The gradient of the chosen accent, or null for a plain colour. */
internal val LocalAccentGradient = staticCompositionLocalOf<AccentGradient?> { null }

/** Brush for surfaces in the accent colour: the gradient if one is chosen, otherwise the colour. */
@Composable
internal fun accentBrush(): Brush = LocalAccentGradient.current?.brush ?: SolidColor(MaterialTheme.colorScheme.primary)

/** Colour scheme for a gradient accent (built on its middle colour). */
internal fun playerColors(gradient: AccentGradient) =
    playerColors(gradient.color, gradient.onColor, gradient.container)
