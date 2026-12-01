package com.example.assignment.ui

data class Achievement(val id: String, val title: String, val completed: Boolean = false)

data class Game(val id: String, val title: String, val platform: String = "",
                val achievements: List<Achievement> = emptyList())

data class GameUiState(val games: List<Game> = emptyList(), val selectedGameId: String? = null,
                       val error: String? = null)
