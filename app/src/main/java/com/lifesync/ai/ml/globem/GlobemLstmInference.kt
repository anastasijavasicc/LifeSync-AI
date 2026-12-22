package com.lifesync.ai.ml.globem

import android.content.Context
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import com.lifesync.ai.data.local.PanasDailyStore
import com.lifesync.ai.data.screentime.AndroidUsageDataSource
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import java.time.ZoneId
import com.lifesync.ai.data.history.GlobemFeatureWindowBuilder
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.exp
import kotlin.math.tanh

/**
 * Native Kotlin implementation of the exported PyTorch nn.LSTM(input_size=features*2,
 * hidden_size=12, batch_first=true) followed by nn.Linear(12,1).
 * This is an experimental PANAS-derived affect-balance (0..100) estimator.
 * Weekly EMA outcomes do not establish daily next-day predictive validity.
 */
class GlobemLstmInference(private val context: Context) {
    enum class Variant(val asset: String) {
        WEARABLE("globem_wearable_lstm.json"),
        PHONE("globem_phone_lstm.json"),
        COMBINED("globem_combined_lstm.json"),
        MULTIMODAL("globem_multimodal_lstm.json")
    }

    data class Prediction(
        val assessmentDate: LocalDate,
        val variant: Variant,
        val wellbeingScore: Double,
        val observedDays: Int,
        val observedCells: Int,
        val totalCells: Int,
        val experimental: Boolean = true
    )

    sealed class Outcome {
        data class Ready(val prediction: Prediction) : Outcome()
        data class Unavailable(val reason: String) : Outcome()
    }

    fun evaluate(variant: Variant, assessmentDate: LocalDate = LocalDate.now()): Outcome =
        try {
            val window = GlobemFeatureWindowBuilder(context).build(assessmentDate)
            evaluateWindow(variant, window)
        } catch (e: Exception) {
            Outcome.Unavailable("Model or history could not be read: ${e.message}")
        }

    /** Accepts the exact 7 daily observations, oldest to newest. */
    fun evaluateWindow(variant: Variant, window: GlobemFeatureWindowBuilder.Window): Outcome {
        return try {
            val json = context.assets.open(variant.asset).bufferedReader().use { JSONObject(it.readText()) }
            require(json.getString("algorithm") == "LSTM")
            require(json.getString("target") == "affect_balance_0_100")
            require(json.getString("experiment") == variant.name.lowercase())
            require(json.getInt("window_days") == 7)
            val names = json.getJSONArray("features").strings()
            val expected = when (variant) {
                Variant.WEARABLE -> listOf("steps_avg", "steps_active_duration", "sleep_duration", "sleep_efficiency")
                Variant.PHONE -> listOf("screen_unlock_duration", "screen_unlock_count")
                Variant.COMBINED -> listOf("steps_avg", "steps_active_duration", "sleep_duration", "sleep_efficiency", "screen_unlock_duration", "screen_unlock_count")
                Variant.MULTIMODAL -> error("Use evaluateMultimodal for 9-feature PANAS input")
            }
            require(names == expected) { "Unexpected exported feature order" }
            val featureByName = GlobemFeatureWindowBuilder.Feature.entries.associateBy { it.trainingName }
            require(window.days.size == 7)
            require(window.days.map { it.date } == (7 downTo 1).map { window.assessmentDate.minusDays(it.toLong()) }) {
                "Seven input dates must strictly precede the assessment date"
            }
            val columns = names.map { featureByName.getValue(it) }
            val prep = json.getJSONObject("preprocessing")
            val means = prep.getJSONArray("feature_mean").doubles()
            val stds = prep.getJSONArray("feature_std").doubles()
            require(means.size == columns.size && stds.size == columns.size)
            require(stds.all { it > 0.0 && it.isFinite() })
            var cells = 0
            val inputs = window.days.map { day ->
                val scaled = DoubleArray(columns.size)
                val mask = DoubleArray(columns.size)
                for (j in columns.indices) {
                    val value = day.values[columns[j]]
                    if (value != null && value.isFinite()) {
                        scaled[j] = (value - means[j]) / stds[j]
                        mask[j] = 1.0
                        cells++
                    } // same missing-value policy as PyTorch: zero scaled input + mask 0
                }
                scaled + mask
            }
            val observedDays = window.days.count { day -> columns.any { day.values[it]?.isFinite() == true } }
            if (observedDays < 3) return Outcome.Unavailable("At least 3 observed days are required (found $observedDays/7).")
            // Guard against a misleading prediction with almost no real input.
            if (cells < 3) return Outcome.Unavailable("Insufficient observed GLOBEM input values.")

            val network = json.getJSONObject("network")
            val hidden = network.getInt("hidden_size")
            val inputSize = network.getInt("input_size")
            require(network.getInt("layers") == 1 && network.getString("pytorch_gate_order") == "i,f,g,o")
            require(hidden == 12 && inputSize == 2 * columns.size)
            val sd = network.getJSONObject("state_dict")
            val wih = sd.getJSONArray("rnn.weight_ih_l0").matrix()
            val whh = sd.getJSONArray("rnn.weight_hh_l0").matrix()
            val bih = sd.getJSONArray("rnn.bias_ih_l0").doubles()
            val bhh = sd.getJSONArray("rnn.bias_hh_l0").doubles()
            val headWeight = sd.getJSONArray("head.weight").matrix()
            val headBias = sd.getJSONArray("head.bias").doubles()
            require(wih.size == hidden * 4 && whh.size == hidden * 4)
            require(wih.all { it.size == inputSize } && whh.all { it.size == hidden })
            require(bih.size == hidden * 4 && bhh.size == hidden * 4)
            require(headWeight.size == 1 && headWeight[0].size == hidden && headBias.size == 1)
            var h = DoubleArray(hidden)
            var c = DoubleArray(hidden)
            for (x in inputs) {
                val gates = DoubleArray(4 * hidden) { k ->
                    var s = bih[k] + bhh[k]
                    for (j in x.indices) s += wih[k][j] * x[j]
                    for (j in h.indices) s += whh[k][j] * h[j]
                    s
                }
                val nextH = DoubleArray(hidden)
                val nextC = DoubleArray(hidden)
                for (j in 0 until hidden) {
                    val i = sigmoid(gates[j])
                    val f = sigmoid(gates[hidden + j])
                    val g = tanh(gates[2 * hidden + j])
                    val o = sigmoid(gates[3 * hidden + j])
                    nextC[j] = f * c[j] + i * g
                    nextH[j] = o * tanh(nextC[j])
                }
                h = nextH
                c = nextC
            }
            var y = headBias[0]
            for (j in 0 until hidden) y += headWeight[0][j] * h[j]
            y = y * prep.getDouble("target_std") + prep.getDouble("target_mean")
            require(y.isFinite())
            Outcome.Ready(Prediction(window.assessmentDate, variant, y.coerceIn(0.0, 100.0), observedDays, cells, 7 * columns.size))
        } catch (e: Exception) {
            Outcome.Unavailable("Prediction unavailable: ${e.message}")
        }
    }

    /**
     * Runs the ACTUALLY RETRAINED nine-feature LSTM; no hybrid coefficients.
     * This is trained on GLOBEM's later WEEKLY survey, not validated for tomorrow.
     */
    suspend fun evaluateMultimodal(
        assessmentDate: LocalDate = LocalDate.now().plusDays(1)
    ): Outcome {
        return try {
            val window = GlobemMultimodalWindowBuilder(context).build(assessmentDate)
            if (window.wearableDays < 3) return Outcome.Unavailable(
                "At least 3 days of steps/sleep history are required."
            )
            if (window.phoneDays < 3) return Outcome.Unavailable(
                "At least 3 days of actual screen-unlock events are required. Enable Usage access."
            )
            if (window.priorSurveyDays < 1) return Outcome.Unavailable(
                "Complete and save today's 10-item PANAS questionnaire first."
            )
            val json = context.assets.open(Variant.MULTIMODAL.asset)
                .bufferedReader().use { JSONObject(it.readText()) }
            require(json.getString("algorithm") == "LSTM")
            require(json.getString("experiment") == "multimodal")
            require(json.getString("target") == "affect_balance_0_100")
            require(json.getInt("schema_version") == 2)
            require(json.getInt("window_days") == 7)
            val names = json.getJSONArray("features").strings()
            val expected = listOf(
                "steps_avg", "steps_active_duration", "sleep_duration", "sleep_efficiency",
                "screen_unlock_duration", "screen_unlock_count", "previous_panas_positive",
                "previous_panas_negative", "days_since_previous_panas"
            )
            require(names == expected) { "The exported feature order does not match Android input." }
            require(window.rows.size == 7)
            val prep = json.getJSONObject("preprocessing")
            val means = prep.getJSONArray("feature_mean").doubles()
            val stds = prep.getJSONArray("feature_std").doubles()
            require(means.size == 9 && stds.size == 9)
            require(stds.all { it > 0.0 && it.isFinite() })
            var observedCells = 0
            val inputs = window.rows.map { row ->
                val values = DoubleArray(names.size)
                val mask = DoubleArray(names.size)
                for (j in names.indices) {
                    val raw = row[names[j]]
                    if (raw != null && raw.isFinite()) {
                        values[j] = (raw - means[j]) / stds[j]
                        mask[j] = 1.0
                        observedCells++
                    }
                }
                values + mask
            }
            val network = json.getJSONObject("network")
            val hidden = network.getInt("hidden_size")
            require(network.getInt("layers") == 1 && hidden == 12)
            require(network.getString("pytorch_gate_order") == "i,f,g,o")
            require(network.getInt("input_size") == 18)
            val sd = network.getJSONObject("state_dict")
            val wih = sd.getJSONArray("rnn.weight_ih_l0").matrix()
            val whh = sd.getJSONArray("rnn.weight_hh_l0").matrix()
            val bih = sd.getJSONArray("rnn.bias_ih_l0").doubles()
            val bhh = sd.getJSONArray("rnn.bias_hh_l0").doubles()
            val hw = sd.getJSONArray("head.weight").matrix()
            val hb = sd.getJSONArray("head.bias").doubles()
            require(wih.size == hidden * 4 && whh.size == hidden * 4)
            require(wih.all { it.size == 18 } && whh.all { it.size == hidden })
            require(bih.size == hidden * 4 && bhh.size == hidden * 4)
            require(hw.size == 1 && hw[0].size == hidden && hb.size == 1)

            var h = DoubleArray(hidden)
            var c = DoubleArray(hidden)
            for (x in inputs) {
                val gates = DoubleArray(hidden * 4) { k ->
                    var sum = bih[k] + bhh[k]
                    for (j in x.indices) sum += wih[k][j] * x[j]
                    for (j in h.indices) sum += whh[k][j] * h[j]
                    sum
                }
                val nextH = DoubleArray(hidden)
                val nextC = DoubleArray(hidden)
                for (j in 0 until hidden) {
                    val i = sigmoid(gates[j])
                    val f = sigmoid(gates[hidden + j])
                    val g = tanh(gates[2 * hidden + j])
                    val o = sigmoid(gates[3 * hidden + j])
                    nextC[j] = f * c[j] + i * g
                    nextH[j] = o * tanh(nextC[j])
                }
                h = nextH
                c = nextC
            }
            var y = hb[0]
            for (j in 0 until hidden) y += hw[0][j] * h[j]
            y = y * prep.getDouble("target_std") + prep.getDouble("target_mean")
            require(y.isFinite())
            Outcome.Ready(Prediction(
                assessmentDate, Variant.MULTIMODAL, y.coerceIn(0.0, 100.0),
                window.rows.count { row -> names.any { row[it] != null } },
                observedCells, 7 * names.size
            ))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Unavailable("Multimodal prediction unavailable: ${e.message}")
        }
    }

    private fun sigmoid(z: Double): Double = if (z >= 0) 1.0 / (1.0 + exp(-z)) else exp(z) / (1.0 + exp(z))
    private fun JSONArray.doubles() = DoubleArray(length()) { getDouble(it) }
    private fun JSONArray.strings() = List(length()) { getString(it) }
    private fun JSONArray.matrix() = Array(length()) { getJSONArray(it).doubles() }
}

/** Constructs the nine raw training features in the exact order exported from PyTorch. */
class GlobemMultimodalWindowBuilder(private val context: Context) {
    data class Window(
        val assessmentDate: LocalDate,
        /** Oldest first, exactly seven days before the target. */
        val rows: List<Map<String, Double?>>,
        val wearableDays: Int,
        val phoneDays: Int,
        val priorSurveyDays: Int
    )

    suspend fun build(assessmentDate: LocalDate): Window {
        // Only prospective assessments: never use later observations for old predictions.
        require(assessmentDate == LocalDate.now().plusDays(1)) {
            "The multimodal outlook can only be calculated for tomorrow."
        }
        val health = runCatching { HealthConnectDataSource(context) }.getOrNull()
        val usageAllowed = runCatching {
            AndroidUsageDataSource(context).hasUsageAccess()
        }.getOrDefault(false)
        val usage = if (usageAllowed) context.getSystemService(Context.USAGE_STATS_SERVICE)
                as UsageStatsManager else null

        val dates = (7 downTo 1).map { assessmentDate.minusDays(it.toLong()) }
        val rows = mutableListOf<Map<String, Double?>>()
        var wearableDays = 0
        var phoneDays = 0
        var priorSurveyDays = 0

        PanasDailyStore(context).use { panas ->
            for (day in dates) {
                // Unknown records remain null; never substitute zero or synthetic history.
                val snapshot = try { health?.readDay(day) } catch (_: Exception) { null }
                val phone = if (usage != null) readActualUnlockEvents(usage, day) else null
                val previous = panas.latestOnOrBefore(day)?.takeIf {
                    !it.date.isBefore(assessmentDate.minusDays(28)) && it.date < assessmentDate
                }
                if (snapshot?.steps != null || snapshot?.sleepMinutes != null) wearableDays++
                if (phone != null) phoneDays++
                if (previous != null) priorSurveyDays++
                rows += mapOf(
                    "steps_avg" to snapshot?.steps?.toDouble(),
                    // Health Connect's active calories and sleep session duration are NOT
                    // GLOBEM active-bout minutes / Fitbit sleep efficiency. Do not substitute.
                    "steps_active_duration" to null,
                    "sleep_duration" to snapshot?.sleepMinutes?.toDouble(),
                    "sleep_efficiency" to null,
                    "screen_unlock_duration" to phone?.first,
                    "screen_unlock_count" to phone?.second,
                    "previous_panas_positive" to previous?.positive?.toDouble(),
                    "previous_panas_negative" to previous?.negative?.toDouble(),
                    "days_since_previous_panas" to previous?.let {
                        java.time.temporal.ChronoUnit.DAYS.between(it.date, day).toDouble()
                    }
                )
            }
        }
        return Window(assessmentDate, rows, wearableDays, phoneDays, priorSurveyDays)
    }

    /**
     * Android keyguard events approximate screen-unlocked sessions, rather than app
     * foreground time. Units: minutes + unlock session count. May be unavailable on
     * devices that do not expose historical keyguard events.
     */
    private fun readActualUnlockEvents(usage: UsageStatsManager, date: LocalDate): Pair<Double, Double>? {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            System.currentTimeMillis())
        if (end <= start) return null
        return try {
            val events = usage.queryEvents(start, end) ?: return null
            val event = UsageEvents.Event()
            var unlockedAt: Long? = null
            var sessions = 0
            var unlockedMillis = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.KEYGUARD_HIDDEN -> {
                        if (unlockedAt == null) {
                            unlockedAt = event.timeStamp.coerceAtLeast(start)
                            sessions++
                        }
                    }
                    UsageEvents.Event.KEYGUARD_SHOWN,
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        val began = unlockedAt
                        if (began != null) {
                            unlockedMillis += (event.timeStamp - began).coerceAtLeast(0L)
                            unlockedAt = null
                        }
                    }
                }
            }
            if (unlockedAt != null) unlockedMillis += (end - unlockedAt).coerceAtLeast(0L)
            if (sessions == 0) null else Pair(unlockedMillis / 60_000.0, sessions.toDouble())
        } catch (_: Exception) { null }
    }
}
