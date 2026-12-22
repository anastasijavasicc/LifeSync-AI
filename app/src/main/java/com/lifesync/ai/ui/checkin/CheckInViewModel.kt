package com.lifesync.ai.ui.checkin

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifesync.ai.data.local.PanasDailyStore
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import com.lifesync.ai.data.local.WellbeingPredictionStore
import com.lifesync.ai.data.local.MlCheckInRecord
import com.lifesync.ai.domain.model.DailyCheckIn
import com.lifesync.ai.ml.inference.LifeSatisfactionPredictor
import com.lifesync.ai.ml.globem.GlobemLstmInference
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import com.lifesync.ai.data.wearable.WearableSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate

/** The ML predictors' categorical options are taken verbatim from the exported JSON. */
data class MlCategoryOptions(
    val sleepQualities: List<String> = emptyList(),
    val stressAnswers: List<String> = emptyList(),
    val gamingAnswers: List<String> = emptyList()
)

data class CheckInUiState(
    val mood: Int = 0,
    val energy: Int = 0,
    val stress: Int = 0,
    val fatigue: Int = 0,
    val motivation: Int = 0,
    val note: String = "",
    val tags: Set<String> = emptySet(),
    val panasAnswers: List<Int?> = List(10) { null },
    val satisfaction: Int? = null,
    val affectiveValence: Int? = null,
    val sleepQuality: String? = null,
    val hadStress: String? = null,
    val playedGames: String? = null,
    val options: MlCategoryOptions = MlCategoryOptions(),
    val prediction: Double? = null,
    val globemOutcome: GlobemLstmInference.Outcome? = null,
    val globemLoading: Boolean = false,
    val todayWearable: WearableSnapshot? = null,
    val wearableIsLoading: Boolean = false,
    val wearableNotice: String? = null,
    val savedPredictions: List<MlCheckInRecord> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
) {
    val canPredict: Boolean
        get() = satisfaction != null && affectiveValence != null &&
                sleepQuality != null && hadStress != null && playedGames != null &&
                options.sleepQualities.isNotEmpty() &&
                options.stressAnswers.isNotEmpty() &&
                options.gamingAnswers.isNotEmpty()
}

class CheckInViewModel(
    private val database: CheckInDatabaseHelper,
    private val appContext: Context
) : ViewModel() {

    private val healthSource = HealthConnectDataSource(appContext)

    var uiState by mutableStateOf(CheckInUiState())
        private set

    init {
        loadModelOptions()
        loadToday()
        refreshWearable()
        refreshGlobem()
    }

    private fun loadModelOptions() {
        try {
            val json = JSONObject(
                appContext.assets.open("lifesync_model.json")
                    .bufferedReader().use { it.readText() }
            )
            val categories = json.getJSONArray("categorical")
            fun optionsFor(featureName: String): List<String> {
                for (i in 0 until categories.length()) {
                    val feature = categories.getJSONObject(i)
                    if (feature.getString("name") == featureName) {
                        val weights = feature.getJSONObject("weights")
                        return weights.keys().asSequence().toList().sorted()
                            .filterNot { it.equals("Missing", ignoreCase = true) }
                    }
                }
                error("Feature $featureName not found in exported model")
            }
            uiState = uiState.copy(
                options = MlCategoryOptions(
                    sleepQualities = optionsFor("previous_sleep_diary_quality"),
                    stressAnswers = optionsFor("previous_had_stress"),
                    gamingAnswers = optionsFor("previous_played24hr")
                )
            )
        } catch (e: Exception) {
            uiState = uiState.copy(
                error = "ML model could not be loaded: ${e.message}"
            )
        }
    }

    private fun loadToday() {
        viewModelScope.launch {
            try {
                val today = LocalDate.now()
                val loaded = withContext(Dispatchers.IO) {
                    Triple(
                        database.getByDate(today),
                        database.getMlByDate(today),
                        database.getRecentMl()
                    )
                }
                val reflection = withContext(Dispatchers.IO) { database.getReflection(today) }
                val savedPanas = withContext(Dispatchers.IO) {
                    PanasDailyStore(appContext).use { it.getByDate(today) }
                }
                val existing = loaded.first
                val ml = loaded.second
                uiState = uiState.copy(
                    mood = existing?.mood ?: 0,
                    energy = existing?.energy ?: 0,
                    stress = existing?.stress ?: 0,
                    fatigue = existing?.fatigue ?: 0,
                    motivation = existing?.motivation ?: 0,
                    note = reflection.first,
                    tags = reflection.second,
                    panasAnswers = savedPanas?.ratings?.map { it as Int? } ?: List(10) { null },
                    satisfaction = ml?.satisfaction,
                    affectiveValence = ml?.affectiveValence,
                    sleepQuality = ml?.sleepQuality,
                    hadStress = ml?.hadStress,
                    playedGames = ml?.playedGames,
                    prediction = ml?.prediction,
                    savedPredictions = loaded.third,
                    isLoading = false,
                    isSaved = existing != null
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    error = "Unable to load check-ins: ${e.message}"
                )
            }
        }
    }

    /** Refreshes wearable data independently of SQLite save and ML inference. */
    fun refreshWearable() {
        uiState = uiState.copy(wearableIsLoading = true, wearableNotice = null)
        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    healthSource.readDay(LocalDate.now())
                }
                uiState = uiState.copy(
                    todayWearable = snapshot,
                    wearableIsLoading = false,
                    wearableNotice = null
                )
            } catch (_: Exception) {
                // Missing/revoked permissions and sync gaps should not block check-in.
                uiState = uiState.copy(
                    todayWearable = null,
                    wearableIsLoading = false,
                    wearableNotice = "Wearable data unavailable. Check Health Connect access or sync."
                )
            }
        }
    }

    private fun change(transform: (CheckInUiState) -> CheckInUiState) {
        uiState = transform(uiState).copy(
            prediction = null,
            isSaved = false,
            error = null
        )
    }

    fun updateNote(v: String) = change { it.copy(note = v.take(500)) }
    fun toggleTag(tag: String) = change {
        it.copy(tags = if (tag in it.tags) it.tags - tag else it.tags + tag)
    }
    fun updatePanasAnswer(index: Int, rating: Int) {
        if (index !in 0..9 || rating !in 0..4) return
        change { current ->
            val updated = current.panasAnswers.toMutableList()
            updated[index] = rating
            current.copy(panasAnswers = updated)
        }
    }

    fun updateMood(v: Int) = change { it.copy(mood = v) }
    fun updateEnergy(v: Int) = change { it.copy(energy = v) }
    fun updateStress(v: Int) = change { it.copy(stress = v) }
    fun updateFatigue(v: Int) = change { it.copy(fatigue = v) }
    fun updateMotivation(v: Int) = change { it.copy(motivation = v) }
    fun updateSatisfaction(v: Int) = change { it.copy(satisfaction = v.coerceIn(0, 100)) }
    fun updateAffectiveValence(v: Int) = change { it.copy(affectiveValence = v.coerceIn(0, 100)) }
    fun updateSleepQuality(v: String) = change { it.copy(sleepQuality = v) }
    fun updateHadStress(v: String) = change { it.copy(hadStress = v) }
    fun updatePlayedGames(v: String) = change { it.copy(playedGames = v) }

    /** Save the original five subjective ratings without requiring ML-only questions.
     * No answers are generated, and an existing ML record is not overwritten.
     */
    fun saveDailyOnly() {
        if (uiState.isSaving || uiState.isLoading) return
        val current = uiState
        val checkIn = DailyCheckIn(
            date = LocalDate.now(),
            mood = current.mood,
            energy = current.energy,
            stress = current.stress,
            fatigue = current.fatigue,
            motivation = current.motivation
        )
        if (!checkIn.isValid()) {
            uiState = uiState.copy(error = "Please select your mood (1–5).")
            return
        }
        if (current.panasAnswers.size != 10 || current.panasAnswers.any { it == null }) {
            uiState = uiState.copy(error = "Please complete all 10 PANAS ratings (0–4) before saving.")
            return
        }
        uiState = uiState.copy(isSaving = true, error = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.save(checkIn)
                    database.saveReflection(checkIn.date, current.note, current.tags)
                    // Store only the user's actual ten answers; never generate historical ratings.
                    PanasDailyStore(appContext).use { store ->
                        store.save(checkIn.date, current.panasAnswers.map { it!! })
                    }
                }
                uiState = uiState.copy(
                    isSaving = false,
                    isSaved = true,
                    error = null
                )
                refreshGlobem()
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isSaving = false,
                    isSaved = false,
                    error = "Could not save daily check-in: ${e.message}"
                )
            }
        }
    }

    fun save() {
        if (uiState.isSaving || uiState.isLoading) return
        val current = uiState
        val checkIn = DailyCheckIn(
            date = LocalDate.now(),
            mood = current.mood,
            energy = current.energy,
            stress = current.stress,
            fatigue = current.fatigue,
            motivation = current.motivation
        )
        if (!checkIn.isValid()) {
            uiState = uiState.copy(error = "Please select your mood (1–5).")
            return
        }
        if (!current.canPredict) {
            uiState = uiState.copy(
                error = "Complete all five additional ML questions before saving."
            )
            return
        }

        uiState = uiState.copy(isSaving = true, error = null, prediction = null)
        viewModelScope.launch {
            try {
                // The model runs from the fitted JSON; no new training takes place.
                val prediction = withContext(Dispatchers.Default) {
                    LifeSatisfactionPredictor(appContext).predict(
                        satisfaction = current.satisfaction!!.toDouble(),
                        mood = current.affectiveValence!!.toDouble(),
                        sleepQuality = current.sleepQuality!!,
                        hadStress = current.hadStress!!,
                        playedGames = current.playedGames!!
                    )
                }
                val record = MlCheckInRecord(
                    date = checkIn.date,
                    satisfaction = current.satisfaction!!,
                    affectiveValence = current.affectiveValence!!,
                    sleepQuality = current.sleepQuality!!,
                    hadStress = current.hadStress!!,
                    playedGames = current.playedGames!!,
                    prediction = prediction,
                    modelVersion = "openplay-ridge-v1",
                    savedAtMillis = System.currentTimeMillis()
                )
                val history = withContext(Dispatchers.IO) {
                    database.saveWithPrediction(checkIn, record)
                    database.saveReflection(checkIn.date, current.note, current.tags)
                    database.getRecentMl()
                }
                uiState = uiState.copy(
                    isSaving = false,
                    isSaved = true,
                    prediction = prediction,
                    savedPredictions = history,
                    error = null
                )
                refreshWearable()
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isSaving = false,
                    isSaved = false,
                    error = "Could not save check-in and prediction: ${e.message}"
                )
            }
        }
    }


    /** Uses the newly trained 9-feature GLOBEM LSTM on 7 days + previous PANAS.
     * Missing sensors remain masked; no manual ratings are auto-generated.
     */
    fun refreshGlobem() {
        if (uiState.globemLoading) return
        uiState = uiState.copy(globemLoading = true)
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                GlobemLstmInference(appContext).evaluateMultimodal(
                    LocalDate.now().plusDays(1)
                )
            }
            // Persist only real model outputs; a failed inference never creates a row.
            // A database issue should not hide an otherwise successful on-screen estimate.
            if (outcome is GlobemLstmInference.Outcome.Ready) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        WellbeingPredictionStore(appContext).use { store ->
                            store.saveUpcoming(outcome.prediction)
                        }
                    }.onFailure { android.util.Log.w("LifeSyncOutlook", "Could not save outlook", it) }
                }
            }
            uiState = uiState.copy(globemLoading = false, globemOutcome = outcome)
        }
    }

    class Factory(
        private val database: CheckInDatabaseHelper,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CheckInViewModel::class.java)) {
                return CheckInViewModel(database, context.applicationContext) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
