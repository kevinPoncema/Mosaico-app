package com.example.mosaico.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Brand & Semantic Tokens — Mosaico Estudio Editorial Cálido
val TerracottaVibrante = Color(0xFFD95D39)
val DoradoCalido = Color(0xFFE09F3E)
val MarfilSuave = Color(0xFFFAF8F5)
val WhatsappGreen = Color(0xFF1B7A43)
val OnWhatsappGreen = Color(0xFFFFFFFF)
val SuccessGreen = Color(0xFF1B7A43)
val OnSuccessGreen = Color(0xFFFFFFFF)
val SuccessContainer = Color(0xFFD7F5E3)
val OnSuccessContainer = Color(0xFF0B4623)

// Light Scheme Tokens
val LightPrimary = Color(0xFFA43716)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFEDE8)
val LightOnPrimaryContainer = Color(0xFF601500)
val LightSecondary = Color(0xFF835500)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFEEDD)
val LightOnSecondaryContainer = Color(0xFF452B00)
val LightTertiary = Color(0xFF006575)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFD5F6FF)
val LightOnTertiaryContainer = Color(0xFF00363F)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFFAF8F5)
val LightOnBackground = Color(0xFF1C1B1F)
val LightSurface = Color(0xFFFAF8F5)
val LightOnSurface = Color(0xFF1C1B1F)
val LightSurfaceVariant = Color(0xFFFCDBD3)
val LightOnSurfaceVariant = Color(0xFF58423C)
val LightSurfaceDim = Color(0xFFE8E4DE)
val LightSurfaceBright = Color(0xFFFFFFFF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF5F2EC)
val LightSurfaceContainer = Color(0xFFEFEBE4)
val LightSurfaceContainerHigh = Color(0xFFE9E4DC)
val LightSurfaceContainerHighest = Color(0xFFE3DDD4)
val LightOutline = Color(0xFF8B716A)
val LightOutlineVariant = Color(0xFFE2D9D2)
val LightInverseSurface = Color(0xFF30312F)
val LightInverseOnSurface = Color(0xFFF2F0ED)
val LightInversePrimary = Color(0xFFFFB5A0)
val LightScrim = Color(0xFF1C1B1F)

// Dark Scheme Tokens
val DarkPrimary = Color(0xFFFFB5A0)
val DarkOnPrimary = Color(0xFF601500)
val DarkPrimaryContainer = Color(0xFF862201)
val DarkOnPrimaryContainer = Color(0xFFFFEDE8)
val DarkSecondary = Color(0xFFFEB956)
val DarkOnSecondary = Color(0xFF452B00)
val DarkSecondaryContainer = Color(0xFF633F00)
val DarkOnSecondaryContainer = Color(0xFFFFEEDD)
val DarkTertiary = Color(0xFF6BD5EB)
val DarkOnTertiary = Color(0xFF00363F)
val DarkTertiaryContainer = Color(0xFF004E5A)
val DarkOnTertiaryContainer = Color(0xFFD5F6FF)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF181614)
val DarkOnBackground = Color(0xFFEAE5DF)
val DarkSurface = Color(0xFF181614)
val DarkOnSurface = Color(0xFFEAE5DF)
val DarkSurfaceVariant = Color(0xFF58423C)
val DarkOnSurfaceVariant = Color(0xFFDFC0B7)
val DarkSurfaceDim = Color(0xFF12100E)
val DarkSurfaceBright = Color(0xFF383430)
val DarkSurfaceContainerLowest = Color(0xFF0F0D0C)
val DarkSurfaceContainerLow = Color(0xFF211E1B)
val DarkSurfaceContainer = Color(0xFF272420)
val DarkSurfaceContainerHigh = Color(0xFF322E29)
val DarkSurfaceContainerHighest = Color(0xFF3D3833)
val DarkOutline = Color(0xFFA78B83)
val DarkOutlineVariant = Color(0xFF58423C)
val DarkInverseSurface = Color(0xFFEAE5DF)
val DarkInverseOnSurface = Color(0xFF30312F)
val DarkInversePrimary = Color(0xFFA43716)
val DarkScrim = Color(0xFF000000)

@Immutable
data class MosaicoExtendedColors(
    val terracottaVibrante: Color,
    val doradoCalido: Color,
    val marfilSuave: Color,
    val whatsapp: Color,
    val onWhatsapp: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val cardSurface: Color,
    val elevatedSheetSurface: Color,
    val subtleSurface: Color,
    val cardBorder: Color,
    val isDark: Boolean
)
