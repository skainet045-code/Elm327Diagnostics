package com.example.elmdiag.data

import android.content.Context
import com.example.elmdiag.domain.CustomPidDefinition
import com.example.elmdiag.domain.DiagnosticProfile
import com.example.elmdiag.domain.DiagnosticProfileParameter
import org.json.JSONArray

/** Loads declarative, read-only manufacturer profiles from assets/ecu_profiles.json. */
class DiagnosticProfileLoader(private val context: Context) {
    fun load(): List<DiagnosticProfile> {
        val merged = JSONArray()
        listOf("ecu_profiles.json", "domestic_ecus.json").forEach { assetName ->
            val json = context.assets.open(assetName).bufferedReader().use { it.readText() }
            val entries = JSONArray(json)
            for (index in 0 until entries.length()) merged.put(entries.getJSONObject(index))
        }
        return parse(merged.toString())
    }

    companion object {
        const val DEFAULT_PROFILE_ID = "standard-obd2"

        fun parse(json: String): List<DiagnosticProfile> {
            val array = JSONArray(json)
            val profiles = buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val protocol = item.getString("protocol").lowercase()
                    require(protocol in setOf("standard", "kwp2000", "uds")) { "Unsupported profile protocol: $protocol" }
                    val restoreHeader = item.optString("restoreHeader").takeIf { it.isNotBlank() }
                    val elmProtocolSelection = item.optString("elmProtocolSelection", "0").ifBlank { "0" }
                    require(elmProtocolSelection in "0".."9") { "Invalid ATSP selection in profile ${item.getString("id")}" }
                    val commandDelayMs = item.optInt("commandDelayMs", if (protocol == "kwp2000") 250 else 200)
                    val resetDelayMs = item.optInt("resetDelayMs", if (protocol == "kwp2000") 1_500 else 1_000)
                    require(commandDelayMs in 0..5_000 && resetDelayMs in 0..10_000) {
                        "Invalid ELM timing in profile ${item.getString("id")}"
                    }
                    val defaultHeader = item.optString("defaultHeader").takeIf { it.isNotBlank() }
                    if (defaultHeader != null) require(defaultHeader.matches(Regex("(?i)(?:[0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})"))) {
                        "Invalid defaultHeader in profile ${item.getString("id")}"
                    }
                    if (restoreHeader != null) {
                        require(restoreHeader.matches(Regex("(?i)(?:[0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})"))) {
                            "Invalid restoreHeader in profile ${item.getString("id")}"
                        }
                    }
                    val parametersJson = item.optJSONArray("parameters") ?: JSONArray()
                    val parameters = buildList {
                        for (p in 0 until parametersJson.length()) {
                            val entry = parametersJson.getJSONObject(p)
                            val command = entry.getString("command").filterNot(Char::isWhitespace).uppercase()
                            require(command.length in 4..12 && command.length % 2 == 0 && command.all { it in "0123456789ABCDEF" }) {
                                "Invalid OEM command in profile ${item.getString("id")}"
                            }
                            require(command.take(2) == if (protocol == "kwp2000") "21" else "22") {
                                "OEM command service does not match profile protocol"
                            }
                            val parameter = DiagnosticProfileParameter(
                                id = entry.getString("id"),
                                name = entry.getString("name"),
                                command = command,
                                formula = entry.getString("formula"),
                                unit = entry.getString("unit"),
                                header = entry.optString("header").takeIf { it.isNotBlank() }
                            )
                            val definition = parameter.toCustomPidDefinition(item.getString("id"))
                            require(definition.validate() == null) {
                                "Invalid parameter ${parameter.id}: ${definition.validate()}"
                            }
                            add(parameter)
                        }
                    }
                    require(parameters.none { it.header != null } || restoreHeader != null) {
                        "Profile ${item.getString("id")} has parameter headers but no restoreHeader"
                    }
                    val initialization = (0 until (item.optJSONArray("initialization")?.length() ?: 0)).map { index ->
                        item.getJSONArray("initialization").getString(index).trim().uppercase().also { command ->
                            require(command.length in 2..32 && command.matches(Regex("[A-Z0-9 ?=._-]+"))) {
                                "Invalid initialization command in profile ${item.getString("id")}"
                            }
                        }
                    }
                    val capabilities = (0 until (item.optJSONArray("capabilities")?.length() ?: 0))
                        .map { item.getJSONArray("capabilities").getString(it).lowercase() }.toSet()
                    require(capabilities.all { it in setOf("read-only", "adc-read", "actuator-control", "service-reset") }) {
                        "Unknown profile capability in " + item.getString("id")
                    }
                    val verified = item.optBoolean("verified", false)
                    val evidence = item.optString("evidence").takeIf { it.isNotBlank() }
                    require(!verified || !evidence.isNullOrBlank()) { "Verified profile requires evidence" }
                    val adcReadCommand = item.optString("adcReadCommand").takeIf { it.isNotBlank() }
                    if (adcReadCommand != null) {
                        require(protocol == "kwp2000" && adcReadCommand.matches(Regex("(?i)21[0-9a-f]{2}")))
                        require("adc-read" in capabilities)
                    }
                    require(verified || capabilities.none { it in setOf("actuator-control", "service-reset") }) {
                        "Unverified profile cannot enable control or reset operations"
                    }
                    add(DiagnosticProfile(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        protocol = protocol,
                        description = item.getString("description"),
                        parameters = parameters,
                        restoreHeader = restoreHeader,
                        initializationCommands = initialization,
                        verified = verified,
                        evidence = evidence,
                        capabilities = capabilities.ifEmpty { setOf("read-only") },
                        adcReadCommand = adcReadCommand,
                        elmProtocolSelection = elmProtocolSelection,
                        commandDelayMs = commandDelayMs,
                        resetDelayMs = resetDelayMs,
                        defaultHeader = defaultHeader,
                        makes = (0 until (item.optJSONArray("makes")?.length() ?: 0))
                            .map { item.getJSONArray("makes").getString(it).lowercase() }.toSet().also { values ->
                                require(values.all { it in setOf("vaz", "gaz", "uaz", "moskvich", "aurus", "evolute", "sollers") }) { "Unsupported domestic make in profile ${item.getString("id")}" }
                            },
                        system = item.optString("system", "Двигатель").ifBlank { "Двигатель" }
                    ))
                }
            }
            require(profiles.any { it.id == DEFAULT_PROFILE_ID }) { "Default OBD-II profile is missing" }
            require(profiles.map { it.id }.distinct().size == profiles.size) { "Duplicate diagnostic profile ID" }
            return profiles
        }
    }
}
