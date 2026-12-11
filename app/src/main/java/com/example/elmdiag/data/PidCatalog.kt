package com.example.elmdiag.data

import android.content.Context
import com.example.elmdiag.domain.PidDefinition
import org.json.JSONArray

/** Loads and validates user-editable OBD PID definitions from assets/pids.json. */
class PidCatalog(private val context: Context) {
    fun load(): List<PidDefinition> {
        val array = JSONArray(
            context.assets.open("pids.json").bufferedReader().use { it.readText() }
        )
        val definitions = buildList {
            for (index in 0 until array.length()) {
                val pid = array.getJSONObject(index)
                add(
                    PidDefinition(
                        pid = pid.getString("pid"),
                        name = pid.getString("name"),
                        unit = pid.optString("unit"),
                        description = pid.optString("description"),
                        formula = pid.getString("formula")
                    )
                )
            }
        }
        PidCatalogValidator.requireValid(definitions)
        return definitions
    }
}
