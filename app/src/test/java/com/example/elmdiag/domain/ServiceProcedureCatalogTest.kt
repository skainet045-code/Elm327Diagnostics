package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceProcedureCatalogTest {
    @Test
    fun catalogContainsRequestedServiceOperations() {
        val ids = ServiceProcedureCatalog.procedures.map { it.id }.toSet()
        assertTrue("cluster.gauge_sweep" in ids)
        assertTrue("body.lighting_configuration" in ids)
        assertTrue("engine.throttle_adaptation" in ids)
        assertTrue("transmission.cvt_oil_age_reset" in ids)
        assertTrue("emissions.dpf_regeneration" in ids)
    }

    @Test
    fun noProcedureIsMarkedAsUniversallyExecutable() {
        assertTrue(ServiceProcedureCatalog.procedures.all {
            it.availability != ProcedureAvailability.CATALOG_ONLY ||
                it.kind == ProcedureKind.SAFETY_DIAGNOSTIC
        })
        assertTrue(ServiceProcedureCatalog.procedures.none {
            it.availability == ProcedureAvailability.VEHICLE_PROFILE_REQUIRED &&
                it.requirements.isBlank()
        })
    }

    @Test
    fun dpfRegenerationIsSafetyRestrictedAndBeltWarningDisableIsAbsent() {
        val dpf = ServiceProcedureCatalog.find("emissions.dpf_regeneration")
        assertNotNull(dpf)
        assertEquals(ProcedureAvailability.SAFETY_RESTRICTED, dpf!!.availability)
        assertTrue(dpf.safetyNote.contains("пожар", ignoreCase = true))
        assertNull(ServiceProcedureCatalog.find("safety.disable_belt_chime"))
    }

    @Test
    fun everyProcedureHasRequirementsAndSafetyGuidance() {
        assertTrue(ServiceProcedureCatalog.procedures.all {
            it.requirements.isNotBlank() && it.safetyNote.isNotBlank()
        })
    }
}
