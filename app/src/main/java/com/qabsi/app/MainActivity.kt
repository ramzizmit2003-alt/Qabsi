package com.qabsi.app

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qabsi.app.data.CardDisplayPrefs
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.BookCategory
import com.qabsi.app.model.ReadEraImportParser
import com.qabsi.app.ui.QabsiViewModel
import com.qabsi.app.ui.components.NoteEditorForm
import com.qabsi.app.ui.screens.ActionHubScreen
import com.qabsi.app.ui.screens.BookshelfScreen
import com.qabsi.app.ui.screens.KnowledgeGraphScreen
import com.qabsi.app.ui.screens.NotesScreen
import com.qabsi.app.ui.screens.SettingsScreen
import com.qabsi.app.ui.theme.QabsiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val viewModel: QabsiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QabsiTheme {
                QabsiAppRoot(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QabsiAppRoot(viewModel: QabsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val notes by viewModel.allNotes.collectAsStateWithLifecycle()
    val bookTitles by viewModel.bookTitles.collectAsStateWithLifecycle()
    val bookMetas by viewModel.bookMetas.collectAsStateWithLifecycle()
    val bookSummaries by viewModel.bookSummaries.collectAsStateWithLifecycle()
    val dueReviewNotes by viewModel.dueReviewNotes.collectAsStateWithLifecycle()
    val graphData by viewModel.graphData.collectAsStateWithLifecycle()
    val graphShowNotes by viewModel.graphShowNotes.collectAsStateWithLifecycle()
    val graphQuery by viewModel.graphQuery.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val selectedBook by viewModel.selectedBookFilter.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var cardDisplayPrefs by remember { mutableStateOf(CardDisplayPrefs.load(context)) }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    var pendingTxtRaw by remember { mutableStateOf<String?>(null) }
    var importFallbackBook by remember { mutableStateOf("") }
    var importDefaultCategory by remember { mutableStateOf(BookCategory.OTHER) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (json, count) = viewModel.exportJsonBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_export_ok, count),
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: ""
                }
                val result = viewModel.importJsonBackup(text)
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_import_ok, result.importedCount, result.skippedCount),
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: ""
                }
                val preview = ReadEraImportParser.parseTxt(text)
                if (preview.isEmpty()) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.readera_import_empty),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    importFallbackBook = ""
                    importDefaultCategory = BookCategory.OTHER
                    pendingTxtRaw = text
                }
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    context.getString(R.string.backup_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    if (currentTab == 0) {
                        IconButton(onClick = { showCustomizeDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.customize_card_title),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentTab == 0 || currentTab == 1 || currentTab == 2) {
                FloatingActionButton(
                    onClick = {
                        editingNote = null
                        showEditorSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.add_note)
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Outlined.Book, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_notes), maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Outlined.AutoStories, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_books), maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Outlined.Bolt, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_actions), maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Outlined.Hub, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_graph), maxLines = 1) }
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { currentTab = 4 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_settings), maxLines = 1) }
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            0 -> NotesScreen(
                notes = notes,
                dueReviewNotes = dueReviewNotes,
                bookTitles = bookTitles,
                searchQuery = searchQuery,
                selectedType = selectedType,
                selectedBook = selectedBook,
                onSearchChange = viewModel::setSearchQuery,
                onTypeFilterChange = viewModel::setTypeFilter,
                onBookFilterChange = viewModel::setBookFilter,
                onEditNote = { note ->
                    editingNote = note
                    showEditorSheet = true
                },
                onDeleteNote = { note ->
                    viewModel.deleteNote(note)
                    Toast.makeText(context, context.getString(R.string.note_deleted), Toast.LENGTH_SHORT).show()
                },
                onConvertToAction = viewModel::convertToAction,
                onReviewRemembered = viewModel::markReviewRemembered,
                onReviewSnooze = viewModel::snoozeReview,
                cardDisplayPrefs = cardDisplayPrefs,
                modifier = Modifier.padding(innerPadding)
            )

            1 -> BookshelfScreen(
                books = bookSummaries,
                bookCovers = bookMetas,
                onOpenBook = { title ->
                    viewModel.setBookFilter(title)
                    viewModel.setTypeFilter(null)
                    viewModel.setSearchQuery("")
                    currentTab = 0
                },
                onRenameBook = { oldTitle, newTitle, newCategory ->
                    viewModel.renameBook(oldTitle, newTitle, newCategory)
                    Toast.makeText(context, context.getString(R.string.bookshelf_renamed), Toast.LENGTH_SHORT).show()
                },
                onPickCoverUri = { title, uri ->
                    viewModel.setBookCoverFromUri(title, uri) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.bookshelf_cover_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onRemoveCover = { title ->
                    viewModel.removeBookCover(title)
                },
                onDeleteBook = { title ->
                    viewModel.deleteBook(title)
                    Toast.makeText(context, context.getString(R.string.bookshelf_deleted), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.padding(innerPadding)
            )

            2 -> ActionHubScreen(
                notes = notes,
                onToggleDone = viewModel::toggleActionDone,
                onEditNote = { note ->
                    editingNote = note
                    showEditorSheet = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            3 -> KnowledgeGraphScreen(
                notes = notes,
                graphData = graphData,
                showNoteNodes = graphShowNotes,
                graphQuery = graphQuery,
                onToggleShowNotes = viewModel::setGraphShowNotes,
                onGraphQueryChange = viewModel::setGraphQuery,
                onEditNote = { note ->
                    editingNote = note
                    showEditorSheet = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            4 -> SettingsScreen(
                notes = notes,
                bookTitles = bookTitles,
                onExportClick = { exportLauncher.launch("qabsi-backup.json") },
                onImportJsonClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                onImportReadEraTxtClick = { importTxtLauncher.launch(arrayOf("text/plain", "*/*")) },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showCustomizeDialog) {
        val toggleItems = listOf(
            Triple(R.string.pref_show_note_type, cardDisplayPrefs.showNoteType) { v: Boolean ->
                cardDisplayPrefs.copy(showNoteType = v)
            },
            Triple(R.string.pref_show_source_type, cardDisplayPrefs.showSourceType) { v: Boolean ->
                cardDisplayPrefs.copy(showSourceType = v)
            },
            Triple(R.string.pref_show_category, cardDisplayPrefs.showCategory) { v: Boolean ->
                cardDisplayPrefs.copy(showCategory = v)
            },
            Triple(R.string.pref_show_reflection, cardDisplayPrefs.showReflection) { v: Boolean ->
                cardDisplayPrefs.copy(showReflection = v)
            },
            Triple(R.string.pref_show_link, cardDisplayPrefs.showLink) { v: Boolean ->
                cardDisplayPrefs.copy(showLink = v)
            },
            Triple(R.string.pref_show_tags, cardDisplayPrefs.showTags) { v: Boolean ->
                cardDisplayPrefs.copy(showTags = v)
            },
            Triple(R.string.pref_show_book_title, cardDisplayPrefs.showBookTitle) { v: Boolean ->
                cardDisplayPrefs.copy(showBookTitle = v)
            },
            Triple(R.string.pref_show_page, cardDisplayPrefs.showPage) { v: Boolean ->
                cardDisplayPrefs.copy(showPage = v)
            }
        )
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text(stringResource(R.string.customize_card_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    toggleItems.forEach { (labelRes, checked, updater) ->
                        val onToggle: (Boolean) -> Unit = { newValue ->
                            val updated = updater(newValue)
                            cardDisplayPrefs = updated
                            CardDisplayPrefs.save(context, updated)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(!checked) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            )
                            Switch(
                                checked = checked,
                                onCheckedChange = onToggle
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    pendingTxtRaw?.let { raw ->
        val previewCount = remember(raw, importFallbackBook, importDefaultCategory) {
            ReadEraImportParser.parseTxt(raw, importFallbackBook, importDefaultCategory.key).size
        }
        AlertDialog(
            onDismissRequest = { pendingTxtRaw = null },
            title = { Text(stringResource(R.string.readera_import_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.readera_import_found, previewCount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = importFallbackBook,
                        onValueChange = { importFallbackBook = it },
                        label = { Text(stringResource(R.string.readera_default_book_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.label_book_category),
                        style = MaterialTheme.typography.labelMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BookCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = importDefaultCategory == cat,
                                onClick = { importDefaultCategory = cat },
                                label = { Text(stringResource(cat.labelRes)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = ReadEraImportParser.parseTxt(
                            rawText = raw,
                            fallbackBookTitle = importFallbackBook,
                            defaultCategory = importDefaultCategory.key
                        )
                        pendingTxtRaw = null
                        scope.launch {
                            val result = viewModel.importParsedNotes(parsed)
                            Toast.makeText(
                                context,
                                context.getString(
                                    R.string.backup_import_ok,
                                    result.importedCount,
                                    result.skippedCount
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                ) {
                    Text(stringResource(R.string.readera_import_button, previewCount))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTxtRaw = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showEditorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showEditorSheet = false
                editingNote = null
            },
            sheetState = sheetState
        ) {
            NoteEditorForm(
                editingNote = editingNote,
                existingBooks = bookTitles,
                titleText = stringResource(if (editingNote == null) R.string.add_note else R.string.edit_note),
                saveButtonText = stringResource(R.string.save),
                onCancel = {
                    showEditorSheet = false
                    editingNote = null
                },
                onSave = { content, bookTitle, bookCategory, noteType, personalNote, pageNumber, rawTags, sourceType, sourceUrl ->
                    val current = editingNote
                    viewModel.saveNote(
                        existingId = current?.id ?: 0L,
                        content = content,
                        bookTitle = bookTitle,
                        bookCategory = bookCategory,
                        noteType = noteType,
                        personalNote = personalNote,
                        pageNumber = pageNumber,
                        rawTags = rawTags,
                        sourceType = sourceType,
                        sourceUrl = sourceUrl,
                        isActionDone = current?.isActionDone ?: false,
                        completedAt = current?.completedAt,
                        createdAt = current?.createdAt,
                        reviewIntervalDays = current?.reviewIntervalDays ?: 1,
                        nextReviewAt = current?.nextReviewAt ?: System.currentTimeMillis(),
                        reviewCount = current?.reviewCount ?: 0,
                        onSaved = {
                            Toast.makeText(
                                context,
                                context.getString(R.string.note_saved),
                                Toast.LENGTH_SHORT
                            ).show()
                            showEditorSheet = false
                            editingNote = null
                        }
                    )
                }
            )
        }
    }
}
