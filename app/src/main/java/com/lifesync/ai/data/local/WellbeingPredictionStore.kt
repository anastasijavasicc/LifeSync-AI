package com.lifesync.ai.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lifesync.ai.ml.globem.GlobemLstmInference
import java.time.LocalDate

/**
 * Local history of prospective, experimental wellbeing estimates.
 * This is separate from user-authored questionnaires and synthetic test history.
 * Predictions never substitute for observations or questionnaire answers.
 */
class WellbeingPredictionStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext, "lifesync_wellbeing_predictions.db", null, 1
) {
    data class Entry(
        val assessmentDate: LocalDate,
        val calculatedOn: LocalDate,
        val score: Double,
        val observedDays: Int,
        val observedCells: Int,
        val totalCells: Int,
        val modelId: String,
        val savedAtMillis: Long
    )

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS wellbeing_outlook (
                assessment_date TEXT NOT NULL,
                variant TEXT NOT NULL,
                calculated_on TEXT NOT NULL,
                score REAL NOT NULL,
                observed_days INTEGER NOT NULL,
                observed_cells INTEGER NOT NULL,
                total_cells INTEGER NOT NULL,
                model_id TEXT NOT NULL,
                saved_at_millis INTEGER NOT NULL,
                PRIMARY KEY (assessment_date, variant)
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /**
     * Updates today's outlook for tomorrow, never backfills a prediction for a past day.
     * A recalculation on the same day replaces that day's earlier snapshot, recording
     * the new calculation timestamp and the exact model-input coverage.
     */
    fun saveUpcoming(prediction: GlobemLstmInference.Prediction): Boolean {
        if (prediction.variant != GlobemLstmInference.Variant.MULTIMODAL) return false
        val today = LocalDate.now()
        if (prediction.assessmentDate != today.plusDays(1)) return false
        if (!prediction.wellbeingScore.isFinite() || prediction.wellbeingScore !in 0.0..100.0) return false
        val values = ContentValues().apply {
            put("assessment_date", prediction.assessmentDate.toString())
            put("variant", "MULTIMODAL")
            put("calculated_on", today.toString())
            put("score", prediction.wellbeingScore)
            put("observed_days", prediction.observedDays)
            put("observed_cells", prediction.observedCells)
            put("total_cells", prediction.totalCells)
            put("model_id", MODEL_ID)
            put("saved_at_millis", System.currentTimeMillis())
        }
        return writableDatabase.insertWithOnConflict(
            "wellbeing_outlook", null, values, SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L
    }

    fun forDate(date: LocalDate): Entry? {
        val current = readDateVariant(date, "MULTIMODAL")
        if (current != null) return current
        // Legacy wearable history is retained, but never presented as today's new model.
        return if (date < LocalDate.now().plusDays(1)) readDateVariant(date, "WEARABLE") else null
    }

    private fun readDateVariant(date: LocalDate, variant: String): Entry? {
        readableDatabase.query(
            "wellbeing_outlook", null, "assessment_date=? AND variant=?",
            arrayOf(date.toString(), variant), null, null, null
        ).use { c -> return if (c.moveToFirst()) entry(c) else null }
    }

    fun recent(limit: Int = 30): List<Entry> {
        require(limit in 1..365)
        val uniqueDates = mutableSetOf<LocalDate>()
        val items = mutableListOf<Entry>()
        readableDatabase.query(
            "wellbeing_outlook", null, "variant IN (?,?)",
            arrayOf("MULTIMODAL", "WEARABLE"), null, null,
            "assessment_date DESC, CASE WHEN variant='MULTIMODAL' THEN 0 ELSE 1 END ASC"
        ).use { c ->
            while (c.moveToNext() && items.size < limit) {
                val row = entry(c)
                if (uniqueDates.add(row.assessmentDate)) items.add(row)
            }
        }
        return items
    }

    private fun entry(c: android.database.Cursor): Entry {
        fun s(name: String) = c.getString(c.getColumnIndexOrThrow(name))
        fun i(name: String) = c.getInt(c.getColumnIndexOrThrow(name))
        fun l(name: String) = c.getLong(c.getColumnIndexOrThrow(name))
        fun d(name: String) = c.getDouble(c.getColumnIndexOrThrow(name))
        return Entry(
            LocalDate.parse(s("assessment_date")), LocalDate.parse(s("calculated_on")),
            d("score"), i("observed_days"), i("observed_cells"),
            i("total_cells"), s("model_id"), l("saved_at_millis")
        )
    }

    companion object {
        const val MODEL_ID = "globem-multimodal-lstm-panas-0-100-v2"
    }
}
