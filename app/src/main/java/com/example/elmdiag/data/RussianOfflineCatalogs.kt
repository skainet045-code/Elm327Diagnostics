package com.example.elmdiag.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RussianVehicleModel(val id: String, val name: String)
data class RussianVehicleMake(val id: String, val name: String, val vehicles: List<RussianVehicleModel>)
data class RussianEcuCatalogEntry(
    val id: String,
    val make: String,
    val name: String,
    val protocol: String,
    val elmProtocol: String,
    val elmHeader: String?,
    val sessionOpen: String?,
    val telemetryRequest: String?,
    val passportRequest: String?,
    val limitation: String
)
data class RussianVehicleCatalogData(
    val makes: List<RussianVehicleMake>,
    val ecuFamilies: List<RussianEcuCatalogEntry>
)
data class RussianDtcEntry(
    val code: String,
    val title: String,
    val explanation: String,
    val commonCauses: String,
    val recommendedChecks: String,
    val severity: String
)

/** Strict parsers for bundled, offline Russian automotive reference assets. */
class RussianVehicleCatalogLoader(private val context: Context) {
    fun load(): RussianVehicleCatalogData =
        parse(context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() })

    companion object {
        const val ASSET_NAME = "rus_vehicles_catalog.json"

        fun parse(json: String): RussianVehicleCatalogData {
            val root = JSONObject(json)
            require(root.optInt("schemaVersion") == 1) { "Unsupported Russian vehicle catalog schema" }
            val makesJson = root.getJSONArray("makes")
            val makes = buildList {
                for (i in 0 until makesJson.length()) {
                    val item = makesJson.getJSONObject(i)
                    val id = item.getString("id")
                    require(id in setOf("vaz", "gaz", "uaz", "moskvich", "aurus", "evolute", "sollers"))
                    val vehiclesJson = item.getJSONArray("vehicles")
                    val vehicles = buildList {
                        for (j in 0 until vehiclesJson.length()) {
                            val vehicle = vehiclesJson.getJSONObject(j)
                            add(RussianVehicleModel(vehicle.getString("id"), vehicle.getString("name")))
                        }
                    }
                    require(vehicles.isNotEmpty() && vehicles.all { it.id.isNotBlank() && it.name.isNotBlank() })
                    add(RussianVehicleMake(id, item.getString("name"), vehicles))
                }
            }
            require(makes.map { it.id }.distinct().size == makes.size)
            val ecusJson = root.getJSONArray("ecuFamilies")
            val ecus = buildList {
                for (i in 0 until ecusJson.length()) {
                    val item = ecusJson.getJSONObject(i)
                    val make = item.getString("make")
                    val elmProtocol = item.getString("elmProtocol")
                    require(make in setOf("vaz", "gaz", "uaz", "moskvich", "aurus", "evolute", "sollers"))
                    require(elmProtocol in setOf("ATSP0", "ATSP4", "ATSP5", "ATSP6"))
                    fun optional(name: String): String? =
                        if (item.isNull(name)) null else item.optString(name).takeIf(String::isNotBlank)
                    val header = optional("elmHeader")
                    if (header != null) require(header.matches(Regex("(?i)[0-9a-f ]{3,12}")))
                    val session = optional("sessionOpen")
                    val telemetry = optional("telemetryRequest")
                    val passport = optional("passportRequest")
                    listOfNotNull(session, telemetry, passport).forEach { command ->
                        require(command.matches(Regex("(?i)[0-9a-f ]{2,16}")))
                    }
                    add(RussianEcuCatalogEntry(
                        item.getString("id"), make, item.getString("name"),
                        item.getString("protocol"), elmProtocol, header,
                        session, telemetry, passport, item.getString("limitation")
                    ))
                }
            }
            require(ecus.map { it.id }.distinct().size == ecus.size)
            return RussianVehicleCatalogData(makes, ecus)
        }
    }
}

class RussianDtcDatabaseLoader(private val context: Context) {
    fun load(): List<RussianDtcEntry> =
        parse(context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() })

    companion object {
        const val ASSET_NAME = "rus_dtc_database.json"

        fun parse(json: String): List<RussianDtcEntry> {
            val root = JSONObject(json)
            require(root.optInt("schemaVersion") == 1) { "Unsupported Russian DTC database schema" }
            val codes = root.getJSONArray("codes")
            val entries = buildList {
                for (i in 0 until codes.length()) {
                    val item = codes.getJSONObject(i)
                    val code = item.getString("code").uppercase()
                    require(code.matches(Regex("[PCBU][0-9A-F]{4}"))) { "Invalid DTC: $code" }
                    val entry = RussianDtcEntry(
                        code, item.getString("title"), item.getString("explanation"),
                        item.getString("commonCauses"), item.getString("recommendedChecks"),
                        item.getString("severity")
                    )
                    require(listOf(entry.title, entry.explanation, entry.commonCauses, entry.recommendedChecks).all(String::isNotBlank))
                    add(entry)
                }
            }
            require(entries.map { it.code }.distinct().size == entries.size) { "Duplicate DTC code" }
            return entries
        }
    }
}
