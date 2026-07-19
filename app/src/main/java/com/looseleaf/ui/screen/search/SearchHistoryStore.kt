package com.looseleaf.ui.screen.search

import android.content.Context
import android.content.SharedPreferences

/** Persistent, most-recent-first search query history. */
interface SearchHistoryStore {
    fun read(): List<String>
    fun record(query: String): List<String>
}

class SharedPreferencesSearchHistoryStore(context: Context) : SearchHistoryStore {
    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun read(): List<String> = preferences.getString(HISTORY_KEY, null)
        ?.split(SEPARATOR)
        ?.mapNotNull { encoded -> encoded.takeIf { it.isNotBlank() }?.let(UriCodec::decode) }
        .orEmpty()
        .take(MAX_HISTORY_SIZE)

    override fun record(query: String): List<String> {
        val normalized = query.trim()
        if (normalized.length < SearchViewModel.MIN_QUERY_LENGTH) return read()
        val updated = (listOf(normalized) + read().filterNot {
            it.equals(normalized, ignoreCase = true)
        }).take(MAX_HISTORY_SIZE)
        preferences.edit()
            .putString(HISTORY_KEY, updated.joinToString(SEPARATOR) { UriCodec.encode(it) })
            .apply()
        return updated
    }

    private object UriCodec {
        fun encode(value: String): String = android.net.Uri.encode(value)
        fun decode(value: String): String = android.net.Uri.decode(value)
    }

    private companion object {
        const val PREFERENCES_NAME = "search_history"
        const val HISTORY_KEY = "recent_queries"
        const val SEPARATOR = "\n"
        const val MAX_HISTORY_SIZE = 10
    }
}
