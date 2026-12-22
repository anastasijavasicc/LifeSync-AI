
package com.lifesync.ai.ui.dashboard

import com.lifesync.ai.domain.model.DailyWellbeingData
import com.lifesync.ai.domain.model.WellbeingScore
import java.time.LocalDate

data class DashboardUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val availableDates: List<LocalDate> = emptyList(),
    val dailyData: DailyWellbeingData? = null,
    val wellbeingScore: WellbeingScore? = null
)
