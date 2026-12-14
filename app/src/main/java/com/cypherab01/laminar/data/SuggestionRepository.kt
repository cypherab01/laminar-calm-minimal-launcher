package com.cypherab01.laminar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Google search suggestions for the search overlay, only when the user turned them on
 * (Settings → Search → Web suggestions, off by default). Sends just the typed text and the
 * phone's language to `suggestqueries.google.com`, no identifier or cookie. Results are cached
 * for the session so retyping or backspacing doesn't ask again.
 */
class SuggestionRepository {
    private val cache = object : LinkedHashMap<String, List<String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?) = size > CACHE_SIZE
    }

    suspend fun suggest(query: String): List<String> {
        val q = query.trim()
        if (q.length < MIN_CHARS) return emptyList()
        val key = q.lowercase()
        synchronized(cache) { cache[key] }?.let { return it }
        val result = withContext(Dispatchers.IO) { runCatching { fetch(q) }.getOrNull() } ?: return emptyList()
        synchronized(cache) { cache[key] = result }
        return result
    }

    private fun fetch(q: String): List<String> {
        val lang = Locale.getDefault().language.ifBlank { "en" }
        val url = "https://suggestqueries.google.com/complete/search?client=firefox&hl=$lang&q=" +
            URLEncoder.encode(q, "UTF-8")
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.useCaches = false
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            return parseSuggestions(body, q)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val MIN_CHARS = 2
        private const val CACHE_SIZE = 100
        private const val TIMEOUT_MS = 2500
        const val MAX_SUGGESTIONS = 4

        /**
         * Parses the `client=firefox` reply, `["query", ["s1", "s2", …]]`. Drops the query
         * itself (the "Search the web for …" row already covers it) and duplicates.
         */
        fun parseSuggestions(body: String, query: String): List<String> {
            val list = runCatching { JSONArray(body).getJSONArray(1) }.getOrNull() ?: return emptyList()
            val q = query.trim().lowercase()
            return (0 until list.length())
                .mapNotNull { list.optString(it).trim().takeIf(String::isNotEmpty) }
                .filter { it.lowercase() != q }
                .distinctBy { it.lowercase() }
                .take(MAX_SUGGESTIONS)
        }
    }
}
