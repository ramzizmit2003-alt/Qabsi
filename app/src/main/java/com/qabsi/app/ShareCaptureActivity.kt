package com.qabsi.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qabsi.app.model.UrlUtils
import com.qabsi.app.ui.QabsiViewModel
import com.qabsi.app.ui.components.NoteEditorForm
import com.qabsi.app.ui.theme.QabsiTheme

/**
 * Translucent Share Sheet overlay activity.
 * Receives text and URLs shared from ReadEra, browsers, or YouTube.
 */
class ShareCaptureActivity : ComponentActivity() {
    private val viewModel: QabsiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
        } else {
            ""
        }
        val detectedUrl = UrlUtils.extractFirstUrl(sharedText)

        setContent {
            QabsiTheme {
                val bookTitles by viewModel.bookTitles.collectAsStateWithLifecycle()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { /* consume clicks inside sheet */ }
                    ) {
                        NoteEditorForm(
                            initialQuote = sharedText,
                            initialUrl = detectedUrl,
                            existingBooks = bookTitles,
                            titleText = stringResource(R.string.save_to_qabsi),
                            saveButtonText = stringResource(R.string.save),
                            onCancel = { finish() },
                            onSave = { content, bookTitle, bookCategory, noteType, personalNote, pageNumber, rawTags, sourceType, sourceUrl ->
                                viewModel.saveNote(
                                    content = content,
                                    bookTitle = bookTitle,
                                    bookCategory = bookCategory,
                                    noteType = noteType,
                                    personalNote = personalNote,
                                    pageNumber = pageNumber,
                                    rawTags = rawTags,
                                    sourceType = sourceType,
                                    sourceUrl = sourceUrl,
                                    onSaved = {
                                        Toast.makeText(
                                            this@ShareCaptureActivity,
                                            getString(R.string.note_saved),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    }
                                )
                            },
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
