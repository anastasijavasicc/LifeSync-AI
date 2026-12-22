package com.lifesync.ai.data.assistant

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class AssistantChatMessage(val role: String, val text: String, val timestamp: Long)

class AssistantConversationStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "lifesync_assistant.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE messages (id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, body TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE daily_guidance (day TEXT PRIMARY KEY NOT NULL, response TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun messages(limit: Int = 40): List<AssistantChatMessage> {
        val out = mutableListOf<AssistantChatMessage>()
        readableDatabase.rawQuery("SELECT role, body, created_at FROM (SELECT id, role, body, created_at FROM messages ORDER BY id DESC LIMIT ?) ORDER BY id ASC", arrayOf(limit.toString())).use { c ->
            while (c.moveToNext()) out.add(AssistantChatMessage(c.getString(0), c.getString(1), c.getLong(2)))
        }
        return out
    }
    fun add(role: String, text: String) {
        require(role in listOf("user", "assistant"))
        writableDatabase.insert("messages", null, ContentValues().apply {
            put("role", role); put("body", text); put("created_at", System.currentTimeMillis())
        })
    }
    fun guidance(day: String): String? {
        readableDatabase.rawQuery("SELECT response FROM daily_guidance WHERE day=?", arrayOf(day)).use {
            return if (it.moveToFirst()) it.getString(0) else null
        }
    }
    fun saveGuidance(day: String, response: String) {
        writableDatabase.insertWithOnConflict("daily_guidance", null, ContentValues().apply {
            put("day", day); put("response", response); put("created_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun clear() { writableDatabase.delete("messages", null, null); writableDatabase.delete("daily_guidance", null, null) }
}
