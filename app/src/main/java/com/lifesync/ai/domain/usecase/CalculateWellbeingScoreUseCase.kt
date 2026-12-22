
package com.lifesync.ai.domain.usecase

import com.lifesync.ai.domain.model.DailyWellbeingData
import com.lifesync.ai.domain.model.WellbeingScore
import kotlin.math.roundToInt

class CalculateWellbeingScoreUseCase {

    operator fun invoke(
        data: DailyWellbeingData
    ): WellbeingScore {

        val sleepScore = calculateSleepScore(
            data.sleepMinutes
        )

        val activityScore = calculateActivityScore(
            data.steps
        )

        val digitalScore = calculateDigitalScore(
            screenTimeMinutes = data.screenTimeMinutes,
            socialMediaMinutes = data.socialMediaMinutes
        )

        val totalScore = (
                sleepScore * 0.40 +
                        activityScore * 0.35 +
                        digitalScore * 0.25
                ).roundToInt()

        return WellbeingScore(
            totalScore = totalScore,
            sleepScore = sleepScore,
            activityScore = activityScore,
            digitalScore = digitalScore
        )
    }

    private fun calculateSleepScore(
        minutes: Int
    ): Int {

        val score = when {

            // Manje od 7 sati
            minutes < 420 -> {
                minutes / 420.0 * 100.0
            }

            // Između 7 i 9 sati
            minutes <= 540 -> {
                100.0
            }

            // Više od 9 sati
            else -> {
                100.0 -
                        (minutes - 540) / 180.0 * 100.0
            }
        }

        return score
            .roundToInt()
            .coerceIn(0, 100)
    }

    private fun calculateActivityScore(
        steps: Int
    ): Int {

        val targetSteps = 8000

        return (
                steps.coerceAtLeast(0)
                    .toDouble() / targetSteps * 100.0
                )
            .roundToInt()
            .coerceIn(0, 100)
    }

    private fun calculateDigitalScore(
        screenTimeMinutes: Int,
        socialMediaMinutes: Int
    ): Int {

        val screenScore = decreasingScore(
            value = screenTimeMinutes,
            idealMaximum = 120,
            minimumScoreAt = 360
        )

        val socialScore = decreasingScore(
            value = socialMediaMinutes,
            idealMaximum = 60,
            minimumScoreAt = 240
        )

        return (
                screenScore * 0.70 +
                        socialScore * 0.30
                )
            .roundToInt()
            .coerceIn(0, 100)
    }

    private fun decreasingScore(
        value: Int,
        idealMaximum: Int,
        minimumScoreAt: Int
    ): Double {

        return when {
            value <= idealMaximum -> 100.0

            value >= minimumScoreAt -> 0.0

            else -> {
                val range =
                    minimumScoreAt - idealMaximum

                val excess =
                    value - idealMaximum

                100.0 - excess.toDouble() / range * 100.0
            }
        }
    }
}
