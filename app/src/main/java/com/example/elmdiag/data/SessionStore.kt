package com.example.elmdiag.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import org.json.JSONObject

data class VehicleProfile(
    val id: Long = 0,
    val name: String,
    val make: String,
    val model: String,
    val year: String = "",
    val engine: String = "",
    val vin: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val displayName: String get() = name.ifBlank { listOf(make, model).filter { it.isNotBlank() }.joinToString(" ") }
    val isPureElectric: Boolean get() = VehiclePowertrainClassifier.isPureElectric(make, model, engine, name)
}

/** Explicit BEV markers select the EV dashboard; explicit HEV/PHEV/DM-i/DM-p stay hybrid. */
object VehiclePowertrainClassifier {
    fun isPureElectric(make: String, model: String, engine: String, name: String = ""): Boolean {
        val text = listOf(make, model, engine, name).joinToString(" ").lowercase()
        val explicitHybrid = Regex("""\b(phev|hev|dm[- ]?i|dm[- ]?p)\b|plug.?in hybrid|подключаемый гибрид""", RegexOption.IGNORE_CASE)
        if (explicitHybrid.containsMatchIn(text)) return false
        val explicitElectric = Regex("""\b(bev|ev)\b|battery electric|электромобил|полностью электрическ|чистый электрическ""", RegexOption.IGNORE_CASE)
        return explicitElectric.containsMatchIn(text)
    }
}

data class RecordedSession(
    val id: Long,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val vin: String?,
    val sampleCount: Int,
    val vehicleId: Long? = null,
    val licensePlate: String? = null,
    val customerContact: String? = null,
    val customerComplaint: String? = null
)

data class SessionCustomerCard(
    val licensePlate: String = "",
    val customerContact: String = "",
    val customerComplaint: String = ""
)

data class SessionSample(
    val timestampMillis: Long,
    val values: Map<String, Double>
)

/** Local-only SQLite storage for garage profiles, recording sessions and actual ECU samples. */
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
        createVehiclesTable(db)
        createSessionsTable(db)
        createSamplesTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createVehiclesTable(db)
            db.execSQL("ALTER TABLE sessions ADD COLUMN vehicle_id INTEGER REFERENCES vehicles(_id) ON DELETE SET NULL")
            db.execSQL("CREATE INDEX idx_sessions_vehicle ON sessions(vehicle_id)")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE sessions ADD COLUMN license_plate TEXT")
            db.execSQL("ALTER TABLE sessions ADD COLUMN customer_contact TEXT")
            db.execSQL("ALTER TABLE sessions ADD COLUMN customer_complaint TEXT")
        }
    }

    private fun createVehiclesTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE vehicles (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                make TEXT NOT NULL,
                model TEXT NOT NULL,
                year TEXT,
                engine TEXT,
                vin TEXT,
                created_at INTEGER NOT NULL
            )""".trimIndent()
        )
    }

    private fun createSessionsTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE sessions (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                started_at INTEGER NOT NULL,
                ended_at INTEGER,
                vin TEXT,
                sample_count INTEGER NOT NULL DEFAULT 0,
                vehicle_id INTEGER REFERENCES vehicles(_id) ON DELETE SET NULL,
                license_plate TEXT,
                customer_contact TEXT,
                customer_complaint TEXT
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_sessions_vehicle ON sessions(vehicle_id)")
    }

    private fun createSamplesTable(db: SQLiteDatabase) {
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

    fun saveVehicle(vehicle: VehicleProfile): Long {
        val values = ContentValues().apply {
            put("name", vehicle.name)
            put("make", vehicle.make)
            put("model", vehicle.model)
            put("year", vehicle.year)
            put("engine", vehicle.engine)
            put("vin", vehicle.vin)
            if (vehicle.id == 0L) put("created_at", vehicle.createdAtMillis)
        }
        val db = writableDatabase
        return if (vehicle.id > 0) {
            db.update("vehicles", values, "_id = ?", arrayOf(vehicle.id.toString()))
            vehicle.id
        } else {
            db.insertOrThrow("vehicles", null, values)
        }
    }

    fun listVehicles(): List<VehicleProfile> {
        val result = mutableListOf<VehicleProfile>()
        readableDatabase.query(
            "vehicles",
            arrayOf("_id", "name", "make", "model", "year", "engine", "vin", "created_at"),
            null, null, null, null, "created_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += VehicleProfile(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    make = cursor.getString(2),
                    model = cursor.getString(3),
                    year = cursor.getString(4) ?: "",
                    engine = cursor.getString(5) ?: "",
                    vin = cursor.getString(6) ?: "",
                    createdAtMillis = cursor.getLong(7)
                )
            }
        }
        return result
    }

    fun deleteVehicle(vehicleId: Long) {
        writableDatabase.delete("vehicles", "_id = ?", arrayOf(vehicleId.toString()))
    }

    fun updateVehicleVin(vehicleId: Long, vin: String) {
        val values = ContentValues().apply { put("vin", vin) }
        writableDatabase.update("vehicles", values, "_id = ?", arrayOf(vehicleId.toString()))
    }

    fun startSession(startedAtMillis: Long, vin: String?, vehicleId: Long?): Long {
        val values = ContentValues().apply {
            put("started_at", startedAtMillis)
            if (vin == null) putNull("vin") else put("vin", vin)
            if (vehicleId == null) putNull("vehicle_id") else put("vehicle_id", vehicleId)
        }
        val db = writableDatabase
        val id = db.insertOrThrow("sessions", null, values)
        db.execSQL("DELETE FROM sessions WHERE _id NOT IN (SELECT _id FROM sessions ORDER BY started_at DESC LIMIT 100)")
        return id
    }

    fun updateSessionCustomerCard(sessionId: Long, card: SessionCustomerCard) {
        val values = ContentValues().apply {
            put("license_plate", card.licensePlate.trim().takeIf(String::isNotBlank))
            put("customer_contact", card.customerContact.trim().takeIf(String::isNotBlank))
            put("customer_complaint", card.customerComplaint.trim().takeIf(String::isNotBlank))
        }
        writableDatabase.update("sessions", values, "_id = ?", arrayOf(sessionId.toString()))
    }

    fun appendSample(sessionId: Long, timestampMillis: Long, values: Map<String, Double>) {
        if (values.isEmpty()) return
        val json = JSONObject().apply { values.forEach { (key, value) -> put(key, value) } }.toString()
        val db = writableDatabase
        db.transaction {
            val sample = ContentValues().apply {
                put("session_id", sessionId)
                put("timestamp", timestampMillis)
                put("values_json", json)
            }
            insertOrThrow("samples", null, sample)
            execSQL("UPDATE sessions SET sample_count = sample_count + 1 WHERE _id = ?", arrayOf(sessionId))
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
            arrayOf("_id", "started_at", "ended_at", "vin", "sample_count", "vehicle_id",
                "license_plate", "customer_contact", "customer_complaint"),
            null, null, null, null, "started_at DESC", "100"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += RecordedSession(
                    id = cursor.getLong(0),
                    startedAtMillis = cursor.getLong(1),
                    endedAtMillis = if (cursor.isNull(2)) null else cursor.getLong(2),
                    vin = if (cursor.isNull(3)) null else cursor.getString(3),
                    sampleCount = cursor.getInt(4),
                    vehicleId = if (cursor.isNull(5)) null else cursor.getLong(5),
                    licensePlate = if (cursor.isNull(6)) null else cursor.getString(6),
                    customerContact = if (cursor.isNull(7)) null else cursor.getString(7),
                    customerComplaint = if (cursor.isNull(8)) null else cursor.getString(8)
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
        private const val DATABASE_VERSION = 3
    }
}
