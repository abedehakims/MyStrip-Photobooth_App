package com.abdul.mystrip.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = NeoYellow,
    onPrimary = NeoInk,
    primaryContainer = NeoYellow,
    onPrimaryContainer = NeoInk,
    secondary = NeoPink,
    onSecondary = NeoInk,
    tertiary = NeoCyan,
    onTertiary = NeoInk,
    background = NeoNight,
    onBackground = NeoChalk,
    surface = NeoNightPaper,
    onSurface = NeoChalk,
    surfaceVariant = NeoNightSand,
    onSurfaceVariant = NeoChalk,
    outline = NeoChalk,
    outlineVariant = NeoChalk,
    error = NeoRedNight,
    onError = NeoInk,
    errorContainer = NeoRedDeep,
    onErrorContainer = NeoChalk
)

private val LightColorScheme = lightColorScheme(
    primary = NeoYellow,
    onPrimary = NeoInk,
    primaryContainer = NeoYellow,
    onPrimaryContainer = NeoInk,
    secondary = NeoPink,
    onSecondary = NeoInk,
    tertiary = NeoCyan,
    onTertiary = NeoInk,
    background = NeoCream,
    onBackground = NeoInk,
    surface = NeoPaper,
    onSurface = NeoInk,
    surfaceVariant = NeoSand,
    onSurfaceVariant = NeoInk,
    outline = NeoInk,
    outlineVariant = NeoInk,
    error = NeoRed,
    onError = NeoInk,
    errorContainer = NeoRoseSoft,
    onErrorContainer = NeoInk
)

private val NeoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyStripTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = NeoShapes,
        content = content
    )
}
