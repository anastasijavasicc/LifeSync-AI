package com.lifesync.ai.ui.insights

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.history.LifeSyncHistoryStore
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import com.lifesync.ai.data.local.WellbeingPredictionStore
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Observed data only. Missing measurements are represented by null, never by zero. */
data class InsightDay(
    val date: LocalDate,
    val steps: Long? = null,
    val sleepMinutes: Long? = null,
    val heartRate: Long? = null,
    val oxygen: Double? = null,
    val mood: Int? = null,
    val energy: Int? = null,
    val stress: Int? = null
)

data class InsightsOverviewState(
    val days: List<InsightDay> = emptyList(),
    val outlooks: List<WellbeingPredictionStore.Entry> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
)

/** This is deliberately separate from the legacy Open-Play prediction history. */
class InsightsOverviewViewModel(private val context: Context) : ViewModel() {
    private val mutable = MutableStateFlow(InsightsOverviewState())
    val state = mutable.asStateFlow()
    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            try {
                val fresh = withContext(Dispatchers.IO) { loadObservedHistory() }
                mutable.value = fresh
            } catch (e: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = e.message ?: "Unable to load history")
            }
        }
    }

    private fun loadObservedHistory(): InsightsOverviewState {
        val today = LocalDate.now()
        val start = today.minusDays(89)
        data class MutableRow(
            var steps: Long? = null, var sleep: Long? = null,
            var heart: Long? = null, var oxygen: Double? = null,
            var mood: Int? = null, var energy: Int? = null, var stress: Int? = null
        )
        val map = (0L..89L).associate { i -> today.minusDays(i) to MutableRow() }.toMutableMap()
        LifeSyncHistoryStore(context).use { store ->
            store.readableDatabase.rawQuery(
                "SELECT date, steps, sleep_minutes, heart_rate_bpm, spo2_percent FROM health_history WHERE date BETWEEN ? AND ?",
                arrayOf(start.toString(), today.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val day = runCatching { LocalDate.parse(c.getString(0)) }.getOrNull() ?: continue
                    val row = map[day] ?: continue
                    if (!c.isNull(1)) row.steps = c.getLong(1)
                    if (!c.isNull(2)) row.sleep = c.getLong(2)
                    if (!c.isNull(3)) row.heart = c.getLong(3)
                    if (!c.isNull(4)) row.oxygen = c.getDouble(4)
                }
            }
        }
        // daily_checkin contains user-submitted records. The synthetic
        // questionnaire_history table is never queried by this screen.
        CheckInDatabaseHelper(context).use { store ->
            store.readableDatabase.rawQuery(
                "SELECT date,mood,energy,stress FROM daily_checkin WHERE date BETWEEN ? AND ?",
                arrayOf(start.toString(), today.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val day = runCatching { LocalDate.parse(c.getString(0)) }.getOrNull() ?: continue
                    val row = map[day] ?: continue
                    if (!c.isNull(1)) row.mood = c.getInt(1)
                    if (!c.isNull(2)) row.energy = c.getInt(2)
                    if (!c.isNull(3)) row.stress = c.getInt(3)
                }
            }
        }
        val predictions = WellbeingPredictionStore(context).use { it.recent(365) }
        val days = map.keys.sorted().map { date ->
            val row = map.getValue(date)
            InsightDay(date, row.steps, row.sleep, row.heart, row.oxygen, row.mood, row.energy, row.stress)
        }
        return InsightsOverviewState(days, predictions.sortedBy { it.assessmentDate }, loading = false)
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(InsightsOverviewViewModel::class.java))
                return InsightsOverviewViewModel(context.applicationContext) as T
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
