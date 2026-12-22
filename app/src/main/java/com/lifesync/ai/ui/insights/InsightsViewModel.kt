
package com.lifesync.ai.ui.insights

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lifesync.ai.domain.repository.WellbeingRepository
import com.lifesync.ai.domain.usecase.CalculateWellbeingScoreUseCase
import com.lifesync.ai.domain.usecase.GenerateInsightsUseCase
import java.time.LocalDate

class InsightsViewModel(
    private val repository: WellbeingRepository,
    private val calculateScore: CalculateWellbeingScoreUseCase,
    private val generateInsights: GenerateInsightsUseCase
) : ViewModel() {

    private val today = LocalDate.now()

    private val availableDates =
        (6L downTo 0L).map { today.minusDays(it) }

    var uiState by mutableStateOf(
        InsightsUiState(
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

        val recommendations =
            if (data != null && score != null) {
                generateInsights(data, score)
            } else {
                emptyList()
            }

        uiState = uiState.copy(
            selectedDate = date,
            dailyData = data,
            wellbeingScore = score,
            insights = recommendations
        )
    }

    class Factory(
        private val repository: WellbeingRepository,
        private val calculateScore: CalculateWellbeingScoreUseCase,
        private val generateInsights: GenerateInsightsUseCase
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {

            if (
                modelClass.isAssignableFrom(
                    InsightsViewModel::class.java
                )
            ) {
                return InsightsViewModel(
                    repository,
                    calculateScore,
                    generateInsights
                ) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
