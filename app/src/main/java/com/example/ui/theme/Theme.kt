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
    primary = HarvestGreen,
    onPrimary = Color.White,
    primaryContainer = HarvestGreenContainer,
    onPrimaryContainer = OnHarvestGreenContainer,
    secondary = MustardGold,
    onSecondary = Color.White,
    secondaryContainer = MustardGoldContainer,
    onSecondaryContainer = OnMustardGoldContainer,
    tertiary = EarthTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = EarthTerracottaContainer,
    background = WarmCreamBackground,
    onBackground = InkCharcoal,
    surface = CardWhiteSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SoftSandVariant,
    onSurfaceVariant = MutedEarth,
    outline = OutlineSand,
    error = DeductionRed,
    errorContainer = DeductionRedContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkHarvestGreen,
    onPrimary = Color(0xFF0A290D),
    primaryContainer = DarkHarvestGreenContainer,
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = DarkMustardGold,
    onSecondary = Color(0xFF331C00),
    secondaryContainer = DarkMustardGoldContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    background = DarkSoilBackground,
    onBackground = DarkOnSurface,
    surface = DarkSoilSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSandVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF5C1515),
)

val FairDealShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun FairDealTheme(
    useDevanagariTypography: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = buildFairDealTypography(useDevanagari = useDevanagariTypography)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = FairDealShapes,
        content = content,
    )
}
