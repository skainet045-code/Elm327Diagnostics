package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.DiagnosticProfileLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticProfileLoaderTest {
    @Test
    fun bundledProfilesExposeStandardDefaultAndM74KwpScaffold() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val profiles = DiagnosticProfileLoader(context).load()

        assertEquals(DiagnosticProfileLoader.DEFAULT_PROFILE_ID, profiles.first().id)
        assertEquals("standard", profiles.first().protocol)
        val m74 = profiles.single { it.id == "lada-m74-kwp2000" }
        assertEquals("kwp2000", m74.protocol)
        assertTrue(m74.parameters.isEmpty())
        assertTrue(m74.description.contains("не отправляются"))
    }
}
