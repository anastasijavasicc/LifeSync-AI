
package com.lifesync.ai.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.screentime.AndroidUsageDataSource
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import com.lifesync.ai.data.wearable.WearableSnapshot
import com.lifesync.ai.data.history.LifeSyncHistoryStore
import com.lifesync.ai.data.history.HistorySync
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LiveDashboardUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val wearable: WearableSnapshot? = null,
    val screenTimeMinutes: Long? = null,
    val screenTimeTopApps: List<Pair<String, Long>> = emptyList(),
    val screenTimePartial: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

class LiveDashboardViewModel(
    context: Context
) : ViewModel() {

    private val appContext = context.applicationContext

    private val healthSource =
        HealthConnectDataSource(context.applicationContext)

    private val usageSource =
        AndroidUsageDataSource(context.applicationContext)

    private val _uiState =
        MutableStateFlow(LiveDashboardUiState())

    val uiState: StateFlow<LiveDashboardUiState> =
        _uiState.asStateFlow()

    private var requestId = 0L

    init {
        refreshToday()
        // Load 30 days of available Health Connect history and generate separate
        // synthetic test questionnaires without altering actual Check-in answers.
        viewModelScope.launch {
            runCatching { HistorySync(appContext).importAndSync(30) }
            selectDate(_uiState.value.selectedDate)
        }
    }

    fun refreshToday() {
        selectDate(LocalDate.now())
    }

    fun selectDate(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return

        val currentRequest = ++requestId

        _uiState.value = _uiState.value.copy(
            selectedDate = date,
            wearable = null,
            screenTimeMinutes = null,
            screenTimeTopApps = emptyList(),
            screenTimePartial = false,
            isLoading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val wearable = withContext(Dispatchers.IO) {
                    healthSource.readDay(date)
                }

                val imported = withContext(Dispatchers.IO) {
                    LifeSyncHistoryStore(appContext).use { store ->
                        store.importIphoneScreens(appContext)
                        store.storeHealth(wearable)
                        store.screenDay(date)
                    }
                }
                // Prefer authentic iPhone Screen Time imported for this calendar date;
                // otherwise fall back to live Android stats today.
                val screenTime = imported?.totalMinutes ?: if (date == LocalDate.now()) {
                    withContext(Dispatchers.IO) {
                        if (usageSource.hasUsageAccess())
                            usageSource.getTodayScreenTime().totalMinutes
                        else null
                    }
                } else null
                val topApps = if (imported != null) {
                    listOfNotNull(
                        imported.tiktokMinutes?.let { "TikTok" to it },
                        imported.instagramMinutes?.let { "Instagram" to it },
                        imported.whatsappMinutes?.let { "WhatsApp" to it }
                    ).sortedByDescending { it.second }.take(3)
                } else emptyList()

                if (currentRequest == requestId) {
                    _uiState.value = _uiState.value.copy(
                        wearable = wearable,
                        screenTimeMinutes = screenTime,
                        screenTimeTopApps = topApps,
                        screenTimePartial = imported?.partial == true,
                        isLoading = false
                    )
                }

            } catch (e: Exception) {
                if (currentRequest == requestId) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                            ?: "Unable to load daily data."
                    )
                }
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
                    LiveDashboardViewModel::class.java
                )
            ) {
                return LiveDashboardViewModel(
                    context.applicationContext
                ) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
