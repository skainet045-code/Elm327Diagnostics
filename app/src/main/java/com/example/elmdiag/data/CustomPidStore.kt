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

    /** Import Torque Pro custom PID CSV with strict read-only validation. */
    fun importTorqueCsv(raw: String): List<CustomPidDefinition> {
        require(raw.length <= MAX_IMPORT_CHARS) { "CSV слишком большой" }
        val rows = parseCsv(raw)
        require(rows.size >= 2) { "CSV не содержит PID" }
        val columns = rows.first().map { it.trim().removePrefix("\uFEFF").lowercase() }
        fun col(name: String) = columns.indexOf(name.lowercase()).takeIf { it >= 0 }
        val nameCol = col("Name") ?: error("Нет колонки Name")
        val requestCol = col("ModeAndPID") ?: error("Нет колонки ModeAndPID")
        val formulaCol = col("Equation") ?: error("Нет колонки Equation")
        val unitCol = col("Units") ?: col("Unit")
        val headerCol = col("Header")
        val imported = rows.drop(1).filter { row -> row.any { it.isNotBlank() } }.mapIndexed { index, row ->
            fun cell(column: Int?) = column?.let { row.getOrNull(it)?.trim().orEmpty() }.orEmpty()
            val request = cell(requestCol).filterNot(Char::isWhitespace).uppercase()
            require(request.matches(Regex("(?:01|02|03|05|06|07|09|0A|19|21|22)[0-9A-F]{2,10}"))) { "Строка ${index + 2}: неверный ModeAndPID" }
            val positive = mapOf("01" to "41", "02" to "42", "03" to "43", "05" to "45", "06" to "46", "07" to "47", "09" to "49", "0A" to "4A", "19" to "59", "21" to "61", "22" to "62")[request.take(2)]!!
            val definition = CustomPidDefinition("TORQUE:${request}:${index + 1}", cell(nameCol), request, positive + request.drop(2), cell(formulaCol), cell(unitCol), cell(headerCol).takeIf { it.isNotBlank() })
            require(definition.validate() == null) { "Строка ${index + 2}: ${definition.validate()}" }
            definition
        }
        require(imported.isNotEmpty() && imported.size <= MAX_DEFINITIONS) { "Нет PID или превышен лимит CSV" }
        val merged = (load().filterNot { old -> imported.any { it.id == old.id } } + imported).distinctBy { it.id }.take(MAX_DEFINITIONS)
        save(merged)
        return merged
    }

    private fun parseCsv(raw: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            when {
                ch == '"' && quoted && raw.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                ch == ',' && !quoted -> { row += cell.toString(); cell.setLength(0) }
                (ch == '\n' || ch == '\r') && !quoted -> { row += cell.toString(); cell.setLength(0); if (row.any { it.isNotBlank() }) rows += row; row = mutableListOf(); if (ch == '\r' && raw.getOrNull(i + 1) == '\n') i++ }
                else -> cell.append(ch)
            }
            i++
        }
        require(!quoted) { "Незакрытая кавычка в CSV" }
        row += cell.toString()
        if (row.any { it.isNotBlank() }) rows += row
        return rows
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
