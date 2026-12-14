package com.example.mosaico.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    scrim = DarkScrim
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary,
    scrim = LightScrim
)

private val MosaicoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val LocalMosaicoExtendedColors = staticCompositionLocalOf {
    MosaicoExtendedColors(
        terracottaVibrante = TerracottaVibrante,
        doradoCalido = DoradoCalido,
        marfilSuave = MarfilSuave,
        whatsapp = WhatsappGreen,
        onWhatsapp = OnWhatsappGreen,
        success = SuccessGreen,
        onSuccess = OnSuccessGreen,
        successContainer = SuccessContainer,
        onSuccessContainer = OnSuccessContainer,
        cardSurface = LightSurfaceContainerLowest,
        elevatedSheetSurface = LightSurfaceContainerLowest,
        subtleSurface = LightSurfaceContainerLow,
        cardBorder = LightOutlineVariant,
        isDark = false
    )
}

object MosaicoTheme {
    val extendedColors: MosaicoExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMosaicoExtendedColors.current

    val monoStyle: TextStyle
        get() = MonoMediumTextStyle
}

@Composable
fun MosaicoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = MosaicoExtendedColors(
        terracottaVibrante = TerracottaVibrante,
        doradoCalido = DoradoCalido,
        marfilSuave = MarfilSuave,
        whatsapp = WhatsappGreen,
        onWhatsapp = OnWhatsappGreen,
        success = SuccessGreen,
        onSuccess = OnSuccessGreen,
        successContainer = SuccessContainer,
        onSuccessContainer = OnSuccessContainer,
        cardSurface = if (darkTheme) DarkSurfaceContainerLow else LightSurfaceContainerLowest,
        elevatedSheetSurface = if (darkTheme) DarkSurfaceContainer else LightSurfaceContainerLowest,
        subtleSurface = if (darkTheme) DarkSurfaceContainer else LightSurfaceContainerLow,
        cardBorder = if (darkTheme) DarkOutlineVariant else LightOutlineVariant,
        isDark = darkTheme
    )

    CompositionLocalProvider(LocalMosaicoExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MosaicoShapes,
            content = content
        )
    }
}
