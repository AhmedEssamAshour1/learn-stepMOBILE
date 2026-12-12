package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Calm Botanical Code Studio — Semantic Educational Colors (Dark)
val EduSuccess = Color(0xFF2BB07F)
val EduOnSuccess = Color(0xFF041C13)
val EduSuccessContainerDark = Color(0xFF143528)
val EduHintAmber = Color(0xFFF2B84B)
val EduOnHint = Color(0xFF241700)
val EduHintContainerDark = Color(0xFF332610)
val EduErrorCoral = Color(0xFFF27D72)
val EduOnError = Color(0xFF2B0D0A)
val EduErrorContainerDark = Color(0xFF381B19)

// Semantic Educational Colors (Light / Paper)
val EduSuccessLight = Color(0xFF15805B)
val EduSuccessContainerLight = Color(0xFFD9F3E8)
val EduHintLight = Color(0xFFB57609)
val EduHintContainerLight = Color(0xFFFCF0D4)
val EduErrorLight = Color(0xFFC4453B)
val EduErrorContainerLight = Color(0xFFFCE6E4)

// 1. Classic OLED Forest (Default — 0 stars)
val ClassicBg = Color(0xFF090F0C)
val ClassicSurfaceLow = Color(0xFF101B15)
val ClassicSurfaceMid = Color(0xFF16261E)
val ClassicSurfaceHigh = Color(0xFF1D3127)
val ClassicInk = Color(0xFFEAF4EE)
val ClassicMuted = Color(0xFF8FA89B)
val ClassicLine = Color(0xFF22372C)
val ClassicEmerald = Color(0xFF2BB07F)
val ClassicLime = Color(0xFFBBF268)
val ClassicOnLime = Color(0xFF09140D)

// 2. Botanical Emerald (0 stars)
val EmeraldBg = Color(0xFF0C1511)
val EmeraldSurfaceLow = Color(0xFF13221B)
val EmeraldSurfaceMid = Color(0xFF1A2F26)
val EmeraldSurfaceHigh = Color(0xFF223D31)
val EmeraldInk = Color(0xFFEAF5EF)
val EmeraldMuted = Color(0xFF8EAB9D)
val EmeraldLine = Color(0xFF254234)
val EmeraldPrimary = Color(0xFFA7F379)
val EmeraldSecondary = Color(0xFF34D399)

// 3. Ocean Midnight (0 stars)
val OceanBg = Color(0xFF071018)
val OceanSurfaceLow = Color(0xFF0E1B28)
val OceanSurfaceMid = Color(0xFF152739)
val OceanSurfaceHigh = Color(0xFF1D344A)
val OceanInk = Color(0xFFE8F2FA)
val OceanMuted = Color(0xFF8BA7BF)
val OceanLine = Color(0xFF223C56)
val OceanPrimary = Color(0xFF7CF0D6)
val OceanSecondary = Color(0xFF38BDF8)
val OceanOnPrimary = Color(0xFF061922)

// 4. Nebula Violet (5 stars)
val VioletBg = Color(0xFF0C0A15)
val VioletSurfaceLow = Color(0xFF151224)
val VioletSurfaceMid = Color(0xFF1F1A34)
val VioletSurfaceHigh = Color(0xFF2A2346)
val VioletInk = Color(0xFFF0ECFA)
val VioletMuted = Color(0xFF9F96B8)
val VioletLine = Color(0xFF332B54)
val VioletPrimary = Color(0xFFD6BCFA)
val VioletSecondary = Color(0xFFA78BFA)
val VioletOnPrimary = Color(0xFF160E29)

// 5. Warm Paper Light (12 stars)
val PaperBg = Color(0xFFF6F7F4)
val PaperSurfaceLow = Color(0xFFFFFFFF)
val PaperSurfaceMid = Color(0xFFEDF2EE)
val PaperSurfaceHigh = Color(0xFFE0EAE3)
val PaperInk = Color(0xFF142821)
val PaperMuted = Color(0xFF536B61)
val PaperLine = Color(0xFFCBE0D3)
val PaperPrimary = Color(0xFF0F766E)
val PaperSecondary = Color(0xFF1D8F63)
val PaperCodeBg = Color(0xFF121C17)

// 6. High-Contrast Graphite (20 stars)
val GraphiteBg = Color(0xFF050607)
val GraphiteSurfaceLow = Color(0xFF101215)
val GraphiteSurfaceMid = Color(0xFF191D22)
val GraphiteSurfaceHigh = Color(0xFF242930)
val GraphiteInk = Color(0xFFF7FAF8)
val GraphiteMuted = Color(0xFFA9B7B0)
val GraphiteLine = Color(0xFF353D46)
val GraphitePrimary = Color(0xFFE0FF66)
val GraphiteSecondary = Color(0xFF4FE3B5)
val GraphiteOnPrimary = Color(0xFF080A09)

// Track Identity Colors
val TrackHtmlColor = Color(0xFFE87A48)
val TrackCssColor = Color(0xFF4CA8F2)
val TrackJsColor = Color(0xFFF0C946)
val TrackAngularColor = Color(0xFFEA4C6A)
val TrackCSharpColor = Color(0xFFA77BF3)
val TrackDatabaseColor = Color(0xFF34C7A9)

@Immutable
data class StepLearnExtendedColors(
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surfaceMid: Color,
    val surfaceHigh: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val hint: Color,
    val onHint: Color,
    val hintContainer: Color,
    val educationalError: Color,
    val onEducationalError: Color,
    val educationalErrorContainer: Color,
    val codeSurface: Color,
    val codeInk: Color,
    val codeAccent: Color,
    val inlineCodeBg: Color,
    val isLight: Boolean
)
