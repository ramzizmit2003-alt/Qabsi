package com.qabsi.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qabsi.app.R
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.BookCategory
import com.qabsi.app.model.NoteType
import com.qabsi.app.model.TagUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorForm(
    initialQuote: String = "",
    editingNote: NoteEntity? = null,
    existingBooks: List<String>,
    titleText: String,
    saveButtonText: String,
    onCancel: () -> Unit,
    onSave: (
        content: String,
        bookTitle: String,
        bookCategory: String,
        noteType: String,
        personalNote: String,
        pageNumber: String,
        rawTags: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var quote by remember(editingNote?.id, initialQuote) {
        mutableStateOf(editingNote?.content ?: initialQuote)
    }
    var bookTitle by remember(editingNote?.id) {
        mutableStateOf(editingNote?.bookTitle ?: "")
    }
    var category by remember(editingNote?.id) {
        mutableStateOf(BookCategory.fromKey(editingNote?.bookCategory))
    }
    var noteType by remember(editingNote?.id) {
        mutableStateOf(NoteType.fromKey(editingNote?.noteType))
    }
    var personalNote by remember(editingNote?.id) {
        mutableStateOf(editingNote?.personalNote ?: "")
    }
    var pageNumber by remember(editingNote?.id) {
        mutableStateOf(editingNote?.pageNumber ?: "")
    }
    var tagsInput by remember(editingNote?.id) {
        mutableStateOf(TagUtils.toInputString(editingNote?.tags ?: ""))
    }
    var errorMessage by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = quote,
            onValueChange = {
                quote = it
                errorMessage = null
            },
            label = { Text(stringResource(R.string.label_quote_text)) },
            placeholder = { Text(stringResource(R.string.hint_quote_text)) },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = bookTitle,
            onValueChange = {
                bookTitle = it
                errorMessage = null
            },
            label = { Text(stringResource(R.string.label_book_title)) },
            placeholder = { Text(stringResource(R.string.hint_book_title)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (existingBooks.isNotEmpty()) {
            val filteredSuggestions = existingBooks.filter {
                bookTitle.isBlank() || it.contains(bookTitle.trim(), ignoreCase = true)
            }.take(8)
            if (filteredSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredSuggestions.forEach { suggested ->
                        SuggestionChip(
                            onClick = { bookTitle = suggested },
                            label = { Text(suggested, maxLines = 1) }
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.label_note_type),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoteType.entries.forEach { item ->
                FilterChip(
                    selected = noteType == item,
                    onClick = { noteType = item },
                    label = { Text(stringResource(item.labelRes)) }
                )
            }
        }

        Text(
            text = stringResource(R.string.label_book_category),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BookCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(stringResource(cat.labelRes)) }
                )
            }
        }

        OutlinedTextField(
            value = tagsInput,
            onValueChange = { tagsInput = it },
            label = { Text(stringResource(R.string.label_tags)) },
            placeholder = { Text(stringResource(R.string.hint_tags)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = pageNumber,
            onValueChange = { pageNumber = it },
            label = { Text(stringResource(R.string.label_page_number)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = personalNote,
            onValueChange = { personalNote = it },
            label = { Text(stringResource(R.string.label_personal_note)) },
            placeholder = { Text(stringResource(R.string.hint_personal_note)) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        errorMessage?.let { errRes ->
            Text(
                text = stringResource(errRes),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.cancel))
            }
            Button(
                onClick = {
                    when {
                        quote.isBlank() -> errorMessage = R.string.error_empty_quote
                        bookTitle.isBlank() -> errorMessage = R.string.error_empty_book
                        else -> onSave(
                            quote,
                            bookTitle,
                            category.key,
                            noteType.key,
                            personalNote,
                            pageNumber,
                            tagsInput
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(saveButtonText)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
