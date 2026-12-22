package com.lifesync.ai.ui.dashboard

import android.content.Context
import com.lifesync.ai.data.history.LifeSyncHistoryStore
import java.time.LocalDate

/** Seven real days of Health Connect cache. Missing days remain missing. */
data class WeeklyWellnessPoint(
    val day: LocalDate,
    val sleepMinutes: Long?,
    val steps: Long?
)

object HomeWeeklyRepository {
    fun read(context: Context, end: LocalDate): List<WeeklyWellnessPoint> {
        val start = end.minusDays(6)
        val sleep = mutableMapOf<LocalDate, Long>()
        val steps = mutableMapOf<LocalDate, Long>()
        runCatching {
            LifeSyncHistoryStore(context).use { store ->
                store.readableDatabase.rawQuery(
                    "SELECT date, sleep_minutes, steps FROM health_history WHERE date BETWEEN ? AND ?",
                    arrayOf(start.toString(), end.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val day = runCatching { LocalDate.parse(cursor.getString(0)) }.getOrNull() ?: continue
                        if (!cursor.isNull(1)) sleep[day] = cursor.getLong(1)
                        if (!cursor.isNull(2)) steps[day] = cursor.getLong(2)
                    }
                }
            }
        }
        return (0L..6L).map { offset ->
            val day = start.plusDays(offset)
            WeeklyWellnessPoint(day, sleep[day], steps[day])
        }
    }
}
