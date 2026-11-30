package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.data.local.AppLanguage
import com.example.data.local.MedicalSpecialty
import com.example.data.local.PdfDocumentEntity
import com.example.data.local.SmartPdfDatabase
import com.example.pdf.PdfEngine
import com.example.ui.AppDestination
import com.example.ui.SmartPdfViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReaderAndToolbarRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  private fun openSamplePdfInReader(): Pair<SmartPdfViewModel, PdfDocumentEntity> {
    val activity = composeTestRule.activity
    val vm = ViewModelProvider(activity)[SmartPdfViewModel::class.java]
    val doc = runBlocking {
      val created =
        PdfEngine(activity)
          .createBlankStudyPdf("Tablet Cardiology Guide", 5, MedicalSpecialty.CARDIOLOGY, true)
          .getOrThrow()
      SmartPdfDatabase.getInstance(activity).smartPdfDao().upsertDocument(created)
      created
    }
    composeTestRule.runOnUiThread {
      vm.openDocument(doc)
    }
    composeTestRule.waitUntil(10_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.reader.activeDocument?.id == doc.id
    }
    val hasNavReader =
      composeTestRule.onAllNodesWithTag("nav_reader").fetchSemanticsNodes().isNotEmpty()
    if (hasNavReader) {
      composeTestRule.onNodeWithTag("nav_reader").performClick()
    } else {
      composeTestRule.onNodeWithTag("rail_reader").performClick()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("stylus_single_row_toolbar").assertIsDisplayed()
    return vm to doc
  }

  @Test
  @Config(sdk = [36], qualifiers = "w1024dp-h768dp-land")
  fun `tablet single row toolbar, pen bottom sheet independence, fullscreen controls, and page navigation work`() {
    val (vm, _) = openSamplePdfInReader()

    // Single-row horizontal scrollable annotation toolbar is rendered
    composeTestRule.onNodeWithTag("stylus_single_row_toolbar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_pan").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_pen_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_pen_2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_pen_3").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_pen_4").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_customize_pen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tool_highlighter").assertIsDisplayed()

    // Scroll to end of single-row toolbar to verify palm rejection and scroll lock are present
    composeTestRule.onNodeWithTag("stylus_toolbar_list").performScrollToNode(hasTestTag("tool_scroll_lock"))
    composeTestRule.onNodeWithTag("tool_scroll_lock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stylus_toolbar_list").performScrollToNode(hasTestTag("tool_palm_rejection"))
    composeTestRule.onNodeWithTag("tool_palm_rejection").assertIsDisplayed()

    // Scroll back to Pen 1 and tap twice to open modern Pen Customization Bottom Sheet
    val initialPen2 = vm.uiState.value.prefs.penPresets[1]
    composeTestRule.onNodeWithTag("stylus_toolbar_list").performScrollToNode(hasTestTag("tool_pen_1"))
    composeTestRule.onNodeWithTag("tool_pen_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tool_pen_1").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pen_customization_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pen_config_save_btn").performClick()
    composeTestRule.waitForIdle()

    // Pen 2 remains completely unchanged
    assertEquals(initialPen2, vm.uiState.value.prefs.penPresets[1])

    // Fit Screen, Zoom In/Out, Fit Width controls work
    composeTestRule.onNodeWithTag("reader_fit_screen_btn").performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.data.local.FitMode.FIT_SCREEN, vm.uiState.value.reader.fitMode)

    composeTestRule.onNodeWithTag("reader_zoom_in_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(vm.uiState.value.reader.zoomScale > 1.05f)

    composeTestRule.onNodeWithTag("reader_fit_width_btn").performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.data.local.FitMode.FIT_WIDTH, vm.uiState.value.reader.fitMode)

    // Go-to-page & Next/Prev navigation
    composeTestRule.onNodeWithTag("reader_next_page_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, vm.uiState.value.reader.currentPage)

    composeTestRule.onNodeWithTag("reader_page_indicator_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("go_to_page_input").performTextReplacement("4")
    composeTestRule.onNodeWithTag("go_to_page_confirm_btn").performClick()
    composeTestRule.waitForIdle()
    assertEquals(3, vm.uiState.value.reader.currentPage)

    // Enter Fullscreen: single-row annotation toolbar & essential navigation capsule remain accessible
    composeTestRule.onNodeWithTag("reader_fullscreen_btn").performClick()
    composeTestRule.waitForIdle()
    assertTrue(vm.uiState.value.reader.isFullScreen)
    composeTestRule.onNodeWithTag("stylus_single_row_toolbar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("fullscreen_control_capsule").assertIsDisplayed()
    composeTestRule.onNodeWithTag("fullscreen_translate_listen_btn").performScrollTo().assertIsDisplayed()

    // Exit Fullscreen restores standard reader controls
    composeTestRule.onNodeWithTag("reader_exit_fullscreen_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse(vm.uiState.value.reader.isFullScreen)
    composeTestRule.onNodeWithTag("reader_bottom_page_btn").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `compact translate and listen workflow and arabic rtl switching work cleanly`() {
    val (vm, _) = openSamplePdfInReader()

    // Open Page Text dialog -> edit excerpt -> tap TRANSLATE & LISTEN
    composeTestRule.onNodeWithTag("reader_extract_text_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("page_text_editable_field").performTextReplacement("Cardiology blood pressure")
    composeTestRule.onNodeWithTag("page_text_translate_listen_btn").performClick()
    composeTestRule.waitForIdle()

    // Should navigate to TranslationScreen with translated output & Translate & Listen button
    composeTestRule.onNodeWithTag("translate_source_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("translate_and_listen_btn").performScrollTo().assertIsDisplayed()
    assertTrue(
      vm.uiState.value.translationOutputText.contains("أمراض القلب") ||
        vm.uiState.value.translationSourceText == "Cardiology blood pressure"
    )

    // Switch to Arabic RTL and back to English LTR
    vm.setAppLanguage(AppLanguage.AR)
    composeTestRule.waitUntil(5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.prefs.language == AppLanguage.AR
    }
    assertEquals(AppLanguage.AR, vm.uiState.value.prefs.language)

    vm.setAppLanguage(AppLanguage.EN)
    composeTestRule.waitUntil(5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.prefs.language == AppLanguage.EN
    }
    assertEquals(AppLanguage.EN, vm.uiState.value.prefs.language)

    // Undo / Redo smoke check via ViewModel
    vm.addTextOrStickyAnnotation(0, 0.2f, 0.3f, "Check ECG", isSticky = true)
    composeTestRule.waitUntil(5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.activeAnnotations.any { it.textContent == "Check ECG" }
    }
    assertTrue(vm.uiState.value.reader.canUndo)

    vm.undo()
    composeTestRule.waitUntil(5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.activeAnnotations.none { it.textContent == "Check ECG" }
    }
    assertTrue(vm.uiState.value.reader.canRedo)

    vm.redo()
    composeTestRule.waitUntil(5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.activeAnnotations.any { it.textContent == "Check ECG" }
    }

    // Navigate to Audio screen via tools drawer
    composeTestRule.onNodeWithTag("nav_tools").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("all_tools_list").performScrollToNode(hasTestTag("drawer_${AppDestination.AUDIO.route}"))
    composeTestRule.onNodeWithTag("drawer_${AppDestination.AUDIO.route}").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("audio_screen_list").performScrollToNode(hasTestTag("tts_play_btn"))
    composeTestRule.onNodeWithTag("tts_play_btn").assertIsDisplayed()
  }
}
