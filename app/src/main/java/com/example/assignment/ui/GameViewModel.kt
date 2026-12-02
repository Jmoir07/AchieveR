package com.example.assignment.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState = _uiState.asStateFlow()
    private var storageAvailable = true

    init {
        try {
            _uiState.update { it.copy(games = repository.loadGames()) }
        } catch (e: Exception) {
            storageAvailable = false
            _uiState.update { it.copy(error = "Could not load saved games. Changes are disabled to protect your data.") }
        }
    }

    fun setSearchQuery(query: String) {
        if (!_uiState.value.searching) _uiState.update { it.copy(searchQuery = query) }
    }

    fun searchGames() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank() || _uiState.value.searching) return
        _uiState.update { it.copy(searching = true, searchResults = emptyList(), searchMessage = null) }
        viewModelScope.launch {
            try {
                val results = repository.searchGames(query)
                _uiState.update { it.copy(searchResults = results,
                    searchMessage = if (results.isEmpty()) "No games found." else null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(searchMessage = "Search failed. Check your internet connection and try again.") }
            } finally {
                _uiState.update { it.copy(searching = false) }
            }
        }
    }

    fun importGame(game: SearchGame) {
        if (_uiState.value.games.any { it.steamId == game.id }) return
        save(_uiState.value.games + Game(UUID.randomUUID().toString(), game.title,
            "Steam", steamId = game.id))
    }

    fun clearError() { _uiState.update { it.copy(error = null) } }

    private fun save(games: List<Game>) {
        if (!storageAvailable) {
            _uiState.update { it.copy(error = "Saved data is unavailable. Changes could not be saved.") }
            return
        }
        try {
            repository.saveGames(games)
            _uiState.update { it.copy(games = games, error = null) }
        } catch (e: Exception) {
            _uiState.update { it.copy(error = "Could not save changes.") }
        }
    }

    fun addGame(title: String, platform: String) {
        if (title.isBlank()) return
        save(_uiState.value.games + Game(UUID.randomUUID().toString(), title.trim(), platform.trim()))
    }

    fun removeGame(id: String) { save(_uiState.value.games.filterNot { it.id == id }) }

    private fun updateGame(id: String, transform: (Game) -> Game) {
        save(_uiState.value.games.map { if (it.id == id) transform(it) else it })
    }

    fun addAchievement(gameId: String, title: String) {
        if (title.isBlank()) return
        updateGame(gameId) { it.copy(achievements = it.achievements + Achievement(UUID.randomUUID().toString(), title.trim())) }
    }

    fun toggleAchievement(gameId: String, achievementId: String) {
        updateGame(gameId) { game -> game.copy(achievements = game.achievements.map {
            if (it.id == achievementId) it.copy(completed = !it.completed) else it
        }) }
    }

    fun removeAchievement(gameId: String, achievementId: String) {
        updateGame(gameId) { game -> game.copy(achievements = game.achievements.filterNot { it.id == achievementId }) }
    }
}
