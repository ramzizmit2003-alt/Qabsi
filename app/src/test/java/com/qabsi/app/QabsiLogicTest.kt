package com.qabsi.app

import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.BookCategory
import com.qabsi.app.model.GraphLogic
import com.qabsi.app.model.GraphNodeKind
import com.qabsi.app.model.NoteType
import com.qabsi.app.model.ReadEraImportParser
import com.qabsi.app.model.ReviewLogic
import com.qabsi.app.model.SourceType
import com.qabsi.app.model.TagUtils
import com.qabsi.app.model.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QabsiLogicTest {

    @Test
    fun parseTags_supportsArabicAndEnglishSeparators() {
        val tags = TagUtils.parseTags("#العادات، التركيز, habits  #focus; Habits")
        assertEquals(listOf("العادات", "التركيز", "habits", "focus"), tags)
    }

    @Test
    fun normalizeRawTags_roundTripsCleanly() {
        val normalized = TagUtils.normalizeRawTags("mindset، #focus, clarity")
        assertEquals("mindset,focus,clarity", normalized)
        assertEquals("mindset, focus, clarity", TagUtils.toInputString(normalized))
    }

    @Test
    fun urlUtils_extractsAndNormalizesUrls() {
        val extracted = UrlUtils.extractFirstUrl("Check this great article: https://example.com/post?id=1.")
        assertEquals("https://example.com/post?id=1", extracted)
        assertEquals("https://example.com", UrlUtils.normalizeUrl("example.com"))
        assertEquals("https://example.com", UrlUtils.normalizeUrl("https://example.com"))
        assertEquals("", UrlUtils.normalizeUrl("   "))
    }

    @Test
    fun sourceType_defaultsToBook() {
        assertEquals(SourceType.VIDEO, SourceType.fromKey("video"))
        assertEquals(SourceType.FREE_NOTE, SourceType.fromKey("free_note"))
        assertEquals(SourceType.BOOK, SourceType.fromKey("unknown"))
    }

    @Test
    fun buildGraph_emptyNotesReturnsEmptyGraph() {
        val result = GraphLogic.buildGraph(emptyList())
        assertTrue(result.nodes.isEmpty())
        assertTrue(result.edges.isEmpty())
        assertTrue(result.topicGroups.isEmpty())
    }

    @Test
    fun buildGraph_linksTwoBooksViaSharedTopicAndRespectsShowNotesFlag() {
        val n1 = NoteEntity(
            id = 1L,
            content = "Small habits compound daily.",
            bookTitle = "Atomic Habits",
            bookCategory = BookCategory.SELF_HELP.key,
            noteType = NoteType.ACTION.key,
            tags = "habits,focus"
        )
        val n2 = NoteEntity(
            id = 2L,
            content = "Deep work requires strict routines.",
            bookTitle = "Deep Work",
            bookCategory = BookCategory.BUSINESS.key,
            noteType = NoteType.IDEA.key,
            tags = "focus"
        )

        val graphWithNotes = GraphLogic.buildGraph(listOf(n1, n2), showNotes = true)
        assertEquals(2, graphWithNotes.nodes.count { it.kind == GraphNodeKind.BOOK })
        assertEquals(2, graphWithNotes.nodes.count { it.kind == GraphNodeKind.TOPIC })
        assertEquals(2, graphWithNotes.nodes.count { it.kind == GraphNodeKind.NOTE })
        assertEquals(2, graphWithNotes.topicGroups["focus"]?.size)
        assertTrue(graphWithNotes.edges.any { it.fromId == "book:Atomic Habits" && it.toId == "topic:focus" })
        assertTrue(graphWithNotes.edges.any { it.fromId == "book:Deep Work" && it.toId == "topic:focus" })

        val graphWithoutNotes = GraphLogic.buildGraph(listOf(n1, n2), showNotes = false)
        assertEquals(0, graphWithoutNotes.nodes.count { it.kind == GraphNodeKind.NOTE })

        val filteredGraph = GraphLogic.buildGraph(listOf(n1, n2), showNotes = true, query = "Deep")
        assertEquals(1, filteredGraph.nodes.count { it.kind == GraphNodeKind.BOOK })
    }

    @Test
    fun reviewLogic_advancesSpacedRepetitionInterval() {
        val now = 1_000_000L
        val note = NoteEntity(
            id = 1L,
            content = "Review test",
            bookTitle = "Book A",
            bookCategory = BookCategory.SELF_HELP.key,
            noteType = NoteType.IDEA.key,
            reviewIntervalDays = 1,
            nextReviewAt = now - 100L,
            reviewCount = 0
        )

        assertEquals(1, ReviewLogic.getDueNotes(listOf(note), now).size)

        val reviewed = ReviewLogic.markRemembered(note, now)
        assertEquals(3, reviewed.reviewIntervalDays)
        assertEquals(1, reviewed.reviewCount)
        assertTrue(reviewed.nextReviewAt > now)
    }

    @Test
    fun summarizeBooks_countsNotesAndAppliedActions() {
        val notes = listOf(
            NoteEntity(1L, "Q1", "Atomic Habits", "self_help", "action", isActionDone = true),
            NoteEntity(2L, "Q2", "Atomic Habits", "self_help", "action", isActionDone = false),
            NoteEntity(3L, "Q3", "Atomic Habits", "self_help", "quote")
        )
        val summary = ReviewLogic.summarizeBooks(notes)
        assertEquals(1, summary.size)
        assertEquals(3, summary[0].totalNotes)
        assertEquals(2, summary[0].actionCount)
        assertEquals(1, summary[0].appliedCount)
    }

    @Test
    fun readEraImportParser_parsesHeadersPagesAndQuotes() {
        val raw = """
            Book: Atomic Habits

            "You do not rise to the level of your goals." [p. 27]

            "Small changes make a big difference." (ص 34)
        """.trimIndent()

        val parsed = ReadEraImportParser.parseTxt(raw, fallbackBookTitle = "Default", defaultCategory = "self_help")
        assertEquals(2, parsed.size)
        assertEquals("Atomic Habits", parsed[0].bookTitle)
        assertEquals("27", parsed[0].pageNumber)
        assertEquals("34", parsed[1].pageNumber)
        assertEquals("self_help", parsed[0].bookCategory)
    }

    @Test
    fun noteSignature_ignoresCaseAndExtraWhitespace() {
        val s1 = GraphLogic.noteSignature("Atomic Habits", "Make it   obvious")
        val s2 = GraphLogic.noteSignature("atomic habits ", "make it obvious")
        assertEquals(s1, s2)
    }
}
