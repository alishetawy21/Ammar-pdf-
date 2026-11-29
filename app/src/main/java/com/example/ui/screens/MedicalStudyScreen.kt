package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.local.ClinicalNoteEntity
import com.example.data.local.MedicalSpecialty
import com.example.data.local.NoteOriginType
import com.example.data.local.PdfDocumentEntity
import com.example.ui.SmartPdfMainState
import com.example.ui.SmartPdfViewModel

@Composable
fun MedicalStudyScreen(
  state: SmartPdfMainState,
  isExpanded: Boolean,
  viewModel: SmartPdfViewModel,
  onOpenDocumentPage: (PdfDocumentEntity, Int) -> Unit,
) {
  val context = LocalContext.current
  var selectedSpecialty by remember { mutableStateOf<MedicalSpecialty?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var editingNote by remember { mutableStateOf<ClinicalNoteEntity?>(null) }
  var showNewNoteDialog by remember { mutableStateOf(false) }

  val filteredNotes =
    remember(state.clinicalNotes, selectedSpecialty, searchQuery) {
      state.clinicalNotes.filter { note ->
        val matchesSpec =
          selectedSpecialty == null || note.specialty == selectedSpecialty!!.name
        val matchesSearch =
          searchQuery.isBlank() ||
            note.title.contains(searchQuery, ignoreCase = true) ||
            note.content.contains(searchQuery, ignoreCase = true) ||
            note.tags.contains(searchQuery, ignoreCase = true) ||
            note.sourceExcerpt.contains(searchQuery, ignoreCase = true)
        matchesSpec && matchesSearch
      }
    }

  val filteredMedDocs =
    remember(state.medicalDocuments, selectedSpecialty) {
      state.medicalDocuments.filter { doc ->
        selectedSpecialty == null || doc.specialty == selectedSpecialty!!.name
      }
    }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Clinical safety & source separation banner
    Surface(
      color = MaterialTheme.colorScheme.tertiaryContainer,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
        Text(
          text =
            "Medical Study Mode separates Personal Study Notes, Extracted PDF Sources, and Unverified AI Explanations. Never treat AI summaries as verified clinical guidance.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search clinical notes, tags, excerpts...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("medical_search_input"),
      )
      Button(
        onClick = { showNewNoteDialog = true },
        modifier = Modifier.testTag("medical_new_note_btn"),
      ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text("Note")
      }
      OutlinedButton(
        onClick = {
          viewModel.exportAllClinicalNotes { file ->
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/markdown"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
              }
            context.startActivity(Intent.createChooser(intent, "Export Clinical Study Notes"))
          }
        },
        modifier = Modifier.testTag("medical_export_notes_btn"),
      ) {
        Icon(Icons.Default.IosShare, contentDescription = "Export Notes")
      }
    }

    // Specialty filter chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      item {
        FilterChip(
          selected = selectedSpecialty == null,
          onClick = { selectedSpecialty = null },
          label = { Text("All Specialties") },
        )
      }
      items(MedicalSpecialty.entries.filter { it != MedicalSpecialty.NONE }) { spec ->
        FilterChip(
          selected = selectedSpecialty == spec,
          onClick = { selectedSpecialty = if (selectedSpecialty == spec) null else spec },
          label = { Text(spec.displayNameEn) },
        )
      }
    }

    if (isExpanded) {
      Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(0.9f).fillMaxSize()) {
          MedicalDocsAndBookmarksList(
            docs = filteredMedDocs,
            state = state,
            onOpenDoc = onOpenDocumentPage,
          )
        }
        Column(modifier = Modifier.weight(1.3f).fillMaxSize()) {
          ClinicalNotesList(
            notes = filteredNotes,
            onEdit = { editingNote = it },
            onDelete = viewModel::deleteClinicalNote,
          )
        }
      }
    } else {
      LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (filteredMedDocs.isNotEmpty()) {
          item {
            Text("Medical Library (${filteredMedDocs.size})", style = MaterialTheme.typography.titleMedium)
          }
          items(filteredMedDocs.take(4), key = { it.id }) { doc ->
            DocumentSummaryRow(doc = doc, onOpen = { onOpenDocumentPage(doc, doc.lastOpenedPage) })
          }
        }
        if (state.allBookmarks.isNotEmpty()) {
          item { Text("Important Bookmarks", style = MaterialTheme.typography.titleMedium) }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(state.allBookmarks, key = { it.id }) { bm ->
                val doc = state.documents.firstOrNull { it.id == bm.documentId }
                AssistChip(
                  onClick = { if (doc != null) onOpenDocumentPage(doc, bm.pageIndex) },
                  leadingIcon = { Icon(Icons.Default.Bookmark, null, modifier = Modifier.size(16.dp)) },
                  label = { Text(bm.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
              }
            }
          }
        }
        item {
          Text("Clinical & Study Notes (${filteredNotes.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(filteredNotes, key = { it.id }) { note ->
          ClinicalNoteCard(
            note = note,
            onEdit = { editingNote = note },
            onDelete = { viewModel.deleteClinicalNote(note.id) },
          )
        }
      }
    }
  }

  if (showNewNoteDialog) {
    ClinicalNoteEditorDialog(
      initial = null,
      defaultSpecialty = selectedSpecialty ?: MedicalSpecialty.INTERNAL_MEDICINE,
      onDismiss = { showNewNoteDialog = false },
      onSave = { title, content, excerpt, origin, spec, tags ->
        viewModel.saveClinicalNote(null, title, content, excerpt, origin, spec, tags)
        showNewNoteDialog = false
      },
    )
  }

  editingNote?.let { note ->
    ClinicalNoteEditorDialog(
      initial = note,
      defaultSpecialty =
        runCatching { MedicalSpecialty.valueOf(note.specialty) }
          .getOrDefault(MedicalSpecialty.INTERNAL_MEDICINE),
      onDismiss = { editingNote = null },
      onSave = { title, content, excerpt, origin, spec, tags ->
        viewModel.saveClinicalNote(
          id = note.id,
          title = title,
          content = content,
          sourceExcerpt = excerpt,
          originType = origin,
          specialty = spec,
          tags = tags,
          documentId = note.documentId,
          pageIndex = note.pageIndex,
        )
        editingNote = null
      },
    )
  }
}

@Composable
private fun MedicalDocsAndBookmarksList(
  docs: List<PdfDocumentEntity>,
  state: SmartPdfMainState,
  onOpenDoc: (PdfDocumentEntity, Int) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(bottom = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { Text("Medical PDFs (${docs.size})", style = MaterialTheme.typography.titleMedium) }
    items(docs, key = { it.id }) { doc ->
      DocumentSummaryRow(doc = doc, onOpen = { onOpenDoc(doc, doc.lastOpenedPage) })
    }
    item { Spacer(Modifier.height(6.dp)) }
    item { Text("Study Bookmarks (${state.allBookmarks.size})", style = MaterialTheme.typography.titleMedium) }
    items(state.allBookmarks, key = { it.id }) { bm ->
      val doc = state.documents.firstOrNull { it.id == bm.documentId }
      Card(
        modifier = Modifier.fillMaxWidth().clickable { if (doc != null) onOpenDoc(doc, bm.pageIndex) }
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Bookmark, null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text(bm.label, style = MaterialTheme.typography.bodyMedium)
        }
      }
    }
  }
}

@Composable
private fun ClinicalNotesList(
  notes: List<ClinicalNoteEntity>,
  onEdit: (ClinicalNoteEntity) -> Unit,
  onDelete: (String) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(bottom = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { Text("Clinical Notes (${notes.size})", style = MaterialTheme.typography.titleMedium) }
    items(notes, key = { it.id }) { note ->
      ClinicalNoteCard(note = note, onEdit = { onEdit(note) }, onDelete = { onDelete(note.id) })
    }
  }
}

@Composable
private fun ClinicalNoteCard(
  note: ClinicalNoteEntity,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val origin =
    runCatching { NoteOriginType.valueOf(note.originType) }.getOrDefault(NoteOriginType.USER_NOTE)
  val spec =
    runCatching { MedicalSpecialty.valueOf(note.specialty) }
      .getOrDefault(MedicalSpecialty.INTERNAL_MEDICINE)

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Text(
            "${spec.displayNameEn} · ${origin.labelEn}",
            style = MaterialTheme.typography.labelMedium,
            color =
              if (origin == NoteOriginType.AI_EXPLANATION) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit note") }
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete note") }
      }
      if (origin == NoteOriginType.AI_EXPLANATION) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
          Text(
            "AI-generated explanation — verify independently.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
      if (note.sourceExcerpt.isNotBlank()) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
          Text(
            text = "Source: ${note.sourceExcerpt}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(8.dp),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Text(note.content, style = MaterialTheme.typography.bodyLarge)
      if (note.tags.isNotBlank()) {
        Text("Tags: ${note.tags}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun ClinicalNoteEditorDialog(
  initial: ClinicalNoteEntity?,
  defaultSpecialty: MedicalSpecialty,
  onDismiss: () -> Unit,
  onSave: (String, String, String, NoteOriginType, MedicalSpecialty, String) -> Unit,
) {
  var title by remember { mutableStateOf(initial?.title ?: "") }
  var content by remember { mutableStateOf(initial?.content ?: "") }
  var excerpt by remember { mutableStateOf(initial?.sourceExcerpt ?: "") }
  var tags by remember { mutableStateOf(initial?.tags ?: "") }
  var origin by remember {
    mutableStateOf(
      initial?.originType?.let { runCatching { NoteOriginType.valueOf(it) }.getOrNull() }
        ?: NoteOriginType.USER_NOTE
    )
  }
  var specialty by remember { mutableStateOf(defaultSpecialty) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "New Clinical Study Note" else "Edit Clinical Note") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
        )
        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("Clinical / Study Notes") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("note_content_input"),
        )
        OutlinedTextField(
          value = excerpt,
          onValueChange = { excerpt = it },
          label = { Text("Extracted Source Excerpt (Optional)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = tags,
          onValueChange = { tags = it },
          label = { Text("Tags (comma separated)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Origin Classification", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(NoteOriginType.entries) { ot ->
            FilterChip(selected = origin == ot, onClick = { origin = ot }, label = { Text(ot.labelEn) })
          }
        }
        SpecialtyDropdownRow(selected = specialty, onSelect = { specialty = it })
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, content, excerpt, origin, specialty, tags) },
        modifier = Modifier.testTag("save_clinical_note_btn"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
