package com.lifesync.ai.context

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SavedPlace(val id: String, val label: String, val lat: Double, val lon: Double, val radius: Float = 180f)

class ContextStore(context: Context): SQLiteOpenHelper(context, "lifesync_context.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE places (id TEXT PRIMARY KEY, label TEXT NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL, radius REAL NOT NULL)")
        db.execSQL("CREATE TABLE place_events (id INTEGER PRIMARY KEY AUTOINCREMENT, place_id TEXT NOT NULL, event TEXT NOT NULL, timestamp_ms INTEGER NOT NULL, origin TEXT NOT NULL)")
        db.execSQL("CREATE TABLE weather_snapshots (observed_at TEXT PRIMARY KEY, location_name TEXT NOT NULL, temperature_c REAL NOT NULL, humidity_pct INTEGER NOT NULL, weather_code INTEGER NOT NULL, retrieved_ms INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE context_checkins (id INTEGER PRIMARY KEY AUTOINCREMENT, place_id TEXT NOT NULL, timestamp_ms INTEGER NOT NULL, mood INTEGER NOT NULL, energy INTEGER NOT NULL, stress INTEGER NOT NULL, origin TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun save(place: SavedPlace) { writableDatabase.insertWithOnConflict("places", null, ContentValues().apply {
        put("id", place.id); put("label", place.label); put("latitude", place.lat); put("longitude", place.lon); put("radius", place.radius)
    }, SQLiteDatabase.CONFLICT_REPLACE) }
    fun allPlaces(): List<SavedPlace> {
        val list= mutableListOf<SavedPlace>()
        readableDatabase.rawQuery("SELECT id,label,latitude,longitude,radius FROM places",null).use { c ->
            while(c.moveToNext()) list.add(SavedPlace(c.getString(0),c.getString(1),c.getDouble(2),c.getDouble(3),c.getFloat(4)))
        }; return list
    }
    fun place(id:String)=allPlaces().firstOrNull { it.id==id }
    fun remove(id:String) { writableDatabase.delete("places", "id=?", arrayOf(id)) }
    fun event(id:String, event:String) { writableDatabase.insert("place_events",null, ContentValues().apply {
        put("place_id",id);put("event",event);put("timestamp_ms",System.currentTimeMillis());put("origin","geofence")
    }) }
    fun weather(observedAt:String, location:String, temp:Double, humidity:Int, code:Int) {
        writableDatabase.insertWithOnConflict("weather_snapshots",null,ContentValues().apply {
            put("observed_at",observedAt);put("location_name",location);put("temperature_c",temp)
            put("humidity_pct",humidity);put("weather_code",code);put("retrieved_ms",System.currentTimeMillis())
        },SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun checkIn(id:String,mood:Int,energy:Int,stress:Int) { writableDatabase.insert("context_checkins",null,ContentValues().apply {
        put("place_id",id); put("timestamp_ms",System.currentTimeMillis());put("mood",mood);put("energy",energy);put("stress",stress);put("origin","user")
    }) }
}
