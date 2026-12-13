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
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
        composeRule.onNodeWithText("Коды ошибок").assertIsDisplayed()
        composeRule.onNodeWithText("Готовность систем").assertIsDisplayed()
        composeRule.onNodeWithText("Идентификация ЭБУ").assertIsDisplayed()
        composeRule.onNodeWithText("Стоп-кадр").assertIsDisplayed()
        composeRule.onNodeWithText("Адаптер").assertIsDisplayed()

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("TORQMAX").assertIsDisplayed()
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
        composeRule.onNodeWithText("Списком").performClick()
        composeRule.onNodeWithTag("live_engineering_table").assertIsDisplayed()
        composeRule.onNodeWithText("Сбросить Min/Max").assertIsDisplayed()
    }

    @Test
    fun learningAndAdaptationCardExplainsSafePreconditions() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("Обучение и адаптации").performScrollTo().performClick()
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
        composeRule.onNodeWithText("TORQMAX").assertIsDisplayed()
    }

    @Test
    fun fiveBottomDestinationsReplaceTheHamburgerMenu() {
        composeRule.onNodeWithTag("navigation_tab_information").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_parameters").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_faults").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_service").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_sessions").assertIsDisplayed()
        assertTrue(
            "Legacy hamburger menu must not be present",
            composeRule.onAllNodesWithTag("app_navigation_menu").fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
        composeRule.onNodeWithTag("navigation_tab_sessions").performClick()
        composeRule.onNodeWithTag("session_recording_controls").assertIsDisplayed()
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
        composeRule.onNodeWithText("TORQMAX").assertIsDisplayed()
        val homeList = composeRule.onNodeWithTag("home_dashboard_list")
        homeList.performScrollToIndex(6)
        composeRule.onNodeWithText("Данные").assertIsDisplayed()
        homeList.performScrollToIndex(9)
        composeRule.onNodeWithText("Проверка ЭБУ").assertIsDisplayed()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
        homeList.performScrollToIndex(4)
        composeRule.onNodeWithText("СХЕМА МОДУЛЕЙ АВТОМОБИЛЯ").assertIsDisplayed()
        composeRule.onNodeWithText("Двигатель").assertIsDisplayed()
        composeRule.onNodeWithText("Трансмиссия").assertIsDisplayed()
        composeRule.onNodeWithText("ABS").assertIsDisplayed()
        composeRule.onNodeWithText("Электрика").assertIsDisplayed()
    }


    @Test
    fun toolsExposeImplementedDiagnosticModesAndProtocolLaboratories() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        val toolsGrid = composeRule.onNodeWithTag("tools_actions_grid")
        listOf(
            "Ожидающие ошибки • Mode 07",
            "Постоянные ошибки • Mode 0A",
            "Тесты O₂ • Mode 05",
            "Тесты мониторов • Mode 06",
            "Информация авто • Mode 09",
            "Профиль ВАЗ M74",
            "Лаборатория UDS",
            "Терминал AT / OBD",
            "J1939 • эксперимент",
            "ISO-TP • эксперимент",
            "Сброс ошибок • Mode 04"
        ).forEachIndexed { index, label ->
            toolsGrid.performScrollToIndex(index + 7)
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun toolsOpenUdsAndReadOnlyTerminalPanels() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(13)
        composeRule.onNodeWithText("Лаборатория UDS").performClick()
        composeRule.onNodeWithText("UDS • лаборатория read-only").assertIsDisplayed()
        composeRule.onNodeWithText("Прочитать VIN F190").assertIsDisplayed()
        composeRule.onNodeWithText("Закрыть").performClick()
        composeRule.onNodeWithText("Терминал AT / OBD").performScrollTo().performClick()
        composeRule.onNodeWithText("Терминал AT / OBD • read-only").assertIsDisplayed()
        composeRule.onNodeWithText("Отправить").assertIsDisplayed()
    }

    @Test
    fun errorsScreenExposesSeparateDtcModesAndOxygenTests() {
        composeRule.onNodeWithTag("navigation_tab_faults").performClick()
        composeRule.onNodeWithText("03 • Сохранённые").assertIsDisplayed()
        composeRule.onNodeWithText("07 • Ожидающие").assertIsDisplayed()
        composeRule.onNodeWithText("0A • Постоянные").assertIsDisplayed()
        composeRule.onNodeWithText("04 • Сброс").assertIsDisplayed()
        composeRule.onNodeWithText("ТЕСТЫ КИСЛОРОДНЫХ ДАТЧИКОВ • MODE 05").assertIsDisplayed()
    }

    private fun openHomeDashboard() {
        // The first launch may show the legacy onboarding/dashboard surface.
        // Explicitly select Overview so these assertions target the current HomeScreen.
        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("TORQMAX").assertIsDisplayed()
    }

    @Test
    fun openingAndClosingGarageModalKeepsHomeDestination() {
        openHomeDashboard()
        composeRule.onNodeWithContentDescription("Гараж").performClick()
        composeRule.onNodeWithText("Добавить автомобиль в гараж").assertIsDisplayed()
        composeRule.onNodeWithText("Отмена").performClick()
        composeRule.onNodeWithText("TORQMAX").assertIsDisplayed()
    }

    @Test
    fun serviceSectionOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithTag("tools_actions_grid").performScrollToIndex(6)
        composeRule.onNodeWithText("Журнал диагностики").performClick()
        composeRule.onNodeWithText("Журнал диагностики").assertIsDisplayed()
        composeRule.onNodeWithText("История пока пуста").assertIsDisplayed()
        composeRule.onNodeWithTag("session_recording_controls").assertIsDisplayed()
        composeRule.onNodeWithText("Начать запись").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Метка события").assertIsDisplayed()
    }

    @Test
    fun toolsAdapterCardOpensConnectionSettings() {
        composeRule.onNodeWithTag("navigation_tab_service").performClick()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
        composeRule.onNodeWithText("Адаптер").performClick()
        composeRule.onNodeWithText("Подключение адаптера").assertIsDisplayed()
        composeRule.onNodeWithTag("connection_settings_list").performScrollToIndex(4)
        composeRule.onNodeWithText("Проверить ELM327").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Назад").performClick()
        composeRule.onNodeWithText("Инструменты").assertIsDisplayed()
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
