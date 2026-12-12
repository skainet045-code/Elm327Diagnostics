package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.ProtocolPidCatalogLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProtocolPidCatalogLoaderTest {
    @Test
    fun generatedProtocolCatalogLoadsKwpDefinitionsAndAsciiPassport() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val definitions = ProtocolPidCatalogLoader(context).load()

        assertEquals(8, definitions.size)
        assertEquals(definitions.size, definitions.map { it.id }.distinct().size)
        assertTrue(definitions.all { it.protocol == "KWP2000" })
        assertTrue(definitions.all { it.ecuHeader == "8110F1" })

        val uoz = definitions.single { it.id == "vaz_kwp_uoz" }
        assertEquals("2101", uoz.command)
        assertEquals(18, uoz.byteOffset)
        assertEquals("planned", uoz.decoderStatus)
        assertEquals(-0.5, uoz.decodeExpression("00".repeat(18) + "FF") ?: error("expected decoded KWP value"), 0.0001)

        val passport = definitions.single { it.id == "vaz_kwp_ecu_id" }
        assertEquals("2180", passport.command)
        assertNull(passport.byteOffset)
        assertNull(passport.decodeExpression("6180414243"))
    }

    @Test
    fun protocolCatalogExpressionDecoderRejectsTruncatedPayload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val uoz = ProtocolPidCatalogLoader(context).load().single { it.id == "vaz_kwp_uoz" }

        assertNull(uoz.decodeExpression("6101AABB"))
        assertNotNull(uoz.decodeExpression("00".repeat(18) + "80"))
    }
}
