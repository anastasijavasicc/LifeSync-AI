
package com.lifesync.ai.ui.activity

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.wearable.DailyHistoryPoint
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import com.lifesync.ai.data.wearable.HealthHistoryDataSource
import com.lifesync.ai.data.wearable.WearableSnapshot
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HistoryMode {
    LAST_7,
    LAST_30,
    MONTH
}

data class ActivityHistoryUiState(
    val mode: HistoryMode = HistoryMode.LAST_7,
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val days: List<DailyHistoryPoint> = emptyList(),
    val selectedDetails: WearableSnapshot? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class ActivityHistoryViewModel(
    context: Context
) : ViewModel() {

    private val history = HealthHistoryDataSource(context)
    private val health = HealthConnectDataSource(context)

    private val _state = MutableStateFlow(
        ActivityHistoryUiState()
    )

    val state = _state.asStateFlow()

    private var loadJob: Job? = null
    private var detailJob: Job? = null

    init {
        refresh()
    }

    fun setMode(mode: HistoryMode) {
        _state.value = _state.value.copy(
            mode = mode,
            month = YearMonth.now(),
            selectedDate = LocalDate.now()
        )
        refresh()
    }

    fun changeMonth(offset: Long) {
        val newMonth = _state.value.month.plusMonths(offset)

        if (newMonth.isAfter(YearMonth.now())) return

        val selectedDay = if (
            newMonth == YearMonth.now()
        ) {
            LocalDate.now()
        } else {
            newMonth.atEndOfMonth()
        }

        _state.value = _state.value.copy(
            mode = HistoryMode.MONTH,
            month = newMonth,
            selectedDate = selectedDay
        )

        refresh()
    }

    fun selectDate(date: LocalDate) {
        if (_state.value.days.none { it.date == date }) {
            return
        }

        _state.value = _state.value.copy(
            selectedDate = date,
            selectedDetails = null
        )

        loadDetails(date)
    }

    fun refresh() {
        loadJob?.cancel()
        detailJob?.cancel()

        val today = LocalDate.now()
        val current = _state.value

        val firstDay = when (current.mode) {
            HistoryMode.LAST_7 -> today.minusDays(6)
            HistoryMode.LAST_30 -> today.minusDays(29)
            HistoryMode.MONTH -> current.month.atDay(1)
        }

        val lastDay = when (current.mode) {
            HistoryMode.MONTH ->
                minOf(current.month.atEndOfMonth(), today)
            else -> today
        }

        val selectedDate = if (
            current.selectedDate in firstDay..lastDay
        ) {
            current.selectedDate
        } else {
            lastDay
        }

        _state.value = current.copy(
            selectedDate = selectedDate,
            days = emptyList(),
            selectedDetails = null,
            loading = true,
            error = null
        )

        loadJob = viewModelScope.launch {
            try {
                val days = withContext(Dispatchers.IO) {
                    history.readHistory(firstDay, lastDay)
                }

                _state.value = _state.value.copy(
                    days = days,
                    loading = false
                )

                loadDetails(selectedDate)

            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message
                        ?: "Could not load history."
                )
            }
        }
    }

    private fun loadDetails(date: LocalDate) {
        detailJob?.cancel()

        detailJob = viewModelScope.launch {
            try {
                val details = withContext(Dispatchers.IO) {
                    health.readDay(date)
                }

                if (_state.value.selectedDate == date) {
                    _state.value = _state.value.copy(
                        selectedDetails = details
                    )
                }

            } catch (_: Exception) {
                // Grafikoni ostaju dostupni i ako
                // detaljna merenja nisu dostupna.
            }
        }
    }

    class Factory(
        private val context: Context
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (
                modelClass.isAssignableFrom(
                    ActivityHistoryViewModel::class.java
                )
            ) {
                return ActivityHistoryViewModel(
                    context.applicationContext
                ) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
