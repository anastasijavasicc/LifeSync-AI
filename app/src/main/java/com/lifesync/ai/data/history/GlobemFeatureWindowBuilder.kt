package com.lifesync.ai.data.history

import android.content.Context
import java.time.LocalDate

/** GLOBEM v1 experiment used the SEVEN calendar days preceding the EMA day.
 * This builder only assembles observations; it does not pretend to run a trained model.
 */
class GlobemFeatureWindowBuilder(private val context: Context) {

    enum class Feature(val trainingName: String) {
        STEPS_AVG("steps_avg"),
        ACTIVE_DURATION("steps_active_duration"),
        SLEEP_DURATION("sleep_duration"),
        SLEEP_EFFICIENCY("sleep_efficiency"),
        SCREEN_UNLOCK_DURATION("screen_unlock_duration"),
        SCREEN_UNLOCK_COUNT("screen_unlock_count")
    }

    data class DayFeatures(
        val date: LocalDate,
        val values: Map<Feature, Double?>
    )

    data class Window(
        /** Assessment date, NOT one of the 7 input days. */
        val assessmentDate: LocalDate,
        val days: List<DayFeatures>
    ) {
        init { require(days.size == 7) }

        fun observedDays(feature: Feature): Int =
            days.count { it.values[feature] != null }

        fun missingFeatures(): List<String> = Feature.entries
            .filter { observedDays(it) < days.size }
            .map { it.trainingName }

        /** Strict model gating: do not silently impute until we export
         * and validate the exact training-time preprocessing pipeline.
         */
        val isComplete: Boolean get() = missingFeatures().isEmpty()
    }

    fun build(assessmentDate: LocalDate = LocalDate.now()): Window {
        require(!assessmentDate.isAfter(LocalDate.now().plusDays(1)))
        LifeSyncHistoryStore(context).use { store ->
            val days = (7 downTo 1).map { offset ->
                val date = assessmentDate.minusDays(offset.toLong())
                val source = store.globemDay(date)
                DayFeatures(
                    date,
                    mapOf(
                        Feature.STEPS_AVG to source.steps?.toDouble(),
                        Feature.ACTIVE_DURATION to source.activeDurationMinutes?.toDouble(),
                        Feature.SLEEP_DURATION to source.sleepMinutes?.toDouble(),
                        Feature.SLEEP_EFFICIENCY to source.sleepEfficiencyPercent,
                        Feature.SCREEN_UNLOCK_DURATION to source.unlockDurationMinutes?.toDouble(),
                        Feature.SCREEN_UNLOCK_COUNT to source.unlockCount?.toDouble()
                    )
                )
            }
            return Window(assessmentDate, days)
        }
    }
}
