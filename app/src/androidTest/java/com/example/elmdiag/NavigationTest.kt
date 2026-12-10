package com.example.elmdiag

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

        composeRule.onNodeWithTag("navigation_tab_information").performClick()
        composeRule.onNodeWithText("ИНФОРМАЦИЯ ОБ АВТОМОБИЛЕ").assertExists()
    }

    @Test
    fun overflowMenuOpensSessionHistory() {
        composeRule.onNodeWithTag("navigation_menu_button").performClick()
        composeRule.onNodeWithTag("navigation_sessions_item").performClick()
        composeRule.onNodeWithText("История сеансов").assertExists()
    }
}
