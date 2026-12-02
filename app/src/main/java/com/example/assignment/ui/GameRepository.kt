package com.example.assignment.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

// Local storage and remote catalogue access are kept behind the repository.
class GameRepository(context: Context) {
    private val preferences = context.getSharedPreferences("achievement_hub", Context.MODE_PRIVATE)

    private val steam = SteamSearch()
    private val playStation = PlayStationSearch()
    suspend fun searchGames(query: String, source: String) = if (source == "Steam") steam.search(query) else playStation.search(query)
    suspend fun achievements(source: String, id: String) = if (source == "Steam") steam.achievements(id) else playStation.achievements(id)

    suspend fun playStationCover(id: String) = playStation.cover(id)

    fun loadGames(): List<Game> {
        val array = JSONArray(preferences.getString("games", "[]") ?: "[]")
        return (0 until array.length()).map { i ->
            val game = array.getJSONObject(i)
            val achievements = game.getJSONArray("achievements")
            Game(game.getString("id"), game.getString("title"), game.optString("platform"),
                (0 until achievements.length()).map { j ->
                    val a = achievements.getJSONObject(j)
                    Achievement(a.getString("id"), a.getString("title"), a.getBoolean("completed"), a.optString("description"), a.optString("type"), a.optString("imageUrl"))
                }, game.optString("steamId").takeIf { it.isNotBlank() }, game.optString("psrayId").takeIf { it.isNotBlank() }, game.optString("imageUrl"))
        }
    }

    fun saveGames(games: List<Game>) {
        val array = JSONArray()
        games.forEach { game ->
            val achievements = JSONArray()
            game.achievements.forEach { a ->
                achievements.put(JSONObject().put("id", a.id).put("title", a.title).put("completed", a.completed).put("description", a.description).put("type", a.type).put("imageUrl", a.imageUrl))
            }
            array.put(JSONObject().put("id", game.id).put("title", game.title)
                .put("platform", game.platform).put("achievements", achievements)
                .put("steamId", game.steamId ?: "").put("psrayId", game.psrayId ?: "").put("imageUrl", game.imageUrl))
        }
        check(preferences.edit().putString("games", array.toString()).commit()) { "Could not save games" }
    }
}
