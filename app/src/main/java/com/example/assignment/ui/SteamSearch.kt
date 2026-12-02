package com.example.assignment.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

data class SearchGame(val id: String, val title: String, val source: String = "Steam", val platform: String = "Steam", val imageUrl: String = "")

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
                else SearchGame(id, title, imageUrl = item.optString("tiny_image").ifBlank { steamCover(id) })
            }.distinctBy { it.id }
        } finally {
            connection.disconnect()
        }
    }
    // Community-documented endpoint: https://steamapi.xpaw.me/IPlayerService
    // Its availability without a key is not guaranteed.
    suspend fun achievements(id: String): List<Achievement> = withContext(Dispatchers.IO) {
        require(id.isNotEmpty() && id.all { it.isDigit() })
        val data = readOnlineJson("https://api.steampowered.com/IPlayerService/GetGameAchievements/v1/?appid=$id&language=english")
            .getJSONObject("response").getJSONArray("achievements")
        (0 until data.length()).map { i ->
            val a = data.getJSONObject(i)
            val name = a.getString("internal_name")
            Achievement("steam-$name", a.optString("localized_name").ifBlank { name }, description = a.optString("localized_desc"), imageUrl = steamIcon(id, a.optString("icon")))
        }.distinctBy { it.id }
    }
}

// Steam achievement icons may be filenames rather than complete URLs.
// Reference: https://jslth.github.io/steamr/reference/get_game_achievements.html
internal fun steamIcon(id: String, icon: String): String = when {
    icon.startsWith("https://") -> icon
    icon.matches(Regex("[A-Za-z0-9._-]+")) -> "https://cdn.akamai.steamstatic.com/steamcommunity/public/images/apps/$id/$icon"
    else -> ""
}

internal fun steamCover(id: String): String =
    if (id.isNotEmpty() && id.all { it.isDigit() })
        "https://cdn.akamai.steamstatic.com/steam/apps/$id/header.jpg" else ""
