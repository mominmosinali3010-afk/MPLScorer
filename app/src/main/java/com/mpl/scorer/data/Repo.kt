package com.mpl.scorer.data

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

object Repo {
    private val db get() = Firebase.firestore
    private val auth get() = Firebase.auth

    // ---------- live listeners (viewer + admin) ----------
    fun matches(): Flow<List<Match>> = callbackFlow {
        val reg = db.collection("matches")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { s, _ -> if (s != null) trySend(s.toObjects(Match::class.java)) }
        awaitClose { reg.remove() }
    }

    fun match(id: String): Flow<Match?> = callbackFlow {
        val reg = db.collection("matches").document(id)
            .addSnapshotListener { s, _ -> trySend(s?.toObject(Match::class.java)) }
        awaitClose { reg.remove() }
    }

    fun teams(): Flow<List<Team>> = callbackFlow {
        val reg = db.collection("teams").orderBy("name")
            .addSnapshotListener { s, _ -> if (s != null) trySend(s.toObjects(Team::class.java)) }
        awaitClose { reg.remove() }
    }

    fun players(teamId: String): Flow<List<Player>> = callbackFlow {
        val reg = db.collection("players").whereArrayContains("teamIds", teamId)
            .addSnapshotListener { s, _ -> if (s != null) trySend(s.toObjects(Player::class.java)) }
        awaitClose { reg.remove() }
    }

    suspend fun balls(matchId: String): List<Ball> =
        db.collection("matches").document(matchId).collection("balls")
            .orderBy("seq").get().await().toObjects(Ball::class.java)

    // ---------- admin: teams / players / matches ----------
    suspend fun createTeam(name: String) {
        val ref = db.collection("teams").document()
        ref.set(Team(ref.id, name.trim())).await()
    }

    suspend fun addPlayer(teamId: String, phoneInput: String, name: String, role: String): Result<Unit> {
        val phone = Scoring.normalizePhone(phoneInput)
            ?: return Result.failure(Exception("Mobile number khotu che"))
        val ref = db.collection("players").document(phone)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.exists()) {
                    tx.update(ref, "teamIds", FieldValue.arrayUnion(teamId))
                } else {
                    tx.set(ref, Player(phone, name.trim(), role, listOf(teamId)))
                }
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createMatch(teamA: String, teamB: String, overs: Int, tossWinner: String, battingFirst: String) {
        val ref = db.collection("matches").document()
        val bowling = if (battingFirst == teamA) teamB else teamA
        ref.set(
            Match(
                id = ref.id, teamA = teamA, teamB = teamB, overs = overs,
                tossWinner = tossWinner, battingTeam = battingFirst, bowlingTeam = bowling
            )
        ).await()
    }

    suspend fun startMatch(id: String) {
        db.collection("matches").document(id).update("status", "live").await()
    }

    // ---------- scoring (batch writes: work offline, no await) ----------
    fun setPlayers(m: Match, striker: String, nonStriker: String, bowler: String): Match {
        val updated = m.copy(striker = striker, nonStriker = nonStriker, bowler = bowler)
        db.collection("matches").document(m.id)
            .update("striker", striker, "nonStriker", nonStriker, "bowler", bowler)
        return updated
    }

    fun addBall(m: Match, runs: Int, extra: String, wicket: Boolean): Match {
        val ref = db.collection("matches").document(m.id)
        val ballRef = ref.collection("balls").document()
        val legal = Scoring.isLegal(extra)
        val ball = Ball(
            id = ballRef.id, innings = m.innings, seq = System.currentTimeMillis(),
            over = m.legalBalls / 6,
            ballInOver = if (legal) m.legalBalls % 6 + 1 else m.legalBalls % 6,
            batsman = m.striker, bowler = m.bowler,
            runs = runs, extra = extra, wicket = wicket,
            label = Scoring.label(runs, extra, wicket)
        )
        val updated = Scoring.apply(m, ball)
        db.batch().set(ballRef, ball).set(ref, updated).commit()
        return updated
    }

    suspend fun undo(m: Match): Match {
        val ref = db.collection("matches").document(m.id)
        val cur = balls(m.id).filter { it.innings == m.innings }
        if (cur.isEmpty()) return m
        val updated = Scoring.summarize(m, cur.dropLast(1))
        db.batch().delete(ref.collection("balls").document(cur.last().id)).set(ref, updated).commit()
        return updated
    }

    fun finishInnings(m: Match): Match {
        val updated = Scoring.finishInnings(m)
        db.collection("matches").document(m.id).set(updated)
        return updated
    }

    // ---------- auth ----------
    val signedIn: Boolean get() = auth.currentUser != null

    suspend fun isAdmin(): Boolean {
        val phone = auth.currentUser?.phoneNumber ?: return false
        return try {
            db.collection("admins").document(phone).get().await().exists()
        } catch (e: Exception) {
            false
        }
    }

    fun signOut() = auth.signOut()

    fun sendOtp(
        activity: Activity, phone: String,
        onCodeSent: (String) -> Unit, onDone: () -> Unit, onError: (String) -> Unit
    ) {
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(c: PhoneAuthCredential) = signIn(c, onDone, onError)
                override fun onVerificationFailed(e: FirebaseException) = onError(e.message ?: "OTP failed")
                override fun onCodeSent(id: String, t: PhoneAuthProvider.ForceResendingToken) = onCodeSent(id)
            }).build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyCode(verificationId: String, code: String, onDone: () -> Unit, onError: (String) -> Unit) =
        signIn(PhoneAuthProvider.getCredential(verificationId, code), onDone, onError)

    private fun signIn(c: PhoneAuthCredential, onDone: () -> Unit, onError: (String) -> Unit) {
        auth.signInWithCredential(c)
            .addOnSuccessListener { onDone() }
            .addOnFailureListener { onError(it.message ?: "Login failed") }
    }
}
