package com.example.elmdiag.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

data class RecordedSession(
    val id: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val vin: String?,
    val sampleCount: Int
)

data class SessionSample(
    val timestampMillis: Long,
    val values: Map<String, Double>
)

/** Local-only SQLite storage for diagnostic recording sessions and actual ECU samples. */
class SessionStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE sessions (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                started_at INTEGER NOT NULL,
                ended_at INTEGER,
                vin TEXT,
                sample_count INTEGER NOT NULL DEFAULT 0
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE samples (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL,
                timestamp INTEGER NOT NULL,
                values_json TEXT NOT NULL,
                FOREIGN KEY(session_id) REFERENCES sessions(_id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_samples_session_time ON samples(session_id, timestamp)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versioned migrations are added here before future schema changes.
    }

    fun startSession(startedAtMillis: Long, vin: String?): Long {
        val values = ContentValues().apply {
            put("started_at", startedAtMillis)
            if (vin == null) putNull("vin") else put("vin", vin)
        }
        val db = writableDatabase
        val id = db.insertOrThrow("sessions", null, values)
        db.execSQL("DELETE FROM sessions WHERE _id NOT IN (SELECT _id FROM sessions ORDER BY started_at DESC LIMIT 100)")
        return id
    }

    fun appendSample(sessionId: Long, timestampMillis: Long, values: Map<String, Double>) {
        if (values.isEmpty()) return
        val json = JSONObject().apply { values.forEach { (key, value) -> put(key, value) } }.toString()
        val db = writableDatabase
        db.beginTransaction()
        try {
            val sample = ContentValues().apply {
                put("session_id", sessionId)
                put("timestamp", timestampMillis)
                put("values_json", json)
            }
            db.insertOrThrow("samples", null, sample)
            db.execSQL("UPDATE sessions SET sample_count = sample_count + 1 WHERE _id = ?", arrayOf(sessionId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun closeInterruptedSessions(endedAtMillis: Long) {
        val values = ContentValues().apply { put("ended_at", endedAtMillis) }
        writableDatabase.update("sessions", values, "ended_at IS NULL", null)
    }

    fun finishSession(sessionId: Long, endedAtMillis: Long) {
        val values = ContentValues().apply { put("ended_at", endedAtMillis) }
        writableDatabase.update("sessions", values, "_id = ?", arrayOf(sessionId.toString()))
    }

    fun listSessions(): List<RecordedSession> {
        val result = mutableListOf<RecordedSession>()
        readableDatabase.query(
            "sessions",
            arrayOf("_id", "started_at", "ended_at", "vin", "sample_count"),
            null, null, null, null, "started_at DESC", "100"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += RecordedSession(
                    id = cursor.getLong(0),
                    startedAtMillis = cursor.getLong(1),
                    endedAtMillis = if (cursor.isNull(2)) null else cursor.getLong(2),
                    vin = if (cursor.isNull(3)) null else cursor.getString(3),
                    sampleCount = cursor.getInt(4)
                )
            }
        }
        return result
    }

    fun loadSamples(sessionId: Long): List<SessionSample> {
        val result = mutableListOf<SessionSample>()
        readableDatabase.query(
            "samples",
            arrayOf("timestamp", "values_json"),
            "session_id = ?", arrayOf(sessionId.toString()),
            null, null, "timestamp ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val json = JSONObject(cursor.getString(1))
                val values = buildMap {
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, json.getDouble(key))
                    }
                }
                result += SessionSample(cursor.getLong(0), values)
            }
        }
        return result
    }

    fun deleteSession(sessionId: Long) {
        writableDatabase.delete("sessions", "_id = ?", arrayOf(sessionId.toString()))
    }

    companion object {
        private const val DATABASE_NAME = "elm_diagnostics_sessions.db"
        private const val DATABASE_VERSION = 1
    }
}
