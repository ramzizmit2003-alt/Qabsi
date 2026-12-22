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
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.ui.QabsiViewModel
import com.qabsi.app.ui.components.NoteEditorForm
import com.qabsi.app.ui.screens.ActionHubScreen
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QabsiAppRoot(viewModel: QabsiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val notes by viewModel.allNotes.collectAsStateWithLifecycle()
    val bookTitles by viewModel.bookTitles.collectAsStateWithLifecycle()
    val graphData by viewModel.graphData.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val selectedBook by viewModel.selectedBookFilter.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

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

    val importLauncher = rememberLauncherForActivityResult(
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            )
        },
        floatingActionButton = {
            if (currentTab == 0 || currentTab == 1) {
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
                    label = { Text(stringResource(R.string.tab_notes)) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Outlined.Bolt, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_actions)) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Outlined.Hub, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_graph)) }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_settings)) }
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            0 -> NotesScreen(
                notes = notes,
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
                onConvertToAction = { note ->
                    viewModel.convertToAction(note)
                },
                modifier = Modifier.padding(innerPadding)
            )

            1 -> ActionHubScreen(
                notes = notes,
                onToggleDone = viewModel::toggleActionDone,
                onEditNote = { note ->
                    editingNote = note
                    showEditorSheet = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            2 -> KnowledgeGraphScreen(
                notes = notes,
                graphData = graphData,
                onEditNote = { note ->
                    editingNote = note
                    showEditorSheet = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            3 -> SettingsScreen(
                notes = notes,
                onExportClick = { exportLauncher.launch("qabsi-backup.json") },
                onImportClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.padding(innerPadding)
            )
        }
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
                onSave = { content, bookTitle, bookCategory, noteType, personalNote, pageNumber, rawTags ->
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
                        isActionDone = current?.isActionDone ?: false,
                        completedAt = current?.completedAt,
                        createdAt = current?.createdAt,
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
