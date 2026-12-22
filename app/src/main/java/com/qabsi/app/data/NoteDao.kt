package com.qabsi.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    suspend fun getAllNotesSnapshot(): List<NoteEntity>

    @Query("SELECT DISTINCT bookTitle FROM notes WHERE bookTitle != '' ORDER BY bookTitle ASC")
    fun observeBookTitles(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("UPDATE notes SET bookTitle = :newTitle, bookCategory = :newCategory WHERE bookTitle = :oldTitle")
    suspend fun updateBookDetails(oldTitle: String, newTitle: String, newCategory: String)

    @Query("DELETE FROM notes WHERE bookTitle = :bookTitle")
    suspend fun deleteBookNotes(bookTitle: String)

    @Query("UPDATE notes SET isActionDone = 1, completedAt = :completedAt WHERE id = :noteId")
    suspend fun markActionDoneById(noteId: Long, completedAt: Long)

    // Book cover metadata
    @Query("SELECT * FROM book_meta")
    fun observeBookMetas(): Flow<List<BookMetaEntity>>

    @Query("SELECT * FROM book_meta WHERE bookTitle = :bookTitle LIMIT 1")
    suspend fun getBookMeta(bookTitle: String): BookMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookMeta(meta: BookMetaEntity)

    @Query("DELETE FROM book_meta WHERE bookTitle = :bookTitle")
    suspend fun deleteBookMeta(bookTitle: String)
}
