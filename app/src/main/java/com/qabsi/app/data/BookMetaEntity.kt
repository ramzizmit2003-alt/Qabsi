package com.qabsi.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "book_meta")
data class BookMetaEntity(
    @PrimaryKey
    val bookTitle: String,
    val coverPath: String,
    val updatedAt: Long = System.currentTimeMillis()
)
