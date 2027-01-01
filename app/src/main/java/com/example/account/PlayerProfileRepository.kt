package com.example.account

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class LocalProgressSnapshot(
    val displayName: String,
    val highScore: Int,
    val walletCoins: Int,
    val totalMatchesPlayed: Int,
    val totalWins: Int,
    val totalDiscsShot: Int,
    val bestCombo: Int,
)

class PlayerProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun sanitizeName(raw: String): String =
        raw.trim().ifBlank { "Shooter" }.take(18)

    fun observeProfile(expectedUserId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == expectedUserId) { "Signed-in account changed; cancelling stale observer." }
        val docPath = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, docPath)
                    }
                    throw error
                }
        )
    }

    suspend fun syncAndMergeProgress(
        local: LocalProgressSnapshot,
        authoritativeWalletOverride: Int? = null,
    ): Result<PlayerProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            val cleanName = sanitizeName(local.displayName)

            val merged = if (!existingSnap.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "highScore" to local.highScore.coerceIn(0, 10_000_000).toLong(),
                    "walletCoins" to local.walletCoins.coerceIn(0, 10_000_000).toLong(),
                    "totalMatchesPlayed" to local.totalMatchesPlayed.coerceIn(0, 1_000_000).toLong(),
                    "totalWins" to local.totalWins.coerceIn(0, 1_000_000).toLong(),
                    "totalDiscsShot" to local.totalDiscsShot.coerceIn(0, 100_000_000).toLong(),
                    "bestCombo" to local.bestCombo.coerceIn(0, 100_000).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
                PlayerProfile(
                    id = uid,
                    userId = uid,
                    displayName = cleanName,
                    highScore = (createPayload["highScore"] as Long),
                    walletCoins = (createPayload["walletCoins"] as Long),
                    totalMatchesPlayed = (createPayload["totalMatchesPlayed"] as Long),
                    totalWins = (createPayload["totalWins"] as Long),
                    totalDiscsShot = (createPayload["totalDiscsShot"] as Long),
                    bestCombo = (createPayload["bestCombo"] as Long),
                )
            } else {
                val remoteHigh = (existingSnap.getLong("highScore") ?: 0L).coerceAtLeast(0L)
                val remoteWallet = (existingSnap.getLong("walletCoins") ?: 0L).coerceAtLeast(0L)
                val remoteMatches = (existingSnap.getLong("totalMatchesPlayed") ?: 0L).coerceAtLeast(0L)
                val remoteWins = (existingSnap.getLong("totalWins") ?: 0L).coerceAtLeast(0L)
                val remoteDiscs = (existingSnap.getLong("totalDiscsShot") ?: 0L).coerceAtLeast(0L)
                val remoteBestCombo = (existingSnap.getLong("bestCombo") ?: 0L).coerceAtLeast(0L)

                val mergedName = if (cleanName == "Shooter") {
                    existingSnap.getString("displayName")?.takeIf { it.isNotBlank() }?.take(18) ?: cleanName
                } else {
                    cleanName
                }
                val mergedHigh = maxOf(remoteHigh, local.highScore.toLong()).coerceIn(0L, 10_000_000L)
                val mergedWallet = (authoritativeWalletOverride?.toLong() ?: maxOf(remoteWallet, local.walletCoins.toLong()))
                    .coerceIn(0L, 10_000_000L)
                val mergedMatches = maxOf(remoteMatches, local.totalMatchesPlayed.toLong()).coerceIn(0L, 1_000_000L)
                val mergedWins = maxOf(remoteWins, local.totalWins.toLong()).coerceIn(0L, 1_000_000L)
                val mergedDiscs = maxOf(remoteDiscs, local.totalDiscsShot.toLong()).coerceIn(0L, 100_000_000L)
                val mergedCombo = maxOf(remoteBestCombo, local.bestCombo.toLong()).coerceIn(0L, 100_000L)

                val updatePayload = mapOf(
                    "displayName" to mergedName,
                    "highScore" to mergedHigh,
                    "walletCoins" to mergedWallet,
                    "totalMatchesPlayed" to mergedMatches,
                    "totalWins" to mergedWins,
                    "totalDiscsShot" to mergedDiscs,
                    "bestCombo" to mergedCombo,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()

                PlayerProfile(
                    id = uid,
                    userId = uid,
                    displayName = mergedName,
                    highScore = mergedHigh,
                    walletCoins = mergedWallet,
                    totalMatchesPlayed = mergedMatches,
                    totalWins = mergedWins,
                    totalDiscsShot = mergedDiscs,
                    bestCombo = mergedCombo,
                )
            }

            Result.success(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProfile(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
