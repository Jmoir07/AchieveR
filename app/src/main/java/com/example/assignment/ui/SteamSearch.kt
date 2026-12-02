package com.example.assignment.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

data class SearchGame(val id: String, val title: String)

// Unofficial Steam Store search endpoint. No account or API key is required.
// Endpoint reference: https://github.com/koksny/SteamBIG/blob/main/docs/STEAM_API.md
class SteamSearch {
    suspend fun search(query: String): List<SearchGame> = withContext(Dispatchers.IO) {
        val term = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://store.steampowered.com/api/storesearch/?term=$term&l=english&cc=gb")
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
            val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val items = json.optJSONArray("items")
                ?: if (json.optInt("total", -1) == 0) return@withContext emptyList()
                else error("Unexpected Steam response")
            (0 until items.length()).mapNotNull { i ->
                val item = items.getJSONObject(i)
                val id = item.optString("id")
                val title = item.optString("name")
                if (id.isBlank() || title.isBlank() || (item.has("type") && item.optString("type") != "app")) null
                else SearchGame(id, title)
            }.distinctBy { it.id }
        } finally {
            connection.disconnect()
        }
    }
}
