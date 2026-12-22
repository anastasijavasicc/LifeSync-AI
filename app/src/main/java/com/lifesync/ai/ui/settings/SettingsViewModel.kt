
package com.lifesync.ai.ui.settings

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.preferences.SettingsRepository
import com.lifesync.ai.data.preferences.UserGoals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val goals: UserGoals = UserGoals(),
    val savedGoals: UserGoals = UserGoals(),
    val isSaving: Boolean = false,
    val message: String? = null
) {
    val hasUnsavedChanges: Boolean
        get() = goals != savedGoals
}

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    private val initialGoals = repository.getGoals()

    var uiState by mutableStateOf(
        SettingsUiState(
            goals = initialGoals,
            savedGoals = initialGoals
        )
    )
        private set

    fun updateSteps(value: Int) {
        uiState = uiState.copy(
            goals = uiState.goals.copy(
                dailySteps = value
            ),
            message = null
        )
    }

    fun updateScreenTime(value: Int) {
        uiState = uiState.copy(
            goals = uiState.goals.copy(
                screenTimeMinutes = value
            ),
            message = null
        )
    }

    fun save() {
        if (uiState.isSaving) return

        val goalsToSave = uiState.goals

        uiState = uiState.copy(
            isSaving = true,
            message = null
        )

        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                repository.saveGoals(goalsToSave)
            }

            uiState = uiState.copy(
                savedGoals = if (success) {
                    goalsToSave
                } else {
                    uiState.savedGoals
                },
                isSaving = false,
                message = if (success) {
                    "Preferences saved successfully!"
                } else {
                    "Could not save preferences."
                }
            )
        }
    }

    class Factory(
        private val repository: SettingsRepository
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (modelClass.isAssignableFrom(
                    SettingsViewModel::class.java
                )
            ) {
                return SettingsViewModel(repository) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class"
            )
        }
    }
}
