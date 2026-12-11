package com.example.elmdiag

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.elmdiag.ui.TerminalLine
import com.example.elmdiag.ui.TerminalLogRow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TerminalLogRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun terminalLineShowsDirectionTimestampAndPayload() {
        composeRule.setContent {
            TerminalLogRow(TerminalLine(text = ">0100", isCommand = true, timestampMillis = 0L))
        }

        composeRule.onNodeWithText("TX").assertExists()
        composeRule.onNodeWithText(">0100").assertExists()
        composeRule.onNodeWithTag("terminal_timestamp").assertExists()
    }
}
