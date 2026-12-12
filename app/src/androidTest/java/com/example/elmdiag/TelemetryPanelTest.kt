package com.example.elmdiag

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.elmdiag.domain.ObdReading
import com.example.elmdiag.ui.PremiumTelemetryPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TelemetryPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingLiveReadingOpensThatReading() {
        var selectedPid: String? = null
        composeRule.setContent {
            PremiumTelemetryPanel(
                readings = mapOf("0C" to ObdReading("0C", "Обороты двигателя", 850.0, "rpm")),
                onReadingClick = { selectedPid = it.pid }
            )
        }

        composeRule.onNodeWithTag("telemetry_pid_0C").performClick()

        assertEquals("0C", selectedPid)
    }

    @Test
    fun oldReadingIsClearlyMarkedAsStale() {
        composeRule.setContent {
            PremiumTelemetryPanel(
                readings = mapOf("0C" to ObdReading("0C", "Обороты двигателя", 850.0, "rpm")),
                updatedAtMillis = mapOf("0C" to 1L),
                nowMillisOverride = 10_000L
            )
        }

        composeRule.onNodeWithTag("telemetry_stale_0C", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun showsDurationAndRequestCountForCompletedPollingCycle() {
        composeRule.setContent {
            PremiumTelemetryPanel(
                readings = emptyMap(),
                pollingCycleDurationMillis = 1_250L,
                pollingCycleRequestCount = 4
            )
        }

        composeRule.onNodeWithTag("telemetry_polling_cycle").assertIsDisplayed()
        composeRule.onNodeWithTag("telemetry_polling_cycle_duration").assertTextEquals("1250 мс")
        composeRule.onNodeWithTag("telemetry_polling_cycle_requests").assertTextEquals("запросов: 4")
    }

    @Test
    fun tappingPidCountInvokesNavigation() {
        var tapped = false
        composeRule.setContent {
            PremiumTelemetryPanel(
                readings = emptyMap(),
                onCountClick = { tapped = true }
            )
        }

        composeRule.onNodeWithTag("telemetry_count").performClick()

        assertTrue(tapped)
    }
}
