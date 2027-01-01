package com.example.account

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Shooter",
    val highScore: Long = 0L,
    val walletCoins: Long = 0L,
    val totalMatchesPlayed: Long = 0L,
    val totalWins: Long = 0L,
    val totalDiscsShot: Long = 0L,
    val bestCombo: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AccountUiState(
    val userId: String? = null,
    val email: String? = null,
    val displayName: String? = null,
    val isAuthLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedStatus: String = "Not signed in",
    val errorMessage: String? = null,
    val isAccountModalOpen: Boolean = false,
    val confirmDeleteOpen: Boolean = false,
) {
    val isSignedIn: Boolean
        get() = !userId.isNullOrBlank()
}
