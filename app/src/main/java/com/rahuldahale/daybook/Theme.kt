package com.rahuldahale.daybook

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlin.math.abs

data class Palette(val key: String, val label: String, val seed: Color, val sat: Float = 1f)

val Palettes = listOf(
    Palette("blue", "Ocean", Color(0xFF3B82F6)),
    Palette("violet", "Violet", Color(0xFF8B5CF6)),
    Palette("teal", "Teal", Color(0xFF14B8A6)),
    Palette("green", "Forest", Color(0xFF22C55E)),
    Palette("rose", "Rose", Color(0xFFF43F5E)),
    Palette("orange", "Sunset", Color(0xFFF97316)),
    Palette("amber", "Amber", Color(0xFFF59E0B)),
    Palette("graphite", "Graphite", Color(0xFF64748B), 0.15f)
)
val BirthdayPalette = Palette("rose", "Birthday", Color(0xFFEC4899))

fun paletteOf(key: String): Palette = Palettes.firstOrNull { it.key == key } ?: Palettes[0]

@Composable
fun isDarkMode(mode: String): Boolean = when (mode) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
}

/** The app logo: the full tile in the selected color. No dark version and no cropping. */
@Composable
fun AppLogo(key: String, size: Dp, corner: Dp = 0.dp, forceDark: Boolean? = null) {
    val ctx = LocalContext.current
    val id = remember(key) {
        ctx.resources.getIdentifier("ic_fg_${key}_light", "drawable", ctx.packageName)
    }
    val bg = remember(key) { ctx.resources.getIdentifier("ic_bg_$key", "drawable", ctx.packageName) }
    Box(Modifier.size(size).clip(RoundedCornerShape(if (corner > 0.dp) corner else size * 0.24f)), contentAlignment = Alignment.Center) {
        // Adaptive icon layers show their middle two thirds, hence the 1.5x scale.
        Image(painterResource(bg), null, Modifier.fillMaxSize().scale(1.5f))
        Image(painterResource(id), "Daybook logo", Modifier.fillMaxSize().scale(1.5f))
    }
}

private fun hsl(h: Float, s: Float, l: Float): Color {
    val hh = ((h % 360f) + 360f) % 360f
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((hh / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when {
        hh < 60f -> Triple(c, x, 0f)
        hh < 120f -> Triple(x, c, 0f)
        hh < 180f -> Triple(0f, c, x)
        hh < 240f -> Triple(0f, x, c)
        hh < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}

private fun hueOf(c: Color): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    return hsv[0]
}

fun schemeFor(p: Palette, dark: Boolean): ColorScheme {
    val h = hueOf(p.seed)
    fun t(s: Float, l: Float, shift: Float = 0f) = hsl(h + shift, (s * p.sat).coerceIn(0f, 1f), l)
    // Saturated accents, clearly tinted backgrounds and crisp surfaces, so the colour is
    // visible across the whole app instead of greying out.
    return if (dark) darkColorScheme(
        primary = t(.95f, .74f), onPrimary = t(.9f, .12f),
        primaryContainer = t(.75f, .28f), onPrimaryContainer = t(.95f, .93f),
        secondary = t(.70f, .76f, 20f), onSecondary = t(.6f, .14f),
        secondaryContainer = t(.55f, .28f, 20f), onSecondaryContainer = t(.7f, .93f, 20f),
        tertiary = t(.80f, .78f, 60f), onTertiary = t(.7f, .14f, 60f),
        background = t(.65f, .095f), onBackground = t(.25f, .95f),
        surface = t(.55f, .130f), onSurface = t(.25f, .95f),
        surfaceVariant = t(.45f, .23f), onSurfaceVariant = t(.30f, .82f),
        outline = t(.30f, .55f), outlineVariant = t(.35f, .32f),
        surfaceContainerLowest = t(.60f, .07f), surfaceContainerLow = t(.55f, .12f),
        surfaceContainer = t(.55f, .15f), surfaceContainerHigh = t(.55f, .19f),
        surfaceContainerHighest = t(.50f, .24f)
    ) else lightColorScheme(
        primary = t(.85f, .42f), onPrimary = Color.White,
        primaryContainer = t(.90f, .90f), onPrimaryContainer = t(.95f, .14f),
        secondary = t(.65f, .45f, 20f), onSecondary = Color.White,
        secondaryContainer = t(.75f, .90f, 20f), onSecondaryContainer = t(.8f, .16f, 20f),
        tertiary = t(.75f, .48f, 60f), onTertiary = Color.White,
        background = t(.80f, .955f), onBackground = t(.55f, .12f),
        surface = t(.55f, .985f), onSurface = t(.55f, .12f),
        surfaceVariant = t(.60f, .90f), onSurfaceVariant = t(.45f, .30f),
        outline = t(.35f, .55f), outlineVariant = t(.40f, .80f),
        surfaceContainerLowest = Color.White, surfaceContainerLow = t(.60f, .97f),
        surfaceContainer = t(.60f, .95f), surfaceContainerHigh = t(.60f, .93f),
        surfaceContainerHighest = t(.60f, .90f)
    )
}

@Composable
private fun ColorScheme.animated(): ColorScheme {
    @Composable
    fun a(c: Color): Color = animateColorAsState(c, tween(550), label = "scheme").value
    return copy(
        primary = a(primary), onPrimary = a(onPrimary),
        primaryContainer = a(primaryContainer), onPrimaryContainer = a(onPrimaryContainer),
        secondary = a(secondary), onSecondary = a(onSecondary),
        secondaryContainer = a(secondaryContainer), onSecondaryContainer = a(onSecondaryContainer),
        tertiary = a(tertiary), onTertiary = a(onTertiary),
        background = a(background), onBackground = a(onBackground),
        surface = a(surface), onSurface = a(onSurface),
        surfaceVariant = a(surfaceVariant), onSurfaceVariant = a(onSurfaceVariant),
        outline = a(outline), outlineVariant = a(outlineVariant),
        surfaceContainerLow = a(surfaceContainerLow), surfaceContainer = a(surfaceContainer),
        surfaceContainerHigh = a(surfaceContainerHigh), surfaceContainerHighest = a(surfaceContainerHighest)
    )
}

@Composable
fun DaybookTheme(palette: Palette, mode: String, content: @Composable () -> Unit) {
    val dark = isDarkMode(mode)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val ctl = WindowCompat.getInsetsController(window, view)
            ctl.isAppearanceLightStatusBars = !dark
            ctl.isAppearanceLightNavigationBars = !dark
        }
    }
    val scheme = schemeFor(palette, dark).animated()
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}
