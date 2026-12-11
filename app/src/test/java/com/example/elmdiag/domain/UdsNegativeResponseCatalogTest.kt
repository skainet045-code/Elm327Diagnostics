package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UdsNegativeResponseCatalogTest {
    @Test fun describesEveryCataloguedNegativeResponse() {
        val expected = mapOf(
            0x10 to "общий отказ",
            0x11 to "сервис не поддерживается",
            0x12 to "подфункция не поддерживается",
            0x13 to "неверная длина или формат запроса",
            0x21 to "ЭБУ занят, повторите позже",
            0x22 to "условия выполнения не соблюдены",
            0x24 to "неверная последовательность запросов",
            0x31 to "параметр вне допустимого диапазона",
            0x33 to "доступ запрещён",
            0x35 to "неверный ключ безопасности",
            0x36 to "превышено число попыток доступа",
            0x37 to "необходимо выдержать задержку",
            0x70 to "загрузка не принята",
            0x71 to "передача данных не принята",
            0x72 to "ошибка программирования",
            0x73 to "ошибка проверки блока данных",
            0x78 to "ответ ожидается, ЭБУ ещё обрабатывает запрос",
            0x7E to "подфункция недоступна в текущем сеансе",
            0x7F to "сервис недоступен в текущем сеансе"
        )

        expected.forEach { (code, description) ->
            assertEquals("NRC 0x%02X".format(code), description, UdsNegativeResponseCatalog.describe(code))
        }
    }

    @Test fun unknownCodesRemainUntranslated() {
        assertNull(UdsNegativeResponseCatalog.describe(0x00))
        assertNull(UdsNegativeResponseCatalog.describe(0x14))
        assertNull(UdsNegativeResponseCatalog.describe(0xFE))
        assertNull(UdsNegativeResponseCatalog.describe(0xFF))
    }
}
