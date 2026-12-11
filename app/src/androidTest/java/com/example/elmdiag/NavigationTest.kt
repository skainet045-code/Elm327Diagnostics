package com.example.elmdiag

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun primaryTabsSwitchToTheirOwnPages() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("Данные автомобиля").assertExists()

        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onNodeWithText("Диагностика").assertExists()
        composeRule.onNodeWithText("Память неисправностей").assertExists()
        composeRule.onNodeWithText("Коды DTC ещё не считаны").assertExists()

        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("04  /  WORKSHOP").assertExists()
        composeRule.onNodeWithText("КОДИРОВАНИЕ И СЕРВИСНЫЕ ПРОЦЕДУРЫ").assertExists()

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("Приборная панель").assertExists()
    }

    @Test
    fun dataTabShowsTelemetryContentInsteadOfOnlyItsHeader() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("LIVE TELEMETRY").assertExists()
        composeRule.onNodeWithText("Текущие параметры ЭБУ").assertExists()
        composeRule.onNodeWithText("Ожидание данных от ЭБУ. Подключите адаптер и включите зажигание.").assertExists()
    }

    @Test
    fun switchingTabsResetsScrollPosition() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        repeat(8) {
            composeRule.onNodeWithTag("main_page_list").performTouchInput { swipeUp() }
        }

        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("main_page_list").assertExists()
        composeRule.onNodeWithText("04  /  WORKSHOP").assertExists()
    }


    @Test
    fun languageSelectorChangesAndRestoresLanguage() {
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithText("DE").performClick()
        composeRule.onNodeWithText("DE ▾").assertExists()

        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithText("RU").performClick()
        composeRule.onNodeWithText("RU ▾").assertExists()
    }

    @Test
    fun overviewTelemetryCountOpensLiveDataPage() {
        composeRule.onNodeWithTag("telemetry_count").performClick()
        composeRule.onNodeWithText("LIVE TELEMETRY").assertExists()
    }

    @Test
    fun tappingDataMetricScrollsToSensorSearch() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithTag("page_hero_metric").performClick()
        composeRule.onNodeWithTag("sensor_search_field").assertIsDisplayed()
    }

    @Test
    fun tappingFaultMetricDoesNotRedirectToLiveData() {
        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onNodeWithTag("page_hero_metric").performClick()
        composeRule.onNodeWithText("Память неисправностей").assertExists()
    }

    @Test
    fun tappingSessionsMetricOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithTag("page_hero_metric").performClick()
        composeRule.onNodeWithTag("session_history_section").assertIsDisplayed()
        composeRule.onNodeWithText("История пока пуста").assertExists()
    }

    @Test
    fun tappingServiceMetricOpensAdapterTerminal() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("page_hero_metric").performClick()
        composeRule.onNodeWithTag("adapter_terminal_card").assertIsDisplayed()
        composeRule.onNodeWithText("Терминал адаптера").assertExists()
    }

    @Test
    fun emptyGarageOffersAnObviousAddVehicleAction() {
        composeRule.onNodeWithTag("garage_add_vehicle_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("garage_add_vehicle_button").performClick()
        composeRule.onNodeWithText("Добавить автомобиль в гараж").assertExists()
    }

    @Test
    fun bottomNavigationOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithText("История сеансов").assertExists()
        composeRule.onNodeWithText("История пока пуста").assertExists()
    }
}
