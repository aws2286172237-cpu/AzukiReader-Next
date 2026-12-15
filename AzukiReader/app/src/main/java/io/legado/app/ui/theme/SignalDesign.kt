package io.legado.app.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Global P5 × Zenless Zone Zero palette used by the Signal theme style. */
object SignalDesign : BaseColorScheme() {
    val Ink = Color(0xFF101114)
    val Paper = Color(0xFFF7F6EF)
    val Lime = Color(0xFFE1FF39)
    val Scarlet = Color(0xFFE60031)
    val Cyan = Color(0xFF37D9F2)
    val MutedInk = Color(0xFF41464E)
    val CardShape = CutCornerShape(
        topStart = 0.dp,
        topEnd = 12.dp,
        bottomEnd = 0.dp,
        bottomStart = 5.dp,
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFFC6002D),
        onPrimary = Color.White,
        primaryContainer = Scarlet,
        onPrimaryContainer = Color.White,
        secondary = Lime,
        onSecondary = Ink,
        secondaryContainer = Lime,
        onSecondaryContainer = Ink,
        tertiary = Ink,
        onTertiary = Paper,
        tertiaryContainer = Color(0xFF505E00),
        onTertiaryContainer = Color.White,
        background = Paper,
        onBackground = Ink,
        surface = Color(0xFFFFFEFA),
        onSurface = Ink,
        surfaceVariant = Color(0xFFE6E5DE),
        onSurfaceVariant = MutedInk,
        surfaceTint = Color.Transparent,
        inverseSurface = Ink,
        inverseOnSurface = Paper,
        inversePrimary = Color.White,
        error = Scarlet,
        onError = Color.White,
        outline = Color(0xFF68696B),
        outlineVariant = Color(0xFFC7C7C2),
        surfaceDim = Color(0xFFE6E5DE),
        surfaceBright = Color.White,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF8F7F2),
        surfaceContainer = Paper,
        surfaceContainerHigh = Color(0xFFECEBE5),
        surfaceContainerHighest = Color(0xFFE4E3DF),
        primaryFixed = Color(0xFFFFE4E8),
        primaryFixedDim = Color(0xFFFFB8C3),
        onPrimaryFixed = Ink,
        onPrimaryFixedVariant = MutedInk,
        secondaryFixed = Lime,
        secondaryFixedDim = Color(0xFFB6D42A),
        onSecondaryFixed = Ink,
        onSecondaryFixedVariant = MutedInk,
        tertiaryFixed = Color(0xFFE6E5DE),
        tertiaryFixedDim = Color(0xFFC7C7C2),
        onTertiaryFixed = Ink,
        onTertiaryFixedVariant = MutedInk,
    )

    override val darkScheme = darkColorScheme(
        primary = Lime,
        onPrimary = Ink,
        primaryContainer = Scarlet,
        onPrimaryContainer = Color.White,
        secondary = Scarlet,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF202125),
        onSecondaryContainer = Paper,
        tertiary = Cyan,
        onTertiary = Ink,
        tertiaryContainer = Color(0xFF26343A),
        onTertiaryContainer = Color(0xFFD5F8FF),
        background = Color(0xFF090A0C),
        onBackground = Paper,
        surface = Color(0xFF18191C),
        onSurface = Paper,
        surfaceVariant = Color(0xFF323438),
        onSurfaceVariant = Color(0xFFC7C8C3),
        surfaceTint = Lime,
        inverseSurface = Paper,
        inverseOnSurface = Ink,
        inversePrimary = Ink,
        error = Color(0xFFFF8394),
        onError = Ink,
        outline = Color(0xFF939599),
        outlineVariant = Color(0xFF47494E),
        surfaceDim = Color(0xFF090A0C),
        surfaceBright = Color(0xFF35373D),
        surfaceContainerLowest = Color(0xFF090A0C),
        surfaceContainerLow = Color(0xFF18191C),
        surfaceContainer = Color(0xFF202125),
        surfaceContainerHigh = Color(0xFF292B30),
        surfaceContainerHighest = Color(0xFF35373D),
        primaryFixed = Lime,
        primaryFixedDim = Color(0xFFB6D42A),
        onPrimaryFixed = Ink,
        onPrimaryFixedVariant = MutedInk,
        secondaryFixed = Color(0xFFFFE4E8),
        secondaryFixedDim = Color(0xFFFFB8C3),
        onSecondaryFixed = Ink,
        onSecondaryFixedVariant = MutedInk,
        tertiaryFixed = Color(0xFFD5F8FF),
        tertiaryFixedDim = Color(0xFF9CEBFA),
        onTertiaryFixed = Ink,
        onTertiaryFixedVariant = MutedInk,
    )

    val shapes = Shapes(
        extraSmall = CutCornerShape(2.dp),
        small = CutCornerShape(4.dp),
        medium = CardShape,
        large = CutCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomEnd = 0.dp, bottomStart = 7.dp),
        extraLarge = CutCornerShape(topStart = 0.dp, topEnd = 24.dp, bottomEnd = 0.dp, bottomStart = 10.dp),
    )

    fun typography(base: Typography): Typography = base.copy(
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.7).sp,
        ),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Black),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.35).sp,
        ),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        labelSmall = base.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
        ),
    )
}
