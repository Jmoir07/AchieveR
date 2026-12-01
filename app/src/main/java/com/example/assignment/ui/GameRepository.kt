package com.example.assignment.ui

import android.content.Context
import com.example.assignment.ui.Achievement
import com.example.assignment.ui.Game
import org.json.JSONArray
import org.json.JSONObject

// Local storage only. Remote data can be introduced here in a later version.
class GameRepository(context: Context) {
    private val preferences = context.getSharedPreferences("achievement_hub", Context.MODE_PRIVATE)

    fun loadGames(): List<Game> {
        val array = JSONArray(preferences.getString("games", "[]") ?: "[]")
        return (0 until array.length()).map { i ->
            val game = array.getJSONObject(i)
            val achievements = game.getJSONArray("achievements")
            Game(
                game.getString("id"), game.getString("title"), game.optString("platform"),
                (0 until achievements.length()).map { j ->
                    val a = achievements.getJSONObject(j)
                    Achievement(a.getString("id"), a.getString("title"), a.getBoolean("completed"))
                })
        }
    }

    fun saveGames(games: List<Game>) {
        val array = JSONArray()
        games.forEach { game ->
            val achievements = JSONArray()
            game.achievements.forEach { a ->
                achievements.put(JSONObject().put("id", a.id).put("title", a.title).put("completed", a.completed))
            }
            array.put(JSONObject().put("id", game.id).put("title", game.title)
                .put("platform", game.platform).put("achievements", achievements))
        }
        check(preferences.edit().putString("games", array.toString()).commit()) { "Could not save games" }
    }
}
