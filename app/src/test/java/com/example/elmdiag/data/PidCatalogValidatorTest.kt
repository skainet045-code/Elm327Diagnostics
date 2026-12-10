package com.example.elmdiag.data

import com.example.elmdiag.domain.PidDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PidCatalogValidatorTest {
    @Test
    fun acceptsStandardAndExtendedOxygenPidDefinitions() {
        val definitions = listOf(
            PidDefinition("14", "Oxygen sensor voltage", "V", formula = "o2_voltage"),
            PidDefinition("24", "Wideband lambda", "λ", formula = "wideband_lambda"),
            PidDefinition("3D", "Catalyst temperature", "°C", formula = "catalyst_temp"),
            PidDefinition("55", "Secondary oxygen trim", "%", formula = "trim"),
            PidDefinition("66", "MAF sensor 1", "g/s", formula = "maf_sensor_1"),
            PidDefinition("67", "Coolant sensor 1", "°C", formula = "temperature_sensor_1"),
            PidDefinition("78", "EGT", "°C", formula = "extended_temperature_sensor_1"),
            PidDefinition("7C", "DPF temperature", "°C", formula = "dpf_temp_sensor_1"),
            PidDefinition("A6", "Odometer", "km", formula = "odometer")
        )

        assertTrue(PidCatalogValidator.validate(definitions).isEmpty())
        PidCatalogValidator.requireValid(definitions)
    }

    @Test
    fun reportsDuplicatePidsInvalidIdentifiersAndUnknownFormulas() {
        val definitions = listOf(
            PidDefinition("0C", "RPM", "rpm", formula = "rpm"),
            PidDefinition("0c", "Duplicate RPM", "rpm", formula = "rpm"),
            PidDefinition("GG", "Invalid PID", "x", formula = "made_up")
        )

        val errors = PidCatalogValidator.validate(definitions)
        assertEquals(3, errors.size)
        assertTrue(errors.any { it.contains("Duplicate PID: 0C") })
        assertTrue(errors.any { it.contains("invalid Mode 01 PID") })
        assertTrue(errors.any { it.contains("unsupported formula") })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCatalogBeforeItCanBeUsedForPolling() {
        PidCatalogValidator.requireValid(
            listOf(PidDefinition("0C", "RPM", "rpm", formula = "unknown"))
        )
    }
}
