package com.example.social

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest

enum class RankTier(
    val label: String,
    val minRating: Int,
    val color: Color,
    val bucketKey: String,
) {
    ROOKIE("Rookie", 0, Color(0xFF64748B), "rookie"),
    SHARPSHOOTER("Sharpshooter", 1000, Color(0xFF0284C7), "sharpshooter"),
    ACE("Ace", 1400, Color(0xFFD97706), "ace"),
    LEGEND("Legend", 1800, Color(0xFF7C3AED), "legend"),
}

object SkillRatingHelper {
    fun computeSkillRating(
        highScore: Int,
        wins: Int,
        matchesPlayed: Int,
        bestCombo: Int,
    ): Int {
        val base = 850
        val fromScore = (highScore.coerceAtLeast(0) * 0.45f).toInt().coerceAtMost(520)
        val fromWins = (wins.coerceAtLeast(0) * 32).coerceAtMost(420)
        val fromWinRate = if (matchesPlayed > 0) {
            ((wins.toFloat() / matchesPlayed.coerceAtLeast(1)) * 180f).toInt()
        } else 0
        val fromCombo = (bestCombo.coerceAtLeast(0) * 14).coerceAtMost(240)
        return (base + fromScore + fromWins + fromWinRate + fromCombo).coerceIn(500, 3500)
    }

    fun rankTierFor(rating: Int): RankTier = when {
        rating >= RankTier.LEGEND.minRating -> RankTier.LEGEND
        rating >= RankTier.ACE.minRating -> RankTier.ACE
        rating >= RankTier.SHARPSHOOTER.minRating -> RankTier.SHARPSHOOTER
        else -> RankTier.ROOKIE
    }

    /**
     * Generates a stable 6-character uppercase Friend Code derived from the user's UID
     * so players can easily share and look up each other without exposing emails.
     */
    fun deriveFriendCode(uid: String): String {
        if (uid.isBlank()) return ""
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        return buildString(6) {
            for (i in 0 until 6) {
                val idx = (digest[i].toInt() and 0xFF) % alphabet.length
                append(alphabet[idx])
            }
        }
    }
}

enum class LobbyTab {
    PLAY,
    ONLINE_LOBBY,
    FRIENDS,
}

@Keep
@IgnoreExtraProperties
data class PublicPlayerCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Shooter",
    val friendCode: String = "",
    val skillRating: Long = 850L,
    val rankTier: String = RankTier.ROOKIE.name,
    val totalWins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val displayName: String = "Friend",
    val friendCode: String = "",
    val skillRating: Long = 850L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "Shooter",
    val fromFriendCode: String = "",
    val fromSkill: Long = 850L,
    val toUid: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CoinGift(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "Friend",
    val toUid: String = "",
    val amount: Long = 0L,
    val note: String? = null,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class LobbyPeer(
    val clientId: String,
    val name: String,
    val skillRating: Int,
    val rankTier: RankTier,
    val uid: String? = null,
    val friendCode: String? = null,
    val searching: Boolean = true,
    val lastSeenMs: Long = System.currentTimeMillis(),
)

data class MatchInvite(
    val roomCode: String,
    val fromName: String,
    val fromUid: String?,
    val fromSkill: Int,
    val rounds: Int = 3,
)

data class SocialUiState(
    val selectedTab: LobbyTab = LobbyTab.PLAY,
    val myFriendCode: String = "",
    val mySkillRating: Int = 850,
    val myRankTier: RankTier = RankTier.ROOKIE,
    val isInOnlineLobby: Boolean = false,
    val isAutoMatchSearching: Boolean = false,
    val searchElapsedSec: Int = 0,
    val expandedToOpenPool: Boolean = false,
    val lobbyConnectionStatus: String = "Tap to enter the live lobby",
    val lobbyPeers: List<LobbyPeer> = emptyList(),
    val friends: List<FriendEntry> = emptyList(),
    val incomingRequests: List<FriendRequest> = emptyList(),
    val incomingGifts: List<CoinGift> = emptyList(),
    val friendCodeInput: String = "",
    val giftTargetFriend: FriendEntry? = null,
    val selectedGiftAmount: Int = 10,
    val giftNoteInput: String = "",
    val pendingInvite: MatchInvite? = null,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)
