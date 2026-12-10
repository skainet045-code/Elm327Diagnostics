package com.example.elmdiag

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.elmdiag.data.PidCatalogLoader
import com.example.elmdiag.data.PidCatalogValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PidCatalogLoaderTest {
    @Test
    fun bundledCatalogLoadsWithUniqueCompleteDefinitions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val definitions = PidCatalogLoader(context).load()

        assertEquals(89, definitions.size)
        assertEquals(definitions.size, definitions.map { it.pid }.distinct().size)
        assertTrue(definitions.all { it.name.isNotBlank() })
        assertTrue(definitions.all { it.unit.isNotBlank() })
        assertTrue(definitions.all { it.description.isNotBlank() })
        assertTrue(PidCatalogValidator.validate(definitions).isEmpty())
    }
}
