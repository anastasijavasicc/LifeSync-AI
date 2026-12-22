
package com.lifesync.ai.domain.model

import java.time.LocalDate

data class DailyWellbeingData(
    val date: LocalDate,
    val sleepMinutes: Int,
    val steps: Int,
    val averageHeartRate: Int,
    val screenTimeMinutes: Int,
    val socialMediaMinutes: Int
)
