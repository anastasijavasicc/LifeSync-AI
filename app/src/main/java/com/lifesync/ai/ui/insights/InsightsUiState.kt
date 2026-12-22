
package com.lifesync.ai.ui.insights

import com.lifesync.ai.domain.model.DailyWellbeingData
import com.lifesync.ai.domain.model.WellbeingScore
import com.lifesync.ai.domain.model.HabitInsight
import java.time.LocalDate

data class InsightsUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val availableDates: List<LocalDate> = emptyList(),
    val dailyData: DailyWellbeingData? = null,
    val wellbeingScore: WellbeingScore? = null,
    val insights: List<HabitInsight> = emptyList()
)
