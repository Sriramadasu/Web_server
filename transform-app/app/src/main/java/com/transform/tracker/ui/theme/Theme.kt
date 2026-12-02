package com.transform.tracker.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
)

private val LightAccents = Accents(
    workout = Color(0xFF0F7B6C), food = Color(0xFFE8590C), protein = Color(0xFF5B51E0),
    skin = Color(0xFFD6336C), water = Color(0xFF1C7ED6), sleep = Color(0xFF7048E8),
    money = Color(0xFF2B8A3E), streak = Color(0xFFF76707), danger = Color(0xFFE03131),
)
private val DarkAccents = Accents(
    workout = Color(0xFF4FD1B5), food = Color(0xFFFF922B), protein = Color(0xFF9D97FF),
    skin = Color(0xFFF783AC), water = Color(0xFF4DABF7), sleep = Color(0xFFB197FC),
    money = Color(0xFF69DB7C), streak = Color(0xFFFF922B), danger = Color(0xFFFF6B6B),
)

val LocalAccents = staticCompositionLocalOf { LightAccents }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0F7B6C), onPrimary = Color.White,
    primaryContainer = Color(0xFFC3EFE5), onPrimaryContainer = Color(0xFF00201B),
    secondary = Color(0xFFE8590C), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3EEE7), onSecondaryContainer = Color(0xFF00201B),
    tertiary = Color(0xFF5B51E0),
    background = Color(0xFFF4F6F4), onBackground = Color(0xFF151917),
    surface = Color(0xFFF4F6F4), onSurface = Color(0xFF151917),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEDF0EE),
    surfaceContainerHigh = Color(0xFFE6EAE8),
    surfaceContainerHighest = Color(0xFFDFE4E1),
    surfaceVariant = Color(0xFFE3E8E5), onSurfaceVariant = Color(0xFF59615D),
    outline = Color(0xFFB9C1BD), outlineVariant = Color(0xFFDDE2DF),
    error = Color(0xFFE03131),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF4FD1B5), onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0D4A40), onPrimaryContainer = Color(0xFFB9F3E5),
    secondary = Color(0xFFFF922B), onSecondary = Color(0xFF3A1A00),
    secondaryContainer = Color(0xFF1F3B36), onSecondaryContainer = Color(0xFFB9F3E5),
    tertiary = Color(0xFF9D97FF),
    background = Color(0xFF0D100F), onBackground = Color(0xFFE4E8E6),
    surface = Color(0xFF0D100F), onSurface = Color(0xFFE4E8E6),
    surfaceContainerLowest = Color(0xFF0A0C0B),
    surfaceContainerLow = Color(0xFF151918),
    surfaceContainer = Color(0xFF1A1F1D),
    surfaceContainerHigh = Color(0xFF222826),
    surfaceContainerHighest = Color(0xFF2B322F),
    surfaceVariant = Color(0xFF262C2A), onSurfaceVariant = Color(0xFFA3ADA8),
    outline = Color(0xFF4F5854), outlineVariant = Color(0xFF2E3532),
    error = Color(0xFFFF6B6B),
)

@Composable
private fun animate(c: Color): Color = animateColorAsState(c, tween(450), label = "theme").value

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

private val AppTypography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
    CompositionLocalProvider(LocalAccents provides a) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

val NumberStyle = TextStyle(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
