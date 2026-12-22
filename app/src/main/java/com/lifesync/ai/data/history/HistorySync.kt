package com.lifesync.ai.data.history

import android.content.Context
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Run on an IO dispatcher after Health Connect permissions have been granted. */
class HistorySync(private val context: Context) {
    suspend fun importAndSync(days: Int = 30): Pair<Int, Int> = withContext(Dispatchers.IO) {
        require(days in 1..60)
        val db = LifeSyncHistoryStore(context)
        try {
            db.importIphoneScreens(context)
            val health = HealthConnectDataSource(context)
            var synced = 0
            var failures = 0
            val today = LocalDate.now()
            val start = today.minusDays((days - 1).toLong())
            // Historical synthetic questionnaires are created once only.
            // Future daily questionnaires must be submitted manually through Check-in (+).
            val prefs = context.getSharedPreferences("lifesync_history_settings", Context.MODE_PRIVATE)
            val seedInitialHistory = !prefs.getBoolean("initial_questionnaire_seed_completed", false)
            for (i in 0 until days) {
                val date = start.plusDays(i.toLong())
                val snapshot = try { health.readDay(date) } catch (_: Exception) {
                    failures++; null
                }
                if (snapshot != null) {
                    db.storeHealth(snapshot)
                    synced++
                }
                // Initial backfill excludes today and never runs on subsequent syncs.
                // CONFLICT_IGNORE in the store protects already-existing historical entries.
                if (seedInitialHistory && date.isBefore(today)) {
                    db.seedSyntheticQuestionnaire(date, snapshot, db.screenDay(date))
                }
            }
            if (seedInitialHistory) {
                check(prefs.edit().putBoolean("initial_questionnaire_seed_completed", true).commit()) {
                    "Could not persist initial questionnaire backfill flag"
                }
            }
            synced to failures
        } finally {
            db.close()
        }
    }
}
