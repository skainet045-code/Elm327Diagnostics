package com.example.elmdiag

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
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
        composeRule.onNodeWithTag("tools_screen_title").assertIsDisplayed()
        val toolsGrid = composeRule.onNodeWithTag("tools_actions_grid")
        listOf(6 to "Коды ошибок", 7 to "Готовность систем", 0 to "Паспорт ЭБУ", 8 to "Стоп-кадр", 9 to "Адаптер").forEach { (index, label) ->
            toolsGrid.performScrollToIndex(index)
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithTag("home_product_title").assertIsDisplayed()
    }

    @Test
    fun dataTabShowsTelemetryContentInsteadOfOnlyItsHeader() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()
        composeRule.onNodeWithTag("live_readings_list").performScrollToIndex(1)
        composeRule.onNodeWithText("Нет подключения к адаптеру").assertIsDisplayed()
        composeRule.onNodeWithText("Подключите ELM327 и установите связь с автомобилем.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun liveDataExposesPresetAndEngineeringTableControls() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithTag("live_diagnostic_presets").assertIsDisplayed()
        composeRule.onNodeWithTag("live_data_view_modes").assertIsDisplayed()
        composeRule.onNodeWithText("Список").performClick()
        composeRule.onNodeWithTag("live_engineering_table").assertIsDisplayed()
        composeRule.onNodeWithText("Сброс Min/Max").assertIsDisplayed()
        composeRule.onNodeWithText("Графики").performClick()
        composeRule.onNodeWithTag("live_readings_chart").assertIsDisplayed()
        composeRule.onNodeWithText("Карточки").performClick()
        composeRule.onNodeWithTag("live_readings_list").assertIsDisplayed()
    }

    @Test
    fun learningAndAdaptationCardExplainsSafePreconditions() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(10)
        composeRule.onNodeWithText("Обучение и адаптации").performClick()
        composeRule.onNodeWithText("Подготовка автомобиля").assertIsDisplayed()
        composeRule.onNodeWithText("RPM = 0", substring = true).assertIsDisplayed()
    }

    @Test
    fun switchingBottomTabsDoesNotLeaveAStaleScreen() {
        composeRule.onNodeWithTag("navigation_tab_parameters").performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onAllNodesWithText("Ошибки").onFirst().assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("АВТОСКАН РФ").assertIsDisplayed()
    }

    @Test
    fun fiveBottomDestinationsReplaceTheHamburgerMenu() {
        composeRule.onNodeWithTag("navigation_tab_information").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_parameters").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_faults").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_service").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_sessions_item").assertIsDisplayed()
        listOf("Блок", "Датчики", "Ошибки", "Инструменты", "Журнал").forEach {
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
        assertTrue(
            "Legacy hamburger menu must not be present",
            composeRule.onAllNodesWithTag("app_navigation_menu").fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_screen_title").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithText("Журнал диагностики").assertIsDisplayed()
        composeRule.onNodeWithTag("copy_all_adapter_log_top").assertIsDisplayed()
        composeRule.onNodeWithTag("clear_adapter_log_top").assertIsDisplayed()
    }

    @Test
    fun homeReconnectActionIsVisibleOnMainDashboard() {
        openHomeDashboard()
        composeRule.onNodeWithTag("home_reconnect_action").assertIsDisplayed()
    }

    @Test
    fun homeDataTileOpensLiveDataPage() {
        openHomeDashboard()
        composeRule.onNodeWithTag("home_dashboard_list").performScrollToIndex(6)
        composeRule.onNodeWithText("Данные").performClick()
        composeRule.onNodeWithText("Живые данные").assertIsDisplayed()
    }

    @Test
    fun homeDashboardShowsQuickDiagnosticActions() {
        openHomeDashboard()
        composeRule.onNodeWithText("АВТОСКАН РФ").assertIsDisplayed()
        val homeList = composeRule.onNodeWithTag("home_dashboard_list")
        homeList.performScrollToIndex(6)
        composeRule.onNodeWithText("Данные").assertIsDisplayed()
        homeList.performScrollToIndex(9)
        composeRule.onNodeWithText("Проверка ЭБУ").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tools_action").assertIsDisplayed()
        homeList.performScrollToIndex(4)
        composeRule.onNodeWithText("СХЕМА МОДУЛЕЙ АВТОМОБИЛЯ").assertIsDisplayed()
        composeRule.onNodeWithText("Двигатель").assertIsDisplayed()
        composeRule.onNodeWithText("Трансмиссия").assertIsDisplayed()
        composeRule.onNodeWithText("ABS").assertIsDisplayed()
        composeRule.onNodeWithText("Электропакет").assertIsDisplayed()
    }


    @Test
    fun toolsExposeImplementedDiagnosticModesAndTerminal() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        val toolsGrid = composeRule.onNodeWithTag("tools_actions_grid")
        listOf(
            0 to "Паспорт ЭБУ",
            1 to "Исполнительные механизмы",
            2 to "Тесты мониторов и ДК",
            3 to "Терминал AT / KWP",
            4 to "История сессий",
            5 to "Экспорт PDF / CSV",
            11 to "Ожидающие ошибки • Mode 07",
            12 to "Постоянные ошибки • Mode 0A",
            13 to "Тесты O₂ • Mode 05",
            14 to "Тесты мониторов • Mode 06",
            17 to "Проверка перед покупкой",
            18 to "Тест аккумулятора",
            19 to "Сканирование ЭБУ"
        ).forEach { (index, label) ->
            toolsGrid.performScrollToIndex(index)
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun toolsExposeReadOnlyTerminalPanel() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("Терминал AT / KWP").performScrollTo().performClick()
        composeRule.onNodeWithText("Ручной терминал").assertIsDisplayed()
        composeRule.onNodeWithText("Отправить").assertIsDisplayed()
    }

    @Test
    fun errorsScreenExposesSeparateDtcModesAndOxygenTests() {
        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        listOf("current", "expected", "permanent", "freeze_frame").forEach { tab ->
            composeRule.onNodeWithTag("error_filter_$tab").assertIsDisplayed()
        }
        composeRule.onNodeWithText("Скопировать отчёт").assertIsDisplayed()
        composeRule.onNodeWithText("Сбросить ошибки").assertIsDisplayed()
        composeRule.onNodeWithTag("error_filter_expected").performClick()
        composeRule.onNodeWithTag("error_filter_permanent").performClick()
        composeRule.onNodeWithTag("error_filter_freeze_frame").performClick()
        composeRule.onNodeWithText("ТЕСТЫ КИСЛОРОДНЫХ ДАТЧИКОВ • MODE 05").performScrollTo().assertIsDisplayed()
    }

    private fun openHomeDashboard() {
        // The first launch may show the legacy onboarding/dashboard surface.
        // Explicitly select Overview so these assertions target the current HomeScreen.
        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("АВТОСКАН РФ").assertIsDisplayed()
    }

    @Test
    fun openingAndClosingGarageModalKeepsHomeDestination() {
        openHomeDashboard()
        composeRule.onNodeWithContentDescription("Гараж").performClick()
        composeRule.onNodeWithText("Добавить автомобиль в гараж").assertIsDisplayed()
        composeRule.onNodeWithText("Отмена").performClick()
        composeRule.onNodeWithText("АВТОСКАН РФ").assertIsDisplayed()
    }

    @Test
    fun serviceSectionOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(4)
        composeRule.onNodeWithText("История сессий").performClick()
        composeRule.onNodeWithText("Журнал диагностики").assertIsDisplayed()
        composeRule.onNodeWithTag("session_recording_controls").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Начать запись").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Метка события").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun toolsAdapterCardOpensConnectionSettings() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_screen_title").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(9)
        composeRule.onNodeWithText("Адаптер").performClick()
        composeRule.onNodeWithText("Подключение адаптера").assertIsDisplayed()
        composeRule.onNodeWithTag("connection_settings_list").performScrollToIndex(4)
        composeRule.onNodeWithText("Проверить ELM327").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.onNodeWithTag("tools_screen_title").assertIsDisplayed()
    }

    @Test
    fun drivingToolsAreAvailableInServiceSection() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(22)
        composeRule.onNodeWithText("Замер разгона").assertIsDisplayed()
        composeRule.onNodeWithText("Бортовой компьютер").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(24)
        composeRule.onNodeWithText("HUD").assertIsDisplayed()
    }

    @Test
    fun batteryTestOpensDedicatedScreen() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(18)
        composeRule.onNodeWithText("Тест аккумулятора").performClick()
        composeRule.onNodeWithText("ТЕСТ АККУМУЛЯТОРА И ГЕНЕРАТОРА").assertIsDisplayed()
        composeRule.onNodeWithText("Закрыть").performClick()
    }

    @Test
    fun settingsConnectionRowOpensConnectionScreenAndReturnsToSettings() {
        openHomeDashboard()
        composeRule.onNodeWithContentDescription("Настройки").performClick()
        composeRule.onNodeWithText("Подключение").performClick()
        composeRule.onNodeWithText("Подключение адаптера").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.onNodeWithText("Настройки").assertIsDisplayed()
    }
}
