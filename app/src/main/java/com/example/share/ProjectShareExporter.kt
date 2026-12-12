package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.Lesson
import com.example.model.TrackId
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-permission Android Share Sheet exporter using `FileProvider` inside `cacheDir/shared_exports/`.
 * Supports:
 * 1) Real `.zip` archive export of a learner's lesson code + README.
 * 2) High-DPI dark botanical PNG Achievement Card rendered cleanly on Android Canvas (zero emojis).
 */
object ProjectShareExporter {

    private const val EXPORTS_DIR_NAME = "shared_exports"

    fun sanitizeFileName(raw: String, fallback: String = "steplearn_project"): String {
        val cleaned = raw.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .replace(Regex("_+\\."), ".")
            .trim('_', '.')
        return cleaned.ifBlank { fallback }.take(64)
    }

    /**
     * Pure JVM-testable ZIP packager bundling the learner's code file and an Arabic/English README.txt.
     */
    fun createProjectZipBytes(
        fileName: String,
        code: String,
        lessonTitle: String,
        trackId: TrackId,
        learnerName: String
    ): ByteArray {
        val safeCodeName = sanitizeFileName(fileName, fallback = "solution.txt")
        val readmeContent = buildString {
            appendLine("StepLearn (خطوة للتعلم) — تصدير مشروع عملي")
            appendLine("=========================================")
            appendLine("المتعلّم: $learnerName")
            appendLine("المسار: ${trackId.titleAr} (${trackId.shortCode})")
            appendLine("الدرس: $lessonTitle")
            appendLine("الملف: $safeCodeName")
            appendLine()
            appendLine("تم التصدير محليًا بالكامل من تطبيق خطوة للتعلم بدون إنترنت.")
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry(safeCodeName))
            zos.write(code.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("README.txt"))
            zos.write(readmeContent.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    fun buildAchievementSummaryText(
        learnerName: String,
        headlineAr: String,
        trackId: TrackId?,
        earnedStars: Int,
        streakDays: Int,
        completedLessons: Int
    ): String {
        val trackSuffix = trackId?.let { " في مسار ${it.titleAr}" }.orEmpty()
        return buildString {
            appendLine("إنجاز جديد في تطبيق خطوة للتعلم (StepLearn)")
            appendLine("المتعلّم: $learnerName")
            appendLine("$headlineAr$trackSuffix")
            append("النجوم: $earnedStars | السلسلة: $streakDays يوم | الدروس المكتملة: $completedLessons")
        }
    }

    fun shareLessonProjectZip(
        context: Context,
        lesson: Lesson,
        code: String,
        learnerName: String
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
        val zipBase = sanitizeFileName("${lesson.trackId.id}_${lesson.id}", fallback = "steplearn_lesson")
        val zipFile = File(dir, "$zipBase.zip")
        val bytes = createProjectZipBytes(
            fileName = lesson.fileName,
            code = code,
            lessonTitle = lesson.title,
            trackId = lesson.trackId,
            learnerName = learnerName
        )
        zipFile.writeBytes(bytes)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "مشروع ${lesson.title} — خطوة للتعلم")
            putExtra(Intent.EXTRA_TEXT, "كود مشروع «${lesson.title}» (${lesson.trackId.titleAr}) من تطبيق خطوة للتعلم.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_project_chooser)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareAchievementCard(
        context: Context,
        learnerName: String,
        headlineAr: String,
        trackId: TrackId?,
        earnedStars: Int,
        streakDays: Int,
        completedLessons: Int
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
        val pngFile = File(dir, "steplearn_achievement_${System.currentTimeMillis()}.png")

        val bitmap = renderAchievementCardBitmap(
            learnerName = learnerName,
            headlineAr = headlineAr,
            trackId = trackId,
            earnedStars = earnedStars,
            streakDays = streakDays,
            completedLessons = completedLessons
        )
        FileOutputStream(pngFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pngFile)
        val summary = buildAchievementSummaryText(
            learnerName = learnerName,
            headlineAr = headlineAr,
            trackId = trackId,
            earnedStars = earnedStars,
            streakDays = streakDays,
            completedLessons = completedLessons
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "بطاقة إنجاز — خطوة للتعلم")
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_achievement_chooser)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Renders a crisp 1080x620 Calm Botanical Code Studio dark achievement card (zero emojis).
     */
    private fun renderAchievementCardBitmap(
        learnerName: String,
        headlineAr: String,
        trackId: TrackId?,
        earnedStars: Int,
        streakDays: Int,
        completedLessons: Int
    ): Bitmap {
        val width = 1080
        val height = 620
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Deep OLED Forest gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#090F0C"),
                    Color.parseColor("#112119"),
                    Color.parseColor("#172D23")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 44f, 44f, bgPaint)

        // Outer emerald border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.parseColor("#2BB07F")
        }
        canvas.drawRoundRect(RectF(20f, 20f, width - 20f, height - 20f), 36f, 36f, borderPaint)

        // Top brand pill
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#163529") }
        canvas.drawRoundRect(RectF(620f, 56f, 1020f, 118f), 31f, 31f, pillBg)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BBF268")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("خطوة للتعلم · StepLearn", 820f, 97f, brandPaint)

        // Geometric 5-point vector star badge (left side)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#262212") }
        canvas.drawCircle(140f, 130f, 64f, badgeBg)
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2B84B") }
        canvas.drawPath(buildStarPath(cx = 140f, cy = 130f, outerR = 38f, innerR = 17f), starPaint)

        // Main achievement headline (right-aligned for Arabic RTL)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAF4EE")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(headlineAr.take(36), 1016f, 224f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8FA89B")
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        val trackText = trackId?.let { "مسار ${it.titleAr} (${it.shortCode})" } ?: "مسارات البرمجة العملية الستة"
        canvas.drawText("$learnerName · $trackText", 1016f, 282f, subPaint)

        // Three KPI Metric Cards along bottom
        val metrics = listOf(
            Triple("النجوم المكتسبة", "$earnedStars", "#F2B84B"),
            Triple("سلسلة الأيام", "$streakDays يوم", "#2BB07F"),
            Triple("الدروس المكتملة", "$completedLessons", "#BBF268")
        )
        val cardW = 296f
        val cardGap = 32f
        val startX = 64f
        val cardTop = 360f
        val cardBottom = 532f

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#13211A") }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#2A4538")
        }
        val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8FA89B")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val metricValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 46f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        metrics.forEachIndexed { i, (label, value, hex) ->
            val left = startX + i * (cardW + cardGap)
            val rect = RectF(left, cardTop, left + cardW, cardBottom)
            canvas.drawRoundRect(rect, 24f, 24f, cardBgPaint)
            canvas.drawRoundRect(rect, 24f, 24f, cardStrokePaint)

            metricValuePaint.color = Color.parseColor(hex)
            canvas.drawText(value, left + cardW / 2f, cardTop + 82f, metricValuePaint)
            canvas.drawText(label, left + cardW / 2f, cardTop + 132f, metricLabelPaint)
        }

        // Footer tagline
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D897A")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تعلّم البرمجة بالتجربة خطوة بخطوة · يعمل محليًا بدون إنترنت", width / 2f, 582f, footerPaint)

        return bmp
    }

    private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
        val path = Path()
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + i * (PI / 5.0)
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
