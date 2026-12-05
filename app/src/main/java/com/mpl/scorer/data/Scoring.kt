package com.mpl.scorer.data

data class BatRow(val name: String, val runs: Int, val balls: Int)
data class BowlRow(val name: String, val balls: Int, val runs: Int, val wickets: Int)

object Scoring {
    fun isLegal(extra: String) = extra != "wd" && extra != "nb"

    fun totalRuns(b: Ball) = b.runs + if (b.extra == "wd" || b.extra == "nb") 1 else 0

    fun label(runs: Int, extra: String, wicket: Boolean): String = when {
        wicket -> "W"
        extra == "wd" -> "Wd"
        extra == "nb" -> if (runs > 0) "Nb+$runs" else "Nb"
        extra == "bye" -> "B$runs"
        extra == "lb" -> "LB$runs"
        else -> "$runs"
    }

    fun text(b: Ball): String {
        val what = when {
            b.wicket -> "OUT!"
            b.extra == "wd" -> "Wide"
            b.extra == "nb" -> "No ball"
            b.extra == "bye" -> "Bye"
            b.extra == "lb" -> "Leg bye"
            b.runs == 4 -> "FOUR!"
            b.runs == 6 -> "SIX!"
            b.runs == 0 -> "Dot ball"
            else -> "${b.runs} run${if (b.runs > 1) "s" else ""}"
        }
        return if (b.bowler.isNotBlank() && b.batsman.isNotBlank())
            "${b.bowler} to ${b.batsman}: $what" else what
    }

    /** Apply one ball to the live summary. Pure function. */
    fun apply(m: Match, b: Ball): Match {
        val legal = isLegal(b.extra)
        val lb = m.legalBalls + if (legal) 1 else 0
        val overDone = legal && lb % 6 == 0
        var s = m.striker
        var n = m.nonStriker
        if (b.wicket) {
            s = ""
        } else if (b.runs % 2 == 1 && b.extra != "wd") {
            val t = s; s = n; n = t
        }
        if (overDone) { val t = s; s = n; n = t }
        return m.copy(
            runs = m.runs + totalRuns(b),
            wickets = m.wickets + if (b.wicket) 1 else 0,
            legalBalls = lb,
            striker = s,
            nonStriker = n,
            currentOver = if (overDone) emptyList() else m.currentOver + b.label,
            lastBallText = text(b)
        )
    }

    /** Rebuild runs/wickets/balls/over from a list of balls (used by Undo). */
    fun summarize(m: Match, balls: List<Ball>): Match {
        var runs = 0; var wk = 0; var lb = 0
        val cur = mutableListOf<String>()
        for (b in balls) {
            runs += totalRuns(b)
            if (b.wicket) wk++
            if (isLegal(b.extra)) lb++
            cur.add(b.label)
            if (isLegal(b.extra) && lb % 6 == 0) cur.clear()
        }
        return m.copy(
            runs = runs, wickets = wk, legalBalls = lb, currentOver = cur,
            lastBallText = balls.lastOrNull()?.let { text(it) } ?: ""
        )
    }

    fun finishInnings(m: Match): Match =
        if (m.innings == 1) {
            m.copy(
                innings1Runs = m.runs, target = m.runs + 1, innings = 2,
                runs = 0, wickets = 0, legalBalls = 0, currentOver = emptyList(),
                striker = "", nonStriker = "", bowler = "",
                battingTeam = m.bowlingTeam, bowlingTeam = m.battingTeam,
                lastBallText = "Innings break. Target ${m.runs + 1}"
            )
        } else {
            val (winner, result) = when {
                m.runs >= m.target -> m.battingTeam to "${m.battingTeam} won by ${10 - m.wickets} wickets"
                m.runs == m.target - 1 -> "" to "Match tied"
                else -> m.bowlingTeam to "${m.bowlingTeam} won by ${m.target - 1 - m.runs} runs"
            }
            m.copy(status = "completed", winner = winner, result = result, lastBallText = result)
        }

    fun batting(balls: List<Ball>): List<BatRow> {
        val map = LinkedHashMap<String, IntArray>()
        for (b in balls) {
            if (b.batsman.isBlank() || b.extra == "wd") continue
            val r = map.getOrPut(b.batsman) { IntArray(2) }
            if (b.extra == "" || b.extra == "nb") r[0] += b.runs
            if (b.extra != "nb") r[1] += 1
        }
        return map.map { BatRow(it.key, it.value[0], it.value[1]) }
    }

    fun bowling(balls: List<Ball>): List<BowlRow> {
        val map = LinkedHashMap<String, IntArray>()
        for (b in balls) {
            if (b.bowler.isBlank()) continue
            val r = map.getOrPut(b.bowler) { IntArray(3) }
            if (isLegal(b.extra)) r[0] += 1
            r[1] += if (b.extra == "bye" || b.extra == "lb") 0 else totalRuns(b)
            if (b.wicket) r[2] += 1
        }
        return map.map { BowlRow(it.key, it.value[0], it.value[1], it.value[2]) }
    }

    fun normalizePhone(input: String): String? {
        val t = input.trim()
        val digits = t.filter { it.isDigit() }
        if (digits.length < 10) return null
        return if (t.startsWith("+")) "+$digits" else "+91${digits.takeLast(10)}"
    }
}
