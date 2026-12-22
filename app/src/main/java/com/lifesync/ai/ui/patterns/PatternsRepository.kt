package com.lifesync.ai.ui.patterns

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.lifesync.ai.context.ContextStore
import com.lifesync.ai.data.history.LifeSyncHistoryStore
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/** Reads observed records only. Synthetic questionnaire backfill is deliberately excluded. */
data class PatternDay(
    val date: LocalDate, val sleepMinutes: Long? = null, val steps: Long? = null,
    val screenMinutes: Long? = null, val socialMinutes: Long? = null,
    val communicationMinutes: Long? = null,
    val energy: Int? = null, val mood: Int? = null, val stress: Int? = null,
    val tempC: Double? = null, val rainy: Boolean? = null, val visits: Int = 0,
    val partialScreen: Boolean = false
)
data class PatternFinding(val icon: String, val title: String, val detail: String, val sampleSize: Int)

data class PatternsSnapshot(val days: List<PatternDay>, val findings: List<PatternFinding>, val realCheckins: Int) {
    val recordedDays get() = days.count { it.steps != null || it.sleepMinutes != null || it.screenMinutes != null }
}

class PatternsRepository(private val context: Context) {
    fun load(window: Int): PatternsSnapshot {
        require(window == 7 || window == 30 || window == 90)
        val end = LocalDate.now()
        val dates = (window - 1 downTo 0).map { end.minusDays(it.toLong()) }
        data class MutableDay(var sleep: Long? = null, var steps: Long? = null, var screen: Long? = null,
                              var social: Long? = null, var communication: Long? = null, var mood: Int? = null, var energy: Int? = null, var stress: Int? = null,
                              var temp: Double? = null, var rainy: Boolean? = null, var visits: Int = 0, var partial: Boolean = false)
        val map = dates.associateWith { MutableDay() }.toMutableMap()
        LifeSyncHistoryStore(context).use { store ->
            val db = store.readableDatabase
            db.rawQuery("SELECT date,steps,sleep_minutes FROM health_history WHERE date BETWEEN ? AND ?", arrayOf(dates.first().toString(),end.toString())).use { c ->
                while(c.moveToNext()) {
                    val target = runCatching { map[LocalDate.parse(c.getString(0))] }.getOrNull() ?: continue
                    if(!c.isNull(1)) target.steps=c.getLong(1)
                    if(!c.isNull(2)) target.sleep=c.getLong(2)
                }
            }
            db.rawQuery("SELECT date,total_minutes,tiktok_minutes,instagram_minutes,whatsapp_minutes,is_partial FROM imported_screen_time WHERE date BETWEEN ? AND ?", arrayOf(dates.first().toString(),end.toString())).use { c ->
                while(c.moveToNext()) {
                    val target = runCatching { map[LocalDate.parse(c.getString(0))] }.getOrNull() ?: continue
                    target.screen=c.getLong(1)
                    val tt=if(c.isNull(2)) null else c.getLong(2)
                    val ig=if(c.isNull(3)) null else c.getLong(3)
                    // Two named apps are not the entire social category; do not extrapolate.
                    target.social=if(tt == null && ig == null) null else (tt ?: 0)+(ig ?: 0)
                    // Communication includes WhatsApp only when its usage is recorded.
                    target.communication=if(c.isNull(4)) null else c.getLong(4)
                    target.partial=c.getInt(5)==1
                }
            }
        }
        // daily_checkin is the real, user-submitted table; synthetic historical test rows are not queried.
        CheckInDatabaseHelper(context).use { store ->
            store.readableDatabase.rawQuery("SELECT date,mood,energy,stress FROM daily_checkin WHERE date BETWEEN ? AND ?",arrayOf(dates.first().toString(),end.toString())).use { c ->
                while(c.moveToNext()) {
                    val target = runCatching { map[LocalDate.parse(c.getString(0))] }.getOrNull() ?: continue
                    target.mood=c.getInt(1);target.energy=c.getInt(2);target.stress=c.getInt(3)
                }
            }
        }
        ContextStore(context).use { store ->
            val db=store.readableDatabase
            db.rawQuery("SELECT substr(observed_at,1,10),AVG(temperature_c),MAX(CASE WHEN weather_code BETWEEN 51 AND 67 OR weather_code BETWEEN 80 AND 82 THEN 1 ELSE 0 END) FROM weather_snapshots WHERE substr(observed_at,1,10) BETWEEN ? AND ? GROUP BY substr(observed_at,1,10)",arrayOf(dates.first().toString(),end.toString())).use { c ->
                while(c.moveToNext()) {
                    val target=runCatching { map[LocalDate.parse(c.getString(0))] }.getOrNull() ?: continue
                    target.temp=c.getDouble(1);target.rainy=c.getInt(2)>0
                }
            }
            val startMs=dates.first().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            db.rawQuery("SELECT date(timestamp_ms/1000,'unixepoch','localtime'),COUNT(*) FROM place_events WHERE event='enter' AND timestamp_ms>=? GROUP BY date(timestamp_ms/1000,'unixepoch','localtime')",arrayOf(startMs.toString())).use { c ->
                while(c.moveToNext()) {
                    val target=runCatching { map[LocalDate.parse(c.getString(0))] }.getOrNull() ?: continue
                    target.visits=c.getInt(1)
                }
            }
        }
        val list=dates.map { date -> val d=map.getValue(date)
            PatternDay(date,d.sleep,d.steps,d.screen,d.social,d.communication,d.energy,d.mood,d.stress,d.temp,d.rainy,d.visits,d.partial)
        }
        return PatternsSnapshot(list, analyze(list), list.count { it.mood!=null })
    }

    private fun analyze(days:List<PatternDay>):List<PatternFinding> {
        val out= mutableListOf<PatternFinding>()
        val sleepPairs=days.mapNotNull { d -> d.sleepMinutes?.let { sleep -> d.energy?.let { sleep / 60.0 to it.toDouble() } } }
        if(sleepPairs.size>=6) {
            val longer=sleepPairs.filter { it.first>=7 }; val shorter=sleepPairs.filter { it.first<7 }
            if(longer.size>=3 && shorter.size>=3) {
                val diff=longer.map { it.second }.average()-shorter.map { it.second }.average()
                if(abs(diff)>=0.3) out+=PatternFinding("🌙","Sleep & energy", "On days following ≥7h of recorded sleep, your reported energy was ${if(diff>0)"higher" else "lower"} by ${"%.1f".format(Locale.US,abs(diff))} points on average. An association, not proof of cause.",sleepPairs.size)
            }
        }
        val stepPairs=days.mapNotNull { d -> d.steps?.let { steps -> d.energy?.let { steps to it.toDouble() } } }
        if(stepPairs.size>=6) {
            val median=stepPairs.map { it.first }.sorted()[stepPairs.size/2]
            val high=stepPairs.filter { it.first>=median }; val low=stepPairs.filter { it.first<median }
            if(high.size>=3 && low.size>=3) {
                val diff=high.map { it.second }.average()-low.map { it.second }.average()
                if(abs(diff)>=0.3) out+=PatternFinding("👟","Movement & energy", "Your energy rating was ${if(diff>0)"higher" else "lower"} by ${"%.1f".format(Locale.US,abs(diff))} points on days with more steps than your median.",stepPairs.size)
            }
        }
        val screenPairs=days.filter { !it.partialScreen }.mapNotNull { d -> d.screenMinutes?.let { screen -> d.stress?.let { screen to it.toDouble() } } }
        if(screenPairs.size>=6) {
            val median=screenPairs.map { it.first }.sorted()[screenPairs.size/2]
            val high=screenPairs.filter { it.first>=median }; val low=screenPairs.filter { it.first<median }
            if(high.size>=3 && low.size>=3) {
                val diff=high.map { it.second }.average()-low.map { it.second }.average()
                if(abs(diff)>=0.3) out+=PatternFinding("📱","Screen Time & stress", "Stress was ${if(diff>0)"higher" else "lower"} by ${"%.1f".format(Locale.US,abs(diff))} points on higher-screen-time days. This does not establish causation.",screenPairs.size)
            }
        }
        val moodDays=days.filter { it.mood!=null }
        val grouped=moodDays.groupBy { it.date.dayOfWeek }
        if(moodDays.size>=14) {
            val adequate=grouped.filterValues { it.size>=3 }
            if(adequate.size>=2) {
                val lowest=adequate.minByOrNull { (_,value)->value.map { it.mood!!.toDouble() }.average() }
                if(lowest!=null) out+=PatternFinding("📅","Day-of-week pattern", "${lowest.key.getDisplayName(TextStyle.FULL,Locale.ENGLISH)} has your lowest average recorded mood among weekdays with at least 3 check-ins. This is preliminary.",moodDays.size)
            }
        }
        val weatherDays=days.filter { it.rainy!=null && it.mood!=null }
        if(weatherDays.size>=6) {
            val rainy=weatherDays.filter { it.rainy==true }
            val dry=weatherDays.filter { it.rainy==false }
            if(rainy.size>=3 && dry.size>=3) {
                val delta=dry.map { it.mood!!.toDouble() }.average()-rainy.map { it.mood!!.toDouble() }.average()
                if(abs(delta)>=0.3) out+=PatternFinding("⛅","Weather & mood", "On non-rainy days your reported mood was ${if(delta>0)"higher" else "lower"} by ${"%.1f".format(Locale.US,abs(delta))} points on average. Small-sample association, not causation.",weatherDays.size)
            }
        }
        val visits=days.sumOf { it.visits }
        if(visits>0) out+=PatternFinding("📍","Your places", "$visits arrivals were registered in saved places during this period. Use your activity check-ins to describe how you felt afterwards.",visits)
        if(out.isEmpty()) out+=PatternFinding("✨","Your patterns are growing", "Keep using Health Connect and submitting daily Check-ins. Personal comparisons appear after enough overlapping real observations are available.",moodDays.size)
        return out
    }
}
