package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenDiagFeatureCatalogTest {
    @Test
    fun featureIdsAreUniqueAndEveryFeatureHasScopeAndGuidance() {
        val features = OpenDiagFeatureCatalog.features
        assertTrue(features.isNotEmpty())
        assertEquals(features.size, features.map { it.id }.distinct().size)
        assertTrue(features.all {
            it.id.isNotBlank() && it.title.isNotBlank() && it.system.isNotBlank() &&
                it.editionLabel.isNotBlank() && it.description.isNotBlank() && it.details.isNotBlank()
        })
    }

    @Test
    fun stateChangingAndProgrammingFeaturesAreNotAdvertisedAsReady() {
        assertEquals(OpenDiagFeatureStatus.PROFILE_REQUIRED, OpenDiagFeatureCatalog.find("actuators")?.status)
        assertEquals(OpenDiagFeatureStatus.PROFILE_REQUIRED, OpenDiagFeatureCatalog.find("adaptations")?.status)
        assertEquals(OpenDiagFeatureStatus.PROFILE_REQUIRED, OpenDiagFeatureCatalog.find("service.resets")?.status)
        assertEquals(OpenDiagFeatureStatus.NOT_IMPLEMENTED, OpenDiagFeatureCatalog.find("coding.configuration")?.status)
        assertEquals(OpenDiagFeatureStatus.NOT_IMPLEMENTED, OpenDiagFeatureCatalog.find("programming.security")?.status)
    }

    @Test
    fun readOnlyCapabilitiesAreListedAsAvailable() {
        listOf("dtc.standard", "live.parameters", "live.graphs", "freeze.frame", "readiness.tests")
            .forEach { id ->
                assertNotNull(OpenDiagFeatureCatalog.find(id))
                assertEquals(OpenDiagFeatureStatus.AVAILABLE, OpenDiagFeatureCatalog.find(id)?.status)
            }
    }
}
