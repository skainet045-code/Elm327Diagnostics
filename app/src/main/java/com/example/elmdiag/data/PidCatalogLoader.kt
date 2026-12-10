package com.example.elmdiag.data

import android.content.Context
import com.example.elmdiag.domain.PidDefinition
import org.json.JSONArray

/** Loads the user-editable standard PID catalog bundled in app/src/main/assets/pids.json. */
class PidCatalogLoader(private val context: Context) {
    fun load(): List<PidDefinition> {
        val json = context.assets.open("pids.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val pid = item.getString("pid").uppercase().padStart(2, '0')
                require(pid.matches(Regex("[0-9A-F]{2}"))) { "Invalid PID: $pid" }
                add(
                    PidDefinition(
                        pid = pid,
                        name = item.getString("name"),
                        unit = item.optString("unit"),
                        description = item.optString("description"),
                        formula = item.getString("formula")
                    )
                )
            }
        }.also(PidCatalogValidator::requireValid)
    }
}
