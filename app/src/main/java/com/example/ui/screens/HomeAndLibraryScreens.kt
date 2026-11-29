package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.MedicalSpecialty
import com.example.data.local.PdfDocumentEntity
import com.example.ui.AppDestination
import com.example.ui.SmartPdfMainState
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(
  state: SmartPdfMainState,
  isExpanded: Boolean,
  isFloatingActive: Boolean,
  onNavigate: (AppDestination) -> Unit,
  onImportPdf: (Uri) -> Unit,
  onCreateNotebook: (String, Int, MedicalSpecialty) -> Unit,
  onOpenDocument: (PdfDocumentEntity) -> Unit,
  onToggleFloatingAssistant: () -> Unit,
  onLockApp: () -> Unit,
) {
  val isAr = state.prefs.language == AppLanguage.AR
  var showCreateNotebook by remember { mutableStateOf(false) }

  val pdfPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportPdf(uri)
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
      ) {
        if (isExpanded) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              HomeHeroText(isAr = isAr, state = state, onNavigate = onNavigate, onImport = {
                pdfPicker.launch(arrayOf("application/pdf"))
              }, onNewNotebook = { showCreateNotebook = true })
            }
            Image(
              painter = painterResource(id = R.drawable.img_medical_study_hero_1795991250098),
              contentDescription = "Smart PDF AI medical study workspace",
              contentScale = ContentScale.Crop,
              modifier = Modifier.width(300.dp).height(180.dp).clip(MaterialTheme.shapes.large),
            )
          }
        } else {
          Column(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_medical_study_hero_1795991250098),
              contentDescription = "Smart PDF AI medical study workspace",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(155.dp),
            )
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HomeHeroText(isAr = isAr, state = state, onNavigate = onNavigate, onImport = {
                pdfPicker.launch(arrayOf("application/pdf"))
              }, onNewNotebook = { showCreateNotebook = true })
            }
          }
        }
      }
    }

    item {
      Text(
        text = if (isAr) "الإجراءات السريعة" else "Quick Workspace",
        style = MaterialTheme.typography.titleLarge,
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
          QuickActionTile(
            title = if (isAr) "المكتبة" else "PDF Library",
            subtitle = "${state.documents.size} ${if (isAr) "ملف" else "docs"}",
            icon = Icons.Default.FolderOpen,
            testTag = "home_tile_library",
            onClick = { onNavigate(AppDestination.LIBRARY) },
          )
        }
        item {
          QuickActionTile(
            title = if (isAr) "الدراسة الطبية" else "Medical Study",
            subtitle = "${state.clinicalNotes.size} ${if (isAr) "ملاحظة" else "notes"}",
            icon = Icons.Default.LocalHospital,
            testTag = "home_tile_medical",
            onClick = { onNavigate(AppDestination.MEDICAL_STUDY) },
          )
        }
        item {
          QuickActionTile(
            title = if (isAr) "الترجمة" else "LinguaFloat",
            subtitle = "AR ↔ EN",
            icon = Icons.Default.Translate,
            testTag = "home_tile_translate",
            onClick = { onNavigate(AppDestination.TRANSLATION) },
          )
        }
        item {
          QuickActionTile(
            title = if (isAr) "المساعد الذكي" else "AI Assistant",
            subtitle = "Gemini 3.8",
            icon = Icons.Default.AutoAwesome,
            testTag = "home_tile_ai",
            onClick = { onNavigate(AppDestination.AI_ASSISTANT) },
          )
        }
        item {
          QuickActionTile(
            title = if (isAr) "المساعد العائم" else "Floating Bubble",
            subtitle = if (isFloatingActive) "Active" else "Tap to start",
            icon = Icons.Default.BubbleChart,
            testTag = "home_tile_floating",
            onClick = onToggleFloatingAssistant,
          )
        }
        if (state.prefs.hasOwnerPin) {
          item {
            QuickActionTile(
              title = if (isAr) "قفل التطبيق" else "Lock App",
              subtitle = "Owner PIN",
              icon = Icons.Default.Lock,
              testTag = "home_tile_lock",
              onClick = onLockApp,
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isAr) "المستندات المفتوحة مؤخراً" else "Recently Opened PDFs",
          style = MaterialTheme.typography.titleLarge,
        )
        TextButton(onClick = { onNavigate(AppDestination.LIBRARY) }) {
          Text(if (isAr) "عرض الكل" else "View All")
        }
      }
    }

    if (state.documents.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.MenuBook,
              contentDescription = null,
              modifier = Modifier.size(40.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text =
                if (isAr) "لا توجد ملفات PDF بعد. استورد ملفاً أو أنشئ دفتر دراسة."
                else "No PDFs yet. Import a textbook from storage or create a Clinical Study Notebook.",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    } else {
      items(state.documents.take(5), key = { it.id }) { doc ->
        DocumentSummaryRow(doc = doc, onOpen = { onOpenDocument(doc) })
      }
    }
  }

  if (showCreateNotebook) {
    CreateStudyNotebookDialog(
      onDismiss = { showCreateNotebook = false },
      onCreate = { title, pages, spec ->
        showCreateNotebook = false
        onCreateNotebook(title, pages, spec)
      },
    )
  }
}

@Composable
private fun HomeHeroText(
  isAr: Boolean,
  state: SmartPdfMainState,
  onNavigate: (AppDestination) -> Unit,
  onImport: () -> Unit,
  onNewNotebook: () -> Unit,
) {
  Text(
    text = if (isAr) "Smart PDF AI · منصة القراءة والدراسة الطبية" else "Smart PDF AI Professional",
    style = MaterialTheme.typography.headlineSmall,
    color = MaterialTheme.colorScheme.onPrimaryContainer,
  )
  Text(
    text =
      if (isAr)
        "قارئ PDF متقدم مع قلم احترافي، ملاحظات سريرية، ترجمة فورية، ونطق بريطاني وعربي."
      else
        "High-speed PDF annotation, medical study notes, bilingual AR-EN translation, speech & calendar assistant.",
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
  )
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Button(onClick = onImport, modifier = Modifier.testTag("home_import_pdf_btn")) {
      Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(if (isAr) "استيراد PDF" else "Import PDF")
    }
    FilledTonalButton(
      onClick = onNewNotebook,
      modifier = Modifier.testTag("home_new_notebook_btn"),
    ) {
      Icon(Icons.Default.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(if (isAr) "دفتر جديد" else "Study Notebook")
    }
    state.documents.firstOrNull()?.let { recent ->
      OutlinedButton(onClick = { onNavigate(AppDestination.READER) }) {
        Text(if (isAr) "متابعة: ${recent.title.take(12)}" else "Resume")
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier.width(156.dp).testTag(testTag).clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                  MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                )
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
      }
      Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(
        subtitle,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun LibraryScreen(
  state: SmartPdfMainState,
  onImportPdf: (Uri, String?, MedicalSpecialty, Boolean) -> Unit,
  onCreateNotebook: (String, Int, MedicalSpecialty) -> Unit,
  onOpenDocument: (PdfDocumentEntity) -> Unit,
  onRenameDocument: (PdfDocumentEntity, String) -> Unit,
  onUpdateDocumentOrg: (PdfDocumentEntity, String?, MedicalSpecialty, Boolean) -> Unit,
  onToggleFavorite: (PdfDocumentEntity) -> Unit,
  onDeleteDocument: (PdfDocumentEntity) -> Unit,
  onCreateFolder: (String, MedicalSpecialty) -> Unit,
  onDeleteFolder: (String) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFolderId by remember { mutableStateOf<String?>(null) }
  var showCreateFolder by remember { mutableStateOf(false) }
  var showCreateNotebook by remember { mutableStateOf(false) }
  var renamingDoc by remember { mutableStateOf<PdfDocumentEntity?>(null) }
  var organizingDoc by remember { mutableStateOf<PdfDocumentEntity?>(null) }

  val pdfPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val folderSpec =
          state.folders.firstOrNull { it.id == selectedFolderId }?.specialty?.let {
            runCatching { MedicalSpecialty.valueOf(it) }.getOrNull()
          } ?: MedicalSpecialty.NONE
        onImportPdf(uri, selectedFolderId, folderSpec, folderSpec != MedicalSpecialty.NONE)
      }
    }

  val filteredDocs =
    remember(state.documents, searchQuery, selectedFolderId) {
      state.documents.filter { doc ->
        val matchesFolder = selectedFolderId == null || doc.folderId == selectedFolderId
        val matchesQuery =
          searchQuery.isBlank() || doc.title.contains(searchQuery, ignoreCase = true)
        matchesFolder && matchesQuery
      }
    }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search PDFs...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search library") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("library_search_input"),
      )
      Button(
        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
        modifier = Modifier.testTag("library_import_btn"),
      ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text("Import")
      }
      FilledTonalButton(onClick = { showCreateNotebook = true }) {
        Icon(Icons.Default.NoteAdd, contentDescription = null)
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      item {
        FilterChip(
          selected = selectedFolderId == null,
          onClick = { selectedFolderId = null },
          label = { Text("All (${state.documents.size})") },
        )
      }
      items(state.folders, key = { it.id }) { folder ->
        FilterChip(
          selected = selectedFolderId == folder.id,
          onClick = { selectedFolderId = if (selectedFolderId == folder.id) null else folder.id },
          leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
          trailingIcon = {
            Icon(
              Icons.Default.Delete,
              contentDescription = "Delete folder",
              modifier = Modifier.size(14.dp).clickable { onDeleteFolder(folder.id) },
            )
          },
          label = { Text(folder.name) },
        )
      }
      item {
        AssistChip(
          onClick = { showCreateFolder = true },
          leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
          label = { Text("New Folder") },
        )
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(filteredDocs, key = { it.id }) { doc ->
        var menuOpen by remember { mutableStateOf(false) }
        Card(
          modifier = Modifier.fillMaxWidth().testTag("library_doc_${doc.id}").clickable { onOpenDocument(doc) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.Description,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              val spec = runCatching { MedicalSpecialty.valueOf(doc.specialty) }.getOrDefault(MedicalSpecialty.NONE)
              val specTag = if (spec != MedicalSpecialty.NONE) " · ${spec.displayNameEn}" else ""
              Text(
                text = "Page ${doc.lastOpenedPage + 1}/${doc.pageCount} · ${formatSize(doc.fileSizeBytes)}$specTag",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onToggleFavorite(doc) }) {
              Icon(
                if (doc.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Toggle favorite",
                tint = if (doc.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Box {
              IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Document actions")
              }
              DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                  text = { Text("Rename") },
                  leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null) },
                  onClick = {
                    menuOpen = false
                    renamingDoc = doc
                  },
                )
                DropdownMenuItem(
                  text = { Text("Folder & Specialty") },
                  leadingIcon = { Icon(Icons.Default.Folder, null) },
                  onClick = {
                    menuOpen = false
                    organizingDoc = doc
                  },
                )
                DropdownMenuItem(
                  text = { Text("Delete") },
                  leadingIcon = { Icon(Icons.Default.Delete, null) },
                  onClick = {
                    menuOpen = false
                    onDeleteDocument(doc)
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCreateFolder) {
    var folderName by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf(MedicalSpecialty.NONE) }
    AlertDialog(
      onDismissRequest = { showCreateFolder = false },
      title = { Text("Create Folder") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = folderName,
            onValueChange = { folderName = it },
            label = { Text("Folder name") },
            singleLine = true,
          )
          SpecialtyDropdownRow(selected = spec, onSelect = { spec = it })
        }
      },
      confirmButton = {
        Button(onClick = {
          onCreateFolder(folderName, spec)
          showCreateFolder = false
        }) {
          Text("Create")
        }
      },
      dismissButton = { TextButton(onClick = { showCreateFolder = false }) { Text("Cancel") } },
    )
  }

  if (showCreateNotebook) {
    CreateStudyNotebookDialog(
      onDismiss = { showCreateNotebook = false },
      onCreate = { title, pages, spec ->
        showCreateNotebook = false
        onCreateNotebook(title, pages, spec)
      },
    )
  }

  renamingDoc?.let { doc ->
    var newName by remember(doc.id) { mutableStateOf(doc.title) }
    AlertDialog(
      onDismissRequest = { renamingDoc = null },
      title = { Text("Rename Document") },
      text = {
        OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
      },
      confirmButton = {
        Button(onClick = {
          onRenameDocument(doc, newName)
          renamingDoc = null
        }) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { renamingDoc = null }) { Text("Cancel") } },
    )
  }

  organizingDoc?.let { doc ->
    var folderId by remember(doc.id) { mutableStateOf(doc.folderId) }
    var spec by remember(doc.id) {
      mutableStateOf(runCatching { MedicalSpecialty.valueOf(doc.specialty) }.getOrDefault(MedicalSpecialty.NONE))
    }
    var isMed by remember(doc.id) { mutableStateOf(doc.isMedicalDocument) }
    AlertDialog(
      onDismissRequest = { organizingDoc = null },
      title = { Text("Organize Document") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Medical Study Document")
            Switch(checked = isMed, onCheckedChange = { isMed = it })
          }
          SpecialtyDropdownRow(selected = spec, onSelect = { spec = it })
          if (state.folders.isNotEmpty()) {
            Text("Folder", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              item {
                FilterChip(selected = folderId == null, onClick = { folderId = null }, label = { Text("None") })
              }
              items(state.folders) { f ->
                FilterChip(selected = folderId == f.id, onClick = { folderId = f.id }, label = { Text(f.name) })
              }
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          onUpdateDocumentOrg(doc, folderId, spec, isMed)
          organizingDoc = null
        }) {
          Text("Apply")
        }
      },
      dismissButton = { TextButton(onClick = { organizingDoc = null }) { Text("Cancel") } },
    )
  }
}

@Composable
fun DocumentSummaryRow(doc: PdfDocumentEntity, onOpen: () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          "Page ${doc.lastOpenedPage + 1}/${doc.pageCount} · ${DateFormat.getDateInstance().format(Date(doc.lastOpenedAt))}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun CreateStudyNotebookDialog(
  onDismiss: () -> Unit,
  onCreate: (String, Int, MedicalSpecialty) -> Unit,
) {
  var title by remember { mutableStateOf("ICU Clinical Notes") }
  var pages by remember { mutableIntStateOf(6) }
  var specialty by remember { mutableStateOf(MedicalSpecialty.ICU) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Clinical Study Notebook PDF") },
    text = {
      Column(modifier = Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Notebook Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Pages: $pages")
          OutlinedButton(onClick = { if (pages > 1) pages-- }) { Text("-") }
          OutlinedButton(onClick = { if (pages < 30) pages++ }) { Text("+") }
        }
        SpecialtyDropdownRow(selected = specialty, onSelect = { specialty = it })
      }
    },
    confirmButton = {
      Button(onClick = { onCreate(title, pages, specialty) }, modifier = Modifier.testTag("create_notebook_confirm_btn")) {
        Text("Create")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun SpecialtyDropdownRow(
  selected: MedicalSpecialty,
  onSelect: (MedicalSpecialty) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text("Specialty", style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(MedicalSpecialty.entries) { spec ->
        FilterChip(
          selected = selected == spec,
          onClick = { onSelect(spec) },
          label = { Text(spec.displayNameEn) },
        )
      }
    }
  }
}

private fun formatSize(bytes: Long): String {
  if (bytes < 1024) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024) return "${"%.0f".format(kb)} KB"
  return "${"%.1f".format(kb / 1024.0)} MB"
}
