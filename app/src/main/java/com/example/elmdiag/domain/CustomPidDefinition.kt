package com.example.elmdiag.domain

/** User/OEM extended PID definition. Request must be a read-only hex diagnostic request. */
data class CustomPidDefinition(
    val id: String,
    val name: String,
    val request: String,
    val responsePrefix: String,
    val formula: String,
    val unit: String = "",
    val header: String? = null,
    val description: String = "",
    val make: String? = null,
    val model: String? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val engine: String? = null
) {
    fun validate(): String? {
        if (id.isBlank() || name.isBlank()) return "Укажите ID и название параметра"
        if (!request.matches(Regex("(?i)(?:[0-9a-f]{4,12})"))) return "Команда запроса должна содержать 2–6 байт HEX"
        val readOnlyServices = setOf("01", "02", "03", "05", "06", "07", "09", "0A", "19", "21", "22")
        if (request.take(2).uppercase() !in readOnlyServices) return "Разрешены только поддерживаемые read-only диагностические сервисы"
        if (!responsePrefix.matches(Regex("(?i)[0-9a-f]{4,12}"))) return "Неверный префикс положительного ответа"
        val positiveService = mapOf(
            "01" to "41", "02" to "42", "03" to "43", "05" to "45",
            "06" to "46", "07" to "47", "09" to "49", "0A" to "4A",
            "19" to "59", "21" to "61", "22" to "62"
        )[request.take(2).uppercase()]
        if (responsePrefix.take(2).uppercase() != positiveService) {
            return "Префикс ответа не соответствует read-only сервису запроса"
        }
        val requestedEcho = request.drop(2).uppercase()
        val responseEcho = responsePrefix.drop(2).uppercase()
        if (!requestedEcho.startsWith(responseEcho) && !responseEcho.startsWith(requestedEcho)) {
            return "Префикс ответа не соответствует идентификатору запроса"
        }
        if (header != null && !header.matches(Regex("(?i)(?:[0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})"))) return "Адрес ЭБУ должен содержать 3, 6 или 8 HEX-символов"
        if (formula.isBlank() || formula.length > 160) return "Формула пуста или слишком длинная"
        if (yearFrom != null && yearTo != null && yearFrom > yearTo) return "Год начала позже года окончания"
        return null
    }
}
