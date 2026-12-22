package com.qabsi.app.data

import com.qabsi.app.model.GraphLogic
import com.qabsi.app.model.NoteType
import com.qabsi.app.model.ReviewLogic
import com.qabsi.app.model.TagUtils
import com.qabsi.app.model.UrlUtils
import kotlinx.coroutines.flow.Flow

data class ImportResult(
    val importedCount: Int,
    val skippedCount: Int
)

class NoteRepository(private val dao: NoteDao) {
    val allNotes: Flow<List<NoteEntity>> = dao.observeAllNotes()
    val bookTitles: Flow<List<String>> = dao.observeBookTitles()
    val bookMetas: Flow<List<BookMetaEntity>> = dao.observeBookMetas()

    suspend fun getAllSnapshot(): List<NoteEntity> = dao.getAllNotesSnapshot()

    suspend fun saveNote(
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
        reviewCount: Int = 0
    ): Long {
        val cleaned = NoteEntity(
            id = existingId,
            content = content.trim(),
            bookTitle = bookTitle.trim(),
            bookCategory = bookCategory,
            noteType = noteType,
            personalNote = personalNote.trim(),
            pageNumber = pageNumber.trim(),
            tags = TagUtils.normalizeRawTags(rawTags),
            isActionDone = if (noteType == NoteType.ACTION.key) isActionDone else false,
            completedAt = if (noteType == NoteType.ACTION.key && isActionDone) completedAt ?: System.currentTimeMillis() else null,
            createdAt = createdAt ?: System.currentTimeMillis(),
            reviewIntervalDays = reviewIntervalDays,
            nextReviewAt = nextReviewAt,
            reviewCount = reviewCount,
            sourceType = sourceType,
            sourceUrl = UrlUtils.normalizeUrl(sourceUrl)
        )
        return if (existingId == 0L) {
            dao.insertNote(cleaned)
        } else {
            dao.updateNote(cleaned)
            existingId
        }
    }

    suspend fun toggleActionDone(note: NoteEntity) {
        val newDone = !note.isActionDone
        dao.updateNote(
            note.copy(
                noteType = NoteType.ACTION.key,
                isActionDone = newDone,
                completedAt = if (newDone) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun convertToAction(note: NoteEntity) {
        dao.updateNote(
            note.copy(
                noteType = NoteType.ACTION.key,
                isActionDone = false,
                completedAt = null
            )
        )
    }

    suspend fun markReviewRemembered(note: NoteEntity) {
        dao.updateNote(ReviewLogic.markRemembered(note))
    }

    suspend fun snoozeReview(note: NoteEntity) {
        dao.updateNote(ReviewLogic.snoozeOneDay(note))
    }

    suspend fun renameBook(oldTitle: String, newTitle: String, newCategory: String) {
        val oldTrimmed = oldTitle.trim()
        val newTrimmed = newTitle.trim()
        dao.updateBookDetails(oldTrimmed, newTrimmed, newCategory)
        if (oldTrimmed != newTrimmed) {
            val oldMeta = dao.getBookMeta(oldTrimmed)
            if (oldMeta != null) {
                dao.upsertBookMeta(oldMeta.copy(bookTitle = newTrimmed, updatedAt = System.currentTimeMillis()))
                dao.deleteBookMeta(oldTrimmed)
            }
        }
    }

    suspend fun deleteBook(bookTitle: String) {
        val trimmed = bookTitle.trim()
        dao.deleteBookNotes(trimmed)
        dao.deleteBookMeta(trimmed)
    }

    suspend fun saveBookCover(bookTitle: String, coverPath: String) {
        val trimmed = bookTitle.trim()
        if (trimmed.isEmpty()) return
        dao.upsertBookMeta(BookMetaEntity(trimmed, coverPath, System.currentTimeMillis()))
    }

    suspend fun removeBookCover(bookTitle: String) {
        dao.deleteBookMeta(bookTitle.trim())
    }

    suspend fun deleteNote(note: NoteEntity) {
        dao.deleteNote(note)
    }

    suspend fun importNotes(incoming: List<NoteEntity>): ImportResult {
        val existingSignatures = dao.getAllNotesSnapshot()
            .map { GraphLogic.noteSignature(it.bookTitle, it.content) }
            .toMutableSet()

        var imported = 0
        var skipped = 0
        incoming.forEach { raw ->
            val sig = GraphLogic.noteSignature(raw.bookTitle, raw.content)
            if (raw.content.isBlank() || !existingSignatures.add(sig)) {
                skipped++
            } else {
                dao.insertNote(raw.copy(id = 0L, tags = TagUtils.normalizeRawTags(raw.tags)))
                imported++
            }
        }
        return ImportResult(imported, skipped)
    }
}
