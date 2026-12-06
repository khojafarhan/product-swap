package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CrispWhite,
    primaryContainer = MintContainer,
    onPrimaryContainer = ForestGreenDark,
    secondary = DarkCharcoal,
    onSecondary = CrispWhite,
    secondaryContainer = WarmSurfaceVariant,
    onSecondaryContainer = DarkCharcoal,
    tertiary = GiveawayAmber,
    onTertiary = CrispWhite,
    tertiaryContainer = GiveawayAmberSoft,
    onTertiaryContainer = DarkCharcoal,
    background = OffWhiteBg,
    onBackground = DarkCharcoal,
    surface = CrispWhite,
    onSurface = DarkCharcoal,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = SlateCharcoal,
    outline = OutlineSubtle,
    outlineVariant = MintSurface,
    error = DangerRed,
    onError = CrispWhite,
    errorContainer = DangerRedSoft,
    onErrorContainer = DangerRed
)

private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = ForestGreenDark,
    primaryContainer = ForestGreen,
    onPrimaryContainer = CrispWhite,
    secondary = MintContainer,
    onSecondary = DarkCharcoal,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = CrispWhite,
    tertiary = GiveawayAmber,
    onTertiary = CrispWhite,
    tertiaryContainer = DarkSurfaceHigh,
    onTertiaryContainer = GiveawayAmberSoft,
    background = DarkBg,
    onBackground = CrispWhite,
    surface = DarkSurface,
    onSurface = CrispWhite,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = OutlineSubtle,
    outline = DarkOutline,
    outlineVariant = CharcoalMid,
    error = DangerRed,
    onError = CrispWhite,
    errorContainer = DangerRedSoft,
    onErrorContainer = DangerRed
)

val BelgaumShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BelgaumSwapsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BelgaumShapes,
        content = content
    )
}
