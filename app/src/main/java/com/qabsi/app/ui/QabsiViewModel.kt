package com.qabsi.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qabsi.app.QabsiApplication
import com.qabsi.app.data.BackupManager
import com.qabsi.app.data.ImportResult
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.GraphLogic
import com.qabsi.app.model.KnowledgeGraphData
import com.qabsi.app.widget.QabsiWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QabsiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as QabsiApplication).repository

    val allNotes: StateFlow<List<NoteEntity>> = repository.allNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bookTitles: StateFlow<List<String>> = repository.bookTitles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val graphData: StateFlow<KnowledgeGraphData> = allNotes
        .map { GraphLogic.buildGraph(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = KnowledgeGraphData(emptyList(), emptyList(), emptyMap())
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow<String?>(null)
    val selectedTypeFilter: StateFlow<String?> = _selectedTypeFilter.asStateFlow()

    private val _selectedBookFilter = MutableStateFlow<String?>(null)
    val selectedBookFilter: StateFlow<String?> = _selectedBookFilter.asStateFlow()

    fun setSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun setTypeFilter(typeKey: String?) {
        _selectedTypeFilter.value = typeKey
    }

    fun setBookFilter(bookTitle: String?) {
        _selectedBookFilter.value = bookTitle
    }

    fun saveNote(
        existingId: Long = 0L,
        content: String,
        bookTitle: String,
        bookCategory: String,
        noteType: String,
        personalNote: String,
        pageNumber: String,
        rawTags: String,
        isActionDone: Boolean = false,
        completedAt: Long? = null,
        createdAt: Long? = null,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveNote(
                existingId = existingId,
                content = content,
                bookTitle = bookTitle,
                bookCategory = bookCategory,
                noteType = noteType,
                personalNote = personalNote,
                pageNumber = pageNumber,
                rawTags = rawTags,
                isActionDone = isActionDone,
                completedAt = completedAt,
                createdAt = createdAt
            )
            QabsiWidgetProvider.triggerUpdate(getApplication())
            onSaved()
        }
    }

    fun toggleActionDone(note: NoteEntity) {
        viewModelScope.launch {
            repository.toggleActionDone(note)
            QabsiWidgetProvider.triggerUpdate(getApplication())
        }
    }

    fun convertToAction(note: NoteEntity) {
        viewModelScope.launch {
            repository.convertToAction(note)
            QabsiWidgetProvider.triggerUpdate(getApplication())
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNote(note)
            QabsiWidgetProvider.triggerUpdate(getApplication())
        }
    }

    suspend fun exportJsonBackup(): Pair<String, Int> {
        val snapshot = repository.getAllSnapshot()
        return BackupManager.serializeToJson(snapshot) to snapshot.size
    }

    suspend fun importJsonBackup(jsonText: String): ImportResult {
        val parsed = BackupManager.parseFromJson(jsonText)
        val result = repository.importNotes(parsed)
        QabsiWidgetProvider.triggerUpdate(getApplication())
        return result
    }
}
