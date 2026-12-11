package com.example.elmdiag.data

import android.content.Context
import com.example.elmdiag.domain.CustomPidDefinition
import org.json.JSONArray
import org.json.JSONObject

/** Local persistence and portable JSON interchange for read-only custom parameters. */
class CustomPidStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("custom_pid_definitions", Context.MODE_PRIVATE)

    fun load(): List<CustomPidDefinition> =
        preferences.getString(KEY_DEFINITIONS, null)?.let { runCatching { parse(it) }.getOrDefault(emptyList()) }
            ?: emptyList()

    @Suppress("UseKtx") // commit() return value is checked to report persistence failures.
    fun save(definitions: List<CustomPidDefinition>) {
        val valid = definitions.filter { it.validate() == null }.distinctBy { it.id }
        check(preferences.edit().putString(KEY_DEFINITIONS, encode(valid)).commit()) {
            "Не удалось сохранить пользовательские PID"
        }
    }

    fun exportJson(): String = encode(load())

    /** Imports only a bounded JSON array; every entry must pass the same read-only validation. */
    fun importJson(raw: String): List<CustomPidDefinition> {
        require(raw.length <= MAX_IMPORT_CHARS) { "Файл набора PID слишком большой" }
        val imported = parse(raw)
        require(imported.isNotEmpty()) { "В наборе нет корректных PID" }
        require(imported.size <= MAX_DEFINITIONS) { "В наборе слишком много PID" }
        require(imported.size == JSONArray(raw).length()) { "Набор содержит некорректные или неподдерживаемые PID" }
        val merged = (load().filterNot { old -> imported.any { it.id == old.id } } + imported)
            .distinctBy { it.id }
            .take(MAX_DEFINITIONS)
        save(merged)
        return merged
    }

    private fun parse(raw: String): List<CustomPidDefinition> {
        val array = JSONArray(raw)
        require(array.length() <= MAX_DEFINITIONS) { "В наборе слишком много PID" }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val definition = CustomPidDefinition(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    request = item.optString("request"),
                    responsePrefix = item.optString("responsePrefix"),
                    formula = item.optString("formula"),
                    unit = item.optString("unit"),
                    header = item.optString("header").takeIf { it.isNotBlank() && it != "null" },
                    description = item.optString("description"),
                    make = item.optString("make").takeIf { it.isNotBlank() && it != "null" },
                    model = item.optString("model").takeIf { it.isNotBlank() && it != "null" },
                    yearFrom = item.optInt("yearFrom").takeIf { item.has("yearFrom") && !item.isNull("yearFrom") },
                    yearTo = item.optInt("yearTo").takeIf { item.has("yearTo") && !item.isNull("yearTo") },
                    engine = item.optString("engine").takeIf { it.isNotBlank() && it != "null" }
                )
                if (definition.validate() == null) add(definition)
            }
        }
    }

    private fun encode(definitions: List<CustomPidDefinition>): String {
        val array = JSONArray()
        definitions.forEach { definition ->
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
        return array.toString(2)
    }

    private companion object {
        const val KEY_DEFINITIONS = "definitions_v1"
        const val MAX_DEFINITIONS = 200
        const val MAX_IMPORT_CHARS = 256_000
    }
}
