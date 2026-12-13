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

}
