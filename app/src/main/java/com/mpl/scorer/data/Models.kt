package com.mpl.scorer.data

data class Team(val id: String = "", val name: String = "")

data class Player(
    val phone: String = "",          // +919876543210 (document ID)
    val name: String = "",
    val role: String = "",
    val teamIds: List<String> = emptyList(),
    val uid: String = ""
)

data class Match(
    val id: String = "",
    val teamA: String = "",
    val teamB: String = "",
    val overs: Int = 10,
    val tossWinner: String = "",
    val battingTeam: String = "",
    val bowlingTeam: String = "",
    val status: String = "upcoming",      // upcoming | live | completed
    val innings: Int = 1,
    val runs: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val innings1Runs: Int = 0,
    val target: Int = 0,
    val striker: String = "",
    val nonStriker: String = "",
    val bowler: String = "",
    val currentOver: List<String> = emptyList(),
    val lastBallText: String = "",
    val winner: String = "",
    val result: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    // function (not property) so Firestore does not treat it as a field
    fun oversText(): String = "${legalBalls / 6}.${legalBalls % 6}"
}

data class Ball(
    val id: String = "",
    val innings: Int = 1,
    val seq: Long = 0,
    val over: Int = 0,
    val ballInOver: Int = 0,
    val batsman: String = "",
    val bowler: String = "",
    val runs: Int = 0,
    val extra: String = "",               // "", wd, nb, bye, lb
    val wicket: Boolean = false,
    val label: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
