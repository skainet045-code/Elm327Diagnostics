package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class J1939FmiCatalogTest {
    @Test fun describesCommonFailureModes() {
        assertEquals("Сигнал нестабилен, прерывается или некорректен", J1939FmiCatalog.describe(2))
        assertEquals("Ток ниже нормы или обрыв цепи", J1939FmiCatalog.describe(5))
        assertEquals("Получены ошибочные сетевые данные", J1939FmiCatalog.describe(19))
        assertEquals("Условие присутствует или статус недоступен", J1939FmiCatalog.describe(31))
    }

    @Test fun reservedAndOutOfRangeValuesAreExplicit() {
        assertEquals("Зарезервированный FMI (значение 22)", J1939FmiCatalog.describe(22))
        assertNull(J1939FmiCatalog.describe(-1))
        assertNull(J1939FmiCatalog.describe(32))
    }
}
