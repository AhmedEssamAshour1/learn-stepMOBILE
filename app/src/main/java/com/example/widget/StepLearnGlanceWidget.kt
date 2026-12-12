package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity

/**
 * Learn Step ("خطوة للتعلم") Dark OLED Forest Home Screen Widget powered by Jetpack Glance.
 * Shows Daily Streak, Earned Stars, "خطوتك التالية" lesson title, and a Deep Link button directly to the lesson.
 */
class StepLearnGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = StepLearnWidgetStore.readSnapshot(context)

        val deepLinkIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = StepLearnDeepLink.buildLessonUri(snapshot.trackId, snapshot.lessonId)
            putExtra(StepLearnDeepLink.EXTRA_TRACK_ID, snapshot.trackId.id)
            putExtra(StepLearnDeepLink.EXTRA_LESSON_ID, snapshot.lessonId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            StepLearnWidgetContent(
                snapshot = snapshot,
                deepLinkIntent = deepLinkIntent
            )
        }
    }
}

@Composable
private fun StepLearnWidgetContent(
    snapshot: WidgetSnapshot,
    deepLinkIntent: Intent
) {
    // Classic OLED Forest Identity Palette
    val bgDeep = Color(0xFF090F0C)
    val surfaceCard = Color(0xFF16261E)
    val emerald = Color(0xFF2BB07F)
    val limeAction = Color(0xFFBBF268)
    val onLime = Color(0xFF09140D)
    val amberBadge = Color(0xFFF2B84B)
    val amberSurface = Color(0xFF2A2414)
    val emeraldSurface = Color(0xFF103025)
    val textPrimary = Color(0xFFEAF4EE)
    val textSecondary = Color(0xFF8FA89B)

    val launchAction = actionStartActivity(deepLinkIntent)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(ColorProvider(bgDeep))
            .clickable(launchAction)
            .padding(14.dp)
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Top
        ) {
            // Top Row: Brand Title + Streak & Stars Chips
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "خطوة للتعلم",
                    style = TextStyle(
                        color = ColorProvider(emerald),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = GlanceModifier.defaultWeight())

                // Streak Pill
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(999.dp)
                        .background(ColorProvider(emeraldSurface))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "سلسلة ${snapshot.streakDays} يوم",
                        style = TextStyle(
                            color = ColorProvider(emerald),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                // Stars Pill
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(999.dp)
                        .background(ColorProvider(amberSurface))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${snapshot.totalStars} نجمة",
                        style = TextStyle(
                            color = ColorProvider(amberBadge),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // Middle Card: Next Step Info
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(14.dp)
                    .background(ColorProvider(surfaceCard))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "خطوتك التالية · ${snapshot.trackId.titleAr}",
                    style = TextStyle(
                        color = ColorProvider(textSecondary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = snapshot.lessonTitle,
                    style = TextStyle(
                        color = ColorProvider(textPrimary),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // Direct Deep Link CTA Button
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(12.dp)
                    .background(ColorProvider(limeAction))
                    .clickable(launchAction)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "استكمل الدرس الآن",
                    style = TextStyle(
                        color = ColorProvider(onLime),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class StepLearnGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StepLearnGlanceWidget()
}
