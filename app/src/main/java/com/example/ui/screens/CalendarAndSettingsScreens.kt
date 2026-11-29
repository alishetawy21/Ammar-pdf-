package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.ui.SmartPdfMainState
import com.example.ui.SmartPdfViewModel

@Composable
fun CalendarScreen(
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
) {
  val context = LocalContext.current
  val calendarPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      val granted =
        result[Manifest.permission.WRITE_CALENDAR] == true &&
          result[Manifest.permission.READ_CALENDAR] == true
      viewModel.saveConfirmedCalendarEvent(directInsertWithPermission = granted) { intent ->
        context.startActivity(intent)
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
            Text("Calendar Smart Assistant (EN & AR)", style = MaterialTheme.typography.titleLarge)
          }
          Text(
            "Paste or enter any English or Arabic note (e.g., \"Cardiology Grand Rounds tomorrow at 14:30 in Hall B\" or \"اجتماع القسم غداً الساعة 5 مساءً\"). We always ask for confirmation before saving.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = state.calendarInputText,
            onValueChange = viewModel::setCalendarInput,
            label = { Text("Event description (English or Arabic)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("calendar_input_field"),
          )
          Button(
            onClick = viewModel::extractCalendarEventFromText,
            enabled = !state.isExtractingEvent,
            modifier = Modifier.fillMaxWidth().testTag("calendar_extract_btn"),
          ) {
            Text(if (state.isExtractingEvent) "Extracting event..." else "Extract Event Details")
          }
          if (state.isExtractingEvent) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          }
        }
      }
    }

    state.calendarDraft?.let { draft ->
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Confirm Event Before Saving", style = MaterialTheme.typography.titleLarge)
            if (draft.isAmbiguous) {
              Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error)
                  Text(
                    draft.clarificationPrompt.ifBlank { "Date or time may be ambiguous — please verify below." },
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
            OutlinedTextField(
              value = draft.title,
              onValueChange = { viewModel.updateCalendarDraft(draft.copy(title = it)) },
              label = { Text("Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("calendar_confirm_title"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = draft.dateIso,
                onValueChange = { viewModel.updateCalendarDraft(draft.copy(dateIso = it)) },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1.2f),
              )
              OutlinedTextField(
                value = draft.startTime,
                onValueChange = { viewModel.updateCalendarDraft(draft.copy(startTime = it)) },
                label = { Text("Start (HH:mm)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = draft.endTime,
                onValueChange = { viewModel.updateCalendarDraft(draft.copy(endTime = it)) },
                label = { Text("End (HH:mm)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            OutlinedTextField(
              value = draft.location,
              onValueChange = { viewModel.updateCalendarDraft(draft.copy(location = it)) },
              label = { Text("Location") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = draft.description,
              onValueChange = { viewModel.updateCalendarDraft(draft.copy(description = it)) },
              label = { Text("Description") },
              maxLines = 3,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = {
                  val hasPerm =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
                      PackageManager.PERMISSION_GRANTED
                  if (hasPerm) {
                    viewModel.saveConfirmedCalendarEvent(directInsertWithPermission = true) { intent ->
                      context.startActivity(intent)
                    }
                  } else {
                    // Use zero-permission Calendar Intent directly OR request permission
                    viewModel.saveConfirmedCalendarEvent(directInsertWithPermission = false) { intent ->
                      context.startActivity(intent)
                    }
                  }
                },
                modifier = Modifier.weight(1f).testTag("calendar_confirm_save_btn"),
              ) {
                Icon(Icons.Default.EventAvailable, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm & Open Calendar")
              }
              OutlinedButton(
                onClick = {
                  calendarPermLauncher.launch(
                    arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                  )
                },
              ) {
                Text("Direct Save")
              }
              TextButton(onClick = viewModel::dismissCalendarDraft) { Text("Cancel") }
            }
          }
        }
      }
    }

    if (state.extractedEvents.isNotEmpty()) {
      item { Text("Confirmed & Extracted Events", style = MaterialTheme.typography.titleMedium) }
      items(state.extractedEvents, key = { it.id }) { ev ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(ev.title, style = MaterialTheme.typography.titleMedium)
              Text(
                "${ev.dateIso} · ${ev.startTime}–${ev.endTime}${if (ev.location.isNotBlank()) " · ${ev.location}" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { viewModel.deleteSavedExtractedEvent(ev.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete event record")
            }
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
  isFloatingRunning: Boolean,
  onStartFloatingService: () -> Unit,
  onStopFloatingService: () -> Unit,
) {
  val context = LocalContext.current
  val prefs = state.prefs
  val settingsGateLocked =
    prefs.hasOwnerPin && prefs.lockSettingsWithPin && !state.settingsUnlockedForSession

  if (settingsGateLocked) {
    var pinAttempt by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showRecovery by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(Icons.Default.AdminPanelSettings, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
          Text("Owner-Protected Settings", style = MaterialTheme.typography.headlineSmall)
          Text("Enter the Owner PIN to modify security, access control, and AI privacy settings.", style = MaterialTheme.typography.bodyMedium)
          OutlinedTextField(
            value = pinAttempt,
            onValueChange = { pinAttempt = it },
            label = { Text("Owner PIN") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("settings_owner_pin_input"),
          )
          errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error) }
          Button(
            onClick = {
              viewModel.unlockOwnerSettings(pinAttempt) { ok ->
                if (!ok) errorMsg = "Incorrect Owner PIN."
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("settings_unlock_btn"),
          ) {
            Text("Unlock Owner Settings")
          }
          TextButton(onClick = { showRecovery = true }) { Text("Forgot PIN? Use Owner Recovery Code") }
        }
      }
    }

    if (showRecovery) {
      RecoveryResetDialog(
        onDismiss = { showRecovery = false },
        onRecover = { code, newPin, cb -> viewModel.recoverPinWithCode(code, newPin, cb) },
      )
    }
    return
  }

  var showPinSetupDialog by remember { mutableStateOf(false) }
  var generatedRecoveryCode by remember { mutableStateOf<String?>(null) }
  var showAddUserDialog by remember { mutableStateOf(false) }

  val notifPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onStartFloatingService()
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Theme & Language
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Appearance & Bilingual UI", style = MaterialTheme.typography.titleLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = prefs.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = prefs.language == AppLanguage.EN,
              onClick = { viewModel.setAppLanguage(AppLanguage.EN) },
              label = { Text("English (LTR)") },
            )
            FilterChip(
              selected = prefs.language == AppLanguage.AR,
              onClick = { viewModel.setAppLanguage(AppLanguage.AR) },
              label = { Text("العربية (RTL)") },
            )
          }
        }
      }
    }

    // Floating Smart Assistant
    item {
      val hasOverlayPerm = Settings.canDrawOverlays(context)
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.BubbleChart, null, tint = MaterialTheme.colorScheme.primary)
            Text("Floating Smart Assistant", style = MaterialTheme.typography.titleLarge)
          }
          Text(
            "Access bilingual translation, text-to-speech, and quick capture from a floating bubble, or select text in any app and choose \"Smart PDF AI\".",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!hasOverlayPerm) {
              Button(onClick = {
                val intent = Intent(
                  Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                  Uri.parse("package:${context.packageName}"),
                )
                context.startActivity(intent)
              }) {
                Text("Grant Overlay Permission")
              }
            } else if (isFloatingRunning) {
              OutlinedButton(onClick = onStopFloatingService) { Text("Stop Floating Bubble") }
            } else {
              Button(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                  ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                  notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onStartFloatingService()
                }
              }) {
                Text("Start Floating Bubble")
              }
            }
            OutlinedButton(onClick = {
              context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }) {
              Text("Accessibility Opt-In")
            }
          }
        }
      }
    }

    // AI Medical Document Privacy Consent
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Cloud AI Consent for Medical PDFs", style = MaterialTheme.typography.titleMedium)
            Text(
              "When off, private medical documents stay strictly offline and never leave your device.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = prefs.allowCloudAiForMedicalDocs, onCheckedChange = viewModel::setCloudAiConsent)
        }
      }
    }

    // Owner Access Control
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Security, null, tint = MaterialTheme.colorScheme.primary)
            Text("Owner-Controlled Access System", style = MaterialTheme.typography.titleLarge)
          }
          Text(
            "PINs and recovery codes are hashed with salted PBKDF2-HMAC-SHA256 (never stored in plain text). Note: Standard Android apps cannot prevent device owners from force-stopping or uninstalling without Android Enterprise Device Owner management.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { showPinSetupDialog = true },
              modifier = Modifier.testTag("settings_configure_pin_btn"),
            ) {
              Icon(Icons.Default.Key, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (prefs.hasOwnerPin) "Change Owner PIN" else "Set Owner PIN")
            }
            if (prefs.hasOwnerPin) {
              FilledTonalButton(onClick = viewModel::lockAppNow, modifier = Modifier.testTag("settings_lock_now_btn")) {
                Icon(Icons.Default.Lock, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lock App Now")
              }
            }
          }
          if (prefs.hasOwnerPin) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Require Owner PIN for Settings", style = MaterialTheme.typography.bodyLarge)
              Switch(checked = prefs.lockSettingsWithPin, onCheckedChange = viewModel::setLockSettingsWithPin)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Authorized Users (${prefs.authorizedUsers.size})", style = MaterialTheme.typography.titleMedium)
              OutlinedButton(onClick = { showAddUserDialog = true }) {
                Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Authorize User")
              }
            }
            prefs.authorizedUsers.forEach { user ->
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("${user.displayName} (${if (user.canAnnotate) "Annotate" else "Read-Only"})")
                  IconButton(onClick = { viewModel.removeAuthorizedUser(user.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Revoke user")
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showPinSetupDialog) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
      onDismissRequest = { showPinSetupDialog = false },
      title = { Text(if (prefs.hasOwnerPin) "Change Owner PIN" else "Create Owner PIN") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = pin1,
            onValueChange = { pin1 = it },
            label = { Text("New PIN (4+ digits)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.testTag("pin_setup_input1"),
          )
          OutlinedTextField(
            value = pin2,
            onValueChange = { pin2 = it },
            label = { Text("Confirm PIN") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.testTag("pin_setup_input2"),
          )
          err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (pin1.length < 4) err = "PIN must be at least 4 characters."
            else if (pin1 != pin2) err = "PINs do not match."
            else {
              viewModel.setupOrChangeOwnerPin(pin1) { code ->
                generatedRecoveryCode = code
              }
              showPinSetupDialog = false
            }
          },
          modifier = Modifier.testTag("pin_setup_confirm_btn"),
        ) {
          Text("Save PIN")
        }
      },
      dismissButton = { TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") } },
    )
  }

  generatedRecoveryCode?.let { code ->
    AlertDialog(
      onDismissRequest = { generatedRecoveryCode = null },
      title = { Text("Save Your Owner Recovery Code") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Write this code down securely. Only the hashed form is stored on this device:")
          Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
            Text(
              code,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      },
      confirmButton = {
        Button(onClick = { generatedRecoveryCode = null }) {
          Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("I Saved It")
        }
      },
    )
  }

  if (showAddUserDialog) {
    var name by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var canAnnotate by remember { mutableStateOf(true) }
    AlertDialog(
      onDismissRequest = { showAddUserDialog = false },
      title = { Text("Authorize Additional User") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
          OutlinedTextField(
            value = pass,
            onValueChange = { pass = it },
            label = { Text("User Passcode (4+ chars)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
          )
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Allow PDF Annotations")
            Switch(checked = canAnnotate, onCheckedChange = { canAnnotate = it })
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.addAuthorizedUser(name, pass, canAnnotate)
          showAddUserDialog = false
        }) {
          Text("Authorize")
        }
      },
      dismissButton = { TextButton(onClick = { showAddUserDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun AppPinLockScreen(
  viewModel: SmartPdfViewModel,
) {
  var pin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var showRecovery by remember { mutableStateOf(false) }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Default.Lock, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
          Text("Smart PDF AI Locked", style = MaterialTheme.typography.headlineSmall)
          Text("Enter Owner PIN or Authorized User Passcode", style = MaterialTheme.typography.bodyMedium)
          OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            label = { Text("PIN / Passcode") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("app_lock_pin_input"),
          )
          errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
          Button(
            onClick = {
              viewModel.unlockWithPasscode(pin) { ok, _ ->
                if (!ok) errorText = "Invalid PIN or passcode."
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("app_lock_unlock_btn"),
          ) {
            Text("Unlock")
          }
          TextButton(onClick = { showRecovery = true }) { Text("Owner PIN Recovery") }
        }
      }
    }
  }

  if (showRecovery) {
    RecoveryResetDialog(
      onDismiss = { showRecovery = false },
      onRecover = { code, newPin, cb -> viewModel.recoverPinWithCode(code, newPin, cb) },
    )
  }
}

@Composable
private fun RecoveryResetDialog(
  onDismiss: () -> Unit,
  onRecover: (String, String, (Boolean) -> Unit) -> Unit,
) {
  var code by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var err by remember { mutableStateOf<String?>(null) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Owner PIN Recovery") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Recovery Code (XXXX-XXXX-XXXX)") }, singleLine = true)
        OutlinedTextField(
          value = newPin,
          onValueChange = { newPin = it },
          label = { Text("New Owner PIN (4+ chars)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
        )
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      Button(onClick = {
        onRecover(code, newPin) { ok ->
          if (ok) onDismiss() else err = "Invalid recovery code."
        }
      }) {
        Text("Reset PIN")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
