package com.qabsi.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val content: String,
    val bookTitle: String,
    val bookCategory: String,
    val noteType: String,
    val personalNote: String = "",
    val pageNumber: String = "",
    val tags: String = "",
    val isActionDone: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val reviewIntervalDays: Int = 1,
    val nextReviewAt: Long = System.currentTimeMillis(),
    val reviewCount: Int = 0,
    val sourceType: String = "book",
    val sourceUrl: String = ""
)
