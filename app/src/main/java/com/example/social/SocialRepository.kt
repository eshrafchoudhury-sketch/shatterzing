package com.example.social

import android.content.Context
import com.example.R
import com.example.account.OperationType
import com.example.account.handleFirestoreError
import com.example.game.LeaderboardEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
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
        check(!uid.isNullOrBlank()) { "Sign in with Google to use friends and coin sharing." }
        return uid
    }

    private fun sanitizeName(raw: String): String =
        raw.trim().ifBlank { "Shooter" }.take(18)

    suspend fun syncPublicPlayerCard(
        displayName: String,
        friendCode: String,
        skillRating: Int,
        totalWins: Int,
    ): Result<Unit> {
        var docPath = "public_players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("public_players").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            val cleanName = sanitizeName(displayName)
            val tier = SkillRatingHelper.rankTierFor(skillRating).name
            val clampedSkill = skillRating.coerceIn(0, 10_000).toLong()
            val clampedWins = totalWins.coerceIn(0, 1_000_000).toLong()

            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "friendCode" to friendCode,
                        "skillRating" to clampedSkill,
                        "rankTier" to tier,
                        "totalWins" to clampedWins,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "friendCode" to friendCode,
                        "skillRating" to clampedSkill,
                        "rankTier" to tier,
                        "totalWins" to clampedWins,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeFriends(expectedUid: String): Flow<List<FriendEntry>> = flow {
        val uid = requireUserId()
        check(uid == expectedUid)
        val path = "users/$uid/friends"
        emitAll(
            db.collection("users").document(uid).collection("friends")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeIncomingRequests(expectedUid: String): Flow<List<FriendRequest>> = flow {
        val uid = requireUserId()
        check(uid == expectedUid)
        val path = "friend_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("toUid", uid)
                .whereEqualTo("status", "PENDING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeIncomingGifts(expectedUid: String): Flow<List<CoinGift>> = flow {
        val uid = requireUserId()
        check(uid == expectedUid)
        val path = "coin_gifts"
        emitAll(
            db.collection(path)
                .whereEqualTo("toUid", uid)
                .whereEqualTo("status", "PENDING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendFriendRequestByCode(
        rawCode: String,
        myName: String,
        myFriendCode: String,
        mySkill: Int,
    ): Result<String> {
        val cleanCode = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleanCode.length !in 4..8) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character Friend Code."))
        }
        if (cleanCode == myFriendCode.uppercase()) {
            return Result.failure(IllegalArgumentException("That's your own Friend Code!"))
        }
        val path = "public_players"
        return try {
            requireUserId()
            val querySnap = db.collection(path)
                .whereEqualTo("friendCode", cleanCode)
                .limit(1)
                .get()
                .await()
            val targetDoc = querySnap.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No player found with code $cleanCode."))
            val targetUid = targetDoc.getString("userId").orEmpty()
            val targetName = targetDoc.getString("displayName") ?: "Player"
            sendFriendRequestToUid(targetUid, targetName, myName, myFriendCode, mySkill)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequestToUid(
        targetUid: String,
        targetName: String,
        myName: String,
        myFriendCode: String,
        mySkill: Int,
    ): Result<String> {
        var docPath = "friend_requests"
        return try {
            val uid = requireUserId()
            if (targetUid.isBlank() || targetUid == uid) {
                return Result.failure(IllegalArgumentException("Cannot send a friend request to yourself."))
            }
            val requestId = "${uid}_${targetUid}"
            val docRef = db.collection("friend_requests").document(requestId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to sanitizeName(myName),
                    "fromFriendCode" to myFriendCode.uppercase(),
                    "fromSkill" to mySkill.coerceIn(0, 10_000).toLong(),
                    "toUid" to targetUid,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success("Friend request sent to $targetName!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        request: FriendRequest,
        myName: String,
        myFriendCode: String,
        mySkill: Int,
    ): Result<Unit> {
        var docPath = "friend_requests/${request.id}"
        return try {
            val uid = requireUserId()
            val reqRef = db.collection("friend_requests").document(request.id)
            docPath = reqRef.path
            val myFriendRef = db.collection("users").document(uid).collection("friends").document(request.fromUid)
            val theirFriendRef = db.collection("users").document(request.fromUid).collection("friends").document(uid)

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                myFriendRef,
                mapOf(
                    "friendUid" to request.fromUid,
                    "displayName" to sanitizeName(request.fromName),
                    "friendCode" to request.fromFriendCode.uppercase(),
                    "skillRating" to request.fromSkill.coerceIn(0L, 10_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                theirFriendRef,
                mapOf(
                    "friendUid" to uid,
                    "displayName" to sanitizeName(myName),
                    "friendCode" to myFriendCode.uppercase(),
                    "skillRating" to mySkill.coerceIn(0, 10_000).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun declineFriendRequest(requestId: String): Result<Unit> {
        val docPath = "friend_requests/$requestId"
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId)
                .update(
                    mapOf(
                        "status" to "DECLINED",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/friends/$friendUid"
            val batch = db.batch()
            batch.delete(db.collection("users").document(uid).collection("friends").document(friendUid))
            batch.delete(db.collection("users").document(friendUid).collection("friends").document(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendCoinGift(
        friendUid: String,
        amount: Int,
        rawNote: String,
        myName: String,
    ): Result<Unit> {
        var docPath = "coin_gifts"
        return try {
            val uid = requireUserId()
            if (amount !in 5..500) {
                return Result.failure(IllegalArgumentException("Gift amount must be between 5 and 500 coins."))
            }
            val giftRef = db.collection("coin_gifts").document()
            docPath = giftRef.path
            val cleanNote = rawNote.trim().take(40).ifBlank { null }
            val payload = mutableMapOf<String, Any?>(
                "fromUid" to uid,
                "fromName" to sanitizeName(myName),
                "toUid" to friendUid,
                "amount" to amount.toLong(),
                "note" to cleanNote,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            giftRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimCoinGift(gift: CoinGift): Result<Int> {
        val docPath = "coin_gifts/${gift.id}"
        return try {
            requireUserId()
            val ref = db.collection("coin_gifts").document(gift.id)
            ref.update(
                mapOf(
                    "status" to "CLAIMED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(gift.amount.toInt().coerceIn(0, 500))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private var cachedLeaderboard: List<LeaderboardEntry> = emptyList()
    private var cachedLeaderboardAtMs: Long = 0L

    /**
     * Fetches up to 10 non-PII public player cards (cached 5 minutes in memory to keep
     * Firestore free-tier reads minimal).
     */
    suspend fun fetchTopLeaderboardPlayers(forceRefresh: Boolean = false): Result<List<LeaderboardEntry>> {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedLeaderboard.isNotEmpty() && now - cachedLeaderboardAtMs < 5 * 60 * 1000L) {
            return Result.success(cachedLeaderboard)
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in to view global rankings."))
        return try {
            val snap = db.collection("public_players")
                .orderBy("skillRating", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()
            val list = snap.documents.mapIndexed { idx, doc ->
                val docUid = doc.getString("userId").orEmpty()
                LeaderboardEntry(
                    rank = idx + 1,
                    userId = docUid,
                    displayName = doc.getString("displayName") ?: "Shooter",
                    skillRating = (doc.getLong("skillRating") ?: 850L).toInt(),
                    rankTier = doc.getString("rankTier") ?: "ROOKIE",
                    totalWins = (doc.getLong("totalWins") ?: 0L).toInt(),
                    isMe = docUid == uid,
                )
            }
            cachedLeaderboard = list
            cachedLeaderboardAtMs = now
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
