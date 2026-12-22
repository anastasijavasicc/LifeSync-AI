
package com.lifesync.ai.domain.model

import java.time.LocalDate

data class DailyCheckIn(
    val date: LocalDate,
    val mood: Int,
    val energy: Int,
    val stress: Int,
    val fatigue: Int,
    val motivation: Int
) {
    fun isValid(): Boolean =
        listOf(mood, energy, stress, fatigue, motivation)
            .all { it in 1..5 }
}
