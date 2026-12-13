package com.example.elmdiag

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.elmdiag.ui.NightshiftPageHero
import com.example.elmdiag.ui.NightshiftSectionTitle
import com.example.elmdiag.ui.TorqmaxPalette
import com.example.elmdiag.ui.TorqmaxTheme
import com.example.elmdiag.ui.components.OptitronGauge
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PremiumNavigationComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pageHeroShowsLiveConnectionAndMetric() {
        composeRule.setContent {
            TorqmaxTheme {
                NightshiftPageHero(
                    eyebrow = "01 / LIVE SYSTEM",
                    title = "Данные автомобиля",
                    subtitle = "Поток параметров и контроль датчиков",
                    metricValue = "12",
                    metricLabel = "ПАРАМЕТРОВ",
                    connected = true,
                    accent = TorqmaxPalette.champagne
                )
            }
        }

        composeRule.onNodeWithText("Данные автомобиля").assertIsDisplayed()
        composeRule.onNodeWithText("АДАПТЕР ONLINE").assertIsDisplayed()
        composeRule.onNodeWithText("12").assertIsDisplayed()
        composeRule.onNodeWithTag("page_hero_metric").assertIsDisplayed()
    }

    @Test
    fun optitronGaugeRendersValueAndPeakHold() {
        composeRule.setContent {
            TorqmaxTheme {
                OptitronGauge(
                    title = "ОЖ",
                    value = 92f,
                    minValue = 0f,
                    maxValue = 140f,
                    unit = "°C",
                    normalRange = 0f..100f,
                    warningAbove = 100f,
                    criticalAbove = 105f
                )
            }
        }
        composeRule.onNodeWithText("ОЖ").assertIsDisplayed()
        composeRule.onNodeWithText("92.0 °C").assertIsDisplayed()
        composeRule.onNodeWithText("PEAK  92.0 °C").assertIsDisplayed()
    }

    @Test
    fun sectionTitleShowsAccentHeading() {
        composeRule.setContent {
            TorqmaxTheme {
                NightshiftSectionTitle("ТЕКУЩИЕ ПАРАМЕТРЫ")
            }
        }

        composeRule.onNodeWithText("ТЕКУЩИЕ ПАРАМЕТРЫ").assertIsDisplayed()
    }
}
