package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestDark,
    onPrimary = PureWhite,
    primaryContainer = ForestContainer,
    onPrimaryContainer = ForestDeepest,
    secondary = GoldMatte,
    onSecondary = ForestDeepest,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldDark,
    tertiary = ForestMedium,
    onTertiary = PureWhite,
    tertiaryContainer = ForestContainerLight,
    onTertiaryContainer = ForestDark,
    background = CanvasLight,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    outlineVariant = OutlineSubtle,
    error = StatusDanger,
    onError = PureWhite,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDanger,
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldMatte,
    onPrimary = ForestDeepest,
    primaryContainer = ForestPrimary,
    onPrimaryContainer = InkLight,
    secondary = GoldSoft,
    onSecondary = ForestDeepest,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = GoldSoft,
    tertiary = ForestSoft,
    onTertiary = PureWhite,
    background = CanvasDark,
    onBackground = InkLight,
    surface = SurfaceDark,
    onSurface = InkLight,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = InkLightSecondary,
    outline = OutlineDark,
    outlineVariant = SurfaceElevatedDark,
    error = StatusDangerBg,
    onError = StatusDanger,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun HamrahKarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // Enforce full RTL layout direction across the entire Persian enterprise app
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
