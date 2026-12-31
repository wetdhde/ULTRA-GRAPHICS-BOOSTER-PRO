package com.ultragraphics.boosterpro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeDashboard_rendersTitleAndHonestyBadge() {
        composeRule.onNodeWithText("ULTRA GRAPHICS BOOSTER PRO").assertIsDisplayed()
        composeRule.onNodeWithText("SAFE MODE • NO ROOT • NO FILE MODS").assertIsDisplayed()
    }
}
