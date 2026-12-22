package com.lifesync.ai.data.history

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lifesync.ai.data.wearable.WearableSnapshot
import java.time.LocalDate

/** Separate history DB: does not modify existing lifesync.db or real check-in entries. */
class LifeSyncHistoryStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext, "lifesync_history.db", null, 2
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE imported_screen_time (
            date TEXT PRIMARY KEY NOT NULL,
            total_minutes INTEGER NOT NULL,
            tiktok_minutes INTEGER,
            instagram_minutes INTEGER,
            whatsapp_minutes INTEGER,
            is_partial INTEGER NOT NULL,
            source TEXT NOT NULL,
            unlock_duration_minutes INTEGER,
            unlock_count INTEGER
        )""".trimIndent())
        db.execSQL("""CREATE TABLE health_history (
            date TEXT PRIMARY KEY NOT NULL,
            steps INTEGER,
            heart_rate_bpm INTEGER,
            sleep_minutes INTEGER,
            spo2_percent REAL,
            active_calories_kcal REAL,
            source TEXT NOT NULL,
            active_duration_minutes INTEGER,
            sleep_efficiency_percent REAL
        )""".trimIndent())
        db.execSQL("""CREATE TABLE questionnaire_history (
            date TEXT PRIMARY KEY NOT NULL,
            mood INTEGER NOT NULL,
            energy INTEGER NOT NULL,
            stress INTEGER NOT NULL,
            fatigue INTEGER NOT NULL,
            motivation INTEGER NOT NULL,
            is_synthetic INTEGER NOT NULL,
            method TEXT NOT NULL
        )""".trimIndent())
    }

    /** Add nullable GLOBEM fields without recreating tables or touching user check-ins. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE health_history ADD COLUMN active_duration_minutes INTEGER")
            db.execSQL("ALTER TABLE health_history ADD COLUMN sleep_efficiency_percent REAL")
            db.execSQL("ALTER TABLE imported_screen_time ADD COLUMN unlock_duration_minutes INTEGER")
            db.execSQL("ALTER TABLE imported_screen_time ADD COLUMN unlock_count INTEGER")
        }
    }

    data class ScreenDay(
        val date: LocalDate,
        val totalMinutes: Long,
        val tiktokMinutes: Long?,
        val instagramMinutes: Long?,
        val whatsappMinutes: Long?,
        val partial: Boolean
    )

    /** Idempotent import: all measurements originate from iPhone screenshot transcription. */
    fun importIphoneScreens(context: Context) {
        val asset = "iphone_screen_time_2026_11_23_12_16.csv"
        context.assets.open(asset).bufferedReader().useLines { lines ->
            val db = writableDatabase
            db.beginTransaction()
            try {
                lines.drop(1).forEach { line ->
                    val c = line.split(',')
                    if (c.size < 7) return@forEach
                    val v = ContentValues().apply {
                        put("date", c[0])
                        put("total_minutes", c[1].toLong())
                        put("tiktok_minutes", c[2].toLongOrNull())
                        put("instagram_minutes", c[3].toLongOrNull())
                        put("whatsapp_minutes", c[4].toLongOrNull())
                        put("is_partial", if (c[5] == "true") 1 else 0)
                        put("source", c[6])
                    }
                    db.insertWithOnConflict("imported_screen_time", null, v, SQLiteDatabase.CONFLICT_IGNORE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun screenDay(date: LocalDate): ScreenDay? {
        readableDatabase.query("imported_screen_time", null, "date=?",
            arrayOf(date.toString()), null, null, null).use { c ->
            if (!c.moveToFirst()) return null
            fun num(n: String): Long? {
                val ix = c.getColumnIndexOrThrow(n)
                return if (c.isNull(ix)) null else c.getLong(ix)
            }
            return ScreenDay(date, c.getLong(c.getColumnIndexOrThrow("total_minutes")),
                num("tiktok_minutes"), num("instagram_minutes"), num("whatsapp_minutes"),
                c.getInt(c.getColumnIndexOrThrow("is_partial")) == 1)
        }
    }

    /** Cache the fields returned by Health Connect without deleting independently
     * verified GLOBEM features already saved for this date.
     */
    fun storeHealth(snapshot: WearableSnapshot) {
        val values = ContentValues().apply {
            put("date", snapshot.date.toString())
            if (snapshot.steps == null) putNull("steps") else put("steps", snapshot.steps)
            if (snapshot.averageHeartRate == null) putNull("heart_rate_bpm") else put("heart_rate_bpm", snapshot.averageHeartRate)
            if (snapshot.sleepMinutes == null) putNull("sleep_minutes") else put("sleep_minutes", snapshot.sleepMinutes)
            if (snapshot.oxygenSaturation == null) putNull("spo2_percent") else put("spo2_percent", snapshot.oxygenSaturation)
            if (snapshot.activeCalories == null) putNull("active_calories_kcal") else put("active_calories_kcal", snapshot.activeCalories)
            put("source", "health_connect")
        }
        writableDatabase.insertWithOnConflict(
            "health_history", null, values, SQLiteDatabase.CONFLICT_IGNORE
        )
        // UPDATE changes only the Health Connect columns, preserving GLOBEM columns.
        writableDatabase.update(
            "health_history", values, "date=?", arrayOf(snapshot.date.toString())
        )
    }

    /** A calendar day of observed inputs. Missing observations remain null. */
    data class GlobemDay(
        val date: LocalDate,
        val steps: Long?,
        val activeDurationMinutes: Long?,
        val sleepMinutes: Long?,
        val sleepEfficiencyPercent: Double?,
        val unlockDurationMinutes: Long?,
        val unlockCount: Long?
    )

    /** Read a single day without substituting zero for an unknown measurement.
     * Historical iPhone total screen time is NOT necessarily screen-unlock duration.
     */
    fun globemDay(date: LocalDate): GlobemDay {
        var steps: Long? = null
        var activeDuration: Long? = null
        var sleep: Long? = null
        var efficiency: Double? = null
        var unlockDuration: Long? = null
        var unlocks: Long? = null

        readableDatabase.rawQuery(
            "SELECT steps, active_duration_minutes, sleep_minutes, sleep_efficiency_percent " +
                    "FROM health_history WHERE date=?", arrayOf(date.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                steps = if (c.isNull(0)) null else c.getLong(0)
                activeDuration = if (c.isNull(1)) null else c.getLong(1)
                sleep = if (c.isNull(2)) null else c.getLong(2)
                efficiency = if (c.isNull(3)) null else c.getDouble(3)
            }
        }
        readableDatabase.rawQuery(
            "SELECT unlock_duration_minutes, unlock_count, is_partial " +
                    "FROM imported_screen_time WHERE date=?", arrayOf(date.toString())
        ).use { c ->
            if (c.moveToFirst() && c.getInt(2) == 0) {
                unlockDuration = if (c.isNull(0)) null else c.getLong(0)
                unlocks = if (c.isNull(1)) null else c.getLong(1)
            }
        }
        return GlobemDay(date, steps, activeDuration, sleep, efficiency,
            unlockDuration, unlocks)
    }

    /** Only record verified fields using the same operational definitions as training.
     * Null arguments mean "no new observation" and never overwrite verified values.
     */
    fun updateVerifiedGlobemWearable(
        date: LocalDate,
        activeDurationMinutes: Long? = null,
        sleepEfficiencyPercent: Double? = null
    ) {
        require(activeDurationMinutes == null || activeDurationMinutes >= 0L)
        require(sleepEfficiencyPercent == null ||
                (sleepEfficiencyPercent.isFinite() && sleepEfficiencyPercent in 0.0..100.0))
        if (activeDurationMinutes == null && sleepEfficiencyPercent == null) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "INSERT OR IGNORE INTO health_history(date,source) VALUES (?,?)",
                arrayOf(date.toString(), "globem_verified")
            )
            val values = ContentValues().apply {
                activeDurationMinutes?.let { put("active_duration_minutes", it) }
                sleepEfficiencyPercent?.let { put("sleep_efficiency_percent", it) }
            }
            db.update("health_history", values, "date=?", arrayOf(date.toString()))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    /** Only for independently confirmed screen-unlock features, never total screen time. */
    fun updateVerifiedGlobemPhone(
        date: LocalDate,
        unlockDurationMinutes: Long? = null,
        unlockCount: Long? = null
    ) {
        require(unlockDurationMinutes == null || unlockDurationMinutes >= 0L)
        require(unlockCount == null || unlockCount >= 0L)
        if (unlockDurationMinutes == null && unlockCount == null) return
        val values = ContentValues().apply {
            unlockDurationMinutes?.let { put("unlock_duration_minutes", it) }
            unlockCount?.let { put("unlock_count", it) }
        }
        // Never create a fictitious total_minutes observation to satisfy NOT NULL.
        writableDatabase.update(
            "imported_screen_time", values, "date=? AND is_partial=0",
            arrayOf(date.toString())
        )
    }

    /** Generate repeatable *synthetic* questionnaires for UI testing, without
     * inserting them into the real daily_checkin table or claiming user submitted them. */
    fun seedSyntheticQuestionnaire(date: LocalDate, snapshot: WearableSnapshot?, screen: ScreenDay?) {
        val sleepH = (snapshot?.sleepMinutes?.toDouble() ?: 450.0) / 60.0
        val steps = snapshot?.steps?.toDouble() ?: 6500.0
        val screenH = (screen?.totalMinutes?.toDouble() ?: 360.0) / 60.0
        val jitter = java.util.Random(date.toEpochDay() * 97L + 12345L)
        fun score(v: Double): Int = kotlin.math.round(v + (jitter.nextDouble() - .5) * 1.6).toInt().coerceIn(1, 5)
        val energy = score(3.0 + .45 * (sleepH - 7.0) + .00012 * (steps - 6000) - .09 * (screenH - 6))
        val fatigue = score(6.0 - energy.toDouble())
        val stress = score(3.0 + .18 * (screenH - 6) - .22 * (sleepH - 7))
        val mood = score(3.0 + .5 * (energy - 3) - .3 * (stress - 3))
        val motivation = score(3.0 + .5 * (energy - 3) + .00004 * (steps - 6000))
        val v = ContentValues().apply {
            put("date", date.toString()); put("mood", mood); put("energy", energy)
            put("stress", stress); put("fatigue", fatigue); put("motivation", motivation)
            put("is_synthetic", 1); put("method", "rule_based_synthetic_v1")
        }
        writableDatabase.insertWithOnConflict("questionnaire_history", null, v, SQLiteDatabase.CONFLICT_IGNORE)
    }
}
