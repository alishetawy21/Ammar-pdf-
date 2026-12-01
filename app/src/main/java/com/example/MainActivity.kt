package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.floating.FloatingAssistantService
import com.example.floating.FloatingTextBus
import com.example.ui.AppDestination
import com.example.ui.SmartPdfViewModel
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AppPinLockScreen
import com.example.ui.screens.AudioPronunciationScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MedicalStudyScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TranslationScreen
import com.example.ui.theme.SmartPdfTheme

class MainActivity : ComponentActivity() {

  private var pendingPdfUri by mutableStateOf<Uri?>(null)

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Mandatory Step 1: Configure Firebase App Check with launch intent before UI/ViewModels
    configureAppCheck(this, intent)
    extractIncomingPdfUri(intent)

    enableEdgeToEdge()
    setContent {
      val windowSizeClass = calculateWindowSizeClass(this)
      val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
      val viewModel: SmartPdfViewModel = viewModel()

      LaunchedEffect(pendingPdfUri) {
        val uri = pendingPdfUri ?: return@LaunchedEffect
        pendingPdfUri = null
        viewModel.importPdf(uri)
      }

      SmartPdfRootApp(
        viewModel = viewModel,
        isExpanded = isExpanded,
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractIncomingPdfUri(intent)
  }

  private fun extractIncomingPdfUri(intent: Intent?) {
    if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
      pendingPdfUri = intent.data
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPdfRootApp(
  viewModel: SmartPdfViewModel,
  isExpanded: Boolean,
) {
  val context = LocalContext.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
  val pendingRoute by FloatingTextBus.pendingActionRoute.collectAsStateWithLifecycle()
  val isFloatingActive by FloatingTextBus.isServiceRunning.collectAsStateWithLifecycle()

  var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
  var showAllToolsSheet by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(pendingRoute) {
    val route = pendingRoute ?: return@LaunchedEffect
    val matched = AppDestination.entries.firstOrNull { it.route == route }
    if (matched != null) {
      currentDestination = matched
    }
    FloatingTextBus.consumePendingRoute()
  }

  LaunchedEffect(state.statusBanner) {
    val msg = state.statusBanner ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.dismissBanner()
  }

  val darkTheme =
    when (state.prefs.themeMode) {
      AppThemeMode.SYSTEM -> isSystemInDarkTheme()
      AppThemeMode.LIGHT -> false
      AppThemeMode.DARK -> true
    }

  val layoutDirection =
    if (state.prefs.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

  val toggleFloatingService = {
    if (isFloatingActive) {
      context.stopService(Intent(context, FloatingAssistantService::class.java))
    } else if (Settings.canDrawOverlays(context)) {
      val svcIntent = Intent(context, FloatingAssistantService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(svcIntent)
      } else {
        context.startService(svcIntent)
      }
    } else {
      context.startActivity(
        Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          Uri.parse("package:${context.packageName}"),
        )
      )
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    SmartPdfTheme(darkTheme = darkTheme) {
      if (state.prefs.isAppLocked) {
        AppPinLockScreen(viewModel = viewModel)
      } else {
        val isReaderFullscreen =
          currentDestination == AppDestination.READER && state.reader.isFullScreen

        val view = LocalView.current
        LaunchedEffect(isReaderFullscreen, view) {
          val activity = context.findActivity() ?: return@LaunchedEffect
          val window = activity.window ?: return@LaunchedEffect
          val controller = WindowCompat.getInsetsController(window, view)
          if (isReaderFullscreen) {
            controller.systemBarsBehavior =
              WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
          } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
          }
        }
        DisposableEffect(view) {
          onDispose {
            val activity = context.findActivity() ?: return@onDispose
            val window = activity.window ?: return@onDispose
            WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
          }
        }

        BackHandler(enabled = currentDestination != AppDestination.HOME) {
          if (isReaderFullscreen) {
            viewModel.toggleFullScreen()
          } else {
            currentDestination = AppDestination.HOME
          }
        }

        val isArabic = state.prefs.language == AppLanguage.AR

        Scaffold(
          contentWindowInsets = if (isReaderFullscreen) WindowInsets(0) else WindowInsets.safeDrawing,
          snackbarHost = {
            SnackbarHost(
              hostState = snackbarHostState,
              modifier = Modifier.padding(bottom = if (isReaderFullscreen) 78.dp else 0.dp),
            )
          },
          topBar = {
            if (!isReaderFullscreen && currentDestination != AppDestination.READER) {
              TopAppBar(
                title = {
                  Text(
                    if (isArabic) currentDestination.labelAr else currentDestination.labelEn,
                    style = MaterialTheme.typography.titleLarge,
                  )
                },
                actions = {
                  if (!isExpanded) {
                    IconButton(
                      onClick = { showAllToolsSheet = true },
                      modifier = Modifier.testTag("topbar_all_tools_btn"),
                    ) {
                      Icon(Icons.Default.Menu, contentDescription = "All modules")
                    }
                  }
                },
              )
            }
          },
          bottomBar = {
            if (!isExpanded && !isReaderFullscreen) {
              NavigationBar {
                val primaryTabs =
                  listOf(
                    AppDestination.HOME,
                    AppDestination.LIBRARY,
                    AppDestination.READER,
                    AppDestination.MEDICAL_STUDY,
                  )
                primaryTabs.forEach { dest ->
                  NavigationBarItem(
                    selected = currentDestination == dest,
                    onClick = { currentDestination = dest },
                    icon = { Icon(iconFor(dest), contentDescription = dest.labelEn) },
                    label = {
                      Text(
                        if (isArabic) dest.labelAr else dest.labelEn,
                        maxLines = 1,
                      )
                    },
                    modifier = Modifier.testTag("nav_${dest.route}"),
                  )
                }
                NavigationBarItem(
                  selected =
                    currentDestination !in
                      listOf(
                        AppDestination.HOME,
                        AppDestination.LIBRARY,
                        AppDestination.READER,
                        AppDestination.MEDICAL_STUDY,
                      ),
                  onClick = { showAllToolsSheet = true },
                  icon = { Icon(Icons.Default.Apps, contentDescription = "Tools & Settings") },
                  label = { Text(if (isArabic) "المزيد" else "Tools") },
                  modifier = Modifier.testTag("nav_tools"),
                )
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (isExpanded && !isReaderFullscreen && currentDestination != AppDestination.READER) {
              NavigationRail(modifier = Modifier.fillMaxHeight()) {
                Spacer(Modifier.height(6.dp))
                AppDestination.entries.forEach { dest ->
                  NavigationRailItem(
                    selected = currentDestination == dest,
                    onClick = { currentDestination = dest },
                    icon = { Icon(iconFor(dest), contentDescription = dest.labelEn) },
                    label = { Text(if (isArabic) dest.labelAr else dest.labelEn, maxLines = 1) },
                    modifier = Modifier.testTag("rail_${dest.route}"),
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
              when (currentDestination) {
                AppDestination.HOME ->
                  HomeScreen(
                    state = state,
                    isExpanded = isExpanded,
                    isFloatingActive = isFloatingActive,
                    onNavigate = { currentDestination = it },
                    onImportPdf = { uri ->
                      viewModel.importPdf(uri) { currentDestination = AppDestination.READER }
                    },
                    onCreateNotebook = { title, pages, spec ->
                      viewModel.createBlankStudyNotebook(title, pages, spec) {
                        currentDestination = AppDestination.READER
                      }
                    },
                    onOpenDocument = { doc ->
                      viewModel.openDocument(doc)
                      currentDestination = AppDestination.READER
                    },
                    onToggleFloatingAssistant = { toggleFloatingService() },
                    onLockApp = viewModel::lockAppNow,
                  )

                AppDestination.LIBRARY ->
                  LibraryScreen(
                    state = state,
                    onImportPdf = { uri, folderId, spec, isMed ->
                      viewModel.importPdf(uri, folderId, spec, isMed) {
                        currentDestination = AppDestination.READER
                      }
                    },
                    onCreateNotebook = { title, pages, spec ->
                      viewModel.createBlankStudyNotebook(title, pages, spec) {
                        currentDestination = AppDestination.READER
                      }
                    },
                    onOpenDocument = { doc ->
                      viewModel.openDocument(doc)
                      currentDestination = AppDestination.READER
                    },
                    onRenameDocument = viewModel::renameDocument,
                    onUpdateDocumentOrg = viewModel::updateDocumentOrganization,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onDeleteDocument = viewModel::deleteDocument,
                    onCreateFolder = viewModel::createFolder,
                    onDeleteFolder = viewModel::deleteFolder,
                  )

                AppDestination.READER ->
                  ReaderScreen(
                    state = state,
                    ttsState = ttsState,
                    viewModel = viewModel,
                    onNavigate = { currentDestination = it },
                    onBack = { currentDestination = AppDestination.LIBRARY },
                  )

                AppDestination.MEDICAL_STUDY ->
                  MedicalStudyScreen(
                    state = state,
                    isExpanded = isExpanded,
                    viewModel = viewModel,
                    onOpenDocumentPage = { doc, page ->
                      viewModel.openDocument(doc)
                      viewModel.setCurrentPage(page)
                      currentDestination = AppDestination.READER
                    },
                  )

                AppDestination.AI_ASSISTANT ->
                  AiAssistantScreen(state = state, viewModel = viewModel)

                AppDestination.TRANSLATION ->
                  TranslationScreen(
                    state = state,
                    viewModel = viewModel,
                    onNavigate = { currentDestination = it },
                  )

                AppDestination.AUDIO ->
                  AudioPronunciationScreen(
                    state = state,
                    ttsState = ttsState,
                    viewModel = viewModel,
                  )

                AppDestination.CALENDAR ->
                  CalendarScreen(state = state, viewModel = viewModel)

                AppDestination.SETTINGS ->
                  SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    isFloatingRunning = isFloatingActive,
                    onStartFloatingService = { toggleFloatingService() },
                    onStopFloatingService = {
                      context.stopService(Intent(context, FloatingAssistantService::class.java))
                    },
                  )
              }
            }
          }
        }

        if (showAllToolsSheet) {
          ModalBottomSheet(onDismissRequest = { showAllToolsSheet = false }) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                if (isArabic) "جميع وحدات Smart PDF AI" else "Smart PDF AI Modules",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp),
              )
              LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("all_tools_list"),
              ) {
                items(AppDestination.entries) { dest ->
                  NavigationDrawerItem(
                    label = { Text(if (isArabic) dest.labelAr else dest.labelEn) },
                    selected = currentDestination == dest,
                    icon = { Icon(iconFor(dest), contentDescription = dest.labelEn) },
                    onClick = {
                      currentDestination = dest
                      showAllToolsSheet = false
                    },
                    modifier = Modifier.testTag("drawer_${dest.route}"),
                  )
                }
              }
              Spacer(Modifier.height(16.dp))
            }
          }
        }
      }
    }
  }
}

private fun iconFor(dest: AppDestination): ImageVector =
  when (dest) {
    AppDestination.HOME -> Icons.Default.Home
    AppDestination.LIBRARY -> Icons.Default.FolderOpen
    AppDestination.READER -> Icons.AutoMirrored.Filled.MenuBook
    AppDestination.MEDICAL_STUDY -> Icons.Default.LocalHospital
    AppDestination.AI_ASSISTANT -> Icons.Default.AutoAwesome
    AppDestination.TRANSLATION -> Icons.Default.Translate
    AppDestination.AUDIO -> Icons.Default.RecordVoiceOver
    AppDestination.CALENDAR -> Icons.Default.CalendarMonth
    AppDestination.SETTINGS -> Icons.Default.Settings
  }

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
