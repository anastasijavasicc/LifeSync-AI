package com.lifesync.ai.data.assistant

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import com.lifesync.ai.data.local.WellbeingPredictionStore
import com.lifesync.ai.ml.globem.GlobemLstmInference
import com.lifesync.ai.data.history.LifeSyncHistoryStore
import java.time.LocalDate
import java.util.Locale

/** Only real measurements and real user-submitted check-ins enter the cloud prompt. */
data class AssistantContext(
    val date: LocalDate,
    val sleepMinutes: Long?,
    val steps: Long?,
    val heartRate: Long?,
    val oxygen: Double?,
    val screenMinutes: Long?,
    val weather: String?,
    val mood: Int?,
    val energy: Int?,
    val stress: Int?,
    val patterns: String?,
    val recentActivity: String?,
    val fatigue: Int? = null,
    val motivation: Int? = null,
    val outlookDate: LocalDate? = null,
    val outlookScore: Double? = null,
    val outlookObservedDays: Int? = null,
    val outlookObservedCells: Int? = null,
    val outlookTotalCells: Int? = null
) {
    fun hasMeasurements(): Boolean = listOf(sleepMinutes, steps, heartRate, screenMinutes, mood, energy).any { it != null }
    fun toPromptText(): String = buildString {
        appendLine("Date: $date")
        appendLine("Today's verified / available observations (missing means unknown):")
        sleepMinutes?.let { appendLine("Sleep: ${it / 60}h ${it % 60}m") }
        steps?.let { appendLine("Steps: $it") }
        heartRate?.let { appendLine("Mean heart rate: $it bpm") }
        oxygen?.let { appendLine("Blood oxygen: ${String.format(Locale.US, "%.1f", it)}%") }
        screenMinutes?.let { appendLine("Screen time: ${it / 60}h ${it % 60}m") }
        mood?.let { appendLine("Self-reported mood (1-5): $it") }
        energy?.let { appendLine("Self-reported energy (1-5): $it") }
        stress?.let { appendLine("Self-reported stress (1-5): $it") }
        fatigue?.let { appendLine("Self-reported fatigue (1-5): $it") }
        motivation?.let { appendLine("Self-reported motivation (1-5): $it") }
        weather?.let { appendLine("Weather context: $it") }
        recentActivity?.let { appendLine("Confirmed place activity: $it") }
        patterns?.let { appendLine("Computed observations: $it") }
        if (outlookDate != null && outlookScore != null) {
            appendLine("Locally computed experimental emotional balance estimate for $outlookDate: ${String.format(Locale.US, "%.1f", outlookScore)}/100.")
            appendLine("This is a PANAS-derived affect-balance index from a small GLOBEM sample, NOT a validated next-day mood/energy prediction.")
            appendLine("The ML estimate uses only previous wearable observations, NOT the manual check-in answers.")
            if (outlookObservedDays != null && outlookObservedCells != null && outlookTotalCells != null) {
                appendLine("Input coverage: $outlookObservedDays/7 days; $outlookObservedCells/$outlookTotalCells observed feature cells. Unobserved cells were handled by the fitted model's missingness masks.")
            }
        }
        if (!hasMeasurements()) appendLine("No verified daily data available yet.")
    }
}

class AssistantContextBuilder(private val context: Context) {
    /** includeOutlook must be explicitly enabled by the user before cloud use. */
    fun read(includeOutlook: Boolean = false): AssistantContext {
        val day = LocalDate.now()
        var sleep: Long? = null
        var steps: Long? = null
        var heart: Long? = null
        var oxygen: Double? = null
        var screen: Long? = null
        var mood: Int? = null
        var energy: Int? = null
        var stress: Int? = null
        var fatigue: Int? = null
        var motivation: Int? = null
        var pattern: String? = null
        var weather: String? = null
        var activity: String? = null

        // Read the history cache only when its table exists.
        runCatching {
            LifeSyncHistoryStore(context).use { store ->
                store.readableDatabase.rawQuery(
                    "SELECT sleep_minutes, steps, heart_rate_bpm, spo2_percent FROM health_history WHERE date=?",
                    arrayOf(day.toString())
                ).use { c ->
                    if (c.moveToFirst()) {
                        if (!c.isNull(0)) sleep = c.getLong(0)
                        if (!c.isNull(1)) steps = c.getLong(1)
                        if (!c.isNull(2)) heart = c.getLong(2)
                        if (!c.isNull(3)) oxygen = c.getDouble(3)
                    }
                }
                screen = store.screenDay(day)?.totalMinutes
                // The questionnaire_history table includes synthetic test records; never read it here.
                val paired = mutableListOf<Pair<Long, Int>>()
                val db = store.readableDatabase
                CheckInDatabaseHelper(context).use { checkIns ->
                    val realDb = checkIns.readableDatabase
                    // Only explicitly recorded check-ins with matching real sleep observations.
                    val start = day.minusDays(45).toString()
                    val end = day.toString()
                    realDb.rawQuery(
                        "SELECT date, energy FROM daily_checkin WHERE date BETWEEN ? AND ?",
                        arrayOf(start, end)
                    ).use { records ->
                        while (records.moveToNext()) {
                            db.rawQuery("SELECT sleep_minutes FROM health_history WHERE date=?", arrayOf(records.getString(0))).use { obs ->
                                if (obs.moveToFirst() && !obs.isNull(0)) paired.add(obs.getLong(0) to records.getInt(1))
                            }
                        }
                    }
                }
                val long = paired.filter { it.first >= 480 }
                val short = paired.filter { it.first < 480 }
                if (long.size >= 3 && short.size >= 3) {
                    val a = long.map { it.second }.average()
                    val b = short.map { it.second }.average()
                    pattern = "In ${long.size} days with sleep >=8h, mean self-rated energy was ${"%.1f".format(Locale.US, a)}/5; " +
                            "in ${short.size} days with shorter sleep it was ${"%.1f".format(Locale.US, b)}/5. Association only, no causal inference."
                }
            }
        }
        runCatching {
            CheckInDatabaseHelper(context).use { check ->
                check.getByDate(day)?.let { mood = it.mood; energy = it.energy; stress = it.stress; fatigue = it.fatigue; motivation = it.motivation }
            }
        }
        // Recent weather is taken only from cached context (never raw coordinates).
        runCatching {
            val db = context.openOrCreateDatabase("lifesync_context.db", Context.MODE_PRIVATE, null)
            db.use { database ->
                database.rawQuery(
                    "SELECT location_name, temperature_c, weather_code, retrieved_ms FROM weather_snapshots ORDER BY retrieved_ms DESC LIMIT 1", null
                ).use { c ->
                    if (c.moveToFirst() && System.currentTimeMillis() - c.getLong(3) < 3 * 3600_000L) {
                        weather = "${c.getString(0)}: ${c.getDouble(1)}°C, weather code ${c.getInt(2)}"
                    }
                }
                database.rawQuery("SELECT place_id, event, timestamp_ms FROM place_events ORDER BY timestamp_ms DESC LIMIT 1", null).use { c ->
                    if (c.moveToFirst() && System.currentTimeMillis() - c.getLong(2) < 24 * 3600_000L) {
                        activity = "${c.getString(1)} at a saved place; may not mean an exercise session occurred"
                    }
                }
            }
        }
        // Only a prospective estimate (created on the day before its target) is shared.
        // A saved estimate is preferred, so the assistant and Summary use the same number.
        // If no estimate exists, compute one locally; failed inference stays unavailable.
        var outlook: WellbeingPredictionStore.Entry? = null
        if (includeOutlook) {
            runCatching {
                WellbeingPredictionStore(context).use { store ->
                    val target = day.plusDays(1)
                    outlook = store.forDate(target)
                    if (outlook == null) {
                        val computed = GlobemLstmInference(context).evaluate(
                            GlobemLstmInference.Variant.WEARABLE, target
                        )
                        if (computed is GlobemLstmInference.Outcome.Ready) {
                            store.saveUpcoming(computed.prediction)
                            outlook = store.forDate(target)
                        }
                    }
                }
            }
        }
        return AssistantContext(
            date = day, sleepMinutes = sleep, steps = steps, heartRate = heart,
            oxygen = oxygen, screenMinutes = screen, weather = weather,
            mood = mood, energy = energy, stress = stress, patterns = pattern,
            recentActivity = activity, fatigue = fatigue, motivation = motivation,
            outlookDate = outlook?.assessmentDate, outlookScore = outlook?.score,
            outlookObservedDays = outlook?.observedDays,
            outlookObservedCells = outlook?.observedCells,
            outlookTotalCells = outlook?.totalCells
        )
    }
}
