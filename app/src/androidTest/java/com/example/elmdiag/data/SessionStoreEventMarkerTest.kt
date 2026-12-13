package com.example.elmdiag.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.domain.TelemetryEventMarker
import com.example.elmdiag.data.StoredAdapterLog
import com.example.elmdiag.domain.TelemetryMarkerKind
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionStoreEventMarkerTest {
    @Test
    fun eventMarkersPersistWithTheirSessionAndCascadeOnDelete() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase("elm_diagnostics_event_test.db")
        val store = SessionStore(context, databaseName = "elm_diagnostics_event_test.db")
        try {
            val sessionId = store.startSession(
                startedAtMillis = 1_000L,
                vin = null,
                vehicleId = null,
                dataSource = "REAL_ECU"
            )
            val manual = TelemetryEventMarker(1_500L, TelemetryMarkerKind.MANUAL, "Проверка разъёма")
            val dtc = TelemetryEventMarker(2_000L, TelemetryMarkerKind.NEW_DTC, "Новая ошибка P0301", "P0301")
            store.appendEventMarker(sessionId, manual)
            store.appendEventMarker(sessionId, dtc)

            assertEquals(listOf(manual, dtc), store.loadEventMarkers(sessionId))

            store.deleteSession(sessionId)
            assertEquals(emptyList<TelemetryEventMarker>(), store.loadEventMarkers(sessionId))
        } finally {
            store.close()
            context.deleteDatabase("elm_diagnostics_event_test.db")
        }
    }
    @Test
    fun adapterLogsPersistAcrossStoreInstancesAndCanBeCleared() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase("elm_diagnostics_adapter_log_test.db")
        val first = SessionStore(context, databaseName = "elm_diagnostics_adapter_log_test.db")
        try {
            val entries = listOf(StoredAdapterLog(1_000L, "> 0100", true), StoredAdapterLog(1_050L, "< 4100BE1FA813", false))
            first.appendAdapterLogs(entries)
        } finally { first.close() }
        val reopened = SessionStore(context, databaseName = "elm_diagnostics_adapter_log_test.db")
        try {
            assertEquals(listOf(StoredAdapterLog(1_000L, "> 0100", true), StoredAdapterLog(1_050L, "< 4100BE1FA813", false)), reopened.loadAdapterLogs())
            reopened.clearAdapterLogs()
            assertEquals(emptyList<StoredAdapterLog>(), reopened.loadAdapterLogs())
        } finally {
            reopened.close()
            context.deleteDatabase("elm_diagnostics_adapter_log_test.db")
        }
    }

    @Test
    fun diagnosticSnapshotPersistsWithItsSessionAndIsIndependentOfLaterSessions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase("elm_diagnostics_snapshot_test.db")
        val store = SessionStore(context, databaseName = "elm_diagnostics_snapshot_test.db")
        try {
            val sessionId = store.startSession(1_000L, "XTA00000000000000", null, "DIAGNOSTIC_ONLY")
            val snapshot = SessionDiagnosticSnapshot(
                vin = "XTA00000000000000",
                ecuPartNumber = "2112-1411020",
                ecuSoftwareVersion = "1.2",
                calibrationDate = null,
                dtcCodes = listOf("P0301", "P0420"),
                mainConclusion = "Обнаружены коды OBD-II",
                moduleStatuses = mapOf("Двигатель (OBD-II)" to "Проверены режимы 3/7/10", "ABS" to "Не проверен"),
                capturedAtMillis = 2_000L
            )
            store.saveDiagnosticSnapshot(sessionId, snapshot)

            assertEquals(snapshot, store.loadDiagnosticSnapshot(sessionId))
            assertEquals("DIAGNOSTIC_ONLY", store.listSessions().single().dataSource)
            assertEquals(null, store.loadDiagnosticSnapshot(sessionId + 999))

            store.clearDiagnosticSnapshot(sessionId)
            assertEquals(null, store.loadDiagnosticSnapshot(sessionId))
        } finally {
            store.close()
            context.deleteDatabase("elm_diagnostics_snapshot_test.db")
        }
    }


    @Test
    fun versionFiveDatabaseMigratesDiagnosticSnapshotColumnWithoutLosingSessions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "elm_diagnostics_v5_migration_test.db"
        context.deleteDatabase(databaseName)

        // Recreate the schema as it existed immediately before schema version 6.
        val legacyDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath(databaseName),
            null
        )
        try {
            legacyDb.execSQL(
                """CREATE TABLE sessions (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    started_at INTEGER NOT NULL,
                    ended_at INTEGER,
                    vin TEXT,
                    sample_count INTEGER NOT NULL DEFAULT 0,
                    vehicle_id INTEGER,
                    data_source TEXT NOT NULL DEFAULT 'REAL_ECU'
                )""".trimIndent()
            )
            legacyDb.execSQL(
                "INSERT INTO sessions (_id, started_at, ended_at, vin, sample_count, vehicle_id, data_source) " +
                    "VALUES (41, 1000, 2000, 'XTA00000000000000', 3, NULL, 'REAL_ECU')"
            )
            legacyDb.version = 5
        } finally {
            legacyDb.close()
        }

        val migrated = SessionStore(context, databaseName = databaseName)
        try {
            val sessions = migrated.listSessions()
            assertEquals(1, sessions.size)
            assertEquals(41L, sessions.single().id)
            assertEquals("XTA00000000000000", sessions.single().vin)
            assertEquals(3, sessions.single().sampleCount)
            assertEquals("REAL_ECU", sessions.single().dataSource)
            assertEquals(null, migrated.loadDiagnosticSnapshot(41L))
        } finally {
            migrated.close()
            context.deleteDatabase(databaseName)
        }
    }

}
