package com.qabsi.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.qabsi.app.MainActivity
import com.qabsi.app.R
import com.qabsi.app.data.QabsiDatabase
import com.qabsi.app.model.NoteType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QabsiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        scope.launch {
            try {
                renderWidgets(context, appWidgetManager, appWidgetIds, advanceIndex = false)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_SPARK) {
            val pendingResult = goAsync()
            scope.launch {
                try {
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, QabsiWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        renderWidgets(context, manager, ids, advanceIndex = true)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_NEXT_SPARK = "com.qabsi.app.ACTION_NEXT_SPARK"
        private const val PREFS_NAME = "qabsi_widget_prefs"
        private const val KEY_INDEX = "current_spark_index"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun triggerUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, QabsiWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            scope.launch {
                renderWidgets(context, manager, ids, advanceIndex = false)
            }
        }

        private suspend fun renderWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            advanceIndex: Boolean
        ) {
            val db = QabsiDatabase.getInstance(context)
            val notes = db.noteDao().getAllNotesSnapshot()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var currentIndex = prefs.getInt(KEY_INDEX, 0)

            val preferredNotes = if (notes.any { it.noteType != NoteType.QUOTE.key }) {
                notes
            } else {
                notes
            }

            val selectedNote = if (preferredNotes.isNotEmpty()) {
                if (advanceIndex) {
                    currentIndex = (currentIndex + 1) % preferredNotes.size
                    prefs.edit().putInt(KEY_INDEX, currentIndex).apply()
                } else {
                    currentIndex = currentIndex.coerceIn(0, preferredNotes.size - 1)
                }
                preferredNotes[currentIndex]
            } else {
                null
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val nextIntent = Intent(context, QabsiWidgetProvider::class.java).apply {
                action = ACTION_NEXT_SPARK
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                1,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.qabsi_widget)
                if (selectedNote != null) {
                    val typeLabel = context.getString(NoteType.fromKey(selectedNote.noteType).labelRes)
                    views.setTextViewText(
                        R.id.widget_badge,
                        "${context.getString(R.string.app_name)} • $typeLabel"
                    )
                    views.setTextViewText(R.id.widget_quote, "“${selectedNote.content}”")
                    val bookLine = if (selectedNote.pageNumber.isNotBlank()) {
                        "${selectedNote.bookTitle} • ${context.getString(R.string.page_short, selectedNote.pageNumber)}"
                    } else {
                        selectedNote.bookTitle
                    }
                    views.setTextViewText(R.id.widget_book, bookLine)
                } else {
                    views.setTextViewText(R.id.widget_badge, context.getString(R.string.app_name))
                    views.setTextViewText(R.id.widget_quote, context.getString(R.string.widget_empty_body))
                    views.setTextViewText(R.id.widget_book, context.getString(R.string.widget_empty_title))
                }
                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_next_btn, nextPending)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
