package com.qabsi.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.qabsi.app.R
import com.qabsi.app.data.NoteEntity
import com.qabsi.app.model.NoteType
import com.qabsi.app.model.TagUtils
import com.qabsi.app.review.DailyReviewReceiver
import com.qabsi.app.widget.QabsiWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    notes: List<NoteEntity>,
    bookTitles: List<String>,
    onExportClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onImportReadEraTxtClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val booksCount = remember(notes) {
        notes.map { it.bookTitle.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().size
    }
    val appliedCount = remember(notes) {
        notes.count { it.noteType == NoteType.ACTION.key && it.isActionDone }
    }
    val topicsCount = remember(notes) {
        notes.flatMap { TagUtils.displayTags(it.tags) }.distinct().size
    }

    val reviewPrefs = remember {
        context.getSharedPreferences(DailyReviewReceiver.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var reviewEnabled by remember {
        mutableStateOf(reviewPrefs.getBoolean(DailyReviewReceiver.KEY_ENABLED, false))
    }
    var reviewHour by remember {
        mutableIntStateOf(reviewPrefs.getInt(DailyReviewReceiver.KEY_HOUR, 9))
    }

    var widgetMode by remember { mutableStateOf(QabsiWidgetProvider.getWidgetMode(context)) }
    var widgetBook by remember { mutableStateOf(QabsiWidgetProvider.getWidgetBook(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reviewEnabled = true
            DailyReviewReceiver.scheduleDaily(context, reviewHour)
        } else {
            reviewEnabled = false
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(label = stringResource(R.string.stats_books), value = booksCount.toString(), modifier = Modifier.weight(1f))
                StatCard(label = stringResource(R.string.stats_notes), value = notes.size.toString(), modifier = Modifier.weight(1f))
                StatCard(label = stringResource(R.string.stats_applied), value = appliedCount.toString(), modifier = Modifier.weight(1f))
                StatCard(label = stringResource(R.string.stats_topics), value = topicsCount.toString(), modifier = Modifier.weight(1f))
            }
        }

        // Daily Review Reminder Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.review_settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.review_settings_enable),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = reviewEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        reviewEnabled = true
                                        DailyReviewReceiver.scheduleDaily(context, reviewHour)
                                    }
                                } else {
                                    reviewEnabled = false
                                    DailyReviewReceiver.cancelDaily(context)
                                }
                            }
                        )
                    }
                    if (reviewEnabled) {
                        Text(
                            text = stringResource(R.string.review_settings_time, reviewHour),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = reviewHour.toFloat(),
                            onValueChange = { reviewHour = it.toInt() },
                            onValueChangeFinished = {
                                DailyReviewReceiver.scheduleDaily(context, reviewHour)
                            },
                            valueRange = 6f..22f,
                            steps = 15
                        )
                    }
                    Text(
                        text = stringResource(R.string.review_settings_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Widget v2 Settings
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.widget_settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = widgetMode == QabsiWidgetProvider.MODE_ALL,
                            onClick = {
                                widgetMode = QabsiWidgetProvider.MODE_ALL
                                QabsiWidgetProvider.setWidgetConfig(context, widgetMode, widgetBook)
                            },
                            label = { Text(stringResource(R.string.widget_mode_all)) }
                        )
                        FilterChip(
                            selected = widgetMode == QabsiWidgetProvider.MODE_ACTIONS,
                            onClick = {
                                widgetMode = QabsiWidgetProvider.MODE_ACTIONS
                                QabsiWidgetProvider.setWidgetConfig(context, widgetMode, widgetBook)
                            },
                            label = { Text(stringResource(R.string.widget_mode_actions)) }
                        )
                        FilterChip(
                            selected = widgetMode == QabsiWidgetProvider.MODE_BOOK,
                            onClick = {
                                widgetMode = QabsiWidgetProvider.MODE_BOOK
                                if (widgetBook.isBlank() && bookTitles.isNotEmpty()) {
                                    widgetBook = bookTitles.first()
                                }
                                QabsiWidgetProvider.setWidgetConfig(context, widgetMode, widgetBook)
                            },
                            label = { Text(stringResource(R.string.widget_mode_book)) }
                        )
                    }
                    if (widgetMode == QabsiWidgetProvider.MODE_BOOK && bookTitles.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.widget_pick_book),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            bookTitles.forEach { title ->
                                FilterChip(
                                    selected = widgetBook == title,
                                    onClick = {
                                        widgetBook = title
                                        QabsiWidgetProvider.setWidgetConfig(
                                            context,
                                            QabsiWidgetProvider.MODE_BOOK,
                                            title
                                        )
                                    },
                                    label = { Text(title, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Backup & ReadEra Import
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.backup_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onImportReadEraTxtClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.import_readera_txt))
                    }
                    OutlinedButton(
                        onClick = onExportClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.export_json))
                    }
                    OutlinedButton(
                        onClick = onImportJsonClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.import_json))
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.readera_guide_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(stringResource(R.string.readera_step_1), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.readera_step_2), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.readera_step_3), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
