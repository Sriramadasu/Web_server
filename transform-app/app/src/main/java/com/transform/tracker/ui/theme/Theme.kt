package com.transform.tracker.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.transform.tracker.R

val Sora = FontFamily(
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold),
    Font(R.font.sora_extrabold, FontWeight.ExtraBold),
)
val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

data class Accents(
    val workout: Color,
    val food: Color,
    val protein: Color,
    val skin: Color,
    val water: Color,
    val sleep: Color,
    val money: Color,
    val streak: Color,
    val danger: Color,
    /** Brand aurora: teal → cyan → violet → amber */
    val aurora: List<Color>,
)

/** Glass material tokens: fill gradient, edge highlight, inner tile, base backdrop. */
data class Glass(
    val fillTop: Color,
    val fillBottom: Color,
    val edgeLight: Color,
    val edgeDark: Color,
    val tile: Color,
    val base: List<Color>,
    val blobAlpha: Float,
    val dark: Boolean,
)

private val Aurora = listOf(Color(0xFF2EE6B6), Color(0xFF38BDF8), Color(0xFF8B5CF6), Color(0xFFFFB25B))

private val LightAccents = Accents(
    workout = Color(0xFF0E9F84), food = Color(0xFFF0711A), protein = Color(0xFF6A5AE0),
    skin = Color(0xFFE0457B), water = Color(0xFF1E88E5), sleep = Color(0xFF7C4DFF),
    money = Color(0xFF16A34A), streak = Color(0xFFFF7A1A), danger = Color(0xFFE5484D), aurora = Aurora,
)
private val DarkAccents = Accents(
    workout = Color(0xFF3EF0C4), food = Color(0xFFFFA24D), protein = Color(0xFFA99BFF),
    skin = Color(0xFFFF8FB8), water = Color(0xFF5CC8FF), sleep = Color(0xFFC0A6FF),
    money = Color(0xFF6CF0A0), streak = Color(0xFFFFA24D), danger = Color(0xFFFF6B6B), aurora = Aurora,
)

private val LightGlass = Glass(
    fillTop = Color.White.copy(alpha = 0.78f), fillBottom = Color.White.copy(alpha = 0.52f),
    edgeLight = Color.White.copy(alpha = 0.95f), edgeDark = Color(0xFF0B3B33).copy(alpha = 0.08f),
    tile = Color(0xFF0B3B33).copy(alpha = 0.045f),
    base = listOf(Color(0xFFEAF4F1), Color(0xFFF3EFF9), Color(0xFFFBF1E6)), blobAlpha = 0.55f, dark = false,
)
private val DarkGlass = Glass(
    fillTop = Color.White.copy(alpha = 0.10f), fillBottom = Color.White.copy(alpha = 0.035f),
    edgeLight = Color.White.copy(alpha = 0.28f), edgeDark = Color.White.copy(alpha = 0.04f),
    tile = Color.White.copy(alpha = 0.06f),
    base = listOf(Color(0xFF05080B), Color(0xFF080B16), Color(0xFF0A0710)), blobAlpha = 0.42f, dark = true,
)

val LocalAccents = staticCompositionLocalOf { LightAccents }
val LocalGlass = staticCompositionLocalOf { LightGlass }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0E9F84), onPrimary = Color.White,
    primaryContainer = Color(0xFFCDF5EA), onPrimaryContainer = Color(0xFF00241D),
    secondary = Color(0xFF6A5AE0), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF3EE), onSecondaryContainer = Color(0xFF00241D),
    tertiary = Color(0xFFF0711A),
    background = Color(0xFFF1F5F3), onBackground = Color(0xFF0E1513),
    surface = Color(0xFFF7FAF9), onSurface = Color(0xFF0E1513),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAF9),
    surfaceContainer = Color(0xFFEFF3F1),
    surfaceContainerHigh = Color(0xFFE7ECEA),
    surfaceContainerHighest = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFFE2E9E6), onSurfaceVariant = Color(0xFF55605C),
    outline = Color(0xFFB3BEB9), outlineVariant = Color(0xFFD9E1DD),
    error = Color(0xFFE5484D),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF3EF0C4), onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF0B4A3E), onPrimaryContainer = Color(0xFFB8FBE8),
    secondary = Color(0xFFA99BFF), onSecondary = Color(0xFF1C1250),
    secondaryContainer = Color(0xFF173A34), onSecondaryContainer = Color(0xFFB8FBE8),
    tertiary = Color(0xFFFFA24D),
    background = Color(0xFF05080B), onBackground = Color(0xFFE8EEEC),
    surface = Color(0xFF0C1114), onSurface = Color(0xFFE8EEEC),
    surfaceContainerLowest = Color(0xFF070A0C),
    surfaceContainerLow = Color(0xFF10161A),
    surfaceContainer = Color(0xFF141B1F),
    surfaceContainerHigh = Color(0xFF1B2328),
    surfaceContainerHighest = Color(0xFF242E33),
    surfaceVariant = Color(0xFF1E272B), onSurfaceVariant = Color(0xFF9DAAA6),
    outline = Color(0xFF46524E), outlineVariant = Color(0xFF263033),
    error = Color(0xFFFF6B6B),
)

@Composable
private fun animate(c: Color): Color = animateColorAsState(c, tween(500), label = "theme").value

@Composable
private fun ColorScheme.animated() = copy(
    primary = animate(primary), onPrimary = animate(onPrimary),
    primaryContainer = animate(primaryContainer), onPrimaryContainer = animate(onPrimaryContainer),
    secondary = animate(secondary), secondaryContainer = animate(secondaryContainer),
    onSecondaryContainer = animate(onSecondaryContainer),
    background = animate(background), onBackground = animate(onBackground),
    surface = animate(surface), onSurface = animate(onSurface),
    surfaceContainerLow = animate(surfaceContainerLow), surfaceContainer = animate(surfaceContainer),
    surfaceContainerHigh = animate(surfaceContainerHigh), surfaceContainerHighest = animate(surfaceContainerHighest),
    surfaceVariant = animate(surfaceVariant), onSurfaceVariant = animate(onSurfaceVariant),
    outline = animate(outline), outlineVariant = animate(outlineVariant),
)

private fun typography(): Typography {
    val t = Typography()
    fun TextStyle.sora(w: FontWeight, ls: Float = -0.5f) = copy(fontFamily = Sora, fontWeight = w, letterSpacing = ls.sp)
    fun TextStyle.man(w: FontWeight = FontWeight.Medium) = copy(fontFamily = Manrope, fontWeight = w)
    return t.copy(
        displayLarge = t.displayLarge.sora(FontWeight.ExtraBold, -1.5f),
        displayMedium = t.displayMedium.sora(FontWeight.ExtraBold, -1.2f),
        displaySmall = t.displaySmall.sora(FontWeight.Bold, -1f),
        headlineLarge = t.headlineLarge.sora(FontWeight.Bold, -0.8f),
        headlineMedium = t.headlineMedium.sora(FontWeight.Bold, -0.8f),
        headlineSmall = t.headlineSmall.sora(FontWeight.Bold, -0.5f),
        titleLarge = t.titleLarge.sora(FontWeight.SemiBold, -0.3f),
        titleMedium = t.titleMedium.man(FontWeight.Bold),
        titleSmall = t.titleSmall.man(FontWeight.Bold),
        bodyLarge = t.bodyLarge.man(),
        bodyMedium = t.bodyMedium.man(),
        bodySmall = t.bodySmall.man(),
        labelLarge = t.labelLarge.man(FontWeight.Bold),
        labelMedium = t.labelMedium.man(FontWeight.SemiBold),
        labelSmall = t.labelSmall.man(FontWeight.SemiBold),
    )
}

private val AppTypography = typography()

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun TransformTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = (if (dark) DarkScheme else LightScheme).animated()
    val accents = if (dark) DarkAccents else LightAccents
    val a = accents.copy(
        workout = animate(accents.workout), food = animate(accents.food), protein = animate(accents.protein),
        skin = animate(accents.skin), water = animate(accents.water), sleep = animate(accents.sleep),
        money = animate(accents.money), streak = animate(accents.streak),
    )
    val g0 = if (dark) DarkGlass else LightGlass
    val g = g0.copy(
        fillTop = animate(g0.fillTop), fillBottom = animate(g0.fillBottom),
        edgeLight = animate(g0.edgeLight), edgeDark = animate(g0.edgeDark), tile = animate(g0.tile),
        base = g0.base.map { animate(it) },
    )
    CompositionLocalProvider(LocalAccents provides a, LocalGlass provides g) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes) {
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}

val NumberStyle = TextStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
