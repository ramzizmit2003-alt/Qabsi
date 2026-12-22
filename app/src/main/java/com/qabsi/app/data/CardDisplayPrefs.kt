package com.qabsi.app.data

import android.content.Context

data class CardDisplayPrefs(
    val showNoteType: Boolean = true,
    val showSourceType: Boolean = true,
    val showCategory: Boolean = true,
    val showReflection: Boolean = true,
    val showLink: Boolean = true,
    val showTags: Boolean = true,
    val showBookTitle: Boolean = true,
    val showPage: Boolean = true
) {
    companion object {
        private const val PREFS_NAME = "qabsi_display_prefs"
        private const val K_NOTE_TYPE = "show_note_type"
        private const val K_SOURCE_TYPE = "show_source_type"
        private const val K_CATEGORY = "show_category"
        private const val K_REFLECTION = "show_reflection"
        private const val K_LINK = "show_link"
        private const val K_TAGS = "show_tags"
        private const val K_BOOK_TITLE = "show_book_title"
        private const val K_PAGE = "show_page"

        fun load(context: Context): CardDisplayPrefs {
            val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return CardDisplayPrefs(
                showNoteType = p.getBoolean(K_NOTE_TYPE, true),
                showSourceType = p.getBoolean(K_SOURCE_TYPE, true),
                showCategory = p.getBoolean(K_CATEGORY, true),
                showReflection = p.getBoolean(K_REFLECTION, true),
                showLink = p.getBoolean(K_LINK, true),
                showTags = p.getBoolean(K_TAGS, true),
                showBookTitle = p.getBoolean(K_BOOK_TITLE, true),
                showPage = p.getBoolean(K_PAGE, true)
            )
        }

        fun save(context: Context, prefs: CardDisplayPrefs) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(K_NOTE_TYPE, prefs.showNoteType)
                .putBoolean(K_SOURCE_TYPE, prefs.showSourceType)
                .putBoolean(K_CATEGORY, prefs.showCategory)
                .putBoolean(K_REFLECTION, prefs.showReflection)
                .putBoolean(K_LINK, prefs.showLink)
                .putBoolean(K_TAGS, prefs.showTags)
                .putBoolean(K_BOOK_TITLE, prefs.showBookTitle)
                .putBoolean(K_PAGE, prefs.showPage)
                .apply()
        }
    }
}
