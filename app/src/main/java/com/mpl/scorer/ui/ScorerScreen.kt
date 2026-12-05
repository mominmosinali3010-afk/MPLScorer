@file:OptIn(ExperimentalMaterial3Api::class)

package com.mpl.scorer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpl.scorer.data.Match
import com.mpl.scorer.data.Repo
import kotlinx.coroutines.launch

@Composable
fun ScorerScreen(matchId: String, onBack: () -> Unit) {
    val remote by remember(matchId) { Repo.match(matchId) }.collectAsState(initial = null)
    var local by remember { mutableStateOf<Match?>(null) }
    LaunchedEffect(remote) { remote?.let { local = it } }
    val scope = rememberCoroutineScope()
    var showPlayers by remember { mutableStateOf(false) }
    var confirmEnd by remember { mutableStateOf(false) }

    val m = local
    Scaffold(topBar = {
        TopAppBar(title = { Text("Scorer") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        if (m == null) {
            Box(Modifier.fillMaxSize().padding(pad)) { CircularProgressIndicator() }
            return@Scaffold
        }
        val live = m.status == "live"
        fun ball(runs: Int, extra: String = "", wicket: Boolean = false) {
            if (!live) return
            local = Repo.addBall(m, runs, extra, wicket)
        }

        Column(
            Modifier.padding(pad).padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("${m.teamA} vs ${m.teamB}  ·  Innings ${m.innings}", style = MaterialTheme.typography.labelLarge)
            Text(m.battingTeam, style = MaterialTheme.typography.titleMedium)
            Text("${m.runs}/${m.wickets}", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            Text("Overs ${m.oversText()} / ${m.overs}" + if (m.innings == 2) "   ·   Target ${m.target}" else "")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                m.currentOver.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
            }
            Text("Striker: ${m.striker.ifBlank { "—" }}")
            Text("Non-striker: ${m.nonStriker.ifBlank { "—" }}")
            Text("Bowler: ${m.bowler.ifBlank { "—" }}")
            if (m.striker.isBlank() || m.nonStriker.isBlank() || m.bowler.isBlank()) {
                Text("Players set karo (striker, non-striker, bowler)", color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(onClick = { showPlayers = true }) { Text("Set players") }
            HorizontalDivider()

            if (!live) Text(m.result.ifBlank { "Match live nathi" }, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1, 2).forEach { r -> Button(onClick = { ball(r) }, modifier = Modifier.weight(1f)) { Text("$r") } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 4, 6).forEach { r -> Button(onClick = { ball(r) }, modifier = Modifier.weight(1f)) { Text("$r") } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { ball(0, wicket = true) }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) { Text("W") }
                Button(onClick = { ball(0, "wd") }, modifier = Modifier.weight(1f)) { Text("Wd") }
                Button(onClick = { ball(0, "nb") }, modifier = Modifier.weight(1f)) { Text("Nb") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ball(1, "bye") }, modifier = Modifier.weight(1f)) { Text("Bye 1") }
                OutlinedButton(onClick = { ball(1, "lb") }, modifier = Modifier.weight(1f)) { Text("LB 1") }
                OutlinedButton(
                    onClick = { scope.launch { local = Repo.undo(m) } },
                    modifier = Modifier.weight(1f)
                ) { Text("Undo") }
            }
            HorizontalDivider()
            if (live) {
                Button(onClick = { confirmEnd = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (m.innings == 1) "End innings" else "End match")
                }
            }
        }

        if (showPlayers) PlayersDialog(m, onDismiss = { showPlayers = false }) { s, n, b ->
            local = Repo.setPlayers(m, s, n, b); showPlayers = false
        }
        if (confirmEnd) AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text(if (m.innings == 1) "Innings puri karvi?" else "Match puri karvi?") },
            confirmButton = {
                TextButton(onClick = { local = Repo.finishInnings(m); confirmEnd = false }) { Text("Ha") }
            },
            dismissButton = { TextButton(onClick = { confirmEnd = false }) { Text("Na") } }
        )
    }
}

@Composable
private fun PlayersDialog(m: Match, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var s by remember { mutableStateOf(m.striker) }
    var n by remember { mutableStateOf(m.nonStriker) }
    var b by remember { mutableStateOf(m.bowler) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set players") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(s, { s = it }, label = { Text("Striker") }, singleLine = true)
                OutlinedTextField(n, { n = it }, label = { Text("Non-striker") }, singleLine = true)
                OutlinedTextField(b, { b = it }, label = { Text("Bowler") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(s.trim(), n.trim(), b.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
