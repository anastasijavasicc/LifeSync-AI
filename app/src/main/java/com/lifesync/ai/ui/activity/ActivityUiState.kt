
package com.lifesync.ai.ui.activity

import com.lifesync.ai.domain.model.DailyWellbeingData
import java.time.LocalDate

data class ActivityUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weeklyData: List<DailyWellbeingData> = emptyList(),
    val selectedDay: DailyWellbeingData? = null,
    val averageSleepMinutes: Int = 0,
    val averageSteps: Int = 0
)
