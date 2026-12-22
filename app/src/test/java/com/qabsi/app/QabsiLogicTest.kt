package com.qabsi.app

import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.BookCategory
import com.qabsi.app.model.GraphLogic
import com.qabsi.app.model.GraphNodeKind
import com.qabsi.app.model.NoteType
import com.qabsi.app.model.TagUtils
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
    fun buildGraph_emptyNotesReturnsEmptyGraph() {
        val result = GraphLogic.buildGraph(emptyList())
        assertTrue(result.nodes.isEmpty())
        assertTrue(result.edges.isEmpty())
        assertTrue(result.topicGroups.isEmpty())
    }

    @Test
    fun buildGraph_linksTwoBooksViaSharedTopic() {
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

        val graph = GraphLogic.buildGraph(listOf(n1, n2))
        val books = graph.nodes.filter { it.kind == GraphNodeKind.BOOK }
        val topics = graph.nodes.filter { it.kind == GraphNodeKind.TOPIC }

        assertEquals(2, books.size)
        assertEquals(2, topics.size)
        assertEquals(2, graph.topicGroups["focus"]?.size)
        assertTrue(graph.edges.any { it.fromId == "book:Atomic Habits" && it.toId == "topic:focus" })
        assertTrue(graph.edges.any { it.fromId == "book:Deep Work" && it.toId == "topic:focus" })
    }

    @Test
    fun noteSignature_ignoresCaseAndExtraWhitespace() {
        val s1 = GraphLogic.noteSignature("Atomic Habits", "Make it   obvious")
        val s2 = GraphLogic.noteSignature("atomic habits ", "make it obvious")
        assertEquals(s1, s2)
    }
}
