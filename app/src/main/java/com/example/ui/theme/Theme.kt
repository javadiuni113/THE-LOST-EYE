package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val GothicDarkColorScheme = darkColorScheme(
    primary = CrimsonRibbon,
    onPrimary = AgedParchment,
    primaryContainer = DeepBloodVelvet,
    onPrimaryContainer = AgedParchment,
    secondary = TarnishedBrass,
    onSecondary = ObsidianVoid,
    secondaryContainer = ManorCardElevated,
    onSecondaryContainer = PaleBrass,
    tertiary = ColdMoonlight,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = AgedParchment,
    surface = CharcoalSurface,
    onSurface = AgedParchment,
    surfaceVariant = ManorCard,
    onSurfaceVariant = DustyIvory,
    outline = WeatheredBorder,
    outlineVariant = ManorCardElevated,
    error = CrimsonGlow,
    onError = ObsidianVoid
)

private val GothicShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun TheLostEyeTheme(
    isRtl: Boolean = true,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = GothicDarkColorScheme,
            typography = TheLostEyeTypography,
            shapes = GothicShapes,
            content = content
        )
    }
}
