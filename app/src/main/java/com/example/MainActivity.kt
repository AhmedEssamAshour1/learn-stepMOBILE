package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguageOption
import com.example.model.FontSizeOption
import com.example.model.TrackId
import com.example.ui.MainScaffold
import com.example.ui.StepLearnViewModel
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.LayoutDensityOption
import com.example.ui.theme.StepLearnTheme
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.resolveIsLight
import com.example.widget.StepLearnDeepLink

class MainActivity : ComponentActivity() {

    private val viewModel: StepLearnViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (savedInstanceState == null) {
            dispatchDeepLinkIfPresent(intent)
        }
        setContent {
            val learnerState by viewModel.learnerState.collectAsStateWithLifecycle()
            val weeklyCoachState by viewModel.weeklyCoachState.collectAsStateWithLifecycle()
            val totalStars = learnerState.earnedStars + weeklyCoachState.microDrillBonusStars
            val systemIsDark = isSystemInDarkTheme()

            val requestedPalette = ColorPalette.fromId(learnerState.themeModeId)
            val activePalette = if (AppearanceUnlockPolicy.isUnlocked(requestedPalette, totalStars)) {
                requestedPalette
            } else {
                ColorPalette.CLASSIC
            }
            val requestedDesign = DesignLanguage.fromId(learnerState.designLanguageId)
            val activeDesign = if (AppearanceUnlockPolicy.isUnlocked(requestedDesign, totalStars)) {
                requestedDesign
            } else {
                DesignLanguage.MATERIAL_EXPRESSIVE
            }
            val requestedUiFont = UiFontFamily.fromId(learnerState.fontFamilyId)
            val activeUiFont = if (AppearanceUnlockPolicy.isUnlocked(requestedUiFont, totalStars)) {
                requestedUiFont
            } else {
                UiFontFamily.CAIRO
            }
            val requestedCodeFont = CodeFontFamily.fromId(learnerState.codeFontFamilyId)
            val activeCodeFont = if (AppearanceUnlockPolicy.isUnlocked(requestedCodeFont, totalStars)) {
                requestedCodeFont
            } else {
                CodeFontFamily.JETBRAINS_MONO
            }
            val fontScale = FontSizeOption.fromId(learnerState.fontSizeId).scale
            val density = LayoutDensityOption.fromId(learnerState.densityId)
            val language = AppLanguageOption.fromId(learnerState.languageId)
            val resolvedIsLight = activePalette.resolveIsLight(systemIsDark)

            DisposableEffect(resolvedIsLight) {
                if (resolvedIsLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                }
                onDispose {}
            }

            StepLearnTheme(
                themeMode = activePalette,
                designLanguage = activeDesign,
                fontOption = activeUiFont,
                codeFontOption = activeCodeFont,
                fontScale = fontScale,
                density = density,
                isRtl = language.isRtl,
                hapticsEnabled = learnerState.hapticsEnabled
            ) {
                MainScaffold(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchDeepLinkIfPresent(intent)
    }

    private fun dispatchDeepLinkIfPresent(incoming: Intent?) {
        if (incoming == null) return
        val parsedFromUri = StepLearnDeepLink.parseUriString(incoming.data?.toString())
        if (parsedFromUri != null) {
            viewModel.handleDeepLink(parsedFromUri.trackId, parsedFromUri.lessonId)
            return
        }
        val extraTrack = incoming.getStringExtra(StepLearnDeepLink.EXTRA_TRACK_ID)
        if (!extraTrack.isNullOrBlank()) {
            val extraLesson = incoming.getStringExtra(StepLearnDeepLink.EXTRA_LESSON_ID)
            viewModel.handleDeepLink(TrackId.fromId(extraTrack), extraLesson)
        }
    }
}
