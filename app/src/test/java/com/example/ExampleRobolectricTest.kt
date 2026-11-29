package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read app_name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Smart PDF AI", appName)
  }

  @Test
  fun `home screen renders and navigates across library, medical study, and tools`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_import_pdf_btn").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_new_notebook_btn").assertIsDisplayed()

    // Navigate via bottom navigation bar to Library
    composeTestRule.onNodeWithTag("nav_library").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("library_search_input").assertIsDisplayed()

    // Navigate to Medical Study Mode
    composeTestRule.onNodeWithTag("nav_medical").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("medical_new_note_btn").assertIsDisplayed()

    // Open Tools sheet and navigate to Translation
    composeTestRule.onNodeWithTag("nav_tools").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("drawer_translation").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("translate_source_input").assertIsDisplayed()
  }
}
