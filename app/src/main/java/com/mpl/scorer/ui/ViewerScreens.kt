@file:OptIn(ExperimentalMaterial3Api::class)

package com.mpl.scorer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpl.scorer.data.*

const val TITLE = "MPL – Winter 2026"

@Composable
fun ViewerHomeScreen(onMatch: (String) -> Unit, onPoints: () -> Unit, onAdmin: () -> Unit) {
    val matches by remember { Repo.matches() }.collectAsState(initial = emptyList())
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Live", "Upcoming", "Completed")
    val statuses = listOf("live", "upcoming", "completed")

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(TITLE, maxLines = 1) },
            actions = {
                TextButton(onClick = onPoints) { Text("Points") }
                TextButton(onClick = onAdmin) { Text("Admin") }
            }
        )
    }) { pad ->
        Column(Modifier.padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
            }
            val list = matches.filter { it.status == statuses[tab] }
            if (list.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Koi ${tabs[tab].lowercase()} match nathi")
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(list, key = { it.id }) { m -> MatchCard(m) { onMatch(m.id) } }
                }
            }
        }
    }
}

@Composable
fun MatchCard(m: Match, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${m.teamA} vs ${m.teamB}", fontWeight = FontWeight.Bold)
            if (m.status != "upcoming") {
                Text("${m.battingTeam}: ${m.runs}/${m.wickets}  (${m.oversText()}/${m.overs} ov)")
                if (m.status == "live" && m.target > 0) Text("Target ${m.target}")
            }
            if (m.result.isNotEmpty()) Text(m.result)
            Text(m.status.uppercase(), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun MatchDetailScreen(matchId: String, onBack: () -> Unit) {
    val m by remember(matchId) { Repo.match(matchId) }.collectAsState(initial = null)
    var showCard by remember { mutableStateOf(false) }
    var balls by remember { mutableStateOf<List<Ball>>(emptyList()) }

    LaunchedEffect(showCard, m?.lastBallText) {
        if (showCard) balls = runCatching { Repo.balls(matchId) }.getOrDefault(emptyList())
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Match") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        val mm = m
        if (mm == null) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(
                Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${mm.teamA} vs ${mm.teamB}", style = MaterialTheme.typography.titleLarge)
                if (mm.status == "upcoming") {
                    Text("Match haji start nathi thayo")
                } else {
                    Text(mm.battingTeam, style = MaterialTheme.typography.titleMedium)
                    Text("${mm.runs}/${mm.wickets}", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    Text("Overs ${mm.oversText()} / ${mm.overs}")
                    if (mm.innings == 2 && mm.status == "live") {
                        Text("Target ${mm.target}: need ${mm.target - mm.runs} from ${mm.overs * 6 - mm.legalBalls} balls")
                    }
                    if (mm.currentOver.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            mm.currentOver.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
                        }
                    }
                    if (mm.striker.isNotBlank()) Text("Striker: ${mm.striker}")
                    if (mm.nonStriker.isNotBlank()) Text("Non-striker: ${mm.nonStriker}")
                    if (mm.bowler.isNotBlank()) Text("Bowler: ${mm.bowler}")
                    if (mm.lastBallText.isNotBlank()) Text(mm.lastBallText, fontWeight = FontWeight.Medium)
                }
                if (mm.result.isNotEmpty()) Text(mm.result, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (mm.status != "upcoming") {
                    Button(onClick = { showCard = !showCard }) { Text(if (showCard) "Scorecard chhupavo" else "Scorecard") }
                }
                if (showCard) Scorecard(balls, mm)
            }
        }
    }
}

@Composable
private fun Scorecard(balls: List<Ball>, m: Match) {
    val innings = balls.groupBy { it.innings }
    innings.toSortedMap().forEach { (inn, list) ->
        Text("Innings $inn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Batting", style = MaterialTheme.typography.labelLarge)
        Scoring.batting(list).forEach { Text("${it.name}  ${it.runs} (${it.balls})") }
        Text("Bowling", style = MaterialTheme.typography.labelLarge)
        Scoring.bowling(list).forEach {
            Text("${it.name}  ${it.balls / 6}.${it.balls % 6} ov  ${it.runs} runs  ${it.wickets} wkts")
        }
        HorizontalDivider()
    }
}

@Composable
fun PointsScreen(onBack: () -> Unit) {
    val matches by remember { Repo.matches() }.collectAsState(initial = emptyList())
    val table = remember(matches) {
        val map = LinkedHashMap<String, IntArray>() // P W L T
        matches.filter { it.status == "completed" }.forEach { m ->
            listOf(m.teamA, m.teamB).forEach { t ->
                val r = map.getOrPut(t) { IntArray(4) }
                r[0]++
                when {
                    m.winner == t -> r[1]++
                    m.winner.isEmpty() -> r[3]++
                    else -> r[2]++
                }
            }
        }
        map.entries.sortedByDescending { it.value[1] * 2 + it.value[3] }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Points table") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Text("Team", Modifier.weight(3f), fontWeight = FontWeight.Bold)
                listOf("P", "W", "L", "T", "Pts").forEach { Text(it, Modifier.weight(1f), fontWeight = FontWeight.Bold) }
            }
            HorizontalDivider()
            if (table.isEmpty()) Text("Haji koi match complete nathi thayo")
            table.forEach { (team, r) ->
                Row {
                    Text(team, Modifier.weight(3f))
                    listOf(r[0], r[1], r[2], r[3], r[1] * 2 + r[3]).forEach { Text("$it", Modifier.weight(1f)) }
                }
            }
        }
    }
}
