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
    liveBg = Color(0xFFE5E7EB),
    liveFg = Color(0xFF374151),
    codeSurface = Color(0xFF1F242D),
    codeHeader = Color(0xFF2B313D),
    subtleBorder = SmartLightBorder,
    heroCardBg = DeepInkCard,
    heroCardElevated = DeepInkCardElevated,
    heroCardOnText = Color(0xFFF9FAFB),
    heroCardMutedText = Color(0xFFD1D5DB)
)

private val DarkSemanticColors = SemanticApiColors(
    getBg = SkyDarkBg,
    getFg = SkyDark,
    postBg = AmberDarkBg,
    postFg = AmberDark,
    deleteBg = RoseDarkBg,
    deleteFg = RoseDark,
    liveBg = Color(0xFF2D323C),
    liveFg = Color(0xFFE5E7EB),
    codeSurface = Color(0xFF14171C),
    codeHeader = Color(0xFF1F232B),
    subtleBorder = GraphiteBorder,
    heroCardBg = Color(0xFF232730),
    heroCardElevated = Color(0xFF323846),
    heroCardOnText = Color(0xFFF9FAFB),
    heroCardMutedText = Color(0xFF9CA3AF)
)

val LocalSemanticApiColors = staticCompositionLocalOf { LightSemanticColors }

private val SmartLightColorScheme = lightColorScheme(
    primary = RoyalIndigoVibrant,
    onPrimary = Color.White,
    primaryContainer = RoyalIndigoContainer,
    onPrimaryContainer = OnRoyalIndigoContainer,
    secondary = RoyalIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E7EB),
    onSecondaryContainer = Color(0xFF1F2937),
    tertiary = SkySmart,
    onTertiary = Color.White,
    tertiaryContainer = SkySmartBg,
    onTertiaryContainer = Color(0xFF1E293B),
    error = RoseSmart,
    onError = Color.White,
    errorContainer = RoseSmartBg,
    onErrorContainer = Color(0xFF881337),
    background = SmartLightBg,
    onBackground = InkPrimary,
    surface = SmartLightSurface,
    onSurface = InkPrimary,
    surfaceVariant = SmartLightSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = SmartLightSurface,
    surfaceContainer = SmartLightSurfaceSubtle,
    surfaceContainerHigh = SmartLightSurfaceHover,
    surfaceContainerHighest = Color(0xFFD1D5DB),
    outline = Color(0xFF9CA3AF),
    outlineVariant = SmartLightBorder
)

private val SmartDarkColorScheme = darkColorScheme(
    primary = SoftIndigoDark,
    onPrimary = OnSoftIndigoDark,
    primaryContainer = SoftIndigoContainerDark,
    onPrimaryContainer = OnSoftIndigoContainerDark,
    secondary = EmeraldDark,
    onSecondary = Color(0xFF111317),
    secondaryContainer = SoftIndigoContainerDark,
    onSecondaryContainer = Color(0xFFE5E7EB),
    tertiary = SkyDark,
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = SkyDarkBg,
    onTertiaryContainer = Color(0xFFE2E8F0),
    error = RoseDark,
    onError = Color(0xFF4C0519),
    errorContainer = RoseDarkBg,
    onErrorContainer = Color(0xFFFECDD3),
    background = GraphiteBg,
    onBackground = GraphiteTextPrimary,
    surface = GraphiteSurface,
    onSurface = GraphiteTextPrimary,
    surfaceVariant = GraphiteSurfaceHigh,
    onSurfaceVariant = GraphiteTextSecondary,
    surfaceContainerLowest = Color(0xFF0E1013),
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteSurfaceHigh,
    surfaceContainerHigh = GraphiteSurfaceHighest,
    surfaceContainerHighest = Color(0xFF383E4A),
    outline = GraphiteBorder,
    outlineVariant = Color(0xFF282C35)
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
