
package com.lifesync.ai.ui.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lifesync.ai.domain.repository.WellbeingRepository
import com.lifesync.ai.domain.usecase.CalculateWellbeingScoreUseCase
import java.time.LocalDate

class DashboardViewModel(
    private val repository: WellbeingRepository,
    private val calculateScore: CalculateWellbeingScoreUseCase
) : ViewModel() {

    private val today = LocalDate.now()

    private val availableDates =
        (6L downTo 0L).map { today.minusDays(it) }

    var uiState by mutableStateOf(
        DashboardUiState(
            selectedDate = today,
            availableDates = availableDates
        )
    )
        private set

    init {
        selectDate(today)
    }

    fun selectDate(date: LocalDate) {

        if (date !in availableDates) return

        val data = repository.getDailyData(date)

        val score = data?.let {
            calculateScore(it)
        }

        uiState = uiState.copy(
            selectedDate = date,
            dailyData = data,
            wellbeingScore = score
        )
    }

    class Factory(
        private val repository: WellbeingRepository,
        private val calculateScore: CalculateWellbeingScoreUseCase
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (modelClass.isAssignableFrom(
                    DashboardViewModel::class.java
                )
            ) {
                return DashboardViewModel(
                    repository,
                    calculateScore
                ) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
