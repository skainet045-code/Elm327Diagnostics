package com.example.elmdiag

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun acceptPrivacyNoticeWhenShown() {
        val consent = composeRule.onAllNodesWithText("Согласен, продолжить")
        if (consent.fetchSemanticsNodes().isNotEmpty()) {
            consent.onFirst().performClick()
        }
    }

    @Test
    fun primaryTabsSwitchToTheirOwnPages() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onAllNodesWithText("Ошибки").onFirst().assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("Инструменты").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Коды ошибок").assertIsDisplayed()
        composeRule.onNodeWithText("Готовность систем").assertIsDisplayed()
        composeRule.onNodeWithText("Идентификация ЭБУ").assertIsDisplayed()
        composeRule.onNodeWithText("Стоп-кадр").assertIsDisplayed()
        composeRule.onNodeWithText("Адаптер").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("Elm327 Diagnostics").assertIsDisplayed()
    }

    @Test
    fun dataTabShowsTelemetryContentInsteadOfOnlyItsHeader() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()
        composeRule.onNodeWithText("Нет подключения к адаптеру").assertIsDisplayed()
        composeRule.onNodeWithText("Подключите ELM327 и установите связь с автомобилем.").assertIsDisplayed()
    }

    @Test
    fun switchingBottomTabsDoesNotLeaveAStaleScreen() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onAllNodesWithText("Ошибки").onFirst().assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("Elm327 Diagnostics").assertIsDisplayed()
    }

    @Test
    fun topMenuContainsTheFivePrimarySectionsAndRoutesToTools() {
        composeRule.onNodeWithTag("app_navigation_menu").performClick()
        composeRule.onAllNodesWithText("Главная").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Датчики").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Ошибки").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Журнал").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Ещё").assertIsDisplayed()

        composeRule.onNodeWithText("Ещё").performClick()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
    }

    @Test
    fun homeDataTileOpensLiveDataPage() {
        openHomeDashboard()
        composeRule.onNodeWithText("Данные").performScrollTo().performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()
    }

    @Test
    fun homeDashboardShowsQuickDiagnosticActions() {
        openHomeDashboard()
        composeRule.onNodeWithText("Elm327 Diagnostics").assertIsDisplayed()
        composeRule.onNodeWithText("Данные").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Проверка ЭБУ").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
        composeRule.onNodeWithText("СХЕМА МОДУЛЕЙ АВТОМОБИЛЯ").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Двигатель").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Трансмиссия").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ABS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Электрика").performScrollTo().assertIsDisplayed()
    }

    private fun openHomeDashboard() {
        // The first launch may show the legacy onboarding/dashboard surface.
        // Explicitly select Overview so these assertions target the current HomeScreen.
        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("Elm327 Diagnostics").assertIsDisplayed()
    }

    @Test
    fun bottomNavigationOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithText("Журнал диагностики").assertIsDisplayed()
        composeRule.onNodeWithText("История пока пуста").assertIsDisplayed()
    }

    @Test
    fun toolsAdapterCardOpensConnectionSettings() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
        composeRule.onNodeWithText("Адаптер").performClick()
        composeRule.onNodeWithText("Настройки").assertIsDisplayed()
        composeRule.onNodeWithText("Подключение").assertIsDisplayed()
    }
}
