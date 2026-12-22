package com.lifesync.ai.data.history

import java.time.LocalDate
import java.util.Locale

/** Export of observed daily data and explicitly labelled candidate proxies.
 * This is NOT a model input tensor and never substitutes a proxy for a trained feature.
 */
object GlobemInputExport {
    private fun decimal(value: Double?): String = value?.let {
        if (it.isFinite()) String.format(Locale.US, "%.6f", it) else ""
    } ?: ""

    private fun integer(value: Number?): String = value?.toString() ?: ""

    fun csv(window: GlobemFeatureWindowBuilder.Window, report: GlobemDiagnosticReport): String {
        val observed = report.days.associateBy { it.date }
        val header = listOf(
            "date", "steps_avg_observed", "steps_active_duration_verified_minutes",
            "sleep_duration_observed_minutes", "sleep_efficiency_verified_percent",
            "screen_unlock_duration_verified_minutes", "screen_unlock_count_verified",
            "android_unlock_events_candidate", "android_unlocked_duration_candidate_minutes",
            "exercise_session_candidate_minutes", "stage_based_sleep_ratio_candidate_percent"
        ).joinToString(",")
        val rows = window.days.map { day ->
            val diagnostic = observed[day.date]
            val values = day.values
            listOf(
                day.date.toString(),
                decimal(values[GlobemFeatureWindowBuilder.Feature.STEPS_AVG]),
                decimal(values[GlobemFeatureWindowBuilder.Feature.ACTIVE_DURATION]),
                decimal(values[GlobemFeatureWindowBuilder.Feature.SLEEP_DURATION]),
                decimal(values[GlobemFeatureWindowBuilder.Feature.SLEEP_EFFICIENCY]),
                decimal(values[GlobemFeatureWindowBuilder.Feature.SCREEN_UNLOCK_DURATION]),
                decimal(values[GlobemFeatureWindowBuilder.Feature.SCREEN_UNLOCK_COUNT]),
                integer(diagnostic?.androidUnlockEvents),
                integer(diagnostic?.observedUnlockedMinutes),
                integer(diagnostic?.exerciseSessionMinutes),
                decimal(diagnostic?.stageBasedSleepEfficiency)
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\n", postfix = "\n")
    }
}
