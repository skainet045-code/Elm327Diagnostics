package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionReportCustomerCardTest {
    @Test fun reportCarriesOptionalClientCardAndWorkshopBranding() {
        val session = RecordedSession(
            id = 12L,
            startedAtMillis = 1_000L,
            endedAtMillis = 2_000L,
            vin = "TESTVIN",
            sampleCount = 4,
            vehicleId = 3L,
            licensePlate = "A123BC",
            customerContact = "Иван • +7 900 000-00-00",
            customerComplaint = "Нестабильный холостой ход"
        )
        val branding = ReportBranding("TORQMAX Garage", "Алексей")
        val report = SessionReportExporter.build(session, null, emptyList(), branding = branding)
        assertEquals("A123BC", report.session.licensePlate)
        assertEquals("Иван • +7 900 000-00-00", report.session.customerContact)
        assertEquals("Нестабильный холостой ход", report.session.customerComplaint)
        assertEquals(branding, report.branding)
    }

    @Test fun clientCardFieldsRemainOptionalForPrivateSessions() {
        val session = RecordedSession(1L, 10L, 20L, null, 0)
        val report = SessionReportExporter.build(session, null, emptyList())
        assertEquals(null, report.session.licensePlate)
        assertEquals(null, report.session.customerContact)
        assertEquals(null, report.session.customerComplaint)
        assertEquals(ReportBranding(), report.branding)
    }
}
