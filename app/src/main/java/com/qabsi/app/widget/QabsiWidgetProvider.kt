package com.qabsi.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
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
        when (intent.action) {
            ACTION_NEXT_SPARK -> {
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

            ACTION_MARK_DONE -> {
                val noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L)
                if (noteId > 0L) {
                    val pendingResult = goAsync()
                    scope.launch {
                        try {
                            QabsiDatabase.getInstance(context)
                                .noteDao()
                                .markActionDoneById(noteId, System.currentTimeMillis())
                            val manager = AppWidgetManager.getInstance(context)
                            val ids = manager.getAppWidgetIds(
                                ComponentName(context, QabsiWidgetProvider::class.java)
                            )
                            if (ids.isNotEmpty()) {
                                renderWidgets(context, manager, ids, advanceIndex = false)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_NEXT_SPARK = "com.qabsi.app.ACTION_NEXT_SPARK"
        const val ACTION_MARK_DONE = "com.qabsi.app.ACTION_MARK_DONE"
        const val EXTRA_NOTE_ID = "extra_note_id"

        const val PREFS_NAME = "qabsi_widget_prefs"
        const val KEY_INDEX = "current_spark_index"
        const val KEY_MODE = "widget_mode"
        const val KEY_BOOK = "widget_book"

        const val MODE_ALL = "all"
        const val MODE_ACTIONS = "actions"
        const val MODE_BOOK = "book"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun setWidgetConfig(context: Context, mode: String, bookTitle: String = "") {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_MODE, mode)
                .putString(KEY_BOOK, bookTitle)
                .putInt(KEY_INDEX, 0)
                .apply()
            triggerUpdate(context)
        }

        fun getWidgetMode(context: Context): String {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_MODE, MODE_ALL) ?: MODE_ALL
        }

        fun getWidgetBook(context: Context): String {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_BOOK, "") ?: ""
        }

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
            val allNotes = db.noteDao().getAllNotesSnapshot()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = prefs.getString(KEY_MODE, MODE_ALL) ?: MODE_ALL
            val targetBook = prefs.getString(KEY_BOOK, "").orEmpty()
            var currentIndex = prefs.getInt(KEY_INDEX, 0)

            val filtered = when (mode) {
                MODE_ACTIONS -> allNotes.filter {
                    it.noteType == NoteType.ACTION.key && !it.isActionDone
                }
                MODE_BOOK -> if (targetBook.isNotBlank()) {
                    allNotes.filter { it.bookTitle.equals(targetBook, ignoreCase = true) }
                } else {
                    allNotes
                }
                else -> allNotes
            }

            val selectedNote = if (filtered.isNotEmpty()) {
                if (advanceIndex) {
                    currentIndex = (currentIndex + 1) % filtered.size
                    prefs.edit().putInt(KEY_INDEX, currentIndex).apply()
                } else {
                    currentIndex = currentIndex.coerceIn(0, filtered.size - 1)
                }
                filtered[currentIndex]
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

                    if (selectedNote.noteType == NoteType.ACTION.key && !selectedNote.isActionDone) {
                        val doneIntent = Intent(context, QabsiWidgetProvider::class.java).apply {
                            action = ACTION_MARK_DONE
                            putExtra(EXTRA_NOTE_ID, selectedNote.id)
                        }
                        val donePending = PendingIntent.getBroadcast(
                            context,
                            2,
                            doneIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setViewVisibility(R.id.widget_done_btn, View.VISIBLE)
                        views.setOnClickPendingIntent(R.id.widget_done_btn, donePending)
                    } else {
                        views.setViewVisibility(R.id.widget_done_btn, View.GONE)
                    }
                } else {
                    views.setTextViewText(R.id.widget_badge, context.getString(R.string.app_name))
                    views.setTextViewText(
                        R.id.widget_quote,
                        context.getString(
                            if (mode == MODE_ACTIONS) R.string.widget_empty_actions else R.string.widget_empty_body
                        )
                    )
                    views.setTextViewText(R.id.widget_book, context.getString(R.string.widget_empty_title))
                    views.setViewVisibility(R.id.widget_done_btn, View.GONE)
                }
                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_next_btn, nextPending)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
