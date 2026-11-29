package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TangerinePrimary,
    onPrimary = Color.White,
    primaryContainer = TangerineContainer,
    onPrimaryContainer = OnTangerineContainer,
    secondary = CeruleanSecondary,
    onSecondary = Color.White,
    secondaryContainer = CeruleanContainer,
    onSecondaryContainer = OnCeruleanContainer,
    tertiary = SunshineGoldDark,
    onTertiary = Color.White,
    tertiaryContainer = SunshineContainer,
    onTertiaryContainer = OnSunshineContainer,
    background = CreamBackground,
    onBackground = DeepNavyInk,
    surface = PureWhiteSurface,
    onSurface = DeepNavyInk,
    surfaceVariant = SoftWarmSurface,
    onSurfaceVariant = MutedSlateInk,
    outline = OutlineWarm,
    error = BerryRose,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = TangerineLight,
    onPrimary = OnTangerineContainer,
    primaryContainer = TangerineDark,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF56D8E8),
    onSecondary = OnCeruleanContainer,
    secondaryContainer = Color(0xFF004F58),
    onSecondaryContainer = CeruleanContainer,
    tertiary = SunshineGold,
    onTertiary = OnSunshineContainer,
    tertiaryContainer = Color(0xFF5B4100),
    onTertiaryContainer = SunshineContainer,
    background = DarkSkyBackground,
    onBackground = LightCreamInk,
    surface = DarkCardSurface,
    onSurface = LightCreamInk,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = MutedLightInk,
    outline = DarkOutline,
    error = Color(0xFFFF7597),
    onError = Color(0xFF4A0018)
)

private val PlayfulShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BintangPintarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PlayfulShapes,
        content = content
    )
}
