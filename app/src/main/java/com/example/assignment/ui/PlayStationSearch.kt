package com.example.assignment.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

// API reference: https://psray.net/docs/api?lang=en
class PlayStationSearch {
    suspend fun search(query: String): List<SearchGame> = withContext(Dispatchers.IO) {
        val term = URLEncoder.encode(query, "UTF-8")
        val data = readOnlineJson("https://api.psray.net/trophies?q=$term&lang=en&per_page=50").getJSONArray("data")
        (0 until data.length()).map { i ->
            val game = data.getJSONObject(i)
            val platforms = game.getJSONArray("platform")
            val platform = (0 until platforms.length()).joinToString(" / ") { platforms.getString(it) }
            SearchGame(game.getString("id"), game.optString("localized_name").ifBlank { game.getString("name") }, "PlayStation", platform, game.optString("icon_url"))
        }.distinctBy { it.id }
    }

    suspend fun cover(id: String): String = withContext(Dispatchers.IO) {
        require(id.isNotEmpty() && id.all { it.isDigit() })
        readOnlineJson("https://api.psray.net/trophies/$id?lang=en")
            .getJSONObject("data").getJSONObject("trophy_set").optString("icon_url")
    }

    suspend fun achievements(id: String): List<Achievement> = withContext(Dispatchers.IO) {
        require(id.all { it.isDigit() } && id.isNotEmpty())
        val groups = readOnlineJson("https://api.psray.net/trophies/$id?lang=en").getJSONObject("data").getJSONArray("groups")
        val result = mutableListOf<Achievement>()
        for (i in 0 until groups.length()) {
            val trophies = groups.getJSONObject(i).getJSONArray("trophies")
            for (j in 0 until trophies.length()) {
                val trophy = trophies.getJSONObject(j)
                result.add(Achievement("ps-${trophy.getString("id")}", trophy.optString("localized_name").ifBlank { trophy.getString("name") }, description = trophy.optString("localized_detail").ifBlank { trophy.optString("detail") }, type = trophy.optString("type"), imageUrl = trophy.optString("icon_url")))
            }
        }
        result.distinctBy { it.id }
    }
}

// Called only from Dispatchers.IO; both services use HTTPS and bounded timeouts.
internal fun readOnlineJson(address: String): JSONObject {
    val connection = URL(address).openConnection() as HttpsURLConnection
    try {
        connection.connectTimeout = 10000
        connection.readTimeout = 15000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/json")
        if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
    } finally { connection.disconnect() }
}
