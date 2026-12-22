package com.qabsi.app.model

import androidx.annotation.StringRes
import com.qabsi.app.R

enum class SourceType(val key: String, @StringRes val labelRes: Int) {
    BOOK("book", R.string.source_book),
    ARTICLE("article", R.string.source_article),
    VIDEO("video", R.string.source_video),
    PODCAST("podcast", R.string.source_podcast),
    FREE_NOTE("free_note", R.string.source_free_note);

    companion object {
        fun fromKey(key: String?): SourceType {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BOOK
        }
    }
}

enum class NoteType(val key: String, @StringRes val labelRes: Int) {
    IDEA("idea", R.string.type_idea),
    QUOTE("quote", R.string.type_quote),
    ACTION("action", R.string.type_action);

    companion object {
        fun fromKey(key: String?): NoteType {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: QUOTE
        }
    }
}

enum class BookCategory(val key: String, @StringRes val labelRes: Int) {
    SELF_HELP("self_help", R.string.cat_self_help),
    BUSINESS("business", R.string.cat_business),
    PSYCHOLOGY("psychology", R.string.cat_psychology),
    FICTION("fiction", R.string.cat_fiction),
    HISTORY("history", R.string.cat_history),
    PHILOSOPHY("philosophy", R.string.cat_philosophy),
    SCIENCE("science", R.string.cat_science),
    OTHER("other", R.string.cat_other);

    companion object {
        fun fromKey(key: String?): BookCategory {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OTHER
        }
    }
}

object UrlUtils {
    private val URL_REGEX = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)

    fun extractFirstUrl(text: String): String {
        return URL_REGEX.find(text)?.value?.trimEnd('.', ',', ';', ')', ']') ?: ""
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}

object TagUtils {
    private val SEPARATORS = Regex("[,،;\\n\\s]+")

    fun parseTags(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(SEPARATORS)
            .map { it.trim().trimStart('#').lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun normalizeRawTags(raw: String): String {
        return parseTags(raw).joinToString(",")
    }

    fun displayTags(normalized: String): List<String> {
        if (normalized.isBlank()) return emptyList()
        return normalized.split(",")
            .map { it.trim().trimStart('#') }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun toInputString(normalized: String): String {
        return displayTags(normalized).joinToString(", ")
    }
}
