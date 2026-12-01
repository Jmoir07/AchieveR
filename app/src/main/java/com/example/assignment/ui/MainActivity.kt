package com.example.assignment.ui


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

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
    val game = state.games.find { it.id == state.selectedGameId }
    BackHandler(enabled = game != null) {
        viewModel.selectGame(null)
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Text("AchievementHub", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        state.error?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::clearError) { Text("Dismiss") }
        }
        if (game == null) {
            LibraryScreen(state.games, viewModel::addGame, viewModel::selectGame, viewModel::removeGame)
        } else {
            GameScreen(game, { viewModel.selectGame(null) },
                { title -> viewModel.addAchievement(game.id, title) },
                { id -> viewModel.toggleAchievement(game.id, id) },
                { id -> viewModel.removeAchievement(game.id, id) })
        }
    }
}

@Composable
fun ColumnScope.LibraryScreen(games: List<Game>, onAdd: (String, String) -> Unit,
                  onSelect: (String) -> Unit, onRemove: (String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var platform by rememberSaveable { mutableStateOf("") }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    Text("My games", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(value = title, onValueChange = { title = it },
        label = { Text("Game name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = platform, onValueChange = { platform = it },
        label = { Text("Platform (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Button(onClick = { onAdd(title, platform); title = ""; platform = "" }, enabled = title.isNotBlank()) {
        Text("Add game")
    }
    val completed = games.sumOf { it.achievements.count { a -> a.completed } }
    val total = games.sumOf { it.achievements.size }
    Text("Games: ${games.size} | Achievements: $completed/$total")
    Spacer(Modifier.height(8.dp))
    if (games.isEmpty()) Text("No games yet. Add a game above.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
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
        AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("Remove game?") },
            text = { Text("This will also remove its achievements and progress.") },
            confirmButton = { TextButton(onClick = { onRemove(id); deleteId = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancel") } })
    }
}

@Composable
fun ColumnScope.GameScreen(game: Game, onBack: () -> Unit, onAdd: (String) -> Unit,
               onToggle: (String) -> Unit, onRemove: (String) -> Unit) {
    var title by rememberSaveable(game.id) { mutableStateOf("") }
    var filter by rememberSaveable(game.id) { mutableStateOf("All") }
    TextButton(onClick = onBack) { Text("Back to games") }
    Text(game.title, style = MaterialTheme.typography.titleLarge)
    if (game.platform.isNotBlank()) Text(game.platform)
    GameProgress(game)
    OutlinedTextField(value = title, onValueChange = { title = it },
        label = { Text("Achievement name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Button(onClick = { onAdd(title); title = "" }, enabled = title.isNotBlank()) { Text("Add achievement") }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("All", "Completed", "Incomplete").forEach { option ->
            FilterChip(selected = filter == option, onClick = { filter = option }, label = { Text(option) })
        }
    }
    val visible = game.achievements.filter {
        when (filter) { "Completed" -> it.completed; "Incomplete" -> !it.completed; else -> true }
    }
    if (visible.isEmpty()) Text("No achievements to display.")
    LazyColumn(modifier = Modifier.weight(1f)) {
        items(visible, key = { it.id }) { achievement ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = achievement.completed, onCheckedChange = { onToggle(achievement.id) })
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
