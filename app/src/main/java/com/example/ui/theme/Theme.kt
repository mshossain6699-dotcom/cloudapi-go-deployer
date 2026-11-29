package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticApiColors(
    val getBg: Color,
    val getFg: Color,
    val postBg: Color,
    val postFg: Color,
    val deleteBg: Color,
    val deleteFg: Color,
    val liveBg: Color,
    val liveFg: Color,
    val codeSurface: Color,
    val codeHeader: Color,
    val subtleBorder: Color,
    val heroCardBg: Color,
    val heroCardElevated: Color,
    val heroCardOnText: Color,
    val heroCardMutedText: Color
)

private val LightSemanticColors = SemanticApiColors(
    getBg = SkySmartBg,
    getFg = SkySmart,
    postBg = AmberSmartBg,
    postFg = AmberSmart,
    deleteBg = RoseSmartBg,
    deleteFg = RoseSmart,
    liveBg = EmeraldSmartBg,
    liveFg = EmeraldSmart,
    codeSurface = Color(0xFF042F24),
    codeHeader = Color(0xFF064E3B),
    subtleBorder = SmartLightBorder,
    heroCardBg = DeepInkCard,
    heroCardElevated = DeepInkCardElevated,
    heroCardOnText = Color(0xFFF0FDF4),
    heroCardMutedText = Color(0xFFA7F3D0)
)

private val DarkSemanticColors = SemanticApiColors(
    getBg = SkyDarkBg,
    getFg = SkyDark,
    postBg = AmberDarkBg,
    postFg = AmberDark,
    deleteBg = RoseDarkBg,
    deleteFg = RoseDark,
    liveBg = EmeraldDarkBg,
    liveFg = EmeraldDark,
    codeSurface = Color(0xFF02100B),
    codeHeader = Color(0xFF06261B),
    subtleBorder = GraphiteBorder,
    heroCardBg = Color(0xFF063A2B),
    heroCardElevated = Color(0xFF047857),
    heroCardOnText = Color(0xFFF0FDF4),
    heroCardMutedText = Color(0xFFA7F3D0)
)

val LocalSemanticApiColors = staticCompositionLocalOf { LightSemanticColors }

private val SmartLightColorScheme = lightColorScheme(
    primary = RoyalIndigoVibrant,
    onPrimary = Color.White,
    primaryContainer = RoyalIndigoContainer,
    onPrimaryContainer = OnRoyalIndigoContainer,
    secondary = EmeraldSmart,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSmartBg,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = SkySmart,
    onTertiary = Color.White,
    tertiaryContainer = SkySmartBg,
    onTertiaryContainer = Color(0xFF0C4A6E),
    error = RoseSmart,
    onError = Color.White,
    errorContainer = RoseSmartBg,
    onErrorContainer = Color(0xFF881337),
    background = SmartLightBg,
    onBackground = InkPrimary,
    surface = SmartLightBg,
    onSurface = InkPrimary,
    surfaceVariant = SmartLightSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = SmartLightSurface,
    surfaceContainerLow = SmartLightSurface,
    surfaceContainer = SmartLightSurfaceSubtle,
    surfaceContainerHigh = SmartLightSurfaceHover,
    surfaceContainerHighest = Color(0xFFD8E1EE),
    outline = Color(0xFFCBD5E1),
    outlineVariant = SmartLightBorder
)

private val SmartDarkColorScheme = darkColorScheme(
    primary = SoftIndigoDark,
    onPrimary = OnSoftIndigoDark,
    primaryContainer = SoftIndigoContainerDark,
    onPrimaryContainer = OnSoftIndigoContainerDark,
    secondary = EmeraldDark,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldDarkBg,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = SkyDark,
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = SkyDarkBg,
    onTertiaryContainer = Color(0xFFBAE6FD),
    error = RoseDark,
    onError = Color(0xFF4C0519),
    errorContainer = RoseDarkBg,
    onErrorContainer = Color(0xFFFECDD3),
    background = GraphiteBg,
    onBackground = GraphiteTextPrimary,
    surface = GraphiteBg,
    onSurface = GraphiteTextPrimary,
    surfaceVariant = GraphiteSurfaceHigh,
    onSurfaceVariant = GraphiteTextSecondary,
    surfaceContainerLowest = Color(0xFF080A0F),
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteSurfaceHigh,
    surfaceContainerHigh = GraphiteSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2D3750),
    outline = GraphiteBorder,
    outlineVariant = Color(0xFF1F273B)
)

val CloudApiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CloudApiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SmartDarkColorScheme else SmartLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticApiColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CloudApiTypography,
            shapes = CloudApiShapes,
            content = content
        )
    }
}
