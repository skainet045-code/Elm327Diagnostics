package com.example.elmdiag.data

import android.content.Context
import com.example.elmdiag.domain.CustomPidDefinition
import org.json.JSONArray
import org.json.JSONObject

/** Local persistence for user-defined, read-only diagnostic parameters. */
class CustomPidStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("custom_pid_definitions", Context.MODE_PRIVATE)

    fun load(): List<CustomPidDefinition> {
        val raw = preferences.getString(KEY_DEFINITIONS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val definition = CustomPidDefinition(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        request = item.optString("request"),
                        responsePrefix = item.optString("responsePrefix"),
                        formula = item.optString("formula"),
                        unit = item.optString("unit"),
                        header = item.optString("header").takeIf(String::isNotBlank),
                        description = item.optString("description"),
                        make = item.optString("make").takeIf(String::isNotBlank),
                        model = item.optString("model").takeIf(String::isNotBlank),
                        yearFrom = item.optInt("yearFrom").takeIf { item.has("yearFrom") && !item.isNull("yearFrom") },
                        yearTo = item.optInt("yearTo").takeIf { item.has("yearTo") && !item.isNull("yearTo") },
                        engine = item.optString("engine").takeIf(String::isNotBlank)
                    )
                    if (definition.validate() == null) add(definition)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(definitions: List<CustomPidDefinition>) {
        val array = JSONArray()
        definitions.filter { it.validate() == null }.forEach { definition ->
            array.put(JSONObject().apply {
                put("id", definition.id)
                put("name", definition.name)
                put("request", definition.request)
                put("responsePrefix", definition.responsePrefix)
                put("formula", definition.formula)
                put("unit", definition.unit)
                put("header", definition.header)
                put("description", definition.description)
                put("make", definition.make)
                put("model", definition.model)
                put("yearFrom", definition.yearFrom)
                put("yearTo", definition.yearTo)
                put("engine", definition.engine)
            })
        }
        check(preferences.edit().putString(KEY_DEFINITIONS, array.toString()).commit()) {
            "Не удалось сохранить пользовательские PID"
        }
    }

    private companion object {
        const val KEY_DEFINITIONS = "definitions_v1"
    }
}
