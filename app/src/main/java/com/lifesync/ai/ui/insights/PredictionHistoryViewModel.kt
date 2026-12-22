package com.lifesync.ai.ui.insights

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import com.lifesync.ai.data.local.MlCheckInRecord
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A prediction made on date D is compared only with the satisfaction entered on D+1. */
data class PredictionComparison(
    val predictionDate: LocalDate,
    val targetDate: LocalDate,
    val predicted: Double,
    val actual: Int?,
    val modelVersion: String
)

data class PredictionHistoryState(
    val comparisons: List<PredictionComparison> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class PredictionHistoryViewModel(
    private val database: CheckInDatabaseHelper
) : ViewModel() {
    private val _state = MutableStateFlow(PredictionHistoryState())
    val state = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val comparisons = withContext(Dispatchers.IO) {
                    val records: List<MlCheckInRecord> = database.getRecentMl(90)
                    val byDate = records.associateBy { it.date }
                    records.sortedBy { it.date }.map { record ->
                        val targetDate = record.date.plusDays(1)
                        PredictionComparison(
                            predictionDate = record.date,
                            targetDate = targetDate,
                            predicted = record.prediction,
                            actual = byDate[targetDate]?.satisfaction,
                            modelVersion = record.modelVersion
                        )
                    }
                }
                _state.value = PredictionHistoryState(
                    comparisons = comparisons,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = PredictionHistoryState(
                    isLoading = false,
                    error = e.message ?: "Could not load prediction history."
                )
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PredictionHistoryViewModel::class.java)) {
                return PredictionHistoryViewModel(
                    CheckInDatabaseHelper(context.applicationContext)
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
