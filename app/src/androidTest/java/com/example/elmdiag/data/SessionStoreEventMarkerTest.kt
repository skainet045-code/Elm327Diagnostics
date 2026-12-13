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
            entries.forEach(first::appendAdapterLog)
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

}
