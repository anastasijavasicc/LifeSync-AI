package com.lifesync.ai.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/**
 * Only manually submitted PANAS-style ratings are stored here.
 * Five positive items followed by five negative items, rated 0..4.
 * This store does not write to or modify existing Check-in databases.
 */
data class PanasDaily(
    val date: LocalDate,
    val ratings: List<Int>,
    val positive: Int,
    val negative: Int
)

class PanasDailyStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "lifesync_panas.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE panas_daily (
                date TEXT PRIMARY KEY NOT NULL,
                ratings TEXT NOT NULL,
                positive INTEGER NOT NULL,
                negative INTEGER NOT NULL,
                saved_at_millis INTEGER NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Indexes 0..4 = positive, 5..9 = negative. No automatic generation. */
    fun save(date: LocalDate, ratings: List<Int>) {
        require(date <= LocalDate.now())
        require(ratings.size == 10 && ratings.all { it in 0..4 })
        val v = ContentValues().apply {
            put("date", date.toString())
            put("ratings", ratings.joinToString(","))
            put("positive", ratings.take(5).sum())
            put("negative", ratings.drop(5).sum())
            put("saved_at_millis", System.currentTimeMillis())
        }
        check(writableDatabase.insertWithOnConflict(
            "panas_daily", null, v, SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L) { "Could not save PANAS check-in." }
    }

    fun getByDate(date: LocalDate): PanasDaily? = query(
        "date=?", arrayOf(date.toString())
    )

    fun latestOnOrBefore(date: LocalDate): PanasDaily? = query(
        "date<=?", arrayOf(date.toString())
    )

    private fun query(where: String, args: Array<String>): PanasDaily? {
        readableDatabase.query("panas_daily", null, where, args, null, null,
            "date DESC", "1").use { c ->
            if (!c.moveToFirst()) return null
            val ratings = c.getString(c.getColumnIndexOrThrow("ratings"))
                .split(',').map { it.toInt() }
            if (ratings.size != 10 || ratings.any { it !in 0..4 }) return null
            return PanasDaily(
                date = LocalDate.parse(c.getString(c.getColumnIndexOrThrow("date"))),
                ratings = ratings,
                positive = c.getInt(c.getColumnIndexOrThrow("positive")),
                negative = c.getInt(c.getColumnIndexOrThrow("negative"))
            )
        }
    }
}
