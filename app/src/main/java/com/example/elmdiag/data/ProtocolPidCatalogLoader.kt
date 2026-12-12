package com.example.elmdiag.data

import android.content.Context
import com.example.elmdiag.domain.ProtocolPidDefinition
import org.json.JSONArray

/** Loads the generated protocol-specific catalog from protocol-pids.json. */
class ProtocolPidCatalogLoader(private val context: Context) {
    fun load(): List<ProtocolPidDefinition> {
        val json = context.assets.open("protocol-pids.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val seenIds = mutableSetOf<String>()

        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val id = item.getString("id").trim()
                require(id.isNotBlank()) { "Protocol PID $index has a blank id" }
                require(seenIds.add(id)) { "Duplicate protocol PID id: $id" }

                val protocol = item.getString("protocol").uppercase()
                require(protocol in setOf("UDS", "KWP2000")) { "Unsupported protocol for $id: $protocol" }

                val ecuHeader = item.getString("ecu_header").uppercase()
                require(ecuHeader.matches(Regex("[0-9A-F]{3,8}"))) { "Invalid ECU header for $id: $ecuHeader" }

                val command = item.getString("command").uppercase()
                require(command.matches(Regex("[0-9A-F]{4,6}"))) { "Invalid diagnostic command for $id: $command" }

                val byteOffset = if (item.has("byte_offset") && !item.isNull("byte_offset")) {
                    item.getInt("byte_offset").also {
                        require(it >= 0) { "Negative byte_offset for $id" }
                    }
                } else {
                    null
                }

                val decoderKind = item.getString("decoder_kind")
                require(decoderKind in setOf("expression", "ascii")) { "Unsupported decoder_kind for $id" }
                val formula = item.getString("formula")
                require(formula.isNotBlank()) { "Blank decoder formula for $id" }
                if (decoderKind == "expression") {
                    require(byteOffset != null) { "Expression decoder for $id requires byte_offset" }
                } else {
                    require(formula == "ascii") { "ASCII decoder for $id must use formula 'ascii'" }
                }

                val decoderStatus = item.getString("decoder_status")
                require(decoderStatus in setOf("implemented_in_app", "planned", "not_implemented")) {
                    "Invalid decoder_status for $id: $decoderStatus"
                }

                add(
                    ProtocolPidDefinition(
                        id = id,
                        protocol = protocol,
                        ecuHeader = ecuHeader,
                        command = command,
                        byteOffset = byteOffset,
                        name = item.getString("name"),
                        unit = item.optString("unit"),
                        description = item.getString("description"),
                        formula = formula,
                        decoderKind = decoderKind,
                        decoderStatus = decoderStatus
                    )
                )
            }
        }
    }
}
