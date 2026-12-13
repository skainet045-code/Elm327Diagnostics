package com.example.elmdiag.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import org.json.JSONObject
import org.json.JSONArray
import com.example.elmdiag.domain.TelemetryEventMarker
import com.example.elmdiag.domain.TelemetryMarkerKind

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
    val dataSource: String = "REAL_ECU"
)

data class SessionSample(
    val timestampMillis: Long,
    val values: Map<String, Double>
)

data class StoredAdapterLog(
    val timestampMillis: Long,
    val text: String,
    val isCommand: Boolean
)

/** Local-only SQLite storage for garage profiles, recording sessions and actual ECU samples. */
class SessionStore(context: Context, databaseName: String = DATABASE_NAME) : SQLiteOpenHelper(
    context.applicationContext,
    databaseName,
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
        createEventMarkersTable(db)
        createAdapterLogsTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createVehiclesTable(db)
            db.execSQL("ALTER TABLE sessions ADD COLUMN vehicle_id INTEGER REFERENCES vehicles(_id) ON DELETE SET NULL")
            db.execSQL("CREATE INDEX idx_sessions_vehicle ON sessions(vehicle_id)")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE sessions ADD COLUMN data_source TEXT NOT NULL DEFAULT 'REAL_ECU'")
        }
        if (oldVersion < 4) createEventMarkersTable(db)
        if (oldVersion < 5) createAdapterLogsTable(db)
        if (oldVersion < 6) db.execSQL("ALTER TABLE sessions ADD COLUMN diagnostic_snapshot_json TEXT")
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
                data_source TEXT NOT NULL DEFAULT 'REAL_ECU',
                diagnostic_snapshot_json TEXT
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

    private fun createAdapterLogsTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE adapter_logs (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                text TEXT NOT NULL,
                is_command INTEGER NOT NULL DEFAULT 0
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_adapter_logs_timestamp ON adapter_logs(timestamp)")
    }

    fun appendAdapterLog(entry: StoredAdapterLog) = appendAdapterLogs(listOf(entry))

    /** Persists a group of terminal events in one transaction to reduce SQLite write overhead. */
    fun appendAdapterLogs(entries: List<StoredAdapterLog>) {
        if (entries.isEmpty()) return
        val db = writableDatabase
        db.transaction {
            var lastInsertedId = 0L
            entries.forEach { entry ->
                val values = ContentValues().apply {
                    put("timestamp", entry.timestampMillis)
                    put("text", entry.text)
                    put("is_command", if (entry.isCommand) 1 else 0)
                }
                lastInsertedId = insertOrThrow("adapter_logs", null, values)
            }
            // Prune after crossing a 250-row boundary, not once per event.
            if (lastInsertedId % 250L < entries.size || lastInsertedId % 250L == 0L) {
                execSQL("DELETE FROM adapter_logs WHERE _id NOT IN (SELECT _id FROM adapter_logs ORDER BY _id DESC LIMIT 50000)")
            }
        }
    }

    fun loadAdapterLogs(): List<StoredAdapterLog> {
        val newestFirst = mutableListOf<StoredAdapterLog>()
        readableDatabase.rawQuery("SELECT timestamp, text, is_command FROM adapter_logs ORDER BY _id DESC LIMIT 50000", null).use { cursor ->
            while (cursor.moveToNext()) {
                newestFirst += StoredAdapterLog(cursor.getLong(0), cursor.getString(1), cursor.getInt(2) != 0)
            }
        }
        return newestFirst.asReversed()
    }

    fun clearAdapterLogs() {
        writableDatabase.delete("adapter_logs", null, null)
    }

    private fun createEventMarkersTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE event_markers (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL,
                timestamp INTEGER NOT NULL,
                kind TEXT NOT NULL,
                label TEXT NOT NULL,
                dtc_code TEXT,
                FOREIGN KEY(session_id) REFERENCES sessions(_id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_event_markers_session_time ON event_markers(session_id, timestamp)")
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

    fun startSession(startedAtMillis: Long, vin: String?, vehicleId: Long?, dataSource: String = "REAL_ECU"): Long {
        val values = ContentValues().apply {
            put("started_at", startedAtMillis)
            if (vin == null) putNull("vin") else put("vin", vin)
            if (vehicleId == null) putNull("vehicle_id") else put("vehicle_id", vehicleId)
            put("data_source", dataSource.takeIf { it == "DEMO_SIMULATION" || it == "DIAGNOSTIC_ONLY" } ?: "REAL_ECU")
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

    /** Persist the DTC/ECU result that belongs to this recording, not whichever screen is open later. */
    fun saveDiagnosticSnapshot(sessionId: Long, snapshot: SessionDiagnosticSnapshot) {
        val json = JSONObject().apply {
            put("vin", snapshot.vin ?: JSONObject.NULL)
            put("ecuPartNumber", snapshot.ecuPartNumber ?: JSONObject.NULL)
            put("ecuSoftwareVersion", snapshot.ecuSoftwareVersion ?: JSONObject.NULL)
            put("calibrationDate", snapshot.calibrationDate ?: JSONObject.NULL)
            put("dtcCodes", JSONArray(snapshot.dtcCodes))
            put("mainConclusion", snapshot.mainConclusion)
            put("moduleStatuses", JSONObject().apply {
                snapshot.moduleStatuses.forEach { (key, value) -> put(key, value) }
            })
            put("capturedAtMillis", snapshot.capturedAtMillis)
        }.toString()
        val values = ContentValues().apply { put("diagnostic_snapshot_json", json) }
        writableDatabase.update("sessions", values, "_id = ?", arrayOf(sessionId.toString()))
    }

    fun clearDiagnosticSnapshot(sessionId: Long) {
        val values = ContentValues().apply { putNull("diagnostic_snapshot_json") }
        writableDatabase.update("sessions", values, "_id = ?", arrayOf(sessionId.toString()))
    }

    fun loadDiagnosticSnapshot(sessionId: Long): SessionDiagnosticSnapshot? {
        readableDatabase.query(
            "sessions", arrayOf("diagnostic_snapshot_json"),
            "_id = ?", arrayOf(sessionId.toString()), null, null, null
        ).use { cursor ->
            if (!cursor.moveToFirst() || cursor.isNull(0)) return null
            return runCatching {
                val json = JSONObject(cursor.getString(0))
                val codesJson = json.optJSONArray("dtcCodes") ?: JSONArray()
                val codes = (0 until codesJson.length()).mapNotNull { index ->
                    codesJson.optString(index).takeIf { it.isNotBlank() }
                }
                val statusesJson = json.optJSONObject("moduleStatuses") ?: JSONObject()
                val statuses = buildMap {
                    val keys = statusesJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, statusesJson.optString(key))
                    }
                }
                SessionDiagnosticSnapshot(
                    vin = json.optString("vin").takeUnless { it == "null" || it.isBlank() },
                    ecuPartNumber = json.optString("ecuPartNumber").takeUnless { it == "null" || it.isBlank() },
                    ecuSoftwareVersion = json.optString("ecuSoftwareVersion").takeUnless { it == "null" || it.isBlank() },
                    calibrationDate = json.optString("calibrationDate").takeUnless { it == "null" || it.isBlank() },
                    dtcCodes = codes,
                    mainConclusion = json.optString("mainConclusion"),
                    moduleStatuses = statuses,
                    capturedAtMillis = json.optLong("capturedAtMillis")
                )
            }.getOrNull()
        }
    }

    fun listSessions(): List<RecordedSession> {
        val result = mutableListOf<RecordedSession>()
        readableDatabase.query(
            "sessions",
            arrayOf("_id", "started_at", "ended_at", "vin", "sample_count", "vehicle_id", "data_source"),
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
                    dataSource = cursor.getString(6) ?: "REAL_ECU"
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

    fun appendEventMarker(sessionId: Long, marker: TelemetryEventMarker) {
        val values = ContentValues().apply {
            put("session_id", sessionId)
            put("timestamp", marker.timestampMillis)
            put("kind", marker.kind.name)
            put("label", marker.label)
            if (marker.dtcCode == null) putNull("dtc_code") else put("dtc_code", marker.dtcCode)
        }
        writableDatabase.insertOrThrow("event_markers", null, values)
    }

    fun loadEventMarkers(sessionId: Long): List<TelemetryEventMarker> {
        val result = mutableListOf<TelemetryEventMarker>()
        readableDatabase.query(
            "event_markers",
            arrayOf("timestamp", "kind", "label", "dtc_code"),
            "session_id = ?", arrayOf(sessionId.toString()),
            null, null, "timestamp ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val kind = runCatching { TelemetryMarkerKind.valueOf(cursor.getString(1)) }.getOrNull() ?: continue
                val dtcCode = if (cursor.isNull(3)) null else cursor.getString(3)
                val marker = runCatching {
                    TelemetryEventMarker(cursor.getLong(0), kind, cursor.getString(2), dtcCode)
                }.getOrNull() ?: continue
                result += marker
            }
        }
        return result
    }

    fun deleteSession(sessionId: Long) {
        writableDatabase.delete("sessions", "_id = ?", arrayOf(sessionId.toString()))
    }

    companion object {
        private const val DATABASE_NAME = "elm_diagnostics_sessions.db"
        private const val DATABASE_VERSION = 6
    }
}
