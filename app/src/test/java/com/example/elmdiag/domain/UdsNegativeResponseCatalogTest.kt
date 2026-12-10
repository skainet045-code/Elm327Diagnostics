package com.example.elmdiag.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UdsNegativeResponseCatalogTest {
    @Test fun describesCommonNegativeResponses() {
        assertEquals("условия выполнения не соблюдены", UdsNegativeResponseCatalog.describe(0x22))
        assertEquals("ответ ожидается, ЭБУ ещё обрабатывает запрос", UdsNegativeResponseCatalog.describe(0x78))
    }

    @Test fun unknownCodesRemainUntranslated() {
        assertNull(UdsNegativeResponseCatalog.describe(0xFE))
    }
}
