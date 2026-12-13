package com.example.elmdiag.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EcuSystemCatalogTest {
    @Test fun exposesBroadGlobalSystemTaxonomy() {
        assertEquals(36, EcuSystemCatalog.allFamilies().size)
        assertTrue(EcuSystemCatalog.allFamilies().containsAll(listOf(
            EcuSystemFamily.ENGINE, EcuSystemFamily.ABS_ESC, EcuSystemFamily.SRS,
            EcuSystemFamily.BODY, EcuSystemFamily.ADAS, EcuSystemFamily.HYBRID,
            EcuSystemFamily.HIGH_VOLTAGE_BATTERY, EcuSystemFamily.HEAVY_DUTY,
            EcuSystemFamily.DOOR, EcuSystemFamily.SEAT, EcuSystemFamily.LIGHTING,
            EcuSystemFamily.WIPER, EcuSystemFamily.PARK_ASSIST, EcuSystemFamily.CAMERA,
            EcuSystemFamily.RADAR, EcuSystemFamily.AUDIO, EcuSystemFamily.TELEMATICS,
            EcuSystemFamily.TACHOGRAPH, EcuSystemFamily.RETARDER, EcuSystemFamily.PTO
        )))
    }

    @Test fun everySystemFamilyHasAtLeastOneSensorDefinition() {
        EcuSystemCatalog.allFamilies().forEach { family ->
            assertTrue(
                "${family.name} must have at least one catalogued sensor",
                VehicleSensorCatalog.forSystem(family).isNotEmpty()
            )
        }
    }

    @Test fun passengerCarSystemsAreCandidatesNotClaimedAsInstalled() {
        val vehicle = VehicleProfile(name = "Toyota Corolla", make = "Toyota", model = "Corolla")
        val candidates = EcuSystemCatalog.candidatesFor(vehicle)
        assertTrue(candidates.any { it.family == EcuSystemFamily.ENGINE })
        assertTrue(candidates.any { it.family == EcuSystemFamily.ABS_ESC })
        assertTrue(candidates.none { it.verified })
        assertEquals(candidates.size, candidates.map { it.family }.distinct().size)
    }

    @Test fun electricAndHybridVehiclesGetRelevantAdditionalFamilies() {
        val ev = VehicleProfile(name = "Tesla Model 3", make = "Tesla", model = "Model 3")
        val hybrid = VehicleProfile(name = "Toyota Prius", make = "Toyota", model = "Prius")
        val combustion = VehicleProfile(name = "Chevrolet Camaro", make = "Chevrolet", model = "Camaro")
        val kiaEv = VehicleProfile(name = "Kia EV6", make = "Kia", model = "EV6")
        assertTrue(EcuSystemCatalog.candidatesFor(ev).any { it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY })
        assertTrue(EcuSystemCatalog.candidatesFor(hybrid).any { it.family == EcuSystemFamily.HYBRID })
        assertFalse(EcuSystemCatalog.candidatesFor(combustion).any { it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY })
        assertTrue(EcuSystemCatalog.candidatesFor(kiaEv).any { it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY })
    }


    @Test fun brandedHybridMarkersRequireTheirManufacturerContext() {
        val unrelatedPrime = VehicleProfile(name = "Example Prime", make = "Example", model = "Prime")
        val toyotaPrius = VehicleProfile(name = "Toyota Prius", make = "Toyota", model = "Prius")
        val nissanEPower = VehicleProfile(name = "Nissan X-Trail e-POWER", make = "Nissan", model = "X-Trail e-POWER")
        val hondaImmd = VehicleProfile(name = "Honda CR-V i-MMD", make = "Honda", model = "CR-V i-MMD")
        assertFalse(EcuSystemCatalog.candidatesFor(unrelatedPrime).any {
            it.family == EcuSystemFamily.HYBRID
        })
        assertTrue(EcuSystemCatalog.candidatesFor(toyotaPrius).any {
            it.family == EcuSystemFamily.HYBRID
        })
        assertTrue(EcuSystemCatalog.candidatesFor(nissanEPower).any {
            it.family == EcuSystemFamily.HYBRID
        })
        assertTrue(EcuSystemCatalog.candidatesFor(hondaImmd).any {
            it.family == EcuSystemFamily.HYBRID
        })
    }

    @Test fun bydSealUDmiIsClassifiedAsHybridNotPureElectric() {
        val vehicle = VehicleProfile(
            name = "BYD Seal U DM-i",
            make = "BYD",
            model = "Seal U DM-i"
        )
        val candidates = EcuSystemCatalog.candidatesFor(vehicle)
        assertTrue(candidates.any { it.family == EcuSystemFamily.HYBRID })
        assertFalse(candidates.any { it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY && it.reason.contains("электрической силовой") })
    }

    @Test fun ambiguousEvModelNamesRequireTheirManufacturerContext() {
        val unrelatedLeaf = VehicleProfile(name = "Example Leaf", make = "Example", model = "Leaf")
        val nissanLeaf = VehicleProfile(name = "Nissan Leaf", make = "Nissan", model = "Leaf")
        val unrelatedSeal = VehicleProfile(name = "Example Seal", make = "Example", model = "Seal")
        assertFalse(EcuSystemCatalog.candidatesFor(unrelatedLeaf).any {
            it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY
        })
        assertTrue(EcuSystemCatalog.candidatesFor(nissanLeaf).any {
            it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY
        })
        assertFalse(EcuSystemCatalog.candidatesFor(unrelatedSeal).any {
            it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY
        })
    }

    @Test fun electronicFuelInjectionTextDoesNotClassifyCombustionVehicleAsElectric() {
        val vehicle = VehicleProfile(
            name = "Example petrol car",
            make = "Example",
            model = "Compact",
            engine = "1.6 бензин, электронный впрыск"
        )
        val candidates = EcuSystemCatalog.candidatesFor(vehicle)
        assertFalse(candidates.any { it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY })
        assertFalse(candidates.any { it.family == EcuSystemFamily.INVERTER_MOTOR })
    }

    @Test fun explicitElectricDriveInEngineDescriptionAddsHighVoltageSystems() {
        val vehicles = listOf(
            VehicleProfile(
                name = "Example EV",
                make = "Example",
                model = "Compact",
                engine = "ЭЛЕКТРОДВИГАТЕЛЬ"
            ),
            VehicleProfile(
                name = "Example electric vehicle",
                make = "Example",
                model = "Compact",
                engine = "ELECTRIC MOTOR"
            )
        )
        vehicles.forEach { vehicle ->
            assertTrue(EcuSystemCatalog.candidatesFor(vehicle).any {
                it.family == EcuSystemFamily.HIGH_VOLTAGE_BATTERY
            })
        }
    }


    @Test fun cyrillicCommercialMakeMarkersRequireWholeWordMatches() {
        val unrelated = VehicleProfile(name = "Gazprom sedan", make = "Газпром", model = "Sedan")
        val actualGaz = VehicleProfile(name = "GAZ truck", make = "ГАЗ", model = "Truck")
        assertFalse(EcuSystemCatalog.candidatesFor(unrelated).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
        assertTrue(EcuSystemCatalog.candidatesFor(actualGaz).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
    }

    @Test fun latinCommercialMarkersDoNotMatchInsideUnrelatedWords() {
        val unrelated = VehicleProfile(name = "Manifold coupe", make = "Manifold", model = "Coupe")
        assertFalse(EcuSystemCatalog.candidatesFor(unrelated).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
    }

    @Test fun shortCommercialModelCodesRequireTheirManufacturer() {
        val unrelatedFm = VehicleProfile(name = "Example FM", make = "Example", model = "FM")
        val volvoFh = VehicleProfile(name = "Volvo FH", make = "Volvo Trucks", model = "FH")
        val manTgx = VehicleProfile(name = "MAN TGX", make = "MAN", model = "TGX")
        assertFalse(EcuSystemCatalog.candidatesFor(unrelatedFm).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
        assertTrue(EcuSystemCatalog.candidatesFor(volvoFh).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
        assertTrue(EcuSystemCatalog.candidatesFor(manTgx).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
    }

    @Test fun ambiguousCommercialModelNamesRequireTheirManufacturerContext() {
        val unrelatedDaily = VehicleProfile(name = "Example Daily", make = "Example", model = "Daily")
        val fordTransit = VehicleProfile(name = "Ford Transit", make = "Ford", model = "Transit")
        val mercedesSprinter = VehicleProfile(name = "Mercedes Sprinter", make = "Mercedes-Benz", model = "Sprinter")
        assertFalse(EcuSystemCatalog.candidatesFor(unrelatedDaily).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
        assertTrue(EcuSystemCatalog.candidatesFor(fordTransit).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
        assertTrue(EcuSystemCatalog.candidatesFor(mercedesSprinter).any {
            it.family == EcuSystemFamily.HEAVY_DUTY
        })
    }

    @Test fun commercialVehicleGetsHeavyDutyCandidates() {
        val truck = VehicleProfile(name = "Iveco Daily", make = "Iveco", model = "Daily")
        assertTrue(EcuSystemCatalog.candidatesFor(truck).any { it.family == EcuSystemFamily.HEAVY_DUTY })
    }
}
