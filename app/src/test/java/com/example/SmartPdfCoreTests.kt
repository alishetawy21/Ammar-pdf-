package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SmartAiRepository
import com.example.calendar.CalendarIntegrationHelper
import com.example.core.PinSecurityManager
import com.example.data.local.AnnotationType
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.MedicalSpecialty
import com.example.data.local.NormalizedPoint
import com.example.data.local.PageAnnotationEntity
import com.example.data.local.PenStyle
import com.example.data.local.SmartPdfDatabase
import com.example.pdf.PdfAnnotationCodec
import com.example.pdf.PdfEngine
import com.example.pdf.PdfExporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartPdfCoreTests {

  private lateinit var context: Context
  private lateinit var db: SmartPdfDatabase

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, SmartPdfDatabase::class.java).allowMainThreadQueries().build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  // --- Access Control Tests ---
  @Test
  fun `owner pin hashing never stores plaintext and validates correct vs incorrect pins`() {
    val pin = "4829"
    val hashed = PinSecurityManager.hashSecret(pin)
    assertNotEquals(pin, hashed.hashBase64)
    assertFalse(hashed.hashBase64.contains(pin))
    assertTrue(PinSecurityManager.verifySecret(pin, hashed.hashBase64, hashed.saltBase64))
    assertFalse(PinSecurityManager.verifySecret("9999", hashed.hashBase64, hashed.saltBase64))
  }

  @Test
  fun `owner pin change, lock, recovery, and authorized user flow`() = runTest {
    val prefs = AppPreferencesRepository(context)
    val recovery = prefs.setOwnerPin("1234", regenerateRecoveryCode = true)
    assertNotNull(recovery)
    assertTrue(prefs.verifyOwnerPin("1234"))
    assertFalse(prefs.verifyOwnerPin("0000"))

    // Add authorized user
    prefs.addAuthorizedUser("Dr. Layla", "5678", canAnnotate = true)
    val (authOk, authName) = prefs.verifyAnyAuthorizedPasscode("5678")
    assertTrue(authOk)
    assertEquals("Dr. Layla", authName)

    // Recovery resets PIN when owner forgets it
    val recovered = prefs.recoverAndResetOwnerPin(recovery!!, "7788")
    assertTrue(recovered)
    assertTrue(prefs.verifyOwnerPin("7788"))
    assertFalse(prefs.verifyOwnerPin("1234"))
  }

  // --- Independent Pen Presets Tests ---
  @Test
  fun `changing one pen preset never modifies other pen slots`() = runTest {
    val prefs = AppPreferencesRepository(context)
    val initial = prefs.preferencesFlow.first().penPresets
    assertEquals(4, initial.size)

    val modifiedPen1 =
      initial[0].copy(
        colorArgb = 0xFF7C3AED,
        thicknessDp = 9.5f,
        opacity = 0.7f,
        penStyle = PenStyle.CALLIGRAPHY,
      )
    prefs.updatePenPreset(0, modifiedPen1)

    val updated = prefs.preferencesFlow.first().penPresets
    assertEquals(0xFF7C3AED, updated[0].colorArgb)
    assertEquals(9.5f, updated[0].thicknessDp, 0.01f)
    assertEquals(initial[1], updated[1])
    assertEquals(initial[2], updated[2])
    assertEquals(initial[3], updated[3])
  }

  // --- PDF & Annotation Persistence & Export Tests ---
  @Test
  fun `create study pdf, persist annotations, and export annotated pdf without modifying original`() = runTest {
    val engine = PdfEngine(context)
    val exporter = PdfExporter(context, engine)
    val dao = db.smartPdfDao()

    val created = engine.createBlankStudyPdf("Cardiology Rounds", 3, MedicalSpecialty.CARDIOLOGY, true)
    assertTrue(created.isSuccess)
    val doc = created.getOrThrow()
    dao.upsertDocument(doc)

    val stroke =
      PageAnnotationEntity(
        documentId = doc.id,
        pageIndex = 0,
        type = AnnotationType.INK.name,
        penSlotIndex = 0,
        colorArgb = 0xFF0F2942,
        strokeWidth = 3.5f,
        opacity = 1.0f,
        pointsJson =
          PdfAnnotationCodec.encodePoints(
            listOf(NormalizedPoint(0.1f, 0.2f), NormalizedPoint(0.4f, 0.35f))
          ),
      )
    val sticky =
      PageAnnotationEntity(
        documentId = doc.id,
        pageIndex = 0,
        type = AnnotationType.STICKY_NOTE.name,
        colorArgb = 0xFFF59E0B,
        strokeWidth = 2f,
        opacity = 1f,
        textContent = "Check troponin trend",
        xNorm = 0.2f,
        yNorm = 0.5f,
      )
    dao.upsertAnnotations(listOf(stroke, sticky))

    val reloaded = dao.getAllAnnotationsForDocument(doc.id)
    assertEquals(2, reloaded.size)

    val originalBytes = java.io.File(doc.filePath).readBytes()
    val exportRes = exporter.exportAnnotatedPdfToLocalFile(doc.filePath, doc.title, reloaded)
    assertTrue(exportRes.isSuccess)
    val exportedFile = exportRes.getOrThrow()
    assertTrue(exportedFile.exists() && exportedFile.length() > 0L)
    assertTrue(java.io.File(doc.filePath).readBytes().contentEquals(originalBytes))
  }

  // --- Offline Bilingual Translation & Calendar Extraction Tests ---
  @Test
  fun `offline bilingual translation translates medical terms ar and en`() = runTest {
    val ai = SmartAiRepository()
    val enToAr = ai.translateText("Cardiology and blood pressure", "English", "Arabic", allowCloudAi = false)
    assertFalse(enToAr.usedCloudAi)
    assertTrue(enToAr.translatedText.contains("أمراض القلب"))
    assertTrue(enToAr.translatedText.contains("ضغط الدم"))

    val arToEn = ai.translateText("وحدة العناية المركزة", "Arabic", "English", allowCloudAi = false)
    assertTrue(arToEn.translatedText.contains("intensive care unit", ignoreCase = true))
  }

  @Test
  fun `calendar extraction detects exact dates, arabic events, and ambiguous dates`() {
    val ai = SmartAiRepository()

    val clearEn = ai.offlineExtractCalendar("Cardiology Seminar on 2026-12-01 at 14:30 in Hall B")
    assertFalse(clearEn.isAmbiguous)
    assertEquals("2026-12-01", clearEn.dateIso)
    assertEquals("14:30", clearEn.startTime)

    val clearAr = ai.offlineExtractCalendar("اجتماع وحدة العناية المركزة غداً 5 مساءً")
    assertFalse(clearAr.isAmbiguous)
    assertEquals("17:00", clearAr.startTime)

    val ambiguous = ai.offlineExtractCalendar("Review ECG notes sometime soon")
    assertTrue(ambiguous.isAmbiguous)
    assertTrue(ambiguous.clarificationPrompt.isNotBlank())

    val intent = CalendarIntegrationHelper.buildInsertIntent(clearEn)
    assertEquals(android.content.Intent.ACTION_INSERT, intent.action)
  }

  @Test
  fun `viewmodel reader fit mode, zoom, fullscreen, undo redo, and translate-and-listen work cleanly`() =
    kotlinx.coroutines.runBlocking {
      val app = ApplicationProvider.getApplicationContext<android.app.Application>()
      val vm = com.example.ui.SmartPdfViewModel(app)
      val appDao = SmartPdfDatabase.getInstance(app).smartPdfDao()
      val engine = PdfEngine(context)
      val doc = engine.createBlankStudyPdf("Neurology Notes", 4, MedicalSpecialty.NEUROLOGY, true).getOrThrow()

      val collector =
        launch(kotlinx.coroutines.Dispatchers.Unconfined) {
          vm.uiState.collect {}
        }

      suspend fun awaitCondition(
        timeoutMs: Long = 10_000L,
        predicate: (com.example.ui.SmartPdfMainState) -> Boolean,
      ): com.example.ui.SmartPdfMainState {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
          org.robolectric.shadows.ShadowLooper.idleMainLooper()
          val current = vm.uiState.value
          if (predicate(current)) return current
          kotlinx.coroutines.delay(25L)
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        return vm.uiState.value
      }

      appDao.upsertDocument(doc)
      vm.openDocument(doc)
      val opened = awaitCondition { it.reader.activeDocument?.id == doc.id }
      assertEquals(doc.id, opened.reader.activeDocument?.id)

      // Fit mode & Zoom
      vm.setFitMode(com.example.data.local.FitMode.FIT_SCREEN)
      val fitScreenState = awaitCondition { it.reader.fitMode == com.example.data.local.FitMode.FIT_SCREEN }
      assertEquals(com.example.data.local.FitMode.FIT_SCREEN, fitScreenState.reader.fitMode)

      vm.setZoomScale(1.6f)
      val zoomedState = awaitCondition { kotlin.math.abs(it.reader.zoomScale - 1.6f) < 0.01f }
      assertEquals(1.6f, zoomedState.reader.zoomScale, 0.01f)
      assertEquals(com.example.data.local.FitMode.CUSTOM, zoomedState.reader.fitMode)

      // Fullscreen toggle
      assertFalse(zoomedState.reader.isFullScreen)
      vm.toggleFullScreen()
      assertTrue(awaitCondition { it.reader.isFullScreen }.reader.isFullScreen)
      vm.toggleFullScreen()
      assertFalse(awaitCondition { !it.reader.isFullScreen }.reader.isFullScreen)

      // Undo & Redo
      vm.addTextOrStickyAnnotation(0, 0.25f, 0.35f, "Verify cranial nerves", isSticky = true)
      val afterAdd = awaitCondition { it.activeAnnotations.any { a -> a.textContent == "Verify cranial nerves" } }
      assertTrue(afterAdd.reader.canUndo)
      vm.undo()
      val afterUndo = awaitCondition { it.activeAnnotations.none { a -> a.textContent == "Verify cranial nerves" } }
      assertTrue(afterUndo.reader.canRedo)
      vm.redo()
      val afterRedo = awaitCondition { it.activeAnnotations.any { a -> a.textContent == "Verify cranial nerves" } }
      assertTrue(afterRedo.activeAnnotations.any { it.textContent == "Verify cranial nerves" })

      // Translate & Listen auto-detects English -> Arabic and Arabic -> English
      vm.prepareTranslateAndListen("Cardiology blood pressure", autoTranslate = false)
      val enState = awaitCondition { it.translationSourceText == "Cardiology blood pressure" }
      assertEquals("English", enState.translationSourceLang)
      assertEquals("Arabic", enState.translationTargetLang)

      vm.prepareTranslateAndListen("وحدة العناية المركزة", autoTranslate = false)
      val arState = awaitCondition { it.translationSourceText == "وحدة العناية المركزة" }
      assertEquals("Arabic", arState.translationSourceLang)
      assertEquals("English", arState.translationTargetLang)

      // Docked AI panel offline explanation generation
      vm.explainCurrentPageInPanel()
      val explained = awaitCondition { it.reader.aiPanelExplanation.isNotBlank() }
      assertTrue(explained.reader.aiPanelExplanation.isNotBlank())

      collector.cancel()
    }
}
