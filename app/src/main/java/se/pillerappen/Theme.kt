package se.pillerappen

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Familjen = FontFamily(
    Font(R.font.familjen_regular, FontWeight.Normal),
    Font(R.font.familjen_medium, FontWeight.Medium),
    Font(R.font.familjen_semibold, FontWeight.SemiBold),
    Font(R.font.familjen_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) =
    TextStyle(
        fontFamily = Familjen,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = spacing.sp,
    )

private val PillerTypography = Typography(
    displayLarge = style(64, 68, FontWeight.Bold, -2.0),
    displayMedium = style(52, 56, FontWeight.Bold, -1.5),
    displaySmall = style(40, 44, FontWeight.Bold, -1.0),
    headlineLarge = style(32, 38, FontWeight.Bold, -0.6),
    headlineMedium = style(28, 34, FontWeight.Bold, -0.4),
    headlineSmall = style(24, 30, FontWeight.Bold, -0.3),
    titleLarge = style(22, 28, FontWeight.Bold, -0.2),
    titleMedium = style(18, 24, FontWeight.SemiBold),
    titleSmall = style(16, 22, FontWeight.SemiBold),
    bodyLarge = style(17, 24),
    bodyMedium = style(15, 21),
    bodySmall = style(14, 20),
    labelLarge = style(16, 20, FontWeight.SemiBold),
    labelMedium = style(14, 18, FontWeight.Medium),
    labelSmall = style(13, 16, FontWeight.Medium),
)

private val PillerShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val Ink = Color(0xFF151C33)
private val Mist = Color(0xFFECEFF6)
private val Night = Color(0xFF0D1220)
private val NightCard = Color(0xFF1A2236)
private val Moon = Color(0xFFE9EDF8)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F55E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6DFFF),
    onPrimaryContainer = Ink,
    secondary = Color(0xFF4A5472),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE3F2),
    onSecondaryContainer = Ink,
    tertiary = Color(0xFFB4470C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCC6),
    onTertiaryContainer = Color(0xFF2E1200),
    background = Mist,
    onBackground = Ink,
    surface = Mist,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE0E5F0),
    onSurfaceVariant = Color(0xFF525C78),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE5E9F3),
    outline = Color(0xFF7D87A3),
    outlineVariant = Color(0xFFDCE1ED),
    inverseSurface = Ink,
    inverseOnSurface = Moon,
    inversePrimary = Color(0xFFABBEFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFABBEFF),
    onPrimary = Color(0xFF0B1B5C),
    primaryContainer = Color(0xFF263B85),
    onPrimaryContainer = Moon,
    secondary = Color(0xFFB9C3DE),
    onSecondary = Night,
    secondaryContainer = Color(0xFF2E3852),
    onSecondaryContainer = Moon,
    tertiary = Color(0xFFFFB68A),
    onTertiary = Color(0xFF3A1700),
    tertiaryContainer = Color(0xFF6B3009),
    onTertiaryContainer = Color(0xFFFFE3D2),
    background = Night,
    onBackground = Moon,
    surface = Night,
    onSurface = Moon,
    surfaceVariant = Color(0xFF263049),
    onSurfaceVariant = Color(0xFFA9B3CE),
    surfaceContainerLowest = Night,
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightCard,
    surfaceContainerHighest = Color(0xFF2A3450),
    outline = Color(0xFF7D88A6),
    outlineVariant = Color(0xFF2B3550),
    inverseSurface = Moon,
    inverseOnSurface = Ink,
    inversePrimary = Color(0xFF2F55E8),
)

@Composable
fun PillerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = PillerTypography,
        shapes = PillerShapes,
        content = content,
    )
}

/** En medicins färg. [solid] fyller kortet när medicinen kan tas, [on] är texten ovanpå. */
data class Hue(val name: String, val solid: Color, val on: Color) {
    /** Den del av kortet som har fyllts medan man väntar. */
    @Composable
    fun fill(): Color = lerp(
        MaterialTheme.colorScheme.surfaceContainer, solid, if (isSystemInDarkTheme()) 0.38f else 0.22f,
    )

    /** Färgen på en liten kapsel. Ljusare i mörkt läge, annars försvinner blått och lila. */
    @Composable
    fun mark(): Color = if (isSystemInDarkTheme()) lerp(solid, Color.White, 0.4f) else solid
}

object Hues {
    val all = listOf(
        Hue("Blå", Color(0xFF2F55E8), Color.White),
        Hue("Orange", Color(0xFFFF8F45), Color(0xFF2E1200)),
        Hue("Grön", Color(0xFF35C28B), Color(0xFF00281A)),
        Hue("Rosa", Color(0xFFFF86AE), Color(0xFF3B0018)),
        Hue("Lila", Color(0xFF7B4FD8), Color.White),
        Hue("Gul", Color(0xFFFFCB3D), Color(0xFF2C2000)),
    )

    fun of(med: Medicine): Hue = all[Math.floorMod(med.color, all.size)]
}
