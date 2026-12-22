
package com.lifesync.ai.ui.live

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import com.lifesync.ai.data.wearable.WearableSnapshot
import com.lifesync.ai.data.screentime.AndroidUsageDataSource
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LiveWellnessUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val days: List<LocalDate> = emptyList(),
    val records: Map<LocalDate, WearableSnapshot> = emptyMap(),
    val todayScreenTimeMinutes: Long? = null,
    val loading: Boolean = false,
    val error: String? = null
) {
    val selected: WearableSnapshot?
        get() = records[selectedDate]
}

class LiveWellnessViewModel(
    context: Context
) : ViewModel() {

    private val health =
        HealthConnectDataSource(context.applicationContext)

    private val usage =
        AndroidUsageDataSource(context.applicationContext)

    private val _state = MutableStateFlow(
        LiveWellnessUiState()
    )

    val state = _state.asStateFlow()

    private var requestVersion = 0L

    init {
        refresh()
    }

    fun selectDate(date: LocalDate) {
        if (date !in _state.value.days) return

        _state.value = _state.value.copy(
            selectedDate = date
        )
    }

    fun refresh() {
        val version = ++requestVersion
        val today = LocalDate.now()

        val days = (6L downTo 0L).map {
            today.minusDays(it)
        }

        val previous = _state.value.selectedDate

        _state.value = _state.value.copy(
            selectedDate = if (previous in days) {
                previous
            } else {
                today
            },
            days = days,
            records = emptyMap(),
            todayScreenTimeMinutes = null,
            loading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val records = days.associateWith { day ->
                        health.readDay(day)
                    }

                    val screenTime =
                        if (usage.hasUsageAccess()) {
                            usage.getTodayScreenTime()
                                .totalMinutes
                        } else {
                            null
                        }

                    records to screenTime
                }

                if (version == requestVersion) {
                    _state.value = _state.value.copy(
                        records = result.first,
                        todayScreenTimeMinutes = result.second,
                        loading = false
                    )
                }
            } catch (e: Exception) {
                if (version == requestVersion) {
                    _state.value = _state.value.copy(
                        loading = false,
                        error = e.message
                            ?: "Unable to load Health Connect data."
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
            if (modelClass.isAssignableFrom(
                    LiveWellnessViewModel::class.java
                )
            ) {
                return LiveWellnessViewModel(
                    context.applicationContext
                ) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}

@Composable
fun rememberLiveWellnessViewModel(): LiveWellnessViewModel {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current

    val factory = remember(context) {
        LiveWellnessViewModel.Factory(
            context.applicationContext
        )
    }

    val vm: LiveWellnessViewModel = viewModel(
        key = "lifesync_live_wellness",
        factory = factory
    )

    DisposableEffect(owner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refresh()
            }
        }

        owner.lifecycle.addObserver(observer)

        onDispose {
            owner.lifecycle.removeObserver(observer)
        }
    }

    return vm
}
