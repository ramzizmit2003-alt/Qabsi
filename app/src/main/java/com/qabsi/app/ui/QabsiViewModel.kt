package com.qabsi.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qabsi.app.QabsiApplication
import com.qabsi.app.data.BackupManager
import com.qabsi.app.data.BookMetaEntity
import com.qabsi.app.data.CoverStorage
import com.qabsi.app.data.ImportResult
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.BookSummary
import com.qabsi.app.model.GraphLogic
import com.qabsi.app.model.KnowledgeGraphData
import com.qabsi.app.model.ReviewLogic
import com.qabsi.app.widget.QabsiWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    val bookMetas: StateFlow<Map<String, String>> = repository.bookMetas
        .map { list: List<BookMetaEntity> -> list.associate { it.bookTitle to it.coverPath } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val bookSummaries: StateFlow<List<BookSummary>> = allNotes
        .map { ReviewLogic.summarizeBooks(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val dueReviewNotes: StateFlow<List<NoteEntity>> = allNotes
        .map { ReviewLogic.getDueNotes(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _graphShowNotes = MutableStateFlow(true)
    val graphShowNotes: StateFlow<Boolean> = _graphShowNotes.asStateFlow()

    private val _graphQuery = MutableStateFlow("")
    val graphQuery: StateFlow<String> = _graphQuery.asStateFlow()

    val graphData: StateFlow<KnowledgeGraphData> = combine(
        allNotes,
        _graphShowNotes,
        _graphQuery
    ) { notes, showNotes, query ->
        GraphLogic.buildGraph(notes, showNotes = showNotes, query = query)
    }.stateIn(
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

    fun setGraphShowNotes(show: Boolean) {
        _graphShowNotes.value = show
    }

    fun setGraphQuery(value: String) {
        _graphQuery.value = value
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
        sourceType: String = "book",
        sourceUrl: String = "",
        isActionDone: Boolean = false,
        completedAt: Long? = null,
        createdAt: Long? = null,
        reviewIntervalDays: Int = 1,
        nextReviewAt: Long = System.currentTimeMillis(),
        reviewCount: Int = 0,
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
                sourceType = sourceType,
                sourceUrl = sourceUrl,
                isActionDone = isActionDone,
                completedAt = completedAt,
                createdAt = createdAt,
                reviewIntervalDays = reviewIntervalDays,
                nextReviewAt = nextReviewAt,
                reviewCount = reviewCount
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

    fun markReviewRemembered(note: NoteEntity) {
        viewModelScope.launch {
            repository.markReviewRemembered(note)
        }
    }

    fun snoozeReview(note: NoteEntity) {
        viewModelScope.launch {
            repository.snoozeReview(note)
        }
    }

    fun renameBook(oldTitle: String, newTitle: String, newCategory: String) {
        viewModelScope.launch {
            repository.renameBook(oldTitle, newTitle, newCategory)
            if (_selectedBookFilter.value == oldTitle) {
                _selectedBookFilter.value = newTitle.trim()
            }
            QabsiWidgetProvider.triggerUpdate(getApplication())
        }
    }

    fun setBookCoverFromUri(bookTitle: String, uri: Uri, onError: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val oldPath = bookMetas.value[bookTitle]
                val savedPath = withContext(Dispatchers.IO) {
                    CoverStorage.saveCoverFromUri(getApplication(), bookTitle, uri)
                }
                repository.saveBookCover(bookTitle, savedPath)
                CoverStorage.deleteCoverFile(oldPath)
            } catch (_: Exception) {
                onError()
            }
        }
    }

    fun removeBookCover(bookTitle: String) {
        viewModelScope.launch {
            val oldPath = bookMetas.value[bookTitle]
            repository.removeBookCover(bookTitle)
            CoverStorage.deleteCoverFile(oldPath)
        }
    }

    fun deleteBook(bookTitle: String) {
        viewModelScope.launch {
            val oldPath = bookMetas.value[bookTitle]
            repository.deleteBook(bookTitle)
            CoverStorage.deleteCoverFile(oldPath)
            if (_selectedBookFilter.value == bookTitle) {
                _selectedBookFilter.value = null
            }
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

    suspend fun importParsedNotes(notes: List<NoteEntity>): ImportResult {
        val result = repository.importNotes(notes)
        QabsiWidgetProvider.triggerUpdate(getApplication())
        return result
    }
}
