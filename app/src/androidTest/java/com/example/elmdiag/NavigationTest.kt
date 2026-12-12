package com.example.elmdiag

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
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
        composeRule.onNodeWithText("Данные автомобиля").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onNodeWithText("Диагностика").assertIsDisplayed()
        composeRule.onNodeWithText("Память неисправностей").assertIsDisplayed()
        composeRule.onNodeWithText("Коды DTC ещё не считаны").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("04  /  WORKSHOP").assertIsDisplayed()
        composeRule.onNodeWithTag("main_page_list").performScrollToNode(hasText("КОДИРОВАНИЕ И СЕРВИСНЫЕ ПРОЦЕДУРЫ"))
        composeRule.onNodeWithText("КОДИРОВАНИЕ И СЕРВИСНЫЕ ПРОЦЕДУРЫ").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("Приборная панель").assertIsDisplayed()
    }

    @Test
    fun dataTabShowsTelemetryContentInsteadOfOnlyItsHeader() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("LIVE TELEMETRY").assertIsDisplayed()
        composeRule.onNodeWithText("Текущие параметры ЭБУ").assertIsDisplayed()
        composeRule.onNodeWithText("Ожидание данных от ЭБУ. Подключите адаптер и включите зажигание.").assertIsDisplayed()
    }

    @Test
    fun switchingTabsResetsScrollPosition() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        repeat(8) {
            composeRule.onNodeWithTag("main_page_list").performTouchInput { swipeUp() }
        }

        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("main_page_list").assertIsDisplayed()
        composeRule.onNodeWithText("04  /  WORKSHOP").assertIsDisplayed()
    }


    @Test
    fun languageSelectorChangesAndRestoresLanguage() {
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithText("DE").performClick()
        composeRule.onNodeWithText("DE ▾").assertIsDisplayed()

        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithText("RU").performClick()
        composeRule.onNodeWithText("RU ▾").assertIsDisplayed()
    }

    @Test
    fun overviewTelemetryCountOpensLiveDataPage() {
        composeRule.onNodeWithTag("main_page_list").performScrollToNode(hasTestTag("telemetry_count"))
        composeRule.onNodeWithTag("telemetry_count").performClick()
        composeRule.onNodeWithText("LIVE TELEMETRY").assertIsDisplayed()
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
        composeRule.onNodeWithText("Память неисправностей").assertIsDisplayed()
    }

    @Test
    fun tappingSessionsMetricOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithTag("page_hero_metric").performClick()
        composeRule.onNodeWithTag("session_history_section").assertIsDisplayed()
        composeRule.onNodeWithText("История пока пуста").assertIsDisplayed()
    }

    @Test
    fun tappingServiceMetricOpensAdapterTerminal() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("page_hero_metric").performClick()
        composeRule.onNodeWithTag("adapter_terminal_card").assertIsDisplayed()
        composeRule.onNodeWithText("Терминал адаптера").assertIsDisplayed()
    }

    @Test
    fun garageAlwaysOffersAnObviousAddVehicleAction() {
        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithTag("main_page_list").performScrollToNode(hasTestTag("garage_add_vehicle_button"))
        composeRule.onNodeWithTag("garage_add_vehicle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("garage_add_vehicle_button").performClick()
        composeRule.onNodeWithText("Добавить автомобиль в гараж").assertIsDisplayed()
    }

    @Test
    fun bottomNavigationOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithText("История сеансов").assertIsDisplayed()
        composeRule.onNodeWithText("История пока пуста").assertIsDisplayed()
    }
}
