package com.qabsi.app.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qabsi.app.R
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.GraphNode
import com.qabsi.app.model.GraphNodeKind
import com.qabsi.app.model.KnowledgeGraphData
import kotlin.math.hypot

@Composable
fun KnowledgeGraphScreen(
    notes: List<NoteEntity>,
    graphData: KnowledgeGraphData,
    showNoteNodes: Boolean,
    graphQuery: String,
    onToggleShowNotes: (Boolean) -> Unit,
    onGraphQueryChange: (String) -> Unit,
    onEditNote: (NoteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTopicsList by remember { mutableStateOf(false) }
    var selectedNode by remember(graphData) { mutableStateOf<GraphNode?>(null) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }

    if (notes.isEmpty()) {
        EmptyStateBox(
            title = stringResource(R.string.graph_empty_title),
            body = stringResource(R.string.graph_empty_body),
            modifier = modifier
        )
        return
    }

    val bookColor = MaterialTheme.colorScheme.primary
    val topicColor = MaterialTheme.colorScheme.secondary
    val noteColor = MaterialTheme.colorScheme.onSurfaceVariant
    val edgeColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = graphQuery,
            onValueChange = onGraphQueryChange,
            placeholder = { Text(stringResource(R.string.graph_search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (graphQuery.isNotEmpty()) {
                    IconButton(onClick = { onGraphQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = null)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !showTopicsList,
                onClick = { showTopicsList = false },
                label = { Text(stringResource(R.string.graph_view_visual)) }
            )
            FilterChip(
                selected = showTopicsList,
                onClick = { showTopicsList = true },
                label = { Text(stringResource(R.string.graph_view_topics)) }
            )
            if (!showTopicsList) {
                FilterChip(
                    selected = showNoteNodes,
                    onClick = { onToggleShowNotes(!showNoteNodes) },
                    label = { Text(stringResource(R.string.graph_show_notes)) }
                )
                TextButton(
                    onClick = {
                        panX = 0f
                        panY = 0f
                        zoom = 1f
                        selectedNode = null
                    }
                ) {
                    Text(stringResource(R.string.graph_reset))
                }
            }
        }

        if (showTopicsList) {
            TopicsListView(
                topicGroups = graphData.topicGroups,
                onEditNote = onEditNote
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = bookColor, label = stringResource(R.string.graph_legend_book))
                LegendDot(color = topicColor, label = stringResource(R.string.graph_legend_topic))
                if (showNoteNodes) {
                    LegendDot(color = noteColor, label = stringResource(R.string.graph_legend_note))
                }
            }

            Text(
                text = stringResource(R.string.graph_tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clipToBounds()
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                val nodeById = remember(graphData.nodes) {
                    graphData.nodes.associateBy { it.id }
                }

                val textPaint = remember(labelColor) {
                    Paint().apply {
                        isAntiAlias = true
                        textSize = 26f
                        color = labelColor.toArgb()
                        textAlign = Paint.Align.CENTER
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.45f, 3.0f)
                                panX += pan.x
                                panY += pan.y
                            }
                        }
                        .pointerInput(graphData.nodes, panX, panY, zoom) {
                            detectTapGestures { tap ->
                                val cx = size.width / 2f + panX
                                val cy = size.height / 2f + panY
                                val hit = graphData.nodes.minByOrNull { n ->
                                    hypot(tap.x - (cx + n.x * zoom), tap.y - (cy + n.y * zoom))
                                }
                                selectedNode = if (hit != null &&
                                    hypot(tap.x - (cx + hit.x * zoom), tap.y - (cy + hit.y * zoom)) < 68f
                                ) {
                                    hit
                                } else {
                                    null
                                }
                            }
                        }
                ) {
                    val cx = size.width / 2f + panX
                    val cy = size.height / 2f + panY
                    val activeId = selectedNode?.id

                    graphData.edges.forEach { edge ->
                        val from = nodeById[edge.fromId] ?: return@forEach
                        val to = nodeById[edge.toId] ?: return@forEach
                        val isHighlighted = activeId != null &&
                            (edge.fromId == activeId || edge.toId == activeId)
                        drawLine(
                            color = if (isHighlighted) bookColor else edgeColor.copy(alpha = 0.55f),
                            start = Offset(cx + from.x * zoom, cy + from.y * zoom),
                            end = Offset(cx + to.x * zoom, cy + to.y * zoom),
                            strokeWidth = if (isHighlighted) 5f else 2.4f
                        )
                    }

                    graphData.nodes.forEach { node ->
                        val pos = Offset(cx + node.x * zoom, cy + node.y * zoom)
                        val baseRadius = when (node.kind) {
                            GraphNodeKind.BOOK -> 26f
                            GraphNodeKind.TOPIC -> 20f
                            GraphNodeKind.NOTE -> 12f
                        }
                        val radius = (baseRadius * zoom).coerceIn(8f, 44f)
                        val fill = when (node.kind) {
                            GraphNodeKind.BOOK -> bookColor
                            GraphNodeKind.TOPIC -> topicColor
                            GraphNodeKind.NOTE -> noteColor
                        }
                        val isSelected = node.id == activeId
                        drawCircle(
                            color = fill,
                            radius = if (isSelected) radius + 7f else radius,
                            center = pos
                        )
                        if (isSelected) {
                            drawCircle(
                                color = fill.copy(alpha = 0.3f),
                                radius = radius + 16f,
                                center = pos,
                                style = Stroke(width = 4f)
                            )
                        }
                        if (node.kind != GraphNodeKind.NOTE || isSelected) {
                            val short = if (node.label.length > 16) "${node.label.take(15)}…" else node.label
                            drawContext.canvas.nativeCanvas.drawText(
                                short,
                                pos.x,
                                pos.y + radius + 28f,
                                textPaint
                            )
                        }
                    }
                }
            }

            selectedNode?.let { node ->
                val linkedNotes = remember(node, notes) {
                    val idSet = node.linkedNoteIds.toSet()
                    notes.filter { it.id in idSet }
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = node.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.graph_links_count, linkedNotes.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        linkedNotes.take(3).forEach { n ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                onClick = { onEditNote(n) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${n.bookTitle}: ${n.content}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TopicsListView(
    topicGroups: Map<String, List<NoteEntity>>,
    onEditNote: (NoteEntity) -> Unit
) {
    if (topicGroups.isEmpty()) {
        EmptyStateBox(
            title = stringResource(R.string.graph_empty_title),
            body = stringResource(R.string.graph_empty_body)
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(topicGroups.entries.toList(), key = { it.key }) { (topic, topicNotes) ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#$topic",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        val bookCount = topicNotes.map { it.bookTitle.trim().lowercase() }.distinct().size
                        Text(
                            text = stringResource(R.string.graph_links_count, topicNotes.size) +
                                " • $bookCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    topicNotes.forEach { note ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            onClick = { onEditNote(note) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "“${note.content}”",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 3
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = note.bookTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
