package com.qabsi.app.model

import com.qabsi.app.data.NoteEntity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class GraphNodeKind { BOOK, TOPIC, NOTE }

data class GraphNode(
    val id: String,
    val label: String,
    val kind: GraphNodeKind,
    val x: Float,
    val y: Float,
    val linkedNoteIds: List<Long>
)

data class GraphEdge(
    val fromId: String,
    val toId: String
)

data class KnowledgeGraphData(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>,
    val topicGroups: Map<String, List<NoteEntity>>
)

object GraphLogic {

    /**
     * Builds a clean, deterministic Knowledge Graph connecting:
     *  - Books (inner ring)
     *  - Shared / saved Topics (middle ring)
     *  - Notes (outer ring, optionally hidden when showNotes = false)
     */
    fun buildGraph(
        notes: List<NoteEntity>,
        showNotes: Boolean = true,
        query: String = ""
    ): KnowledgeGraphData {
        val q = query.trim().lowercase().trimStart('#')
        val activeNotes = if (q.isEmpty()) {
            notes
        } else {
            notes.filter {
                it.bookTitle.lowercase().contains(q) ||
                    it.tags.lowercase().contains(q) ||
                    it.content.lowercase().contains(q)
            }
        }

        if (activeNotes.isEmpty()) {
            return KnowledgeGraphData(emptyList(), emptyList(), emptyMap())
        }

        val topicGroups = linkedMapOf<String, MutableList<NoteEntity>>()
        val bookGroups = linkedMapOf<String, MutableList<NoteEntity>>()

        activeNotes.forEach { note ->
            val bookKey = note.bookTitle.trim()
            if (bookKey.isNotEmpty()) {
                bookGroups.getOrPut(bookKey) { mutableListOf() }.add(note)
            }
            TagUtils.displayTags(note.tags).forEach { tag ->
                topicGroups.getOrPut(tag.lowercase()) { mutableListOf() }.add(note)
            }
        }

        val nodes = mutableListOf<GraphNode>()
        val edges = mutableListOf<GraphEdge>()
        val edgeSet = mutableSetOf<Pair<String, String>>()

        fun addEdge(a: String, b: String) {
            val pair = if (a < b) a to b else b to a
            if (edgeSet.add(pair)) {
                edges.add(GraphEdge(a, b))
            }
        }

        val bookList = bookGroups.entries.toList()
        val bookRadius = if (bookList.size == 1) 0f else 135f
        bookList.forEachIndexed { idx, (bookTitle, bookNotes) ->
            val angle = (2.0 * PI * idx / bookList.size.coerceAtLeast(1)) - PI / 2.0
            nodes.add(
                GraphNode(
                    id = "book:$bookTitle",
                    label = bookTitle,
                    kind = GraphNodeKind.BOOK,
                    x = (bookRadius * cos(angle)).toFloat(),
                    y = (bookRadius * sin(angle)).toFloat(),
                    linkedNoteIds = bookNotes.map { it.id }
                )
            )
        }

        val sortedTopics = topicGroups.entries
            .sortedByDescending { it.value.size }
            .take(20)
        val topicRadius = 275f
        sortedTopics.forEachIndexed { idx, (tag, tagNotes) ->
            val angle = (2.0 * PI * idx / sortedTopics.size.coerceAtLeast(1)) - PI / 4.0
            val topicId = "topic:$tag"
            nodes.add(
                GraphNode(
                    id = topicId,
                    label = "#$tag",
                    kind = GraphNodeKind.TOPIC,
                    x = (topicRadius * cos(angle)).toFloat(),
                    y = (topicRadius * sin(angle)).toFloat(),
                    linkedNoteIds = tagNotes.map { it.id }
                )
            )
            tagNotes.forEach { n ->
                val bookId = "book:${n.bookTitle.trim()}"
                if (n.bookTitle.isNotBlank()) {
                    addEdge(bookId, topicId)
                }
            }
        }

        if (showNotes) {
            val visibleNotes = activeNotes.take(36)
            val noteRadius = 400f
            visibleNotes.forEachIndexed { idx, note ->
                val angle = (2.0 * PI * idx / visibleNotes.size.coerceAtLeast(1))
                val noteId = "note:${note.id}"
                val shortLabel = note.content.trim().take(24).let {
                    if (note.content.trim().length > 24) "$it…" else it
                }
                nodes.add(
                    GraphNode(
                        id = noteId,
                        label = shortLabel,
                        kind = GraphNodeKind.NOTE,
                        x = (noteRadius * cos(angle)).toFloat(),
                        y = (noteRadius * sin(angle)).toFloat(),
                        linkedNoteIds = listOf(note.id)
                    )
                )
                val tags = TagUtils.displayTags(note.tags).map { it.lowercase() }
                val attachedTopicIds = tags.mapNotNull { t ->
                    val tid = "topic:$t"
                    if (sortedTopics.any { it.key == t }) tid else null
                }
                if (attachedTopicIds.isNotEmpty()) {
                    attachedTopicIds.forEach { addEdge(noteId, it) }
                } else if (note.bookTitle.isNotBlank()) {
                    addEdge(noteId, "book:${note.bookTitle.trim()}")
                }
            }
        }

        val sortedTopicMap = linkedMapOf<String, List<NoteEntity>>()
        topicGroups.entries
            .sortedByDescending { it.value.size }
            .forEach { (k, v) -> sortedTopicMap[k] = v }

        return KnowledgeGraphData(nodes, edges, sortedTopicMap)
    }

    /** Computes a stable deduplication signature for JSON/TXT import. */
    fun noteSignature(bookTitle: String, content: String): String {
        return "${bookTitle.trim().lowercase()}::${content.trim().replace(Regex("\\s+"), " ").lowercase()}"
    }
}
