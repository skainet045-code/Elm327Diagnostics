package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdParserTest {
    private val parser = ObdParser(
        listOf(
            PidDefinition("0C", "RPM", "rpm", formula = "rpm"),
            PidDefinition("05", "Coolant", "°C", formula = "temperature"),
            PidDefinition("0D", "Speed", "km/h", formula = "speed"),
            PidDefinition("04", "Load", "%", formula = "load")
        )
    )

    @Test fun parsesReadinessStatus() {
        val status = parser.parseReadiness("41 01 82 07 65 00")!!
        assertEquals(true, status.milOn)
        assertEquals(2, status.storedDtcCount)
        assertEquals("07 65 00", status.statusBytes)
        assertEquals(null, parser.parseReadiness("NO DATA"))
        assertEquals(null, parser.parseReadiness("41018207"))
    }

    @Test fun decodesSparkIgnitionReadinessMonitors() {
        val status = parser.parseReadiness("41 01 00 17 05 01")!!
        assertEquals(false, status.compressionIgnition)
        val monitors = status.monitors.associateBy { it.name }
        assertEquals(5, monitors.size)
        assertTrue(!monitors.getValue("Пропуски воспламенения").complete)
        assertTrue(monitors.getValue("Топливная система").complete)
        assertTrue(monitors.getValue("Компоненты двигателя").complete)
        assertTrue(!monitors.getValue("Катализатор").complete)
        assertTrue(monitors.getValue("Система EVAP").complete)
        assertTrue(!monitors.containsKey("Кислородный датчик"))
    }

    @Test fun decodesCompressionIgnitionReadinessMonitors() {
        val status = parser.parseReadiness("41 01 00 0F 7B 40")!!
        assertEquals(true, status.compressionIgnition)
        val monitors = status.monitors.associateBy { it.name }
        assertEquals(9, monitors.size)
        assertTrue(monitors.getValue("Катализатор NMHC").complete)
        assertTrue(monitors.getValue("NOx / SCR").complete)
        assertTrue(monitors.getValue("Давление наддува").complete)
        assertTrue(monitors.getValue("Датчик выхлопа").complete)
        assertTrue(monitors.getValue("Сажевый фильтр").complete)
        assertTrue(!monitors.getValue("EGR / VVT").complete)
        assertTrue(!monitors.containsKey("Катализатор"))
    }

    @Test fun omitsUnsupportedReadinessMonitorsAndRejectsMalformedStatusBytes() {
        val status = parser.parseReadiness("41 01 00 00 00 00")!!
        assertTrue(status.monitors.isEmpty())
        val malformed = ReadinessStatus(false, 0, "GG 00 00")
        assertEquals(null, malformed.compressionIgnition)
        assertTrue(malformed.monitors.isEmpty())
    }

    @Test fun parsesStandardMode09Vin() {
        assertEquals("1M8GDM9AXKP042788", parser.parseVinMode09("49 02 01 31 4D 38 47 44 4D 39 41 58 4B 50 30 34 32 37 38 38"))
        assertEquals(listOf("1M8GDM9AXKP042788"), parser.parseMode09Vins("49 02 01 31 4D 38 47 44 4D 39 41 58 4B 50 30 34 32 37 38 38"))
        assertEquals(null, parser.parseVinMode09("NO DATA"))
        assertEquals(null, parser.parseVinMode09("490201314D3847"))
        assertEquals(null, parser.parseVinMode09("490201314F3847444D3941584B50303432373838"))
        assertTrue(parser.parseMode09Vins("490201314D3847").isEmpty())
        assertTrue(parser.parseMode09Vins("490001314D3847444D3941584B50303432373838").isEmpty())
    }

    @Test fun retainsMultipleMode09VinRecordsAndRejectsAmbiguousSingleVin() {
        val first = "1M8GDM9AXKP042788"
        val second = "WVWZZZ1JZXW000001"
        val response = "49 02 02 " +
            first.toByteArray(Charsets.US_ASCII).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) } + " " +
            second.toByteArray(Charsets.US_ASCII).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
        assertEquals(listOf(first, second), parser.parseMode09Vins(response))
        assertEquals(null, parser.parseVinMode09(response))
    }

    @Test fun rejectsIncompleteOrMalformedMode09IdentityRecordSets() {
        val fullCalid = "49 04 02 " +
            "41 42 43 44 45 46 47 48 31 32 33 34 35 36 37 38 " +
            "51 52 53 54 55 56 57 58 39 30 31 32 33 34 35 36"
        assertEquals(2, parser.parseMode09CalibrationIds(fullCalid).size)
        assertTrue(parser.parseMode09CalibrationIds("490402414243444546474831323334353637").isEmpty())
        assertTrue(parser.parseMode09CalibrationIds("490401014243444546474831323334353637").isEmpty())
    }

    @Test fun doesNotSelectOneValidVinWhenAnotherReportedRecordIsInvalid() {
        val valid = "1M8GDM9AXKP042788"
        val invalid = "1M8GDM9AXKP04278I"
        val response = "490202" +
            valid.toByteArray(Charsets.US_ASCII).joinToString("") { "%02X".format(it.toInt() and 0xFF) } +
            invalid.toByteArray(Charsets.US_ASCII).joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        assertTrue(parser.parseMode09Vins(response).isEmpty())
        assertEquals(null, parser.parseVinMode09(response))
    }

    @Test fun parsesMode02FreezeFrameDtcAndReadings() {
        val trigger = parser.parseFreezeFrameDtc("42 02 00 01 33")
        assertEquals("P0133", trigger?.code)
        assertEquals(2, trigger?.mode)
        val rpm = parser.parseMode02Reading("42 0C 00 1A F8", PidDefinition("0C", "RPM", "rpm", formula = "rpm"))
        assertEquals(1726.0, rpm?.value ?: -1.0, 0.001)
        val speed = parser.parseMode02Reading("42 0D 00 32", PidDefinition("0D", "Speed", "km/h", formula = "speed"))
        assertEquals(50.0, speed?.value ?: -1.0, 0.001)
        assertEquals(null, parser.parseFreezeFrameDtc("NO DATA"))
        assertEquals(null, parser.parseMode02Reading("NO DATA", PidDefinition("0C", "RPM", "rpm", formula = "rpm")))
    }

    @Test fun distinguishesMissingPidSupportBitmapFromValidEmptyBitmap() {
        assertTrue(parser.hasSupportedPidBitmap("410000000000", "00"))
        assertTrue(parser.parseSupportedPids("410000000000", "00").isEmpty())
        assertTrue(!parser.hasSupportedPidBitmap("SEARCHING...UNABLE TO CONNECT", "00"))
        assertTrue(!parser.hasSupportedPidBitmap("7F0112", "00"))
        assertTrue(!parser.hasSupportedPidBitmap("41000000", "00"))
        assertTrue(!parser.hasSupportedPidBitmap("410000000000", "01"))
    }

    @Test fun parsesMultipleElevenAndTwentyNineBitEcuResponders() {
        val responders = parser.parseEcuPidSupport(
            "7E8 06 41 00 BE 1F A8 13 7E9 06 41 00 80 00 00 01 18DAF110 06 41 00 80 00 00 00"
        )
        assertEquals(3, responders.size)
        assertEquals(listOf("7E8", "7E9", "18DAF110"), responders.map { it.address })
        assertTrue(responders.all { it.supportedPids.isNotEmpty() })
        assertTrue(parser.parseEcuPidSupport("7E8 06 41 00 BE 1F A8").isEmpty())
    }

    @Test fun parsesMode01ReadingsWithoutLosingCanResponderIdentity() {
        val readings = parser.parseEcuMode01Readings(
            "7E8 04 41 0C 1A F8 7E9 04 41 0C 0F A0 18DAF110 04 41 0C 20 00",
            "0C"
        )
        assertEquals(3, readings.size)
        assertEquals(listOf("7E8", "7E9", "18DAF110"), readings.map { it.address })
        assertEquals(listOf(1726.0, 1000.0, 2048.0), readings.map { it.reading.value })
        assertTrue(readings.all { it.reading.pid == "0C" })
    }

    @Test fun rejectsMode01CanFramesWithIncorrectDlcOrIncompletePayload() {
        assertTrue(parser.parseEcuMode01Readings("7E8 03 41 0C 1A F8", "0C").isEmpty())
        assertTrue(parser.parseEcuMode01Readings("7E8 04 41 0C 1A", "0C").isEmpty())
        assertTrue(parser.parseEcuMode01Readings("7E8 04 41 0D 64", "0C").isEmpty())
        assertTrue(parser.parseEcuMode01Readings("41 0C 1A F8", "0C").isEmpty())
        assertTrue(parser.parseEcuMode01Readings("7E8 04 41 0C 1A F8", "GG").isEmpty())
    }

    @Test fun parsesLegacyMode05OxygenSensorRecords() {
        val results = parser.parseMode05("45 05 01 12 00 19 06 02 20 30 40")
        assertEquals(2, results.size)
        assertEquals(5, results[0].testId)
        assertEquals(1, results[0].sensorId)
        assertEquals(0x12, results[0].measuredValue)
        assertEquals(0, results[0].minimumLimit)
        assertEquals(0x19, results[0].maximumLimit)
        assertEquals(true, results[0].passed)
        assertEquals(0x20, results[1].measuredValue)
        assertEquals(false, results[1].passed)
        val constant = parser.parseMode05("45 01 01 5A").single()
        assertEquals(0x5A, constant.measuredValue)
        assertEquals(null, constant.minimumLimit)
        assertEquals(null, constant.passed)
        assertTrue(parser.parseMode05("NO DATA").isEmpty())
        assertTrue(parser.parseMode05("4505010112").isEmpty())
        assertTrue(parser.parseMode05("4505011200190").isEmpty())
    }

    @Test fun parsesCanMode06RecordsIncludingUnitScalingId() {
        val results = parser.parseMode06("46 01 01 0A 00 64 00 32 00 C8 02 10 24 01 2C 00 64 00 C8")
        assertEquals(2, results.size)
        assertEquals(1, results[0].monitorId)
        assertEquals(1, results[0].testId)
        assertEquals(0x0A, results[0].unitAndScalingId)
        assertEquals(100, results[0].measuredValue)
        assertEquals(50, results[0].minimumLimit)
        assertEquals(200, results[0].maximumLimit)
        assertTrue(results[0].passed)
        assertEquals(0x24, results[1].unitAndScalingId)
        assertEquals(300, results[1].measuredValue)
        assertTrue(!results[1].passed)
        assertTrue(parser.parseMode06("NO DATA").isEmpty())
        assertTrue(parser.parseMode06("4601010A0064").isEmpty())
        assertTrue(parser.parseMode06("4601010A0064003200C8F").isEmpty())
    }

    @Test fun recognizesMode04ClearAcknowledgementOnly() {
        assertTrue(parser.parseClearDtcAcknowledgement("44"))
        assertTrue(parser.parseClearDtcAcknowledgement("7E8 01 44"))
        assertTrue(parser.parseClearDtcAcknowledgement("18DAF110 01 44"))
        assertTrue(parser.parseClearDtcAcknowledgement("7E8 02 01 44"))
        assertTrue(parser.parseClearDtcAcknowledgement("18DAF110 08 01 44 00 00 00 00 00 00"))
        assertTrue(parser.parseClearDtcAcknowledgement("01 44"))
        assertTrue(parser.parseClearDtcAcknowledgement("08 01 44 00 00 00 00 00 00"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7E8 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7E8 02 02 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7E8 03 01 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7E8 00 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7E8 09 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("18DAF110 FF 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("NO DATA"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7F 04 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7F 04 11"))
        assertTrue(!parser.parseClearDtcAcknowledgement("41 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("7E8 03 41 44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("garbage44"))
        assertTrue(!parser.parseClearDtcAcknowledgement("adapter response: 4 4"))
    }

    @Test fun parsesAndExplainsNegativeEcuResponses() {
        assertEquals(ObdNegativeResponse(0x01, 0x12), parser.parseNegativeResponse("7F 01 12"))
        assertEquals(ObdNegativeResponse(0x01, 0x12), parser.parseNegativeResponse("7E8 03 7F 01 12"))
        assertEquals("SubFunctionNotSupported", parser.describeNegativeResponse(0x12))
        assertEquals("ServiceNotSupported", parser.describeNegativeResponse(0x11))
        assertEquals(null, parser.parseNegativeResponse("NO DATA"))
        assertEquals(null, parser.parseNegativeResponse("410C1AF8"))
    }

    @Test fun parsesCommonLivePids() {
        assertEquals(1726.0, parser.parseMode01("41 0C 1A F8").single().value, 0.001)
        assertEquals(90.0, parser.parseMode01("41 05 82").single().value, 0.001)
        assertEquals(100.0, parser.parseMode01("41 0D 64").single().value, 0.001)
    }

    @Test fun parsesExpandedStandardPidFormulas() {
        val definitions = listOf(
            PidDefinition("06", "Short trim", "%", formula = "trim"),
            PidDefinition("0B", "Manifold pressure", "kPa", formula = "pressure"),
            PidDefinition("0E", "Timing", "°", formula = "timing"),
            PidDefinition("0F", "Intake temperature", "°C", formula = "temperature"),
            PidDefinition("10", "MAF", "g/s", formula = "maf"),
            PidDefinition("11", "Throttle", "%", formula = "throttle"),
            PidDefinition("42", "Control module voltage", "V", formula = "voltage"),
            PidDefinition("1F", "Run time", "s", formula = "runtime"),
            PidDefinition("2F", "Fuel level", "%", formula = "fuel_level"),
            PidDefinition("43", "Absolute load", "%", formula = "absolute_load"),
            PidDefinition("5E", "Fuel rate", "L/h", formula = "fuel_rate")
        )
        val expanded = ObdParser(definitions)
        assertEquals(-3.125, expanded.parseMode01("41067C").single().value, 0.001)
        assertEquals(100.0, expanded.parseMode01("410B64").single().value, 0.001)
        assertEquals(0.0, expanded.parseMode01("410E80").single().value, 0.001)
        assertEquals(40.0, expanded.parseMode01("410F50").single().value, 0.001)
        assertEquals(69.04, expanded.parseMode01("41101AF8").single().value, 0.001)
        assertEquals(6.904, expanded.parseMode01("41421AF8").single().value, 0.001)
        assertEquals(50.196078, expanded.parseMode01("411180").single().value, 0.00001)
        assertEquals(258.0, expanded.parseMode01("411F0102").single().value, 0.001)
        assertEquals(50.196078, expanded.parseMode01("412F80").single().value, 0.00001)
        assertEquals(100.0, expanded.parseMode01("414300FF").single().value, 0.001)
        assertEquals(12.8, expanded.parseMode01("415E0100").single().value, 0.001)
        assertEquals(-99.21875, expanded.parseMode01("410601").single().value, 0.001)
    }

    @Test fun distinguishesFuelRailPressurePidScalesAndReferences() {
        val pressureParser = ObdParser(
            listOf(
                PidDefinition("22", "Rail pressure relative to manifold vacuum", "kPa", formula = "rail_pressure"),
                PidDefinition("23", "Rail gauge pressure", "kPa", formula = "fuel_pressure"),
                PidDefinition("59", "Rail absolute pressure", "kPa", formula = "fuel_pressure")
            )
        )

        assertEquals(79.0, pressureParser.parseMode01("41 22 03 E8").single().value, 0.001)
        assertEquals(1000.0, pressureParser.parseMode01("41 23 00 64").single().value, 0.001)
        assertEquals(1000.0, pressureParser.parseMode01("41 59 00 64").single().value, 0.001)
    }

    @Test fun parsesExpandedOxygenSensorAndCatalystPids() {
        val expanded = ObdParser(
            listOf(
                PidDefinition("14", "O2 sensor voltage", "V", formula = "o2_voltage"),
                PidDefinition("24", "Wideband O2 lambda", "λ", formula = "wideband_lambda"),
                PidDefinition("34", "Wideband O2 current lambda", "λ", formula = "wideband_lambda"),
                PidDefinition("3D", "Catalyst temperature B2S1", "°C", formula = "catalyst_temp"),
                PidDefinition("55", "Secondary O2 short trim", "%", formula = "trim")
            )
        )

        assertEquals(0.635, expanded.parseMode01("41 14 7F 80").single().value, 0.001)
        // Exact compact response observed in the field recording: A=0x14 -> 0.10 V.
        val fieldO2 = expanded.parseMode01("41141478").single()
        assertEquals(0.10, fieldO2.value, 0.001)
        assertEquals(-6.25, fieldO2.secondaryValue ?: Double.NaN, 0.001)
        assertEquals("Краткосрочная топливная коррекция датчика", fieldO2.secondaryName)
        assertEquals("%", fieldO2.secondaryUnit)
        val euro2O2 = expanded.parseMode01("411414FF").single()
        assertEquals(null, euro2O2.secondaryValue)
        assertEquals("Н/Д (Евро-2)", euro2O2.secondaryUnavailableText)
        assertEquals("Краткосрочная топливная коррекция датчика", euro2O2.secondaryName)
        assertEquals("%", euro2O2.secondaryUnit)
        assertEquals(null, expanded.parseMode01("411414").singleOrNull()?.secondaryValue)
        assertEquals(1.0, expanded.parseMode01("41 24 80 00 80 00").single().value, 0.001)
        assertEquals(1.0, expanded.parseMode01("41 34 80 00 FF FF").single().value, 0.001)
        assertEquals(407.9, expanded.parseMode01("41 3D 11 7F").single().value, 0.001)
        assertEquals(-1.5625, expanded.parseMode01("41 55 7E").single().value, 0.001)

        // Wideband PIDs require all four bytes even though this reading uses A/B only.
        assertTrue(expanded.parseMode01("41 24 80 00 80").isEmpty())
        assertTrue(expanded.parseMode01("NO DATA").isEmpty())
    }

    @Test fun parsesExtendedMafCoolantIntakeAndOdometerSensors() {
        val extended = ObdParser(
            listOf(
                PidDefinition("59", "Rail pressure", "kPa", formula = "fuel_pressure"),
                PidDefinition("66", "MAF sensor 1", "g/s", formula = "maf_sensor_1"),
                PidDefinition("67", "Coolant sensor 1", "°C", formula = "temperature_sensor_1"),
                PidDefinition("68", "Intake sensor 1", "°C", formula = "temperature_sensor_1"),
                PidDefinition("78", "EGT bank 1 sensor 1", "°C", formula = "extended_temperature_sensor_1"),
                PidDefinition("79", "EGT bank 2 sensor 1", "°C", formula = "extended_temperature_sensor_1"),
                PidDefinition("7C", "DPF temperature", "°C", formula = "dpf_temp_sensor_1"),
                PidDefinition("8E", "Engine friction torque", "%", formula = "torque"),
                PidDefinition("A6", "Odometer", "km", formula = "odometer")
            )
        )

        assertEquals(1000.0, extended.parseMode01("41590064").single().value, 0.001)
        assertEquals(31.25, extended.parseMode01("41660103E80000").single().value, 0.001)
        assertEquals(40.0, extended.parseMode01("4167035060").single().value, 0.001)
        assertEquals(30.0, extended.parseMode01("4168014650").single().value, 0.001)
        assertEquals(160.0, extended.parseMode01("41780107D0000000000000").single().value, 0.001)
        assertEquals(260.0, extended.parseMode01("4179010BB8000000000000").single().value, 0.001)
        assertEquals(160.0, extended.parseMode01("417C0107D000000000000000").single().value, 0.001)
        assertEquals(3.0, extended.parseMode01("418E80").single().value, 0.001)
        assertEquals(10000.0, extended.parseMode01("41A6000186A0").single().value, 0.001)

        assertTrue(extended.parseMode01("41660103E8").isEmpty())
        assertTrue(extended.parseMode01("41780107D000000000").isEmpty())
        assertTrue(extended.parseMode01("417C07D000000000").isEmpty())
        assertTrue(extended.parseMode01("41A6000186A").isEmpty())
    }

    @Test fun rejectsExtendedSensorReadingsWhenSensorOneIsNotSupported() {
        val sensorDefinitions = listOf(
            PidDefinition("66", "MAF sensor 1", "g/s", formula = "maf_sensor_1"),
            PidDefinition("67", "Coolant sensor 1", "°C", formula = "temperature_sensor_1"),
            PidDefinition("68", "Intake sensor 1", "°C", formula = "temperature_sensor_1"),
            PidDefinition("78", "EGT bank 1 sensor 1", "°C", formula = "extended_temperature_sensor_1"),
            PidDefinition("79", "EGT bank 2 sensor 1", "°C", formula = "extended_temperature_sensor_1"),
            PidDefinition("7C", "DPF bank 1 inlet", "°C", formula = "dpf_temp_sensor_1")
        )

        sensorDefinitions.forEach { definition ->
            val payload = "00" + "07D0" + "00".repeat(
                requireNotNull(ObdPidFormula.requiredBytes(definition.formula)) - 3
            )
            val parserForSensor = ObdParser(listOf(definition))
            assertTrue(
                "PID ${definition.pid} must not decode sensor 1 when support bit 0 is clear",
                parserForSensor.parseMode01("41${definition.pid}$payload").isEmpty()
            )
        }
    }

    @Test fun rejectsTruncatedPayloadForEverySupportedFormula() {
        ObdPidFormula.supportedFormulas.forEach { formula ->
            val requiredBytes = requireNotNull(ObdPidFormula.requiredBytes(formula))
            val definition = PidDefinition("01", "Fixture", "x", formula = formula)
            val parserForFormula = ObdParser(listOf(definition))
            val truncatedPayload = "00".repeat(requiredBytes - 1)

            assertTrue(
                "Formula $formula must reject a payload shorter than $requiredBytes bytes",
                parserForFormula.parseMode01("4101$truncatedPayload").isEmpty()
            )
        }
    }

    @Test fun parsesCalculatedLoad() {
        assertEquals(50.196078, parser.parseMode01("410480").single().value, 0.00001)
    }

    @Test fun parsesStoredPendingAndPermanentDtcs() {
        assertEquals(listOf("P0133"), parser.parseMode03("43 01 33 00 00").map { it.code })
        assertEquals(listOf("P0133"), parser.parseMode07("47 01 33 00 00").map { it.code })
        assertEquals(listOf("P0133"), parser.parseMode0A("4A 01 33 00 00").map { it.code })
        assertEquals(7, parser.parseMode07("47 01 33").single().mode)
        assertEquals(10, parser.parseMode0A("4A 01 33").single().mode)
    }

    @Test fun parsesHeaderedDtcResponsesFromMultipleEcusIndependently() {
        val response = "7E8 03 43 01 33 00 00\r\n7E9 03 43 02 22 00 00"
        assertEquals(listOf("P0133", "P0222"), parser.parseMode03(response).map { it.code })
        assertEquals(listOf("P0133", "P0222"), parser.parseMode03(
            "18DAF110 03 43 01 33\r\n18DAF118 03 43 02 22"
        ).map { it.code })
        assertTrue(parser.parseMode03("7E8 03 43 01").isEmpty())
        // ATS0 removes spaces while ATH1 still leaves the CAN identifier in front.
        assertEquals(listOf("P0133", "P0222"), parser.parseMode03(
            "7E8034301330000\r\n7E9034302220000"
        ).map { it.code })
        assertEquals(listOf("P0133", "P0222"), parser.parseMode03(
            "18DAF11003430133\r\n18DAF11803430222"
        ).map { it.code })
    }

    @Test fun assemblesMultiFrameIsoTpDtcReply() {
        val response = "7E8 10 09 43 01 33 02 22 03\r\n7E8 21 44 04 55 00 00 00"
        assertEquals(
            listOf("P0133", "P0222", "P0344", "P0455"),
            parser.parseMode03(response).map { it.code }
        )
        assertTrue(parser.parseMode03("7E8 10 09 43 01 33").isEmpty())
        assertEquals(
            listOf("P0133", "P0222", "P0344", "P0455"),
            parser.parseMode03("7E81009430133022203\r\n7E821440455000000").map { it.code }
        )
        // A missing or out-of-order consecutive frame must not yield partial DTCs.
        assertTrue(parser.parseMode03(
            "7E8 10 09 43 01 33 02 22 03\r\n7E8 22 44 04 55 00 00 00"
        ).isEmpty())
        assertTrue(parser.parseMode03(
            "7E8 10 0F 43 01 33 02 22 03\r\n7E8 21 44 04 55 06 66 07\r\n7E8 23 08 88 09 99 00 00"
        ).isEmpty())
    }

    @Test fun rejectsEmptyOrMalformedDtcReplies() {
        assertTrue(parser.parseMode03("43 00 00 00 00").isEmpty())
        assertTrue(parser.parseMode07("NO DATA").isEmpty())
        assertTrue(parser.parseMode0A("4A 01").isEmpty())
        assertTrue(parser.parseMode03("430133").isNotEmpty())
        assertTrue(parser.parseMode03("4301330000F").isEmpty())
        assertTrue(parser.parseMode07("4701330").isEmpty())
    }

    @Test fun parsesSupportedPidBitmap() {
        assertTrue(parser.parseSupportedPids("4100BE1FA813", "00").containsAll(listOf("01", "04", "05", "0C", "0D")))
        assertTrue(parser.parseSupportedPids("NO DATA", "00").isEmpty())
        assertTrue(parser.parseSupportedPids("4160 C0000000", "60").containsAll(listOf("61", "62")))
        assertTrue(parser.parseSupportedPids("4160 C0000000", "60").isNotEmpty())
        assertTrue(parser.parseSupportedPids("4180 00000001", "80").contains("A0"))
        assertTrue(parser.parseSupportedPids("41A0 04000000", "A0").contains("A6"))
        assertTrue(parser.parseSupportedPids("41C0 00000001", "C0").contains("E0"))
        assertTrue(parser.parseSupportedPids("41E0 00000002", "E0").contains("FF"))
        assertTrue(!parser.parseSupportedPids("41E0 00000001", "E0").contains("100"))
        assertTrue(parser.parseSupportedPids("41A0 04000000", "A1").isEmpty())
    }

    @Test fun rejectsIncompleteReplies() {
        assertTrue(parser.parseMode01("410C1A").isEmpty())
        assertTrue(parser.parseMode01("NO DATA").isEmpty())
        assertTrue(parser.parseSupportedPids("4100ABC", "00").isEmpty())
    }

    @Test fun parsesMode09CalibrationIdsCvnsAndEcuName() {
        val calibration = "49 04 01 " + "41 42 43 44 45 46 47 48 31 32 33 34 35 36 37 38"
        assertEquals(listOf("ABCDEFGH12345678"), parser.parseMode09CalibrationIds(calibration))
        assertEquals(listOf("1234ABCD"), parser.parseMode09Cvns("49 06 01 12 34 AB CD"))
        val ecuName = "49 0A 01 " + "45 43 55 20 4E 41 4D 45 20 20 20 20 20 20 20 20 20 20 20 20"
        assertEquals("ECU NAME", parser.parseMode09EcuName(ecuName))
        assertTrue(parser.parseMode09CalibrationIds("NO DATA").isEmpty())
        assertTrue(parser.parseMode09Cvns("4906011234").isEmpty())
        assertEquals(null, parser.parseMode09EcuName("NO DATA"))
    }

    @Test fun parsesExpandedStandardMode01SensorCoverage() {
        val definitions = listOf(
            PidDefinition("0A", "Fuel pressure", "kPa", formula = "pressure3"),
            PidDefinition("22", "Fuel rail pressure", "kPa", formula = "rail_pressure"),
            PidDefinition("2C", "Commanded EGR", "%", formula = "egr"),
            PidDefinition("2D", "EGR error", "%", formula = "egr_error"),
            PidDefinition("2E", "Purge", "%", formula = "purge"),
            PidDefinition("30", "Warmups", "count", formula = "warmups"),
            PidDefinition("31", "Distance", "km", formula = "distance"),
            PidDefinition("32", "EVAP pressure", "Pa", formula = "evap_pressure"),
            PidDefinition("3C", "Catalyst temperature", "°C", formula = "catalyst_temp"),
            PidDefinition("44", "Equivalence ratio", "lambda", formula = "equivalence_ratio"),
            PidDefinition("4D", "MIL time", "min", formula = "minutes"),
            PidDefinition("5D", "Injection timing", "°", formula = "injection_timing"),
            PidDefinition("61", "Engine torque", "%", formula = "torque"),
            PidDefinition("63", "Reference torque", "Nm", formula = "reference_torque")
        )
        val expanded = ObdParser(definitions)
        assertEquals(300.0, expanded.parseMode01("410A64").single().value, 0.001)
        assertEquals(79.0, expanded.parseMode01("412203E8").single().value, 0.001)
        assertEquals(50.196078, expanded.parseMode01("412C80").single().value, 0.00001)
        assertEquals(0.0, expanded.parseMode01("412D80").single().value, 0.001)
        assertEquals(100.0, expanded.parseMode01("412E FF").single().value, 0.001)
        assertEquals(7.0, expanded.parseMode01("413007").single().value, 0.001)
        assertEquals(258.0, expanded.parseMode01("41310102").single().value, 0.001)
        assertEquals(0.25, expanded.parseMode01("41328000").single().value, 0.001)
        assertEquals(60.0, expanded.parseMode01("413C03E8").single().value, 0.001)
        assertEquals(1.0, expanded.parseMode01("41448000").single().value, 0.001)
        assertEquals(258.0, expanded.parseMode01("414D0102").single().value, 0.001)
        assertEquals(-208.0, expanded.parseMode01("415D0100").single().value, 0.001)
        assertEquals(0.0, expanded.parseMode01("415D6900").single().value, 0.001)
        assertEquals(1.0, expanded.parseMode01("415D6980").single().value, 0.001)
        assertEquals(-45.0, expanded.parseMode01("416150").single().value, 0.001)
        assertEquals(500.0, expanded.parseMode01("416301F4").single().value, 0.001)
    }


    @Test fun parsesMaximumMafAndExtendedEvapPressurePids() {
        val expanded = ObdParser(
            listOf(
                PidDefinition("50", "Maximum MAF", "g/s", formula = "max_maf"),
                PidDefinition("53", "Absolute EVAP pressure", "kPa", formula = "absolute_evap_pressure"),
                PidDefinition("54", "Wide-range EVAP pressure", "Pa", formula = "evap_pressure_wide")
            )
        )
        assertEquals(1000.0, expanded.parseMode01("41 50 64 00 00 00").single().value, 0.001)
        assertEquals(5.0, expanded.parseMode01("41 53 03 E8").single().value, 0.001)
        assertEquals(1.0, expanded.parseMode01("41 54 80 00").single().value, 0.001)
        assertEquals(-32767.0, expanded.parseMode01("41 54 00 00").single().value, 0.001)
        assertEquals(32768.0, expanded.parseMode01("41 54 FF FF").single().value, 0.001)
        assertTrue(expanded.parseMode01("41 50 64 00 00").isEmpty())
        assertTrue(expanded.parseMode01("41 53 03").isEmpty())
        assertTrue(expanded.parseMode01("41 54").isEmpty())
    }

    @Test fun confirmsOnlyExplicitPositiveEmptyDtcReplies() {
        val parser = ObdParser(emptyList())
        assertTrue(parser.hasPositiveDtcResponse("43 00 00", 3))
        assertTrue(parser.hasPositiveDtcResponse("7E8 03 43 00 00", 3))
        assertTrue(parser.hasPositiveDtcResponse("47 00 00", 7))
        assertTrue(parser.hasPositiveDtcResponse("4A 00 00", 10))
        assertFalse(parser.hasPositiveDtcResponse("NO DATA", 3))
        assertFalse(parser.hasPositiveDtcResponse("7F 03 11", 3))
        assertFalse(parser.hasPositiveDtcResponse("47 00 00", 3))
        assertFalse(parser.hasPositiveDtcResponse("43 00", 3))
    }

}
