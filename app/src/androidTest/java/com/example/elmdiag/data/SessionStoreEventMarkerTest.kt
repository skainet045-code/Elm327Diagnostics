package com.example.elmdiag.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.domain.TelemetryEventMarker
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
}
