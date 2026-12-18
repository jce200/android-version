package com.example.androidversion

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Keeps the app's knowledge of beta builds up to date without app updates: downloads
 * Google's official release notes for the installed version, maps build IDs to labels
 * ("DP21.261204.009" -> "Beta 2") and caches the result, so it also works offline
 * afterwards.
 */
class ReleaseNotesRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("release_notes", Context.MODE_PRIVATE)

    /** Build ID -> label from earlier downloads. */
    fun cached(): Map<String, String> =
        prefs.getStringSet(KEY_BUILDS, emptySet()).orEmpty()
            .mapNotNull { e -> e.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            .toMap()

    /** Time of the last successful download (epoch millis), 0 if never. */
    fun lastChecked(): Long = prefs.getLong(KEY_CHECKED, 0L)

    /**
     * Downloads the release notes for [version] / [label] and merges them into the cache.
     * Returns the merged map, or null if no page could be downloaded.
     */
    suspend fun refresh(version: String, label: String): Map<String, String>? = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, String>()
        var anyPage = false
        for (url in ReleaseNotes.urlsFor(version, label)) {
            val page = runCatching { download(url) }.getOrNull() ?: continue
            anyPage = true
            val qpr = Regex("/qpr(\\d+)/").find(url)?.groupValues?.get(1)?.toIntOrNull()
            ReleaseNotes.parse(page, qpr).forEach { (id, l) -> found.putIfAbsent(id, l) }
        }
        if (!anyPage) return@withContext null
        val merged = cached() + found
        prefs.edit()
            .putStringSet(KEY_BUILDS, merged.map { (id, l) -> "$id=$l" }.toSet())
            .putLong(KEY_CHECKED, System.currentTimeMillis())
            .apply()
        merged
    }

    private fun download(url: String): String? {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Accept", "text/html,text/markdown;q=0.9,*/*;q=0.5")
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val KEY_BUILDS = "builds"
        const val KEY_CHECKED = "checked"
    }
}
