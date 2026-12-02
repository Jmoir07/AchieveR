package com.example.assignment.ui

data class Achievement(val id: String, val title: String, val completed: Boolean = false)

data class Game(val id: String, val title: String, val platform: String = "",
                val achievements: List<Achievement> = emptyList(), val steamId: String? = null)

data class GameUiState(val games: List<Game> = emptyList(), 
                       val error: String? = null,
                       val searchQuery: String = "", val searching: Boolean = false,
                       val searchResults: List<SearchGame> = emptyList(),
                       val searchMessage: String? = null)
