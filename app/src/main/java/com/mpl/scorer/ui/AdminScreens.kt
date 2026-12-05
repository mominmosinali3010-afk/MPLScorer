@file:OptIn(ExperimentalMaterial3Api::class)

package com.mpl.scorer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mpl.scorer.data.Repo
import kotlinx.coroutines.launch

@Composable
fun AdminHomeScreen(
    onTeams: () -> Unit, onNewMatch: () -> Unit, onScore: (String) -> Unit,
    onExit: () -> Unit, onSignOut: () -> Unit
) {
    val matches by remember { Repo.matches() }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Admin panel") },
            navigationIcon = { TextButton(onClick = onExit) { Text("Viewer") } },
            actions = { TextButton(onClick = onSignOut) { Text("Logout") } }
        )
    }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onTeams, modifier = Modifier.weight(1f)) { Text("Teams & Players") }
                Button(onClick = onNewMatch, modifier = Modifier.weight(1f)) { Text("New match") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(matches.filter { it.status != "completed" }, key = { it.id }) { m ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${m.teamA} vs ${m.teamB}", fontWeight = FontWeight.Bold)
                                Text("${m.overs} overs · ${m.status}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (m.status == "upcoming") {
                                Button(onClick = { scope.launch { Repo.startMatch(m.id); onScore(m.id) } }) { Text("Start") }
                            } else {
                                Button(onClick = { onScore(m.id) }) { Text("Score") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeamsScreen(onBack: () -> Unit, onTeam: (String) -> Unit) {
    val teams by remember { Repo.teams() }.collectAsState(initial = emptyList())
    var name by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Scaffold(topBar = {
        TopAppBar(title = { Text("Teams") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(name, { name = it }, label = { Text("Navi team") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(onClick = {
                    if (name.isNotBlank()) { val n = name; name = ""; scope.launch { Repo.createTeam(n) } }
                }) { Text("Add") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(teams, key = { it.id }) { t ->
                    Card(onClick = { onTeam(t.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(t.name, Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun TeamScreen(teamId: String, onBack: () -> Unit) {
    val teams by remember { Repo.teams() }.collectAsState(initial = emptyList())
    val players by remember(teamId) { Repo.players(teamId) }.collectAsState(initial = emptyList())
    val teamName = teams.firstOrNull { it.id == teamId }?.name ?: "Team"
    var phone by remember { mutableStateOf("") }
    var pname by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Batsman") }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = {
        TopAppBar(title = { Text(teamName) }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(phone, { phone = it }, label = { Text("Player mobile number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pname, { pname = it }, label = { Text("Player naam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Picker("Role", listOf("Batsman", "Bowler", "All-rounder", "WK"), role) { role = it }
            Button(onClick = {
                scope.launch {
                    val r = Repo.addPlayer(teamId, phone, pname, role)
                    msg = r.exceptionOrNull()?.message ?: "Player add thayo"
                    if (r.isSuccess) { phone = ""; pname = "" }
                }
            }) { Text("Player add karo") }
            if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.labelMedium)
            HorizontalDivider()
            LazyColumn {
                items(players, key = { it.phone }) { p ->
                    ListItem(headlineContent = { Text(p.name) }, supportingContent = { Text("${p.role} · ${p.phone}") })
                }
            }
        }
    }
}

@Composable
fun NewMatchScreen(onBack: () -> Unit, onCreated: () -> Unit) {
    val teams by remember { Repo.teams() }.collectAsState(initial = emptyList())
    val names = teams.map { it.name }
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var overs by remember { mutableStateOf("10") }
    var toss by remember { mutableStateOf("") }
    var bat by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = {
        TopAppBar(title = { Text("New match") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Picker("Team A", names, a) { a = it; toss = ""; bat = "" }
            Picker("Team B", names, b) { b = it; toss = ""; bat = "" }
            OutlinedTextField(overs, { overs = it.filter(Char::isDigit) }, label = { Text("Overs") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            Picker("Toss winner", listOf(a, b).filter { it.isNotBlank() }, toss) { toss = it }
            Picker("Batting first", listOf(a, b).filter { it.isNotBlank() }, bat) { bat = it }
            Button(onClick = {
                when {
                    a.isBlank() || b.isBlank() || a == b -> err = "2 alag team pasand karo"
                    toss.isBlank() || bat.isBlank() -> err = "Toss ane batting pasand karo"
                    (overs.toIntOrNull() ?: 0) < 1 -> err = "Overs khota che"
                    else -> scope.launch { Repo.createMatch(a, b, overs.toInt(), toss, bat); onCreated() }
                }
            }) { Text("Match banavo") }
            if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun Picker(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$label: ${selected.ifBlank { "pasand karo" }}")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); open = false }) }
        }
    }
}
