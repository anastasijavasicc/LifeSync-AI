package com.lifesync.ai.ml.recommendations

/** Explainable suggestions (not predictions from Ridge and not clinical advice). */
data class PersonalizedAdvice(
    val message: String,
    val source: String
)

object PersonalizedAdviceEngine {
    fun generate(
        steps: Long?,
        sleepMinutes: Long?,
        stress: Int,
        energy: Int,
        fatigue: Int,
        motivation: Int
    ): List<PersonalizedAdvice> {
        val suggestions = mutableListOf<PersonalizedAdvice>()

        if (stress >= 4) {
            suggestions += PersonalizedAdvice(
                "You reported high stress. Consider a short break or a calmer evening.",
                "Source: your check-in"
            )
        }
        if (energy <= 2 || fatigue >= 4) {
            suggestions += PersonalizedAdvice(
                "Your check-in suggests low energy or fatigue. Plan time to rest.",
                "Source: your check-in"
            )
        }
        // End-of-session sleep duration, not sleep efficiency or quality.
        if (sleepMinutes != null && sleepMinutes < 420) {
            suggestions += PersonalizedAdvice(
                "Your last recorded sleep session was under 7 hours. A regular bedtime may help.",
                "Source: Health Connect — sleep session ending today"
            )
        }
        // Treat today's steps as partial throughout the day.
        if (steps != null && steps < 8000) {
            suggestions += PersonalizedAdvice(
                "You have $steps recorded steps so far today. A comfortable walk could be an option if you feel up to it.",
                "Steps"
            )
        }
        if (motivation <= 2) {
            suggestions += PersonalizedAdvice(
                "If motivation feels low, choose just one small, achievable task.",
                "Source: your check-in"
            )
        }
        if (suggestions.isEmpty()) {
            suggestions += PersonalizedAdvice(
                "Keep checking in to discover patterns in your daily routine.",
                "Source: available check-in and wearable measurements"
            )
        }
        return suggestions.take(3)
    }
}
