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
        if (!_uiState.value.searching && !_uiState.value.importing) _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchPlatform(platform: String) {
        if (!_uiState.value.searching && !_uiState.value.importing)
            _uiState.update { it.copy(searchPlatform = platform, searchResults = emptyList(), searchMessage = null) }
    }

    fun searchGames() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank() || _uiState.value.searching || _uiState.value.importing) return
        _uiState.update { it.copy(searching = true, searchResults = emptyList(), searchMessage = null) }
        viewModelScope.launch {
            try {
                val results = repository.searchGames(query, _uiState.value.searchPlatform)
                _uiState.update { it.copy(searchResults = results,
                    searchMessage = if (results.isEmpty()) "No games found." else null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(searchMessage = "Search failed. Check your connection or try again later.") }
            } finally {
                _uiState.update { it.copy(searching = false) }
            }
        }
    }

    fun importGame(game: SearchGame) {
        if (_uiState.value.importing || _uiState.value.searching) return
        val existing = _uiState.value.games.find { if (game.source == "Steam") it.steamId == game.id else it.psrayId == game.id }
        if (existing != null && existing.achievements.isNotEmpty()) return
        _uiState.update { it.copy(importing = true, searchMessage = null) }
        viewModelScope.launch {
            try {
                var message: String? = null
                val achievements = try {
                    repository.achievements(game.source, game.id).also {
                        if (it.isEmpty()) message = "No achievements returned. You can add them manually."
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    message = "Achievement download failed. Game can be tracked manually or retried here."
                    emptyList()
                }
                val games = _uiState.value.games
                val current = games.find { if (game.source == "Steam") it.steamId == game.id else it.psrayId == game.id }
                if (current == null && existing == null) {
                    save(games + Game(UUID.randomUUID().toString(), game.title, game.platform, achievements,
                        steamId = game.id.takeIf { game.source == "Steam" }, psrayId = game.id.takeIf { game.source == "PlayStation" }, imageUrl = game.imageUrl))
                } else if (current != null && current.achievements.isEmpty()) {
                    save(games.map { if (it.id == current.id) it.copy(achievements = achievements, imageUrl = game.imageUrl.ifBlank { it.imageUrl }) else it })
                }
                _uiState.update { it.copy(searchMessage = message) }
            } finally { _uiState.update { it.copy(importing = false) } }
        }
    }

    fun refreshImages(gameId: String) {
        val game = _uiState.value.games.find { it.id == gameId } ?: return
        if (_uiState.value.importing || _uiState.value.searching) return
        val source = if (game.steamId != null) "Steam" else "PlayStation"
        val remoteId = game.steamId ?: game.psrayId ?: return
        _uiState.update { it.copy(importing = true) }
        viewModelScope.launch {
            try {
                val remote = repository.achievements(source, remoteId).associateBy { it.id }
                val cover = if (source == "Steam") steamCover(remoteId)
                    else repository.playStationCover(remoteId)
                updateGame(gameId) { current ->
                    current.copy(imageUrl = cover.ifBlank { current.imageUrl },
                        achievements = current.achievements.map { achievement ->
                            val image = remote[achievement.id]?.imageUrl.orEmpty()
                            achievement.copy(imageUrl = image.ifBlank { achievement.imageUrl })
                        })
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _uiState.update { it.copy(error = "Could not refresh images. Try again later.") }
            } finally { _uiState.update { it.copy(importing = false) } }
        }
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
