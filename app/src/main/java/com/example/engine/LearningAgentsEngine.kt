package com.example.engine

import com.example.model.TrackId

enum class LearnerMasteryTier(
    val id: String,
    val labelAr: String,
    val subtitleAr: String
) {
    GUIDED(
        id = "guided",
        labelAr = "تطبيق موجّه",
        subtitleAr = "تركيز على بناء الأساسيات خطوة بخطوة مع تلميحات مباشرة"
    ),
    REVIEWED(
        id = "reviewed",
        labelAr = "تطبيق مع مراجعة",
        subtitleAr = "تثبيت المفاهيم وتقليل الأخطاء المتكررة عبر التكرار المتباعد"
    ),
    INDEPENDENT(
        id = "independent",
        labelAr = "تطبيق مستقل",
        subtitleAr = "بناء حلول متكاملة بثقة مع مراجعات ذكية سريعة للمفاهيم العميقة"
    )
}

data class DailyCoachPlanItem(
    val titleAr: String,
    val reasonAr: String,
    val trackId: TrackId,
    val lessonId: String?,
    val estimatedMinutes: Int,
    val isMicroDrillRecommended: Boolean = false
)

data class DailyFiveMinutePlan(
    val headlineAr: String = "خطوتك القادمة · 5 دقائق",
    val tier: LearnerMasteryTier = LearnerMasteryTier.GUIDED,
    val averageMasteryPercent: Int = 0,
    val dueConceptsCount: Int = 0,
    val weakestErrorFamily: ErrorFamily? = null,
    val primaryAction: DailyCoachPlanItem = DailyCoachPlanItem(
        titleAr = "ابدأ أول خطوة عملية في HTML",
        reasonAr = "بناء أول وسم وتجربة المعاينة الفورية يرسّخ الفهم بسرعة.",
        trackId = TrackId.HTML,
        lessonId = null,
        estimatedMinutes = 5
    ),
    val streakDays: Int = 1
)

/**
 * Coordinates FSRS mastery memory + 15 error-family analytics to classify the learner's tier
 * and generate a personalized daily "خطوتك القادمة · 5 دقائق" plan 100% offline.
 */
object LearningAgentsEngine {

    fun classifyTier(
        completedStepsCount: Int,
        completedLessonsCount: Int,
        cards: List<FsrsCardState>,
        errorCounts: Map<ErrorFamily, Int>,
        nowEpochMs: Long
    ): LearnerMasteryTier {
        val avgRetention = computeAverageMastery(cards, nowEpochMs)
        val totalErrors = errorCounts.values.sum()
        val errorRate = if (completedStepsCount > 0) {
            totalErrors.toDouble() / completedStepsCount.toDouble()
        } else {
            1.0
        }

        return when {
            completedLessonsCount >= 10 && avgRetention >= 0.78 && errorRate <= 0.45 ->
                LearnerMasteryTier.INDEPENDENT

            completedStepsCount >= 8 || completedLessonsCount >= 2 ->
                LearnerMasteryTier.REVIEWED

            else -> LearnerMasteryTier.GUIDED
        }
    }

    fun computeAverageMastery(cards: List<FsrsCardState>, nowEpochMs: Long): Double {
        if (cards.isEmpty()) return 0.0
        return cards.map { FsrsScheduler.retrievability(it, nowEpochMs) }.average().coerceIn(0.0, 1.0)
    }

    fun findWeakestErrorFamily(errorCounts: Map<ErrorFamily, Int>): ErrorFamily? {
        return errorCounts.entries
            .filter { it.value > 0 }
            .maxByOrNull { it.value }
            ?.key
    }

    fun buildDailyFiveMinutePlan(
        cards: List<FsrsCardState>,
        errorCounts: Map<ErrorFamily, Int>,
        completedStepsCount: Int,
        completedLessonsCount: Int,
        lastTrackId: TrackId,
        lastLessonId: String?,
        streakDays: Int,
        nowEpochMs: Long
    ): DailyFiveMinutePlan {
        val tier = classifyTier(
            completedStepsCount = completedStepsCount,
            completedLessonsCount = completedLessonsCount,
            cards = cards,
            errorCounts = errorCounts,
            nowEpochMs = nowEpochMs
        )
        val avgPercent = (computeAverageMastery(cards, nowEpochMs) * 100.0).toInt().coerceIn(0, 100)
        val dueCards = cards
            .filter { FsrsScheduler.isDue(it, nowEpochMs) || FsrsScheduler.retrievability(it, nowEpochMs) < 0.78 }
            .sortedByDescending { FsrsScheduler.urgencyScore(it, nowEpochMs) }

        val weakestFamily = findWeakestErrorFamily(errorCounts)
        val mostUrgentCard = dueCards.firstOrNull()

        val primaryItem = when {
            mostUrgentCard != null -> {
                val retentionPct = (FsrsScheduler.retrievability(mostUrgentCard, nowEpochMs) * 100).toInt()
                DailyCoachPlanItem(
                    titleAr = "راجع: ${mostUrgentCard.titleAr}",
                    reasonAr = "ذاكرة هذا المفهوم وصلت إلى $retentionPct% — مراجعة 5 دقائق الآن تثبّته لأسابيع.",
                    trackId = mostUrgentCard.trackId,
                    lessonId = mostUrgentCard.conceptId,
                    estimatedMinutes = 5,
                    isMicroDrillRecommended = false
                )
            }

            weakestFamily != null -> {
                val targetTrack = suggestTrackForFamily(weakestFamily, lastTrackId)
                DailyCoachPlanItem(
                    titleAr = "تحدٍّ سريع لعلاج: ${weakestFamily.labelAr}",
                    reasonAr = "تكرّر هذا النمط في جلساتك السابقة؛ جولة 60 ثانية سريعة ستتقنه فورًا.",
                    trackId = targetTrack,
                    lessonId = lastLessonId,
                    estimatedMinutes = 3,
                    isMicroDrillRecommended = true
                )
            }

            else -> {
                DailyCoachPlanItem(
                    titleAr = "استكمل مسار ${lastTrackId.titleAr}",
                    reasonAr = "خطوة عملية واحدة يوميًا تحافظ على سلسلتك وتبني ذاكرة برمجية متينة.",
                    trackId = lastTrackId,
                    lessonId = lastLessonId,
                    estimatedMinutes = 5,
                    isMicroDrillRecommended = false
                )
            }
        }

        return DailyFiveMinutePlan(
            headlineAr = "خطوتك القادمة · 5 دقائق",
            tier = tier,
            averageMasteryPercent = avgPercent,
            dueConceptsCount = dueCards.size,
            weakestErrorFamily = weakestFamily,
            primaryAction = primaryItem,
            streakDays = streakDays.coerceAtLeast(1)
        )
    }

    private fun suggestTrackForFamily(family: ErrorFamily, fallback: TrackId): TrackId = when (family) {
        ErrorFamily.HTML_TAG -> TrackId.HTML
        ErrorFamily.CSS_PROPERTY -> TrackId.CSS
        ErrorFamily.JS_FUNCTION -> TrackId.JS
        ErrorFamily.ANGULAR_SIGNAL, ErrorFamily.ANGULAR_CONTROL_FLOW -> TrackId.ANGULAR
        ErrorFamily.SQL_CLAUSE -> TrackId.DATABASE
        ErrorFamily.CSHARP_TYPE -> TrackId.CSHARP
        else -> fallback
    }
}
