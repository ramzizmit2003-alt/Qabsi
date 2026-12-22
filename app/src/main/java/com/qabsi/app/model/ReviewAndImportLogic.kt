package com.qabsi.app.model

import com.qabsi.app.data.NoteEntity

data class BookSummary(
    val title: String,
    val categoryKey: String,
    val totalNotes: Int,
    val actionCount: Int,
    val appliedCount: Int
)

object ReviewLogic {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private val INTERVAL_STEPS = listOf(1, 3, 7, 14, 30, 60)

    fun nextIntervalDays(currentDays: Int): Int {
        val next = INTERVAL_STEPS.firstOrNull { it > currentDays }
        return next ?: 60
    }

    fun getDueNotes(notes: List<NoteEntity>, nowMs: Long = System.currentTimeMillis()): List<NoteEntity> {
        return notes
            .filter { it.nextReviewAt <= nowMs }
            .sortedBy { it.nextReviewAt }
    }

    fun markRemembered(note: NoteEntity, nowMs: Long = System.currentTimeMillis()): NoteEntity {
        val nextDays = nextIntervalDays(note.reviewIntervalDays)
        return note.copy(
            reviewIntervalDays = nextDays,
            nextReviewAt = nowMs + nextDays * DAY_MS,
            reviewCount = note.reviewCount + 1
        )
    }

    fun snoozeOneDay(note: NoteEntity, nowMs: Long = System.currentTimeMillis()): NoteEntity {
        return note.copy(
            nextReviewAt = nowMs + DAY_MS
        )
    }

    fun summarizeBooks(notes: List<NoteEntity>): List<BookSummary> {
        return notes
            .filter { it.bookTitle.isNotBlank() }
            .groupBy { it.bookTitle.trim() }
            .map { (title, bookNotes) ->
                val actions = bookNotes.filter { it.noteType == NoteType.ACTION.key }
                val applied = actions.count { it.isActionDone }
                val mainCategory = bookNotes
                    .groupingBy { it.bookCategory }
                    .eachCount()
                    .maxByOrNull { it.value }?.key ?: BookCategory.OTHER.key
                BookSummary(
                    title = title,
                    categoryKey = mainCategory,
                    totalNotes = bookNotes.size,
                    actionCount = actions.size,
                    appliedCount = applied
                )
            }
            .sortedByDescending { it.totalNotes }
    }
}

object ReadEraImportParser {
    private val PAGE_REGEX = Regex("\\[(?:p\\.?|page|ص\\.?\\s*)\\s*(\\d+)\\]|\\((?:p\\.?|page|ص\\.?\\s*)\\s*(\\d+)\\)", RegexOption.IGNORE_CASE)
    private val BOOK_HEADER_REGEX = Regex("^(?:book|title|الكتاب)\\s*[:\\-]\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val QUOTE_ATTR_REGEX = Regex("^[\"“«](.+?)[\"”»]\\s*[—–\\-]+\\s*(.+)$", RegexOption.DOT_MATCHES_ALL)

    /**
     * Parses ReadEra exported .txt quotes/notes into NoteEntity items.
     * Supports:
     *  - Header lines like `Book: Atomic Habits` / `الكتاب: العادات الذرية`
     *  - Inline attribution `"Quote" — Book Title`
     *  - Optional page markers `[p. 42]` or `(ص 42)`
     *  - Blank-line separated passages
     */
    fun parseTxt(
        rawText: String,
        fallbackBookTitle: String = "",
        defaultCategory: String = BookCategory.OTHER.key
    ): List<NoteEntity> {
        val cleaned = rawText.replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) return emptyList()

        val blocks = cleaned.split(Regex("\\n\\s*\\n+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var currentBook = fallbackBookTitle.trim()
        val results = mutableListOf<NoteEntity>()

        for (block in blocks) {
            val headerMatch = BOOK_HEADER_REGEX.matchEntire(block)
            if (headerMatch != null) {
                currentBook = headerMatch.groupValues[1].trim()
                continue
            }

            var text = block
            var page = ""

            val pageMatch = PAGE_REGEX.find(text)
            if (pageMatch != null) {
                page = pageMatch.groupValues[1].ifEmpty { pageMatch.groupValues[2] }
                text = text.removeRange(pageMatch.range).trim()
            }

            var noteBook = currentBook
            val attrMatch = QUOTE_ATTR_REGEX.matchEntire(text)
            if (attrMatch != null) {
                text = attrMatch.groupValues[1].trim()
                val detectedBook = attrMatch.groupValues[2].trim()
                if (detectedBook.isNotEmpty()) {
                    noteBook = detectedBook
                }
            } else {
                text = text.trim('"', '“', '”', '«', '»', ' ', '\n')
            }

            if (text.length < 3) continue
            if (noteBook.isBlank()) {
                noteBook = fallbackBookTitle.trim().ifBlank { "ReadEra" }
            }

            results.add(
                NoteEntity(
                    content = text,
                    bookTitle = noteBook,
                    bookCategory = defaultCategory,
                    noteType = NoteType.QUOTE.key,
                    pageNumber = page
                )
            )
        }
        return results
    }
}
