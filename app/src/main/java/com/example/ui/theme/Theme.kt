package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AstroColors(
    val skyZenith: Color,
    val skyHorizon: Color,
    val skyBelowHorizon: Color,
    val milkyWayGlow: Color,
    val constellationLine: Color,
    val constellationLabel: Color,
    val gridLine: Color,
    val eclipticLine: Color,
    val horizonLine: Color,
    val starDefault: Color,
    val planetGlow: Color,
    val deepSkyMarker: Color,
    val reticlePrimary: Color,
    val reticleLocked: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val visibleGreen: Color,
    val nightVisionActive: Boolean
)

private val ObservatoryAstroColors = AstroColors(
    skyZenith = SpaceZenith,
    skyHorizon = SpaceHorizon,
    skyBelowHorizon = Color(0xCC06080F),
    milkyWayGlow = Color(0x265475B8),
    constellationLine = Color(0x887BA7FF),
    constellationLabel = Color(0xBBA7C2F5),
    gridLine = Color(0x2B6F8BC9),
    eclipticLine = Color(0x80F4C86A),
    horizonLine = Color(0xBB4ADE80),
    starDefault = StarWhite,
    planetGlow = StarlightGold,
    deepSkyMarker = NebulaViolet,
    reticlePrimary = CelestialCyan,
    reticleLocked = StarlightGold,
    glassSurface = Color(0xCC0D1426),
    glassBorder = GlassBorder,
    visibleGreen = HorizonEmerald,
    nightVisionActive = false
)

private val NightVisionAstroColors = AstroColors(
    skyZenith = RedZenith,
    skyHorizon = RedHorizon,
    skyBelowHorizon = Color(0xDD050000),
    milkyWayGlow = Color(0x18B5241E),
    constellationLine = Color(0x88C83228),
    constellationLabel = Color(0xCCFF5A4F),
    gridLine = Color(0x33A8241D),
    eclipticLine = Color(0x80FF453A),
    horizonLine = Color(0xAAFF453A),
    starDefault = RedText,
    planetGlow = RedPrimary,
    deepSkyMarker = RedSecondary,
    reticlePrimary = RedPrimary,
    reticleLocked = RedText,
    glassSurface = Color(0xD9110203),
    glassBorder = RedBorder,
    visibleGreen = RedPrimary,
    nightVisionActive = true
)

val LocalAstroColors = staticCompositionLocalOf { ObservatoryAstroColors }

private val ObservatoryColorScheme = darkColorScheme(
    primary = StarlightGold,
    onPrimary = Color(0xFF1F1600),
    primaryContainer = StarlightGoldContainer,
    onPrimaryContainer = StarlightGold,
    secondary = CelestialCyan,
    onSecondary = Color(0xFF002024),
    secondaryContainer = CelestialCyanContainer,
    onSecondaryContainer = CelestialCyan,
    tertiary = NebulaViolet,
    onTertiary = Color(0xFF1B1038),
    tertiaryContainer = NebulaVioletContainer,
    onTertiaryContainer = NebulaViolet,
    background = SpaceVoid,
    onBackground = StarWhite,
    surface = ObsidianSurface,
    onSurface = StarWhite,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = MutedMist,
    surfaceContainerLowest = SpaceVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = Color(0xFF253257),
    outline = GlassBorder,
    outlineVariant = Color(0x22687CA8),
    error = AlertCoral,
    onError = Color(0xFF2E0404)
)

private val NightVisionColorScheme = darkColorScheme(
    primary = RedPrimary,
    onPrimary = Color(0xFF220000),
    primaryContainer = RedPrimaryContainer,
    onPrimaryContainer = RedText,
    secondary = RedSecondary,
    onSecondary = Color(0xFF200000),
    secondaryContainer = RedSecondaryContainer,
    onSecondaryContainer = RedText,
    tertiary = RedText,
    onTertiary = Color(0xFF200000),
    tertiaryContainer = RedCard,
    onTertiaryContainer = RedText,
    background = RedVoid,
    onBackground = RedText,
    surface = RedSurface,
    onSurface = RedText,
    surfaceVariant = RedCard,
    onSurfaceVariant = RedMuted,
    surfaceContainerLowest = RedVoid,
    surfaceContainerLow = RedSurface,
    surfaceContainer = RedCard,
    surfaceContainerHigh = RedElevated,
    surfaceContainerHighest = Color(0xFF380C0E),
    outline = RedBorder,
    outlineVariant = Color(0x28B53028),
    error = RedPrimary,
    onError = Color(0xFF200000)
)

@Composable
fun AetherSkyTheme(
    nightVisionMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (nightVisionMode) NightVisionColorScheme else ObservatoryColorScheme
    val astroColors = if (nightVisionMode) NightVisionAstroColors else ObservatoryAstroColors

    CompositionLocalProvider(LocalAstroColors provides astroColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AetherTypography,
            content = content
        )
    }
}
