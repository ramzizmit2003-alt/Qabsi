package com.qabsi.app.data

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    private const val BACKUP_VERSION = 3

    fun serializeToJson(notes: List<NoteEntity>): String {
        val root = JSONObject()
        root.put("app", "Qabsi")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val arr = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject()
            obj.put("content", note.content)
            obj.put("bookTitle", note.bookTitle)
            obj.put("bookCategory", note.bookCategory)
            obj.put("noteType", note.noteType)
            obj.put("personalNote", note.personalNote)
            obj.put("pageNumber", note.pageNumber)
            obj.put("tags", note.tags)
            obj.put("isActionDone", note.isActionDone)
            if (note.completedAt != null) obj.put("completedAt", note.completedAt)
            obj.put("createdAt", note.createdAt)
            obj.put("reviewIntervalDays", note.reviewIntervalDays)
            obj.put("nextReviewAt", note.nextReviewAt)
            obj.put("reviewCount", note.reviewCount)
            obj.put("sourceType", note.sourceType)
            obj.put("sourceUrl", note.sourceUrl)
            arr.put(obj)
        }
        root.put("notes", arr)
        return root.toString(2)
    }

    fun parseFromJson(jsonText: String): List<NoteEntity> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("notes")
        val list = mutableListOf<NoteEntity>()
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val content = obj.optString("content", "").trim()
            if (content.isEmpty()) continue
            list.add(
                NoteEntity(
                    content = content,
                    bookTitle = obj.optString("bookTitle", "").trim(),
                    bookCategory = obj.optString("bookCategory", "other"),
                    noteType = obj.optString("noteType", "quote"),
                    personalNote = obj.optString("personalNote", ""),
                    pageNumber = obj.optString("pageNumber", ""),
                    tags = obj.optString("tags", ""),
                    isActionDone = obj.optBoolean("isActionDone", false),
                    completedAt = if (obj.has("completedAt") && !obj.isNull("completedAt")) {
                        obj.optLong("completedAt")
                    } else null,
                    createdAt = obj.optLong("createdAt", now),
                    reviewIntervalDays = obj.optInt("reviewIntervalDays", 1).coerceAtLeast(1),
                    nextReviewAt = obj.optLong("nextReviewAt", now),
                    reviewCount = obj.optInt("reviewCount", 0).coerceAtLeast(0),
                    sourceType = obj.optString("sourceType", "book"),
                    sourceUrl = obj.optString("sourceUrl", "")
                )
            )
        }
        return list
    }
}
