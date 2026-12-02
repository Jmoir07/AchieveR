package com.example.assignment.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = ViewModelProvider(this)[GameViewModel::class.java]
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AchievementApp(viewModel)
                }
            }
        }
    }
}

@Composable
fun AchievementApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()
    val nav = rememberNavController()

    // The header is included in each screen's scrollable content.
    val header: @Composable () -> Unit = {
        Text("AchievementHub", style = MaterialTheme.typography.headlineSmall)
        state.error?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::clearError) { Text("Dismiss") }
        }
    }

    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        NavHost(navController = nav, startDestination = "library", modifier = Modifier.fillMaxSize()) {
            composable("library") {
                LibraryScreen(state.games, viewModel::addGame,
                    { id -> nav.navigate("game/$id") }, viewModel::removeGame,
                    { nav.navigate("search") }, header)
            }
            composable("search") {
                SearchScreen(state, viewModel::setSearchQuery, viewModel::searchGames,
                    viewModel::importGame, { nav.popBackStack() }, header)
            }
            composable("game/{id}") { entry ->
                val game = state.games.find { it.id == entry.arguments?.getString("id") }
                if (game == null) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item { header() }
                        item { Text("Game unavailable.") }
                        item { TextButton(onClick = { nav.popBackStack() }) { Text("Back to games") } }
                    }
                } else {
                    GameScreen(game, { nav.popBackStack() },
                        { title -> viewModel.addAchievement(game.id, title) },
                        { id -> viewModel.toggleAchievement(game.id, id) },
                        { id -> viewModel.removeAchievement(game.id, id) }, header)
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    games: List<Game>,
    onAdd: (String, String) -> Unit,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onSearch: () -> Unit,
    header: @Composable () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var platform by rememberSaveable { mutableStateOf("") }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val completed = games.sumOf { it.achievements.count { a -> a.completed } }
    val total = games.sumOf { it.achievements.size }

    // A single list allows the form and game cards to scroll together.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { header() }
        item { Text("My games", style = MaterialTheme.typography.titleLarge) }
        item { Button(onClick = onSearch) { Text("Search Steam") } }
        item {
            OutlinedTextField(value = title, onValueChange = { title = it },
                label = { Text("Game name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = platform, onValueChange = { platform = it },
                label = { Text("Platform (optional)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(onClick = { onAdd(title, platform); title = ""; platform = "" },
                enabled = title.isNotBlank()) { Text("Add game") }
        }
        item { Text("Games: ${games.size} | Achievements: $completed/$total") }
        if (games.isEmpty()) {
            item { Text("No games yet. Add a game above.") }
        }
        items(games, key = { it.id }) { game ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium)
                    if (game.platform.isNotBlank()) Text(game.platform)
                    GameProgress(game)
                    Row {
                        Button(onClick = { onSelect(game.id) }) { Text("View") }
                        TextButton(onClick = { deleteId = game.id }) { Text("Remove") }
                    }
                }
            }
        }
    }

    deleteId?.let { id ->
        AlertDialog(onDismissRequest = { deleteId = null },
            title = { Text("Remove game?") },
            text = { Text("This will also remove its achievements and progress.") },
            confirmButton = {
                TextButton(onClick = { onRemove(id); deleteId = null }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) { Text("Cancel") }
            })
    }
}

@Composable
fun GameScreen(
    game: Game,
    onBack: () -> Unit,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
    header: @Composable () -> Unit
) {
    var title by rememberSaveable(game.id) { mutableStateOf("") }
    var filter by rememberSaveable(game.id) { mutableStateOf("All") }
    val visible = game.achievements.filter {
        when (filter) {
            "Completed" -> it.completed
            "Incomplete" -> !it.completed
            else -> true
        }
    }

    // All achievement screen content scrolls, including the input form.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { header() }
        item { TextButton(onClick = onBack) { Text("Back to games") } }
        item {
            Text(game.title, style = MaterialTheme.typography.titleLarge)
            if (game.platform.isNotBlank()) Text(game.platform)
            GameProgress(game)
        }
        item {
            OutlinedTextField(value = title, onValueChange = { title = it },
                label = { Text("Achievement name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(onClick = { onAdd(title); title = "" },
                enabled = title.isNotBlank()) { Text("Add achievement") }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("All", "Completed", "Incomplete").forEach { option ->
                    FilterChip(selected = filter == option,
                        onClick = { filter = option }, label = { Text(option) })
                }
            }
        }
        if (visible.isEmpty()) {
            item { Text("No achievements to display.") }
        }
        items(visible, key = { it.id }) { achievement ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = achievement.completed,
                    onCheckedChange = { onToggle(achievement.id) })
                Text(achievement.title, modifier = Modifier.weight(1f))
                TextButton(onClick = { onRemove(achievement.id) }) { Text("Remove") }
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun GameProgress(game: Game) {
    val total = game.achievements.size
    val completed = game.achievements.count { it.completed }
    val progress = if (total == 0) 0f else completed.toFloat() / total
    Text("$completed/$total completed (${(progress * 100).toInt()}%)")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
}


@Composable
fun SearchScreen(state: GameUiState, onQuery: (String) -> Unit, onSearch: () -> Unit,
                 onImport: (SearchGame) -> Unit, onBack: () -> Unit,
                 header: @Composable () -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { header() }
        item { TextButton(onClick = onBack) { Text("Back to games") } }
        item { Text("Search Steam", style = MaterialTheme.typography.titleLarge) }
        item {
            OutlinedTextField(value = state.searchQuery, onValueChange = onQuery,
                enabled = !state.searching, label = { Text("Game name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(onClick = onSearch, enabled = !state.searching && state.searchQuery.isNotBlank()) {
                Text("Search")
            }
        }
        if (state.searching) item { CircularProgressIndicator() }
        state.searchMessage?.let { message -> item { Text(message) } }
        item { Text("Import a title, then add achievements manually.") }
        items(state.searchResults, key = { it.id }) { game ->
            val added = state.games.any { it.steamId == game.id }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(game.title, modifier = Modifier.weight(1f))
                TextButton(onClick = { onImport(game) }, enabled = !added) {
                    Text(if (added) "Added" else "Add")
                }
            }
            HorizontalDivider()
        }
    }
}
