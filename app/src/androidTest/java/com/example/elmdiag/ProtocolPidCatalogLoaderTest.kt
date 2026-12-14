package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.ProtocolPidCatalogLoader
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProtocolPidCatalogLoaderTest {
    @Test
    fun generatedProtocolCatalogDoesNotPublishUnimplementedPidPlaceholders() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val definitions = ProtocolPidCatalogLoader(context).load()

        assertTrue(definitions.all { it.decoderStatus == "implemented_in_app" })
        assertTrue(definitions.none { it.decoderStatus == "planned" })
    }
}
