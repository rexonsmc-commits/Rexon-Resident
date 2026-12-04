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
    primary = PrimaryTeal,
    onPrimary = OnPrimaryWhite,
    primaryContainer = PrimaryContainerTeal,
    onPrimaryContainer = OnPrimaryContainerTeal,
    secondary = SecondaryAmber,
    onSecondary = OnSecondaryWhite,
    secondaryContainer = SecondaryContainerGold,
    onSecondaryContainer = OnSecondaryContainerGold,
    tertiary = TertiarySage,
    onTertiary = OnTertiaryWhite,
    tertiaryContainer = TertiaryContainerSage,
    onTertiaryContainer = OnTertiaryContainerSage,
    background = BackgroundCream,
    onBackground = OnBackgroundInk,
    surface = SurfaceIvory,
    onSurface = OnSurfaceInk,
    surfaceVariant = SurfaceVariantStone,
    onSurfaceVariant = OnSurfaceVariantSlate,
    outline = OutlineStone,
    outlineVariant = OutlineVariantStone,
    error = ErrorCrimson,
    onError = OnErrorWhite,
    errorContainer = ErrorContainerRose,
    onErrorContainer = OnErrorContainerCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryTeal,
    onPrimary = DarkOnPrimaryTeal,
    primaryContainer = DarkPrimaryContainerTeal,
    onPrimaryContainer = DarkOnPrimaryContainerTeal,
    secondary = DarkSecondaryGold,
    onSecondary = DarkOnSecondaryGold,
    secondaryContainer = DarkSecondaryContainerGold,
    onSecondaryContainer = DarkOnSecondaryContainerGold,
    tertiary = DarkTertiarySage,
    onTertiary = DarkOnTertiarySage,
    tertiaryContainer = DarkTertiaryContainerSage,
    onTertiaryContainer = DarkOnTertiaryContainerSage,
    background = DarkBackgroundCharcoal,
    onBackground = DarkOnBackgroundCream,
    surface = DarkSurfaceCharcoal,
    onSurface = DarkOnSurfaceCream,
    surfaceVariant = DarkSurfaceVariantSlate,
    onSurfaceVariant = DarkOnSurfaceVariantSlate,
    outline = DarkOutlineSlate,
    outlineVariant = DarkOutlineVariantSlate
)

val RexonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RexonResidentTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RexonTypography,
        shapes = RexonShapes,
        content = content
    )
}
