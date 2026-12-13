package com.example.elmdiag.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class CarCatalogModel(val name: String, val protocolProfile: String)
data class CarCatalogMake(val make: String, val aliases: List<String>, val models: List<CarCatalogModel>)
data class ModuleRoleHint(val id: String, val label: String, val priority: Int)
data class ModuleMakePriority(val make: String, val aliases: List<String>, val priority: List<String>)
data class ObdLocationEntry(val make: String, val models: List<String>, val location: String, val confidence: String)
data class BrandDtcEntry(
    val code: String,
    val title: String,
    val severity: String,
    val explanation: String,
    val causes: String,
    val checks: String
)

/**
 * Loads only the requested offline reference. OEM addresses/layouts remain metadata until
 * evidence for the exact ECU and software version is available.
 */
class VehicleReferenceCatalog(private val context: Context) {
    fun carCatalog(): List<CarCatalogMake> {
        val array = JSONObject(readAsset("car_catalog.json")).getJSONArray("makes")
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val models = item.getJSONArray("models")
            CarCatalogMake(
                make = item.getString("make"),
                aliases = item.stringList("aliases"),
                models = (0 until models.length()).map { modelIndex ->
                    val model = models.getJSONObject(modelIndex)
                    CarCatalogModel(model.getString("name"), model.getString("protocolProfile"))
                }
            )
        }
    }

    fun live2101LayoutsJson(): String = readAsset("vaz/live_2101_layouts.json")

    fun fuelProfilesJson(): String = readAsset("vaz/fuel_profiles.json")

    fun modulePriorities(): List<ModuleMakePriority> {
        val root = JSONObject(readAsset("module_address_map.json"))
        val array = root.getJSONArray("manufacturers")
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ModuleMakePriority(
                make = item.getString("make"),
                aliases = item.stringList("aliases"),
                priority = item.stringList("priority")
            )
        }
    }

    fun priorityFor(make: String): List<String> {
        val normalized = make.normalized()
        val entry = modulePriorities().firstOrNull { candidate ->
            candidate.make.normalized() == normalized || candidate.aliases.any { it.normalized() == normalized }
        } ?: modulePriorities().first { it.make == "GENERIC" }
        return entry.priority
    }

    fun moduleRoles(): List<ModuleRoleHint> {
        val array = JSONObject(readAsset("module_address_map.json")).getJSONArray("roles")
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            ModuleRoleHint(item.getString("id"), item.getString("label"), item.getInt("priority"))
        }
    }

    fun obdLocation(make: String, model: String): ObdLocationEntry? {
        val array = JSONObject(readAsset("obd_locations.json")).getJSONArray("vehicles")
        val normalizedMake = make.normalized()
        val normalizedModel = model.normalized()
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val models = item.stringList("models")
            if (item.getString("make").normalized() == normalizedMake &&
                models.any { it.normalized() == normalizedModel }) {
                return ObdLocationEntry(
                    item.getString("make"), models, item.getString("location"),
                    item.optString("confidence", "approximate")
                )
            }
        }
        return null
    }

    /** Reads generic definitions plus exactly one make-specific file; other make files stay unloaded. */
    fun loadDtc(make: String): List<BrandDtcEntry> {
        val file = dtcFileFor(make)
        return parseDtc(readAsset("dtc/generic.json")) + parseDtc(readAsset("dtc/$file"))
    }

    fun dtcFileFor(make: String): String = when (make.normalized()) {
        "ВАЗ", "ВАЗ / LADA", "LADA", "VAZ" -> "vaz.json"
        "VAG", "VOLKSWAGEN", "AUDI", "SKODA", "SEAT" -> "vag.json"
        "TOYOTA", "LEXUS" -> "toyota.json"
        "HYUNDAI", "KIA", "HYUNDAI/KIA" -> "hyundai_kia.json"
        "RENAULT", "DACIA" -> "renault.json"
        "FORD", "LINCOLN" -> "ford.json"
        "NISSAN" -> "nissan.json"
        else -> "generic.json"
    }

    fun vazFamilyJson(): String = readAsset("vaz/ecu_families.json")

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private fun parseDtc(json: String): List<BrandDtcEntry> {
        val array = JSONObject(json).optJSONArray("entries") ?: JSONArray()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            BrandDtcEntry(
                code = item.getString("code").uppercase(Locale.ROOT),
                title = item.getString("title"),
                severity = item.optString("severity", "ATTENTION"),
                explanation = item.optString("explanation"),
                causes = item.optString("causes"),
                checks = item.optString("checks")
            )
        }
    }

    private fun JSONObject.stringList(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.getString(it) }
    }

    private fun String.normalized(): String = trim().uppercase(Locale.ROOT)
}
