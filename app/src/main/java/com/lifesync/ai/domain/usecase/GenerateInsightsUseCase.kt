
package com.lifesync.ai.domain.usecase

import com.lifesync.ai.domain.model.DailyWellbeingData
import com.lifesync.ai.domain.model.HabitInsight
import com.lifesync.ai.domain.model.InsightType
import com.lifesync.ai.domain.model.WellbeingScore

class GenerateInsightsUseCase {

    operator fun invoke(
        data: DailyWellbeingData,
        score: WellbeingScore
    ): List<HabitInsight> {

        val insights = mutableListOf<HabitInsight>()

        // 1. Analiza spavanja
        if (score.sleepScore < 70) {
            insights.add(
                HabitInsight(
                    type = InsightType.SLEEP,
                    title = "Focus on your sleep",
                    description =
                        "Your sleep duration was " +
                                formatMinutes(data.sleepMinutes) +
                                ". This is below our demo sleep target. " +
                                "Try keeping a consistent bedtime."
                )
            )
        }

        // 2. Analiza fizicke aktivnosti
        if (score.activityScore < 70) {
            insights.add(
                HabitInsight(
                    type = InsightType.ACTIVITY,
                    title = "Move a little more",
                    description =
                        "You completed ${data.steps} steps. " +
                                "A short walk could help you move " +
                                "closer to your daily activity goal."
                )
            )
        }

        // 3. Analiza digitalnih navika
        if (score.digitalScore < 70) {
            insights.add(
                HabitInsight(
                    type = InsightType.DIGITAL,
                    title = "Time for a screen break",
                    description =
                        "Your screen time was " +
                                formatMinutes(data.screenTimeMinutes) +
                                ", including " +
                                formatMinutes(data.socialMediaMinutes) +
                                " on social media. " +
                                "Consider taking a short break."
                )
            )
        }

        // 4. Pozitivan rezultat
        if (insights.isEmpty()) {
            insights.add(
                HabitInsight(
                    type = InsightType.POSITIVE,
                    title = "You're doing well!",
                    description =
                        "Your habits are within the " +
                                "selected demo targets. " +
                                "Keep building your daily routine!"
                )
            )
        }

        // Prvo prikazujemo oblast sa najnizim score-om
        return insights.sortedBy {
            when (it.type) {
                InsightType.SLEEP -> score.sleepScore
                InsightType.ACTIVITY -> score.activityScore
                InsightType.DIGITAL -> score.digitalScore
                InsightType.POSITIVE -> 100
            }
        }
    }

    private fun formatMinutes(minutes: Int): String {
        return "${minutes / 60}h ${minutes % 60}m"
    }
}
