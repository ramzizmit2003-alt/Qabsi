package com.qabsi.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qabsi.app.R
import com.qabsi.app.data.CardDisplayPrefs
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.BookCategory
import com.qabsi.app.model.NoteType
import com.qabsi.app.model.ReviewLogic
import com.qabsi.app.model.SourceType
import com.qabsi.app.model.TagUtils
import com.qabsi.app.model.UrlUtils
import com.qabsi.app.share.QuoteCardRenderer
import com.qabsi.app.share.QuoteCardStyle

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    dueReviewNotes: List<NoteEntity>,
    bookTitles: List<String>,
    searchQuery: String,
    selectedType: String?,
    selectedBook: String?,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (String?) -> Unit,
    onBookFilterChange: (String?) -> Unit,
    onEditNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onConvertToAction: (NoteEntity) -> Unit,
    onReviewRemembered: (NoteEntity) -> Unit,
    onReviewSnooze: (NoteEntity) -> Unit,
    cardDisplayPrefs: CardDisplayPrefs = CardDisplayPrefs(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<NoteEntity?>(null) }
    var shareTarget by remember { mutableStateOf<NoteEntity?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val filtered = remember(notes, searchQuery, selectedType, selectedBook) {
        val q = searchQuery.trim().lowercase().trimStart('#')
        notes.filter { note ->
            val matchType = selectedType == null || note.noteType == selectedType
            val matchBook = selectedBook == null || note.bookTitle.equals(selectedBook, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                note.content.lowercase().contains(q) ||
                note.bookTitle.lowercase().contains(q) ||
                note.personalNote.lowercase().contains(q) ||
                note.tags.lowercase().contains(q) ||
                note.sourceUrl.lowercase().contains(q)
            matchType && matchBook && matchQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (dueReviewNotes.isNotEmpty() && selectedBook == null && searchQuery.isBlank()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.review_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.review_banner_due, dueReviewNotes.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Button(
                        onClick = { showReviewDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.review_start))
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = null)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedType == null,
                onClick = { onTypeFilterChange(null) },
                label = { Text(stringResource(R.string.all)) }
            )
            NoteType.entries.forEach { t ->
                FilterChip(
                    selected = selectedType == t.key,
                    onClick = { onTypeFilterChange(if (selectedType == t.key) null else t.key) },
                    label = { Text(stringResource(t.labelRes)) }
                )
            }
        }

        if (bookTitles.size > 1 || selectedBook != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bookTitles.forEach { book ->
                    FilterChip(
                        selected = selectedBook == book,
                        onClick = { onBookFilterChange(if (selectedBook == book) null else book) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Book,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(book, maxLines = 1) }
                    )
                }
            }
        }

        if (notes.isEmpty()) {
            EmptyStateBox(
                title = stringResource(R.string.empty_notes_title),
                body = stringResource(R.string.empty_notes_body)
            )
        } else if (filtered.isEmpty()) {
            EmptyStateBox(
                title = stringResource(R.string.empty_search_title),
                body = stringResource(R.string.empty_search_body)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        displayPrefs = cardDisplayPrefs,
                        onEdit = { onEditNote(note) },
                        onDelete = { pendingDelete = note },
                        onShareCard = { shareTarget = note },
                        onConvertToAction = { onConvertToAction(note) },
                        onTagClick = { tag -> onSearchChange("#$tag") },
                        onOpenUrl = { url ->
                            try {
                                val normalized = UrlUtils.normalizeUrl(url)
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                            } catch (_: Exception) {
                            }
                        }
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(target)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    shareTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { shareTarget = null },
            title = { Text(stringResource(R.string.share_card_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "“${target.content}”",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4
                    )
                    Button(
                        onClick = {
                            try {
                                QuoteCardRenderer.shareQuoteCard(context, target, QuoteCardStyle.PAPER)
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.share_card_error),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            shareTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.share_card_paper))
                    }
                    OutlinedButton(
                        onClick = {
                            try {
                                QuoteCardRenderer.shareQuoteCard(context, target, QuoteCardStyle.OBSIDIAN_GOLD)
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.share_card_error),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            shareTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.share_card_dark))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { shareTarget = null }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showReviewDialog) {
        val currentDue = dueReviewNotes.firstOrNull()
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(stringResource(R.string.review_banner_title)) },
            text = {
                if (currentDue == null) {
                    Text(stringResource(R.string.review_all_caught_up))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = currentDue.bookTitle.ifBlank { stringResource(R.string.quick_notes_label) },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "“${currentDue.content}”",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (currentDue.personalNote.isNotBlank()) {
                            Text(
                                text = currentDue.personalNote,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val nextDays = ReviewLogic.nextIntervalDays(currentDue.reviewIntervalDays)
                        Text(
                            text = stringResource(R.string.review_interval_label, nextDays),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            },
            confirmButton = {
                if (currentDue != null) {
                    Button(
                        onClick = { onReviewRemembered(currentDue) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.review_remembered))
                    }
                } else {
                    TextButton(onClick = { showReviewDialog = false }) {
                        Text(stringResource(R.string.close))
                    }
                }
            },
            dismissButton = {
                if (currentDue != null) {
                    TextButton(onClick = { onReviewSnooze(currentDue) }) {
                        Text(stringResource(R.string.review_later))
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    note: NoteEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareCard: () -> Unit,
    onConvertToAction: () -> Unit,
    onTagClick: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    displayPrefs: CardDisplayPrefs = CardDisplayPrefs()
) {
    val type = NoteType.fromKey(note.noteType)
    val source = SourceType.fromKey(note.sourceType)
    val category = BookCategory.fromKey(note.bookCategory)
    val tags = remember(note.tags) { TagUtils.displayTags(note.tags) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val showTopRow = displayPrefs.showNoteType || displayPrefs.showSourceType || displayPrefs.showCategory
            if (showTopRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (displayPrefs.showNoteType) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (type == NoteType.ACTION) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = stringResource(type.labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (type == NoteType.ACTION) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (displayPrefs.showSourceType) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = stringResource(source.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (displayPrefs.showCategory) {
                        Text(
                            text = stringResource(category.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            Text(
                text = "“${note.content}”",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (displayPrefs.showReflection && note.personalNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = note.personalNote,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (displayPrefs.showLink && note.sourceUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                AssistChip(
                    onClick = { onOpenUrl(note.sourceUrl) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.open_link),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            if (displayPrefs.showTags && tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.forEach { tag ->
                        AssistChip(
                            onClick = { onTagClick(tag) },
                            label = {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val baseTitle = note.bookTitle.ifBlank { stringResource(R.string.quick_notes_label) }
                val pageText = if (note.pageNumber.isNotBlank()) {
                    stringResource(R.string.page_short, note.pageNumber)
                } else {
                    null
                }
                val bottomParts = listOfNotNull(
                    baseTitle.takeIf { displayPrefs.showBookTitle },
                    pageText.takeIf { displayPrefs.showPage }
                )
                val bookLine = bottomParts.joinToString(" • ")
                Text(
                    text = bookLine,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (type != NoteType.ACTION) {
                        IconButton(onClick = onConvertToAction, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Outlined.Bolt,
                                contentDescription = stringResource(R.string.mark_as_action),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = onShareCard, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.share),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.edit),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateBox(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
