
package com.lifesync.ai.ui.activity

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lifesync.ai.domain.repository.WellbeingRepository
import java.time.LocalDate
import kotlin.math.roundToInt

class ActivityViewModel(
    private val repository: WellbeingRepository
) : ViewModel() {

    private val today = LocalDate.now()

    private val weeklyData = repository.getDataForPeriod(
        startDate = today.minusDays(6),
        endDate = today
    )

    var uiState by mutableStateOf(
        ActivityUiState(
            selectedDate = today,
            weeklyData = weeklyData,
            selectedDay = weeklyData.find {
                it.date == today
            },
            averageSleepMinutes = weeklyData
                .map { it.sleepMinutes }
                .averageOrZero()
                .roundToInt(),
            averageSteps = weeklyData
                .map { it.steps }
                .averageOrZero()
                .roundToInt()
        )
    )
        private set

    fun selectDate(date: LocalDate) {
        val selected = uiState.weeklyData.find {
            it.date == date
        } ?: return

        uiState = uiState.copy(
            selectedDate = date,
            selectedDay = selected
        )
    }

    class Factory(
        private val repository: WellbeingRepository
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (modelClass.isAssignableFrom(
                    ActivityViewModel::class.java
                )
            ) {
                return ActivityViewModel(repository) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}

private fun List<Int>.averageOrZero(): Double =
    if (isEmpty()) 0.0 else average()
