package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Resolves whether the given [ColorPalette] renders as a light theme under the current system mode.
 */
fun ColorPalette.resolveIsLight(systemIsDark: Boolean): Boolean =
    if (isDynamicAndroid) !systemIsDark else isLight

private val ClassicOledScheme = darkColorScheme(
    primary = ClassicLime,
    onPrimary = ClassicOnLime,
    primaryContainer = Color(0xFF1A3829),
    onPrimaryContainer = ClassicLime,
    secondary = ClassicEmerald,
    onSecondary = Color(0xFF041A12),
    secondaryContainer = ClassicSurfaceHigh,
    onSecondaryContainer = ClassicInk,
    tertiary = EduHintAmber,
    onTertiary = EduOnHint,
    background = ClassicBg,
    onBackground = ClassicInk,
    surface = ClassicSurfaceLow,
    onSurface = ClassicInk,
    surfaceVariant = ClassicSurfaceMid,
    onSurfaceVariant = ClassicMuted,
    surfaceContainerLowest = ClassicBg,
    surfaceContainerLow = ClassicSurfaceLow,
    surfaceContainer = ClassicSurfaceMid,
    surfaceContainerHigh = ClassicSurfaceHigh,
    outline = ClassicLine,
    outlineVariant = Color(0xFF182A21),
    error = EduErrorCoral,
    onError = EduOnError,
    errorContainer = EduErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val EmeraldScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ClassicOnLime,
    primaryContainer = Color(0xFF1B3F2E),
    onPrimaryContainer = EmeraldPrimary,
    secondary = EmeraldSecondary,
    onSecondary = Color(0xFF041C13),
    secondaryContainer = EmeraldSurfaceHigh,
    onSecondaryContainer = EmeraldInk,
    tertiary = EduHintAmber,
    onTertiary = EduOnHint,
    background = EmeraldBg,
    onBackground = EmeraldInk,
    surface = EmeraldSurfaceLow,
    onSurface = EmeraldInk,
    surfaceVariant = EmeraldSurfaceMid,
    onSurfaceVariant = EmeraldMuted,
    surfaceContainerLowest = EmeraldBg,
    surfaceContainerLow = EmeraldSurfaceLow,
    surfaceContainer = EmeraldSurfaceMid,
    surfaceContainerHigh = EmeraldSurfaceHigh,
    outline = EmeraldLine,
    outlineVariant = Color(0xFF1B3026),
    error = EduErrorCoral,
    onError = EduOnError,
    errorContainer = EduErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val OceanScheme = darkColorScheme(
    primary = OceanPrimary,
    onPrimary = OceanOnPrimary,
    primaryContainer = Color(0xFF15374F),
    onPrimaryContainer = OceanPrimary,
    secondary = OceanSecondary,
    onSecondary = Color(0xFF031926),
    secondaryContainer = OceanSurfaceHigh,
    onSecondaryContainer = OceanInk,
    tertiary = EduHintAmber,
    onTertiary = EduOnHint,
    background = OceanBg,
    onBackground = OceanInk,
    surface = OceanSurfaceLow,
    onSurface = OceanInk,
    surfaceVariant = OceanSurfaceMid,
    onSurfaceVariant = OceanMuted,
    surfaceContainerLowest = OceanBg,
    surfaceContainerLow = OceanSurfaceLow,
    surfaceContainer = OceanSurfaceMid,
    surfaceContainerHigh = OceanSurfaceHigh,
    outline = OceanLine,
    outlineVariant = Color(0xFF192D42),
    error = EduErrorCoral,
    onError = EduOnError,
    errorContainer = EduErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val VioletScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = VioletOnPrimary,
    primaryContainer = Color(0xFF2E224F),
    onPrimaryContainer = VioletPrimary,
    secondary = VioletSecondary,
    onSecondary = Color(0xFF150B2E),
    secondaryContainer = VioletSurfaceHigh,
    onSecondaryContainer = VioletInk,
    tertiary = EduHintAmber,
    onTertiary = EduOnHint,
    background = VioletBg,
    onBackground = VioletInk,
    surface = VioletSurfaceLow,
    onSurface = VioletInk,
    surfaceVariant = VioletSurfaceMid,
    onSurfaceVariant = VioletMuted,
    surfaceContainerLowest = VioletBg,
    surfaceContainerLow = VioletSurfaceLow,
    surfaceContainer = VioletSurfaceMid,
    surfaceContainerHigh = VioletSurfaceHigh,
    outline = VioletLine,
    outlineVariant = Color(0xFF251E3F),
    error = EduErrorCoral,
    onError = EduOnError,
    errorContainer = EduErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val PaperLightScheme = lightColorScheme(
    primary = PaperPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4EFE6),
    onPrimaryContainer = Color(0xFF073A34),
    secondary = PaperSecondary,
    onSecondary = Color.White,
    secondaryContainer = PaperSurfaceHigh,
    onSecondaryContainer = PaperInk,
    tertiary = EduHintLight,
    onTertiary = Color.White,
    background = PaperBg,
    onBackground = PaperInk,
    surface = PaperSurfaceLow,
    onSurface = PaperInk,
    surfaceVariant = PaperSurfaceMid,
    onSurfaceVariant = PaperMuted,
    surfaceContainerLowest = PaperSurfaceLow,
    surfaceContainerLow = PaperBg,
    surfaceContainer = PaperSurfaceMid,
    surfaceContainerHigh = PaperSurfaceHigh,
    outline = PaperLine,
    outlineVariant = Color(0xFFDDEBE2),
    error = EduErrorLight,
    onError = Color.White,
    errorContainer = EduErrorContainerLight,
    onErrorContainer = Color(0xFF6B1812)
)

private val GraphiteScheme = darkColorScheme(
    primary = GraphitePrimary,
    onPrimary = GraphiteOnPrimary,
    primaryContainer = Color(0xFF263322),
    onPrimaryContainer = GraphitePrimary,
    secondary = GraphiteSecondary,
    onSecondary = Color(0xFF041C14),
    secondaryContainer = GraphiteSurfaceHigh,
    onSecondaryContainer = GraphiteInk,
    tertiary = EduHintAmber,
    onTertiary = EduOnHint,
    background = GraphiteBg,
    onBackground = GraphiteInk,
    surface = GraphiteSurfaceLow,
    onSurface = GraphiteInk,
    surfaceVariant = GraphiteSurfaceMid,
    onSurfaceVariant = GraphiteMuted,
    surfaceContainerLowest = GraphiteBg,
    surfaceContainerLow = GraphiteSurfaceLow,
    surfaceContainer = GraphiteSurfaceMid,
    surfaceContainerHigh = GraphiteSurfaceHigh,
    outline = GraphiteLine,
    outlineVariant = Color(0xFF22272D),
    error = Color(0xFFFF8A80),
    onError = EduOnError,
    errorContainer = Color(0xFF3F1917),
    onErrorContainer = Color(0xFFFFE0DC)
)

private fun extendedColorsFor(
    palette: ColorPalette,
    resolvedScheme: ColorScheme? = null,
    systemIsDark: Boolean = true
): StepLearnExtendedColors = when (palette) {
    ColorPalette.CLASSIC -> StepLearnExtendedColors(
        surfaceLowest = ClassicBg,
        surfaceLow = ClassicSurfaceLow,
        surfaceMid = ClassicSurfaceMid,
        surfaceHigh = ClassicSurfaceHigh,
        success = EduSuccess,
        onSuccess = EduOnSuccess,
        successContainer = EduSuccessContainerDark,
        hint = EduHintAmber,
        onHint = EduOnHint,
        hintContainer = EduHintContainerDark,
        educationalError = EduErrorCoral,
        onEducationalError = EduOnError,
        educationalErrorContainer = EduErrorContainerDark,
        codeSurface = Color(0xFF070C09),
        codeInk = ClassicInk,
        codeAccent = ClassicLime,
        inlineCodeBg = ClassicSurfaceHigh,
        isLight = false
    )
    ColorPalette.EMERALD -> StepLearnExtendedColors(
        surfaceLowest = EmeraldBg,
        surfaceLow = EmeraldSurfaceLow,
        surfaceMid = EmeraldSurfaceMid,
        surfaceHigh = EmeraldSurfaceHigh,
        success = EduSuccess,
        onSuccess = EduOnSuccess,
        successContainer = EduSuccessContainerDark,
        hint = EduHintAmber,
        onHint = EduOnHint,
        hintContainer = EduHintContainerDark,
        educationalError = EduErrorCoral,
        onEducationalError = EduOnError,
        educationalErrorContainer = EduErrorContainerDark,
        codeSurface = Color(0xFF09120E),
        codeInk = EmeraldInk,
        codeAccent = EmeraldPrimary,
        inlineCodeBg = EmeraldSurfaceHigh,
        isLight = false
    )
    ColorPalette.OCEAN -> StepLearnExtendedColors(
        surfaceLowest = OceanBg,
        surfaceLow = OceanSurfaceLow,
        surfaceMid = OceanSurfaceMid,
        surfaceHigh = OceanSurfaceHigh,
        success = EduSuccess,
        onSuccess = EduOnSuccess,
        successContainer = Color(0xFF10342F),
        hint = EduHintAmber,
        onHint = EduOnHint,
        hintContainer = EduHintContainerDark,
        educationalError = EduErrorCoral,
        onEducationalError = EduOnError,
        educationalErrorContainer = EduErrorContainerDark,
        codeSurface = Color(0xFF060E16),
        codeInk = OceanInk,
        codeAccent = OceanPrimary,
        inlineCodeBg = OceanSurfaceHigh,
        isLight = false
    )
    ColorPalette.VIOLET -> StepLearnExtendedColors(
        surfaceLowest = VioletBg,
        surfaceLow = VioletSurfaceLow,
        surfaceMid = VioletSurfaceMid,
        surfaceHigh = VioletSurfaceHigh,
        success = EduSuccess,
        onSuccess = EduOnSuccess,
        successContainer = Color(0xFF17352B),
        hint = EduHintAmber,
        onHint = EduOnHint,
        hintContainer = EduHintContainerDark,
        educationalError = EduErrorCoral,
        onEducationalError = EduOnError,
        educationalErrorContainer = EduErrorContainerDark,
        codeSurface = Color(0xFF090712),
        codeInk = VioletInk,
        codeAccent = VioletPrimary,
        inlineCodeBg = VioletSurfaceHigh,
        isLight = false
    )
    ColorPalette.DYNAMIC_ANDROID -> {
        val isLightMode = !systemIsDark
        val scheme = resolvedScheme ?: if (isLightMode) PaperLightScheme else ClassicOledScheme
        StepLearnExtendedColors(
            surfaceLowest = scheme.surfaceContainerLowest,
            surfaceLow = scheme.surfaceContainerLow,
            surfaceMid = scheme.surfaceContainer,
            surfaceHigh = scheme.surfaceContainerHigh,
            success = if (isLightMode) EduSuccessLight else EduSuccess,
            onSuccess = if (isLightMode) Color.White else EduOnSuccess,
            successContainer = if (isLightMode) EduSuccessContainerLight else EduSuccessContainerDark,
            hint = if (isLightMode) EduHintLight else EduHintAmber,
            onHint = if (isLightMode) Color.White else EduOnHint,
            hintContainer = if (isLightMode) EduHintContainerLight else EduHintContainerDark,
            educationalError = if (isLightMode) EduErrorLight else EduErrorCoral,
            onEducationalError = if (isLightMode) Color.White else EduOnError,
            educationalErrorContainer = if (isLightMode) EduErrorContainerLight else EduErrorContainerDark,
            codeSurface = if (isLightMode) PaperCodeBg else Color(0xFF080D0B),
            codeInk = Color(0xFFEAF4EE),
            codeAccent = scheme.primary,
            inlineCodeBg = scheme.surfaceContainerHigh,
            isLight = isLightMode
        )
    }
    ColorPalette.PAPER -> StepLearnExtendedColors(
        surfaceLowest = PaperBg,
        surfaceLow = PaperSurfaceLow,
        surfaceMid = PaperSurfaceMid,
        surfaceHigh = PaperSurfaceHigh,
        success = EduSuccessLight,
        onSuccess = Color.White,
        successContainer = EduSuccessContainerLight,
        hint = EduHintLight,
        onHint = Color.White,
        hintContainer = EduHintContainerLight,
        educationalError = EduErrorLight,
        onEducationalError = Color.White,
        educationalErrorContainer = EduErrorContainerLight,
        codeSurface = PaperCodeBg,
        codeInk = Color(0xFFEAF4EE),
        codeAccent = ClassicLime,
        inlineCodeBg = PaperSurfaceHigh,
        isLight = true
    )
    ColorPalette.GRAPHITE -> StepLearnExtendedColors(
        surfaceLowest = GraphiteBg,
        surfaceLow = GraphiteSurfaceLow,
        surfaceMid = GraphiteSurfaceMid,
        surfaceHigh = GraphiteSurfaceHigh,
        success = GraphiteSecondary,
        onSuccess = GraphiteOnPrimary,
        successContainer = Color(0xFF14352B),
        hint = EduHintAmber,
        onHint = EduOnHint,
        hintContainer = EduHintContainerDark,
        educationalError = Color(0xFFFF8A80),
        onEducationalError = EduOnError,
        educationalErrorContainer = Color(0xFF3F1917),
        codeSurface = Color(0xFF030405),
        codeInk = GraphiteInk,
        codeAccent = GraphitePrimary,
        inlineCodeBg = GraphiteSurfaceHigh,
        isLight = false
    )
}

private fun colorSchemeFor(
    palette: ColorPalette,
    context: Context,
    systemIsDark: Boolean
): ColorScheme = when (palette) {
    ColorPalette.CLASSIC -> ClassicOledScheme
    ColorPalette.EMERALD -> EmeraldScheme
    ColorPalette.OCEAN -> OceanScheme
    ColorPalette.VIOLET -> VioletScheme
    ColorPalette.DYNAMIC_ANDROID -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (systemIsDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (systemIsDark) ClassicOledScheme else PaperLightScheme
        }
    }
    ColorPalette.PAPER -> PaperLightScheme
    ColorPalette.GRAPHITE -> GraphiteScheme
}

val LocalStepLearnColors = staticCompositionLocalOf {
    extendedColorsFor(ColorPalette.CLASSIC)
}

object StepLearnThemeTokens {
    val colors: StepLearnExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalStepLearnColors.current
}

@Composable
fun StepLearnTheme(
    themeMode: ColorPalette = ColorPalette.CLASSIC,
    designLanguage: DesignLanguage = DesignLanguage.MATERIAL_EXPRESSIVE,
    fontOption: UiFontFamily = UiFontFamily.CAIRO,
    codeFontOption: CodeFontFamily = CodeFontFamily.JETBRAINS_MONO,
    fontScale: Float = 1f,
    density: LayoutDensityOption = LayoutDensityOption.COMFORTABLE,
    isRtl: Boolean = true,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemIsDark = isSystemInDarkTheme()
    val colorScheme = colorSchemeFor(themeMode, context, systemIsDark)
    val extendedColors = extendedColorsFor(themeMode, colorScheme, systemIsDark)
    val baseSpec = designLanguage.toSpec()
    val designSpec = baseSpec.copy(
        contentPaddingScale = baseSpec.contentPaddingScale * density.paddingMultiplier
    )
    val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val haptics = rememberAppHaptics(enabled = hapticsEnabled)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDir,
        LocalStepLearnColors provides extendedColors,
        LocalDesignLanguageSpec provides designSpec,
        LocalCodeFontFamily provides codeFontOption.resolveFontFamily(),
        LocalLayoutDensity provides density,
        LocalAppHaptics provides haptics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildStepLearnTypography(
                uiFontFamily = fontOption.resolveFontFamily(),
                scale = fontScale
            ),
            shapes = designSpec.toMaterialShapes(),
            content = content
        )
    }
}
