package com.example.game

import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.credentials.CredentialManager
import com.example.account.AccountUiState
import com.example.account.LocalProgressSnapshot
import com.example.account.PlayerProfile
import com.example.account.PlayerProfileRepository
import com.example.account.attemptAutoSignIn
import com.example.account.onGoogleSignInClicked
import com.example.account.signOutSafely
import com.example.audio.SoundEngine
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.network.MatchmakingClient
import com.example.network.OnlineRoomClient
import com.example.social.CoinGift
import com.example.social.FriendEntry
import com.example.social.FriendRequest
import com.example.social.LobbyPeer
import com.example.social.LobbyTab
import com.example.social.MatchInvite
import com.example.social.RankTier
import com.example.social.SkillRatingHelper
import com.example.social.SocialRepository
import com.example.social.SocialUiState
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HeartRed
import com.example.ui.theme.LaserCyan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("clay_disc_blitz_prefs", Context.MODE_PRIVATE)
    private val soundEngine = SoundEngine(application)

    private val _uiState = MutableStateFlow(
        GameUiState(
            playerName = prefs.getString("player_name", "Shooter")?.ifBlank { "Shooter" } ?: "Shooter",
            highScore = prefs.getInt("high_score", 0),
            purchasedWalletCoins = prefs.getInt("purchased_wallet_coins", 0),
            lifetimeMatchesPlayed = prefs.getInt("lifetime_matches_played", 0),
            lifetimeWins = prefs.getInt("lifetime_wins", 0),
            lifetimeDiscsShot = prefs.getInt("lifetime_discs_shot", 0),
            lifetimeBestCombo = prefs.getInt("lifetime_best_combo", 0),
            inviteLinksCopiedTotal = prefs.getInt("invite_links_copied_total", 0),
            firstMatchCompleted = prefs.getBoolean("first_match_completed", false),
            firstMatchInviteCopied = prefs.getBoolean("first_match_invite_copied", false),
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val auth: FirebaseAuth = Firebase.auth
    private val credentialManager: CredentialManager = CredentialManager.create(application)
    private val profileRepository: PlayerProfileRepository = PlayerProfileRepository(application)
    private val socialRepository: SocialRepository = SocialRepository(application)
    private val growthManager: GrowthManager = GrowthManager(application)
    val growthState: StateFlow<GrowthUiState> = growthManager.state
    private var matchRng: Random = Random.Default
    private val dailyHitTiles = mutableListOf<String>()
    private var profileObserverJob: Job? = null
    private var friendsObserverJob: Job? = null
    private var requestsObserverJob: Job? = null
    private var giftsObserverJob: Job? = null
    private var searchTimerJob: Job? = null
    private var botLaunchJob: Job? = null
    private var botReadyJob: Job? = null
    private var botTauntReplyJob: Job? = null
    private var activeBotProfile: BotProfile? = null
    private var botEngine: BotOpponentEngine? = null
    private var activeObservedUid: String? = null
    private var autoStartOnMatchJoin = false

    private val initialSkillRating = SkillRatingHelper.computeSkillRating(
        highScore = _uiState.value.highScore,
        wins = _uiState.value.lifetimeWins,
        matchesPlayed = _uiState.value.lifetimeMatchesPlayed,
        bestCombo = _uiState.value.lifetimeBestCombo,
    )
    private val _socialState = MutableStateFlow(
        SocialUiState(
            mySkillRating = initialSkillRating,
            myRankTier = SkillRatingHelper.rankTierFor(initialSkillRating),
        )
    )
    val socialState: StateFlow<SocialUiState> = _socialState.asStateFlow()

    private val matchmakingClient = MatchmakingClient(
        scope = viewModelScope,
        onStatusChange = { connected, status, expandedOpen ->
            _socialState.update {
                it.copy(
                    isInOnlineLobby = connected || it.isInOnlineLobby,
                    expandedToOpenPool = expandedOpen,
                    lobbyConnectionStatus = status,
                )
            }
        },
        onPeersUpdated = { peers ->
            _socialState.update { it.copy(lobbyPeers = peers) }
        },
        onMatchFound = { roomCode, isHost, opponentPeer, rounds ->
            handleAutoMatchFound(roomCode, isHost, opponentPeer, rounds)
        },
        onInviteReceived = { invite ->
            handleIncomingInvite(invite)
        },
    )

    private val _accountState = MutableStateFlow(
        AccountUiState(
            userId = auth.currentUser?.uid,
            email = auth.currentUser?.email,
            displayName = auth.currentUser?.displayName,
            lastSyncedStatus = if (auth.currentUser != null) "Connected" else "Not signed in",
        )
    )
    val accountState: StateFlow<AccountUiState> = _accountState.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            onUserAuthenticated(user)
        } else {
            stopProfileObserver()
            _accountState.update {
                it.copy(
                    userId = null,
                    email = null,
                    displayName = null,
                    isAuthLoading = false,
                    isSyncing = false,
                    confirmDeleteOpen = false,
                    lastSyncedStatus = "Not signed in",
                )
            }
            _socialState.update {
                it.copy(
                    myFriendCode = "",
                    friends = emptyList(),
                    incomingRequests = emptyList(),
                    incomingGifts = emptyList(),
                    giftTargetFriend = null,
                )
            }
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
        syncGrowthToUiState()
    }

    private val billingManager = PlayBillingManager(
        context = application,
        onCoinsGranted = { amount, message ->
            val updatedWallet = _uiState.value.purchasedWalletCoins + amount
            prefs.edit().putInt("purchased_wallet_coins", updatedWallet).apply()
            soundEngine.play(SoundEngine.Effect.GOLD_SHATTER, volume = 0.8f)
            soundEngine.play(SoundEngine.Effect.COIN, volume = 0.8f, pitchRate = 1.15f)
            _uiState.update {
                it.copy(
                    purchasedWalletCoins = updatedWallet,
                    toastMessage = message,
                )
            }
            toastClearTimerSec = 3.0f
            syncCloudProgressNow(authoritativeWalletOverride = updatedWallet)
        },
        onBillingNotice = { message ->
            _uiState.update { it.copy(toastMessage = message) }
            toastClearTimerSec = 3.0f
        },
        onSpecialProductGranted = { productId ->
            when (productId) {
                PlayBillingManager.PRODUCT_STARTER_BUNDLE -> {
                    growthManager.grantStarterBundleRewards()
                    _uiState.update {
                        it.copy(highestOwnedWeapon = maxOf(it.highestOwnedWeapon, WeaponTier.SHOTGUN))
                    }
                    showToast("Starter Bundle unlocked: Shotgun + Diamond Reticle!")
                }
                PlayBillingManager.PRODUCT_VIP_SUPPORTER -> {
                    growthManager.grantVipSupporter()
                    showToast("VIP Supporter unlocked: +25% coins & Solar Crown!")
                }
                PlayBillingManager.PRODUCT_ZING_PASS -> {
                    growthManager.grantPassPremium()
                    showToast("Premium Zing Pass unlocked!")
                }
            }
            syncGrowthToUiState()
        },
    ).also { it.startConnection() }

    val billingState: StateFlow<BillingUiState> = billingManager.state

    private var onlineClient: OnlineRoomClient? = null

    private var nextEntityId = 1L
    private var spawnTimerSec = 0.65f
    private var windShiftTimerSec = 7.0f
    private var targetWind = 0f
    private var countdownAccumSec = 0f
    private var lastShotTimeMs = 0L
    private var lastSyncSentMs = 0L
    private var lastSecondAnnounced = LEVEL_DURATION_SECONDS
    private var ambientSpawnTimerSec = 0.8f
    private var toastClearTimerSec = 0f
    private var localFinishedMatch = false
    private var cachedAspectRatio = 0.56f // updated every frame from Canvas

    private val gravityNorm = 0.56f

    private fun getOrCreateOnlineClient(): OnlineRoomClient {
        onlineClient?.let { return it }
        return OnlineRoomClient(
            scope = viewModelScope,
            onConnectedToRoom = { roomCode, isHost ->
                handleRoomConnected(roomCode, isHost)
            },
            onMessageReceived = { type, payload ->
                handleOnlineMessage(type, payload)
            },
            onConnectionError = { msg ->
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.ERROR,
                        connectionMessage = msg,
                        toastMessage = msg,
                    )
                }
                toastClearTimerSec = 3.5f
            },
        ).also { onlineClient = it }
    }

    fun updatePlayerName(name: String) {
        val clean = name.take(18)
        _uiState.update { it.copy(playerName = clean) }
        prefs.edit().putString("player_name", clean.ifBlank { "Shooter" }).apply()
        val social = _socialState.value
        matchmakingClient.updateIdentity(
            name = clean.ifBlank { "Shooter" },
            skillRating = social.mySkillRating,
            uid = auth.currentUser?.uid,
            friendCode = social.myFriendCode.ifBlank { null },
            rounds = _uiState.value.totalRoundsOnline,
        )
    }

    fun updateJoinCodeInput(code: String) {
        val clean = code.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _uiState.update { it.copy(joinCodeInput = clean) }
    }

    fun selectTotalRounds(rounds: Int) {
        val clamped = rounds.coerceIn(1, 5)
        _uiState.update { it.copy(totalRoundsOnline = clamped) }
        val social = _socialState.value
        matchmakingClient.updateIdentity(
            name = _uiState.value.playerName.ifBlank { "Shooter" },
            skillRating = social.mySkillRating,
            uid = auth.currentUser?.uid,
            friendCode = social.myFriendCode.ifBlank { null },
            rounds = clamped,
        )
    }

    fun toggleMute() {
        val newMuted = !_uiState.value.isMuted
        soundEngine.isMuted = newMuted
        _uiState.update { it.copy(isMuted = newMuted) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun openCoinStore() {
        _uiState.update { it.copy(isCoinStoreOpen = true) }
        billingManager.startConnection()
    }

    fun closeCoinStore() {
        _uiState.update { it.copy(isCoinStoreOpen = false) }
    }

    fun refreshCoinStore() {
        billingManager.queryProducts()
        billingManager.queryExistingPurchases()
    }

    fun purchaseCoinPack(activity: Activity, productId: String) {
        billingManager.launchPurchase(activity, productId)
    }

    fun onAppResume() {
        billingManager.queryExistingPurchases()
    }

    // --- Account & Cloud Progress Sync ---

    fun openAccountModal() {
        _accountState.update { it.copy(isAccountModalOpen = true, errorMessage = null, confirmDeleteOpen = false) }
    }

    fun closeAccountModal() {
        _accountState.update { it.copy(isAccountModalOpen = false, errorMessage = null, confirmDeleteOpen = false) }
    }

    fun trySilentAutoSignIn(context: Context) {
        if (auth.currentUser != null) return
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onAuthSuccess = {
                // AuthStateListener handles starting cloud sync cleanly
            },
            onUnauthenticated = {
                // Stay in guest local mode silently
            },
        )
    }

    fun startGoogleSignIn(context: Context) {
        _accountState.update { it.copy(isAuthLoading = true, errorMessage = null) }
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = viewModelScope,
            onAuthSuccess = {
                _accountState.update { it.copy(isAuthLoading = false, errorMessage = null) }
                _uiState.update { it.copy(toastMessage = "Signed in! Syncing progress...") }
                toastClearTimerSec = 2.6f
            },
            onAuthCancelled = {
                _accountState.update { it.copy(isAuthLoading = false) }
            },
            onAuthError = { msg ->
                _accountState.update { it.copy(isAuthLoading = false, errorMessage = msg) }
            },
        )
    }

    fun syncCloudProgressNow(authoritativeWalletOverride: Int? = null) {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            _accountState.update { it.copy(isSyncing = true, errorMessage = null) }
            val current = _uiState.value
            val snapshot = LocalProgressSnapshot(
                displayName = current.playerName.ifBlank { auth.currentUser?.displayName ?: "Shooter" },
                highScore = current.highScore,
                walletCoins = current.purchasedWalletCoins,
                totalMatchesPlayed = current.lifetimeMatchesPlayed,
                totalWins = current.lifetimeWins,
                totalDiscsShot = current.lifetimeDiscsShot,
                bestCombo = current.lifetimeBestCombo,
            )
            profileRepository.syncAndMergeProgress(snapshot, authoritativeWalletOverride)
                .onSuccess { merged ->
                    applyMergedProfile(merged)
                    val stamp = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                    _accountState.update {
                        it.copy(isSyncing = false, lastSyncedStatus = "Cloud synced at $stamp", errorMessage = null)
                    }
                }
                .onFailure { error ->
                    _accountState.update {
                        it.copy(
                            isSyncing = false,
                            lastSyncedStatus = "Sync paused (offline)",
                            errorMessage = error.localizedMessage ?: "Couldn't sync progress right now.",
                        )
                    }
                }
        }
    }

    fun signOutAccount() {
        viewModelScope.launch {
            signOutSafely(
                credentialManager = credentialManager,
                beforeFirebaseSignOut = {
                    stopProfileObserver()
                },
            )
            _accountState.update {
                it.copy(
                    userId = null,
                    email = null,
                    displayName = null,
                    isAuthLoading = false,
                    isSyncing = false,
                    confirmDeleteOpen = false,
                    errorMessage = null,
                    lastSyncedStatus = "Not signed in",
                )
            }
            _uiState.update { it.copy(toastMessage = "Signed out. Local save remains active.") }
            toastClearTimerSec = 2.5f
        }
    }

    fun requestDeleteAccountData() {
        _accountState.update { it.copy(confirmDeleteOpen = true) }
    }

    fun cancelDeleteAccountData() {
        _accountState.update { it.copy(confirmDeleteOpen = false) }
    }

    fun confirmDeleteAccountData() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            _accountState.update { it.copy(isSyncing = true, confirmDeleteOpen = false, errorMessage = null) }
            stopProfileObserver()
            profileRepository.deleteProfile()
                .onSuccess {
                    signOutSafely(credentialManager)
                    _uiState.update { it.copy(toastMessage = "Cloud profile deleted and signed out.") }
                    toastClearTimerSec = 3.0f
                }
                .onFailure { error ->
                    _accountState.update {
                        it.copy(
                            isSyncing = false,
                            errorMessage = error.localizedMessage ?: "Failed to delete cloud profile.",
                        )
                    }
                }
        }
    }

    private fun onUserAuthenticated(user: FirebaseUser) {
        val uid = user.uid
        val derivedCode = SkillRatingHelper.deriveFriendCode(uid)
        val cur = _uiState.value
        val rating = SkillRatingHelper.computeSkillRating(
            highScore = cur.highScore,
            wins = cur.lifetimeWins,
            matchesPlayed = cur.lifetimeMatchesPlayed,
            bestCombo = cur.lifetimeBestCombo,
        )
        val tier = SkillRatingHelper.rankTierFor(rating)
        _accountState.update {
            it.copy(
                userId = uid,
                email = user.email,
                displayName = user.displayName,
                isAuthLoading = false,
                errorMessage = null,
            )
        }
        _socialState.update {
            it.copy(
                myFriendCode = derivedCode,
                mySkillRating = rating,
                myRankTier = tier,
            )
        }
        if (activeObservedUid != uid) {
            stopProfileObserver()
            activeObservedUid = uid
            syncCloudProgressNow()
            syncPublicCardIfSignedIn()
            matchmakingClient.connectAndWatchInvites(
                name = cur.playerName.ifBlank { user.displayName ?: "Shooter" },
                skillRating = rating,
                uid = uid,
                friendCode = derivedCode,
                rounds = cur.totalRoundsOnline,
                enterLobbyQueue = _socialState.value.isAutoMatchSearching,
            )
            profileObserverJob = viewModelScope.launch {
                profileRepository.observeProfile(uid)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        _accountState.update {
                            it.copy(
                                lastSyncedStatus = "Offline mode",
                                errorMessage = rootError.message ?: "Failed to observe cloud profile.",
                            )
                        }
                    }
                    .collect { profile ->
                        if (profile != null) {
                            applyMergedProfile(profile)
                        }
                    }
            }
            friendsObserverJob = viewModelScope.launch {
                socialRepository.observeFriends(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { friends ->
                        _socialState.update { it.copy(friends = friends) }
                    }
            }
            requestsObserverJob = viewModelScope.launch {
                socialRepository.observeIncomingRequests(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { requests ->
                        _socialState.update { it.copy(incomingRequests = requests) }
                    }
            }
            giftsObserverJob = viewModelScope.launch {
                socialRepository.observeIncomingGifts(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { gifts ->
                        _socialState.update { it.copy(incomingGifts = gifts) }
                    }
            }
        }
    }

    private fun stopProfileObserver() {
        profileObserverJob?.cancel()
        profileObserverJob = null
        friendsObserverJob?.cancel()
        friendsObserverJob = null
        requestsObserverJob?.cancel()
        requestsObserverJob = null
        giftsObserverJob?.cancel()
        giftsObserverJob = null
        activeObservedUid = null
    }

    private fun syncPublicCardIfSignedIn() {
        val uid = auth.currentUser?.uid ?: return
        val cur = _uiState.value
        val code = _socialState.value.myFriendCode.ifBlank { SkillRatingHelper.deriveFriendCode(uid) }
        val rating = SkillRatingHelper.computeSkillRating(
            highScore = cur.highScore,
            wins = cur.lifetimeWins,
            matchesPlayed = cur.lifetimeMatchesPlayed,
            bestCombo = cur.lifetimeBestCombo,
        )
        val tier = SkillRatingHelper.rankTierFor(rating)
        _socialState.update {
            it.copy(
                myFriendCode = code,
                mySkillRating = rating,
                myRankTier = tier,
            )
        }
        viewModelScope.launch {
            socialRepository.syncPublicPlayerCard(
                displayName = cur.playerName.ifBlank { auth.currentUser?.displayName ?: "Shooter" },
                friendCode = code,
                skillRating = rating,
                totalWins = cur.lifetimeWins,
            )
        }
    }

    // --- Skill-Based Online Lobby, Friends & Coin Sharing ---

    fun selectLobbyTab(tab: LobbyTab) {
        _socialState.update { it.copy(selectedTab = tab, errorMessage = null, infoMessage = null) }
        if (tab == LobbyTab.ONLINE_LOBBY && !_socialState.value.isAutoMatchSearching) {
            val cur = _uiState.value
            val social = _socialState.value
            matchmakingClient.connectAndWatchInvites(
                name = cur.playerName.ifBlank { "Shooter" },
                skillRating = social.mySkillRating,
                uid = auth.currentUser?.uid,
                friendCode = social.myFriendCode.ifBlank { null },
                rounds = cur.totalRoundsOnline,
                enterLobbyQueue = true,
            )
        }
    }

    fun startAutoMatchmaking() {
        val cur = _uiState.value
        val rating = SkillRatingHelper.computeSkillRating(
            highScore = cur.highScore,
            wins = cur.lifetimeWins,
            matchesPlayed = cur.lifetimeMatchesPlayed,
            bestCombo = cur.lifetimeBestCombo,
        )
        val tier = SkillRatingHelper.rankTierFor(rating)
        val code = auth.currentUser?.uid?.let { SkillRatingHelper.deriveFriendCode(it) }.orEmpty()
        _socialState.update {
            it.copy(
                selectedTab = LobbyTab.ONLINE_LOBBY,
                mySkillRating = rating,
                myRankTier = tier,
                myFriendCode = code,
                isAutoMatchSearching = true,
                isInOnlineLobby = true,
                searchElapsedSec = 0,
                expandedToOpenPool = false,
                lobbyConnectionStatus = "Searching ${tier.label} players...",
                errorMessage = null,
            )
        }
        startSearchTimer()
        matchmakingClient.connectAndWatchInvites(
            name = cur.playerName.ifBlank { "Shooter" },
            skillRating = rating,
            uid = auth.currentUser?.uid,
            friendCode = code.ifBlank { null },
            rounds = cur.totalRoundsOnline,
            enterLobbyQueue = true,
        )
    }

    fun stopAutoMatchmaking() {
        searchTimerJob?.cancel()
        searchTimerJob = null
        matchmakingClient.leaveLobbyQueue()
        _socialState.update {
            it.copy(
                isAutoMatchSearching = false,
                searchElapsedSec = 0,
                expandedToOpenPool = false,
                lobbyConnectionStatus = "Search paused",
            )
        }
    }

    private fun startSearchTimer() {
        searchTimerJob?.cancel()
        searchTimerJob = viewModelScope.launch {
            while (isActive && _socialState.value.isAutoMatchSearching) {
                delay(1000L)
                val nextElapsed = _socialState.value.searchElapsedSec + 1
                _socialState.update { it.copy(searchElapsedSec = nextElapsed) }
                if (nextElapsed >= BOT_FALLBACK_DELAY_SEC && _socialState.value.isAutoMatchSearching) {
                    launchBotQuickMatch()
                    return@launch
                }
            }
        }
    }

    private fun launchBotQuickMatch() {
        searchTimerJob?.cancel()
        searchTimerJob = null
        matchmakingClient.leaveLobbyQueue()
        val cur = _uiState.value
        val playerRating = _socialState.value.mySkillRating
        val profile = BotOpponentEngine.pickBotForSkill(playerRating)
        val engine = BotOpponentEngine(profile)
        activeBotProfile = profile
        botEngine = engine
        val roomCode = OnlineRoomClient.generateRoomCode(5)
        val botOpponent = OpponentSnapshot(
            name = profile.name,
            score = 0,
            lives = MAX_LIVES,
            userId = null,
            friendCode = null,
            skillRating = profile.skillRating,
            rankTier = profile.rankTier.name,
            isBot = true,
        )
        _socialState.update {
            it.copy(
                isAutoMatchSearching = false,
                searchElapsedSec = 0,
                expandedToOpenPool = false,
                lobbyConnectionStatus = "Match found!",
            )
        }
        _uiState.update {
            it.copy(
                phase = GamePhase.ROOM_WAITING,
                mode = GameMode.ONLINE_HOST,
                playerName = cur.playerName.ifBlank { "Shooter" },
                roomCode = roomCode,
                connectionState = ConnectionState.CONNECTED,
                connectionMessage = "Matched with ${profile.name} (${profile.rankTier.label})! Starting...",
                opponent = botOpponent,
            )
        }
        showToast("Quick Match found: ${profile.name}!")
        botLaunchJob?.cancel()
        botLaunchJob = viewModelScope.launch {
            delay(1150L)
            if (_uiState.value.phase == GamePhase.ROOM_WAITING && _uiState.value.opponent?.isBot == true) {
                engine.resetForNewMatch()
                resetRunState(
                    mode = GameMode.ONLINE_HOST,
                    roomCode = roomCode,
                    opponent = botOpponent,
                )
                beginCountdown(level = 1)
            }
        }
    }

    private fun clearBotSession() {
        botLaunchJob?.cancel()
        botLaunchJob = null
        botReadyJob?.cancel()
        botReadyJob = null
        botTauntReplyJob?.cancel()
        botTauntReplyJob = null
        activeBotProfile = null
        botEngine = null
    }

    fun challengeLobbyPeer(peer: LobbyPeer) {
        if (!_socialState.value.isInOnlineLobby && !_socialState.value.isAutoMatchSearching) {
            showToast("Connecting to lobby — try again in a moment.")
            startAutoMatchmaking()
            return
        }
        matchmakingClient.challengePeer(peer)
    }

    private fun handleAutoMatchFound(
        roomCode: String,
        isHost: Boolean,
        opponentPeer: LobbyPeer,
        rounds: Int,
    ) {
        searchTimerJob?.cancel()
        searchTimerJob = null
        autoStartOnMatchJoin = isHost
        _socialState.update {
            it.copy(
                isAutoMatchSearching = false,
                searchElapsedSec = 0,
                expandedToOpenPool = false,
                lobbyConnectionStatus = "Match found!",
            )
        }
        val cleanName = _uiState.value.playerName.ifBlank { if (isHost) "Host" else "Player 2" }
        _uiState.update {
            it.copy(
                phase = GamePhase.ROOM_WAITING,
                mode = if (isHost) GameMode.ONLINE_HOST else GameMode.ONLINE_GUEST,
                playerName = cleanName,
                totalRoundsOnline = rounds,
                roomCode = roomCode,
                connectionState = ConnectionState.CONNECTING,
                connectionMessage = "Matched with ${opponentPeer.name}! Launching...",
                opponent = OpponentSnapshot(
                    name = opponentPeer.name,
                    score = 0,
                    lives = MAX_LIVES,
                    userId = opponentPeer.uid,
                    friendCode = opponentPeer.friendCode,
                    skillRating = opponentPeer.skillRating,
                    rankTier = opponentPeer.rankTier.name,
                ),
            )
        }
        showToast("Matched with ${opponentPeer.name} (${opponentPeer.rankTier.label})!")
        val client = getOrCreateOnlineClient()
        if (isHost) {
            client.hostRoom(roomCode)
        } else {
            client.joinRoom(roomCode)
        }
    }

    private fun handleIncomingInvite(invite: MatchInvite) {
        if (_uiState.value.phase == GamePhase.PLAYING || _uiState.value.phase == GamePhase.COUNTDOWN) return
        soundEngine.play(SoundEngine.Effect.COIN, volume = 0.55f, pitchRate = 1.25f)
        _socialState.update { it.copy(pendingInvite = invite) }
        showToast("${invite.fromName} challenged you to a match!")
    }

    fun acceptMatchInvite(invite: MatchInvite) {
        _socialState.update { it.copy(pendingInvite = null) }
        stopAutoMatchmaking()
        autoStartOnMatchJoin = false
        _uiState.update {
            it.copy(
                joinCodeInput = invite.roomCode,
                totalRoundsOnline = invite.rounds,
            )
        }
        joinOnlineRoom()
    }

    fun dismissMatchInvite() {
        _socialState.update { it.copy(pendingInvite = null) }
    }

    fun inviteFriendToMatch(friend: FriendEntry) {
        stopAutoMatchmaking()
        val code = OnlineRoomClient.generateRoomCode(5)
        val cleanName = _uiState.value.playerName.ifBlank { "Host" }
        val rounds = _uiState.value.totalRoundsOnline
        autoStartOnMatchJoin = false
        _uiState.update {
            it.copy(
                phase = GamePhase.ROOM_WAITING,
                mode = GameMode.ONLINE_HOST,
                playerName = cleanName,
                roomCode = code,
                connectionState = ConnectionState.CONNECTING,
                connectionMessage = "Inviting ${friend.displayName}...",
                opponent = null,
            )
        }
        getOrCreateOnlineClient().hostRoom(code)
        matchmakingClient.sendFriendChallengeInvite(friend.friendUid, code, rounds)
        showToast("Invite sent to ${friend.displayName}!")
    }

    fun updateFriendCodeInput(raw: String) {
        val clean = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _socialState.update { it.copy(friendCodeInput = clean, errorMessage = null) }
    }

    fun sendFriendRequestByCode() {
        if (auth.currentUser == null) {
            _socialState.update { it.copy(errorMessage = "Sign in with Google to add friends.") }
            return
        }
        val code = _socialState.value.friendCodeInput.trim()
        if (code.length < 4) {
            _socialState.update { it.copy(errorMessage = "Enter a 6-character Friend Code.") }
            return
        }
        _socialState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            val cur = _uiState.value
            val social = _socialState.value
            socialRepository.sendFriendRequestByCode(
                rawCode = code,
                myName = cur.playerName.ifBlank { "Shooter" },
                myFriendCode = social.myFriendCode,
                mySkill = social.mySkillRating,
            ).onSuccess { msg ->
                _socialState.update { it.copy(isBusy = false, friendCodeInput = "", infoMessage = msg) }
                showToast(msg)
            }.onFailure { err ->
                _socialState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Could not add friend.") }
            }
        }
    }

    fun sendFriendRequestToPlayer(targetUid: String, targetName: String) {
        if (auth.currentUser == null) {
            openAccountModal()
            showToast("Sign in with Google to add friends!")
            return
        }
        if (targetUid == auth.currentUser?.uid) return
        if (_socialState.value.friends.any { it.friendUid == targetUid }) {
            showToast("$targetName is already your friend!")
            return
        }
        viewModelScope.launch {
            val cur = _uiState.value
            val social = _socialState.value
            socialRepository.sendFriendRequestToUid(
                targetUid = targetUid,
                targetName = targetName,
                myName = cur.playerName.ifBlank { "Shooter" },
                myFriendCode = social.myFriendCode,
                mySkill = social.mySkillRating,
            ).onSuccess { msg ->
                showToast(msg)
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Could not send friend request.")
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        _socialState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            val cur = _uiState.value
            val social = _socialState.value
            socialRepository.acceptFriendRequest(
                request = request,
                myName = cur.playerName.ifBlank { "Shooter" },
                myFriendCode = social.myFriendCode,
                mySkill = social.mySkillRating,
            ).onSuccess {
                _socialState.update { it.copy(isBusy = false) }
                soundEngine.play(SoundEngine.Effect.COIN, volume = 0.6f, pitchRate = 1.2f)
                showToast("${request.fromName} added as a friend!")
            }.onFailure { err ->
                _socialState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Failed to accept request.") }
            }
        }
    }

    fun declineFriendRequest(requestId: String) {
        viewModelScope.launch {
            socialRepository.declineFriendRequest(requestId)
        }
    }

    fun removeFriend(friendUid: String) {
        viewModelScope.launch {
            socialRepository.removeFriend(friendUid)
                .onSuccess { showToast("Friend removed.") }
                .onFailure { showToast("Could not remove friend.") }
        }
    }

    fun openGiftCoinsModal(friend: FriendEntry) {
        _socialState.update {
            it.copy(
                giftTargetFriend = friend,
                selectedGiftAmount = 10,
                giftNoteInput = "",
                errorMessage = null,
            )
        }
    }

    fun closeGiftCoinsModal() {
        _socialState.update { it.copy(giftTargetFriend = null, errorMessage = null) }
    }

    fun selectGiftAmount(amount: Int) {
        _socialState.update { it.copy(selectedGiftAmount = amount.coerceIn(5, 500), errorMessage = null) }
    }

    fun updateGiftNote(note: String) {
        _socialState.update { it.copy(giftNoteInput = note.take(40)) }
    }

    fun confirmSendCoinGift() {
        val target = _socialState.value.giftTargetFriend ?: return
        val amount = _socialState.value.selectedGiftAmount
        val note = _socialState.value.giftNoteInput
        val currentWallet = _uiState.value.purchasedWalletCoins
        if (currentWallet < amount) {
            _socialState.update { it.copy(errorMessage = "Not enough wallet coins! You have $currentWallet.") }
            return
        }
        val previousWallet = currentWallet
        val updatedWallet = (currentWallet - amount).coerceAtLeast(0)
        prefs.edit().putInt("purchased_wallet_coins", updatedWallet).apply()
        _uiState.update { it.copy(purchasedWalletCoins = updatedWallet) }
        _socialState.update { it.copy(isBusy = true, errorMessage = null) }

        viewModelScope.launch {
            socialRepository.sendCoinGift(
                friendUid = target.friendUid,
                amount = amount,
                rawNote = note,
                myName = _uiState.value.playerName.ifBlank { "Friend" },
            ).onSuccess {
                syncCloudProgressNow(authoritativeWalletOverride = updatedWallet)
                soundEngine.play(SoundEngine.Effect.GOLD_SHATTER, volume = 0.6f)
                _socialState.update { it.copy(isBusy = false, giftTargetFriend = null) }
                showToast("Sent $amount coins to ${target.displayName}!")
            }.onFailure { err ->
                // Refund locally if cloud gift write failed
                prefs.edit().putInt("purchased_wallet_coins", previousWallet).apply()
                _uiState.update { it.copy(purchasedWalletCoins = previousWallet) }
                _socialState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Gift failed. Coins refunded.") }
            }
        }
    }

    fun claimCoinGift(gift: CoinGift) {
        _socialState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            socialRepository.claimCoinGift(gift)
                .onSuccess { claimed ->
                    val updatedWallet = _uiState.value.purchasedWalletCoins + claimed
                    prefs.edit().putInt("purchased_wallet_coins", updatedWallet).apply()
                    _uiState.update { it.copy(purchasedWalletCoins = updatedWallet) }
                    _socialState.update { it.copy(isBusy = false) }
                    soundEngine.play(SoundEngine.Effect.GOLD_SHATTER, volume = 0.78f)
                    soundEngine.play(SoundEngine.Effect.COIN, volume = 0.78f, pitchRate = 1.2f)
                    showToast("Claimed +$claimed coins from ${gift.fromName}!")
                    syncCloudProgressNow(authoritativeWalletOverride = updatedWallet)
                }
                .onFailure { err ->
                    _socialState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Could not claim gift.") }
                }
        }
    }

    fun notifyCopiedFriendCode() {
        showToast("Friend Code copied!")
    }

    private fun showToast(message: String, durationSec: Float = 2.6f) {
        _uiState.update { it.copy(toastMessage = message) }
        toastClearTimerSec = durationSec
    }

    private fun applyMergedProfile(profile: PlayerProfile) {
        val current = _uiState.value
        val nextHigh = maxOf(current.highScore, profile.highScore.toInt())
        val nextWallet = profile.walletCoins.toInt().coerceAtLeast(0)
        val nextMatches = maxOf(current.lifetimeMatchesPlayed, profile.totalMatchesPlayed.toInt())
        val nextWins = maxOf(current.lifetimeWins, profile.totalWins.toInt())
        val nextDiscs = maxOf(current.lifetimeDiscsShot, profile.totalDiscsShot.toInt())
        val nextBestCombo = maxOf(current.lifetimeBestCombo, profile.bestCombo.toInt())
        val nextName = if (current.playerName.isBlank() || current.playerName == "Shooter") {
            profile.displayName.ifBlank { current.playerName }
        } else {
            current.playerName
        }

        prefs.edit()
            .putString("player_name", nextName.ifBlank { "Shooter" })
            .putInt("high_score", nextHigh)
            .putInt("purchased_wallet_coins", nextWallet)
            .putInt("lifetime_matches_played", nextMatches)
            .putInt("lifetime_wins", nextWins)
            .putInt("lifetime_discs_shot", nextDiscs)
            .putInt("lifetime_best_combo", nextBestCombo)
            .apply()

        _uiState.update {
            it.copy(
                playerName = nextName,
                highScore = nextHigh,
                purchasedWalletCoins = nextWallet,
                lifetimeMatchesPlayed = nextMatches,
                lifetimeWins = nextWins,
                lifetimeDiscsShot = nextDiscs,
                lifetimeBestCombo = nextBestCombo,
            )
        }
        val rating = SkillRatingHelper.computeSkillRating(nextHigh, nextWins, nextMatches, nextBestCombo)
        _socialState.update {
            it.copy(
                mySkillRating = rating,
                myRankTier = SkillRatingHelper.rankTierFor(rating),
            )
        }
    }

    private fun deductCoins(state: GameUiState, cost: Int): Pair<Int, Int> {
        val fromMatch = minOf(state.coins, cost)
        val remainingCost = cost - fromMatch
        val newMatchCoins = state.coins - fromMatch
        val newWalletCoins = (state.purchasedWalletCoins - remainingCost).coerceAtLeast(0)
        if (newWalletCoins != state.purchasedWalletCoins) {
            prefs.edit().putInt("purchased_wallet_coins", newWalletCoins).apply()
            syncCloudProgressNow(authoritativeWalletOverride = newWalletCoins)
        }
        return newMatchCoins to newWalletCoins
    }

    fun notifyCopiedRoomCode() {
        _uiState.update { it.copy(toastMessage = "Room code copied!") }
        toastClearTimerSec = 2.0f
    }

    fun notifyCopiedChallengeLink(fromSummary: Boolean = false) {
        val cur = _uiState.value
        val nextTotal = cur.inviteLinksCopiedTotal + 1
        val markFirstMatchCopied = cur.firstMatchInviteCopied || (cur.firstMatchCompleted && (fromSummary || cur.lifetimeMatchesPlayed >= 1))
        prefs.edit()
            .putInt("invite_links_copied_total", nextTotal)
            .putBoolean("first_match_invite_copied", markFirstMatchCopied)
            .apply()
        _uiState.update {
            it.copy(
                inviteLinksCopiedTotal = nextTotal,
                firstMatchInviteCopied = markFirstMatchCopied,
                toastMessage = "Challenge link copied! Plays on iPhone, Android & web.",
            )
        }
        toastClearTimerSec = 2.6f
        Log.i(
            "ShatterZingMetric",
            "challenge_link_copied total=$nextTotal fromSummary=$fromSummary firstMatchCompleted=${cur.firstMatchCompleted} firstMatchConverted=$markFirstMatchCopied",
        )
    }

    fun joinRoomFromDeepLink(rawCode: String?) {
        val code = rawCode?.trim()?.uppercase()?.filter { it.isLetterOrDigit() }.orEmpty()
        if (code.length !in 4..6) return
        _uiState.update { it.copy(joinCodeInput = code) }
        if (_uiState.value.phase == GamePhase.LOBBY) {
            joinOnlineRoom()
        }
    }

    fun sendTaunt(emoji: String) {
        val allowed = setOf("😂", "🎯", "😱", "🔥")
        if (emoji !in allowed) return
        val state = _uiState.value
        if (!state.isOnline) return
        soundEngine.play(SoundEngine.Effect.TICK, volume = 0.5f, pitchRate = 1.4f)
        if (state.opponent?.isBot == true) {
            val botName = state.opponent.name
            botTauntReplyJob?.cancel()
            botTauntReplyJob = viewModelScope.launch {
                delay(1200L + Random.nextLong(900L))
                if (_uiState.value.phase == GamePhase.PLAYING && _uiState.value.opponent?.isBot == true && Random.nextFloat() < 0.72f) {
                    val reply = when (emoji) {
                        "🔥" -> listOf("🎯", "🔥", "😱").random()
                        "😂" -> listOf("😂", "🎯").random()
                        else -> allowed.random()
                    }
                    soundEngine.play(SoundEngine.Effect.COIN, volume = 0.35f, pitchRate = 1.45f)
                    _uiState.update {
                        it.copy(
                            activeTaunt = ActiveTaunt(
                                id = nextEntityId++,
                                emoji = reply,
                                senderName = botName,
                            )
                        )
                    }
                }
            }
        } else {
            onlineClient?.send("taunt") {
                put("emoji", emoji)
                put("name", state.playerName.ifBlank { "Opponent" })
            }
        }
        _uiState.update {
            it.copy(
                activeTaunt = ActiveTaunt(
                    id = nextEntityId++,
                    emoji = emoji,
                    senderName = "You",
                    maxAgeSec = 1.2f,
                )
            )
        }
    }

    // --- Mode Launches ---

    fun startSoloMode() {
        clearBotSession()
        stopAutoMatchmaking()
        autoStartOnMatchJoin = false
        matchRng = Random.Default
        dailyHitTiles.clear()
        onlineClient?.disconnect(sendLeave = false)
        val arenaStartLevel = growthManager.state.value.selectedArenaLevel.coerceAtLeast(1)
        resetRunState(mode = GameMode.SOLO, roomCode = "", opponent = null, isDaily = false)
        beginCountdown(level = arenaStartLevel)
    }

    fun startDailyChallenge() {
        clearBotSession()
        stopAutoMatchmaking()
        autoStartOnMatchJoin = false
        val dateKey = DailyChallengeHelper.todayKey()
        matchRng = Random(DailyChallengeHelper.seedForDate(dateKey))
        dailyHitTiles.clear()
        onlineClient?.disconnect(sendLeave = false)
        growthManager.closeHub()
        resetRunState(mode = GameMode.SOLO, roomCode = "", opponent = null, isDaily = true)
        showToast("Daily Seeded Challenge ($dateKey) — Good luck!")
        beginCountdown(level = 2)
    }

    fun startQuickFirstShot() {
        growthManager.markOnboardingCompleted()
        syncGrowthToUiState()
        startSoloMode()
    }

    // --- Growth Hub Actions (0 API Cost) ---

    private fun syncGrowthToUiState() {
        val g = growthManager.state.value
        _uiState.update {
            it.copy(
                equippedSkin = g.equippedSkin,
                equippedShatter = g.equippedShatter,
                equippedReticle = g.equippedReticle,
                coinBoosterMatchesLeft = g.coinBoosterMatchesLeft,
                isVip = g.isVipSupporter,
                hasCompletedOnboarding = g.hasCompletedOnboarding,
                shouldShowStarterOffer = g.shouldNudgeStarterBundle && !g.starterBundlePurchased,
            )
        }
    }

    private fun canSpendTotalCoins(cost: Int): Boolean = _uiState.value.totalCoins >= cost

    private fun spendTotalCoins(cost: Int) {
        val cur = _uiState.value
        val spendFromRun = minOf(cur.coins, cost)
        val spendFromWallet = (cost - spendFromRun).coerceAtLeast(0)
        val nextWallet = (cur.purchasedWalletCoins - spendFromWallet).coerceAtLeast(0)
        prefs.edit().putInt("purchased_wallet_coins", nextWallet).apply()
        _uiState.update {
            it.copy(
                coins = (it.coins - spendFromRun).coerceAtLeast(0),
                purchasedWalletCoins = nextWallet,
            )
        }
        if (spendFromWallet > 0) {
            syncCloudProgressNow(authoritativeWalletOverride = nextWallet)
        }
    }

    private fun grantBonusWalletCoins(amount: Int, toast: String? = null) {
        if (amount <= 0) return
        val nextWallet = _uiState.value.purchasedWalletCoins + amount
        prefs.edit().putInt("purchased_wallet_coins", nextWallet).apply()
        _uiState.update { it.copy(purchasedWalletCoins = nextWallet) }
        soundEngine.play(SoundEngine.Effect.COIN, volume = 0.72f, pitchRate = 1.2f)
        if (!toast.isNullOrBlank()) showToast(toast)
        syncCloudProgressNow(authoritativeWalletOverride = nextWallet)
    }

    fun openGrowthHub(tab: GrowthHubTab = GrowthHubTab.DAILY) {
        growthManager.openHub(tab)
        if (tab == GrowthHubTab.PASS) {
            refreshLeaderboard(force = false)
        }
    }

    fun closeGrowthHub() {
        growthManager.closeHub()
    }

    fun selectGrowthTab(tab: GrowthHubTab) {
        growthManager.selectTab(tab)
        if (tab == GrowthHubTab.PASS) {
            refreshLeaderboard(force = false)
        }
    }

    fun claimLoginStreakReward() {
        val result = growthManager.claimLoginStreakReward() ?: return
        val (coins, booster) = result
        val msg = if (booster) "Day 7 Streak! +$coins coins + 2× Coin Booster!" else "Daily Login! +$coins coins!"
        grantBonusWalletCoins(coins, msg)
        syncGrowthToUiState()
    }

    fun claimFreeBonusCoins() {
        val coins = growthManager.claimFreeBonusDrop()
        if (coins == null) {
            showToast("All ${ZingPassHelper.BONUS_DROPS_PER_DAY} daily bonus drops claimed! Come back tomorrow.")
            return
        }
        val remaining = (ZingPassHelper.BONUS_DROPS_PER_DAY - growthManager.state.value.bonusDropsClaimedToday).coerceAtLeast(0)
        grantBonusWalletCoins(coins, "+$coins bonus coins! ($remaining left today)")
    }

    fun claimDailyMission(missionId: String) {
        val result = growthManager.claimMission(missionId) ?: return
        val (coins, xp) = result
        grantBonusWalletCoins(coins, "Mission Complete! +$coins coins & +$xp XP")
    }

    fun toggleStreakReminder(enabled: Boolean) {
        growthManager.setStreakReminderEnabled(enabled)
    }

    fun selectOrBuySkin(skin: WeaponSkin) {
        val msg = growthManager.equipOrUnlockSkin(skin, ::canSpendTotalCoins, ::spendTotalCoins)
        showToast(msg)
        syncGrowthToUiState()
    }

    fun selectOrBuyShatter(effect: ShatterEffect) {
        val msg = growthManager.equipOrUnlockShatter(effect, ::canSpendTotalCoins, ::spendTotalCoins)
        showToast(msg)
        syncGrowthToUiState()
    }

    fun selectOrBuyReticle(style: ReticleStyle) {
        val msg = growthManager.equipOrUnlockReticle(style, ::canSpendTotalCoins, ::spendTotalCoins)
        showToast(msg)
        syncGrowthToUiState()
    }

    fun selectOrBuyArena(arena: ArenaUnlock) {
        val msg = growthManager.selectOrUnlockArena(arena, ::canSpendTotalCoins, ::spendTotalCoins)
        showToast(msg)
        syncGrowthToUiState()
    }

    fun buyCoinBooster() {
        val msg = growthManager.buyCoinBooster(::canSpendTotalCoins, ::spendTotalCoins)
        showToast(msg)
        syncGrowthToUiState()
    }

    fun unlockPassWithCoins() {
        val msg = growthManager.unlockPassPremiumWithCoins(::canSpendTotalCoins, ::spendTotalCoins)
        showToast(msg)
        syncGrowthToUiState()
    }

    fun claimPassTier(tierNumber: Int, premium: Boolean) {
        val coins = growthManager.claimPassTier(tierNumber, premium)
        if (coins > 0) {
            grantBonusWalletCoins(coins, "Zing Pass Tier $tierNumber claimed! +$coins coins")
            syncGrowthToUiState()
        }
    }

    fun updateReferralInput(raw: String) {
        growthManager.updateReferralInput(raw)
    }

    fun applyReferralCode(rawOverride: String? = null) {
        val code = rawOverride ?: growthManager.state.value.referralInput
        val result = growthManager.applyReferralCode(code, _socialState.value.myFriendCode)
        result.onSuccess { msg -> showToast(msg) }
            .onFailure { err -> showToast(err.localizedMessage ?: "Invalid referral code.") }
    }

    fun refreshLeaderboard(force: Boolean = true) {
        if (auth.currentUser == null) {
            growthManager.setLeaderboardEntries(emptyList(), "Sign in to load global Top-10 rankings.")
            return
        }
        growthManager.setLeaderboardLoading(true, "Loading Top 10...")
        viewModelScope.launch {
            socialRepository.fetchTopLeaderboardPlayers(forceRefresh = force)
                .onSuccess { list ->
                    growthManager.setLeaderboardEntries(list, if (list.isEmpty()) "No ranked players yet." else "Cached 5 min (free tier)")
                }
                .onFailure { err ->
                    growthManager.setLeaderboardEntries(emptyList(), err.localizedMessage ?: "Rankings unavailable right now.")
                }
        }
    }

    fun createOnlineRoom() {
        clearBotSession()
        stopAutoMatchmaking()
        autoStartOnMatchJoin = false
        val code = OnlineRoomClient.generateRoomCode(5)
        val cleanName = _uiState.value.playerName.ifBlank { "Host" }
        _uiState.update {
            it.copy(
                phase = GamePhase.ROOM_WAITING,
                mode = GameMode.ONLINE_HOST,
                playerName = cleanName,
                roomCode = code,
                connectionState = ConnectionState.CONNECTING,
                connectionMessage = "Connecting to free online relay...",
                opponent = null,
            )
        }
        getOrCreateOnlineClient().hostRoom(code)
    }

    fun joinOnlineRoom() {
        val code = _uiState.value.joinCodeInput.trim().uppercase()
        if (code.length < 4) {
            _uiState.update {
                it.copy(toastMessage = "Enter the 5-character room code to join.")
            }
            toastClearTimerSec = 2.5f
            return
        }
        val cleanName = _uiState.value.playerName.ifBlank { "Player 2" }
        _uiState.update {
            it.copy(
                phase = GamePhase.ROOM_WAITING,
                mode = GameMode.ONLINE_GUEST,
                playerName = cleanName,
                roomCode = code,
                connectionState = ConnectionState.CONNECTING,
                connectionMessage = "Joining room $code...",
                opponent = null,
            )
        }
        getOrCreateOnlineClient().joinRoom(code)
    }

    fun hostStartOnlineMatch() {
        val state = _uiState.value
        if (state.mode != GameMode.ONLINE_HOST || state.opponent == null) return
        val social = _socialState.value
        onlineClient?.send("start") {
            put("rounds", state.totalRoundsOnline)
            put("hostName", state.playerName.ifBlank { "Host" })
            put("uid", auth.currentUser?.uid ?: "")
            put("code", social.myFriendCode)
            put("skill", social.mySkillRating)
            put("rank", social.myRankTier.name)
        }
        resetRunState(
            mode = GameMode.ONLINE_HOST,
            roomCode = state.roomCode,
            opponent = state.opponent.copy(
                score = 0,
                lives = MAX_LIVES,
                discsShot = 0,
                level = 1,
                readyForNext = false,
                forfeited = false,
                finished = false,
            ),
        )
        beginCountdown(level = 1)
    }

    fun returnToLobby() {
        clearBotSession()
        onlineClient?.disconnect(sendLeave = true)
        localFinishedMatch = false
        matchRng = Random.Default
        val g = growthManager.state.value
        _uiState.update {
            GameUiState(
                phase = GamePhase.LOBBY,
                playerName = it.playerName,
                highScore = it.highScore,
                purchasedWalletCoins = it.purchasedWalletCoins,
                lifetimeMatchesPlayed = it.lifetimeMatchesPlayed,
                lifetimeWins = it.lifetimeWins,
                lifetimeDiscsShot = it.lifetimeDiscsShot,
                lifetimeBestCombo = it.lifetimeBestCombo,
                isMuted = it.isMuted,
                totalRoundsOnline = it.totalRoundsOnline,
                inviteLinksCopiedTotal = it.inviteLinksCopiedTotal,
                firstMatchCompleted = it.firstMatchCompleted,
                firstMatchInviteCopied = it.firstMatchInviteCopied,
                equippedSkin = g.equippedSkin,
                equippedShatter = g.equippedShatter,
                equippedReticle = g.equippedReticle,
                coinBoosterMatchesLeft = g.coinBoosterMatchesLeft,
                isVip = g.isVipSupporter,
                hasCompletedOnboarding = g.hasCompletedOnboarding,
                shouldShowStarterOffer = g.shouldNudgeStarterBundle && !g.starterBundlePurchased,
            )
        }
    }

    private fun handleRoomConnected(roomCode: String, isHost: Boolean) {
        val name = _uiState.value.playerName.ifBlank { if (isHost) "Host" else "Player 2" }
        val social = _socialState.value
        if (isHost) {
            _uiState.update {
                it.copy(
                    connectionState = if (it.opponent != null) ConnectionState.CONNECTED else ConnectionState.WAITING_FOR_OPPONENT,
                    connectionMessage = if (it.opponent != null) {
                        "Matched with ${it.opponent.name}! Starting..."
                    } else {
                        "Share code $roomCode with a friend to start!"
                    },
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    connectionState = ConnectionState.WAITING_FOR_OPPONENT,
                    connectionMessage = "Joined $roomCode. Waiting for host...",
                )
            }
            onlineClient?.send("hello") {
                put("name", name)
                put("role", "guest")
                put("uid", auth.currentUser?.uid ?: "")
                put("code", social.myFriendCode)
                put("skill", social.mySkillRating)
                put("rank", social.myRankTier.name)
            }
        }
    }

    private fun handleOnlineMessage(type: String, payload: JSONObject) {
        when (type) {
            "hello" -> {
                val remoteName = payload.optString("name", "Player 2").ifBlank { "Player 2" }
                val remoteRounds = payload.optInt("rounds", _uiState.value.totalRoundsOnline)
                val remoteUid = payload.optString("uid").ifBlank { null }
                val remoteCode = payload.optString("code").ifBlank { null }
                val remoteSkill = payload.optInt("skill", 850)
                val remoteRank = payload.optString("rank", RankTier.ROOKIE.name)
                _uiState.update {
                    it.copy(
                        opponent = OpponentSnapshot(
                            name = remoteName,
                            score = 0,
                            lives = MAX_LIVES,
                            userId = remoteUid ?: it.opponent?.userId,
                            friendCode = remoteCode ?: it.opponent?.friendCode,
                            skillRating = remoteSkill,
                            rankTier = remoteRank,
                        ),
                        connectionState = ConnectionState.CONNECTED,
                        connectionMessage = "$remoteName joined the room!",
                        totalRoundsOnline = if (it.mode == GameMode.ONLINE_GUEST) remoteRounds else it.totalRoundsOnline,
                    )
                }
                if (_uiState.value.mode == GameMode.ONLINE_HOST && payload.optString("role") == "guest") {
                    val social = _socialState.value
                    onlineClient?.send("hello") {
                        put("name", _uiState.value.playerName.ifBlank { "Host" })
                        put("role", "host")
                        put("rounds", _uiState.value.totalRoundsOnline)
                        put("uid", auth.currentUser?.uid ?: "")
                        put("code", social.myFriendCode)
                        put("skill", social.mySkillRating)
                        put("rank", social.myRankTier.name)
                    }
                    if (autoStartOnMatchJoin) {
                        autoStartOnMatchJoin = false
                        hostStartOnlineMatch()
                    }
                }
            }
            "start" -> {
                val rounds = payload.optInt("rounds", 3)
                val hostName = payload.optString("hostName", "Host").ifBlank { "Host" }
                val prevOpp = _uiState.value.opponent
                val remoteUid = payload.optString("uid").ifBlank { prevOpp?.userId }
                val remoteCode = payload.optString("code").ifBlank { prevOpp?.friendCode }
                val remoteSkill = payload.optInt("skill", prevOpp?.skillRating ?: 850)
                val remoteRank = payload.optString("rank", prevOpp?.rankTier ?: RankTier.ROOKIE.name)
                _uiState.update { it.copy(totalRoundsOnline = rounds) }
                resetRunState(
                    mode = GameMode.ONLINE_GUEST,
                    roomCode = _uiState.value.roomCode,
                    opponent = OpponentSnapshot(
                        name = hostName,
                        score = 0,
                        lives = MAX_LIVES,
                        userId = remoteUid,
                        friendCode = remoteCode,
                        skillRating = remoteSkill,
                        rankTier = remoteRank,
                    ),
                )
                beginCountdown(level = 1)
            }
            "state" -> {
                _uiState.update { state ->
                    val currentOpp = state.opponent ?: OpponentSnapshot()
                    state.copy(
                        opponent = currentOpp.copy(
                            name = payload.optString("name", currentOpp.name).ifBlank { currentOpp.name },
                            score = payload.optInt("score", currentOpp.score),
                            lives = payload.optInt("lives", currentOpp.lives),
                            discsShot = payload.optInt("discsShot", currentOpp.discsShot),
                            longestStreak = payload.optInt("longestStreak", currentOpp.longestStreak),
                            level = payload.optInt("level", currentOpp.level),
                            accuracyPct = payload.optInt("accuracyPct", currentOpp.accuracyPct),
                        )
                    )
                }
            }
            "ready" -> {
                _uiState.update { state ->
                    val opp = (state.opponent ?: OpponentSnapshot()).copy(readyForNext = true)
                    state.copy(opponent = opp)
                }
                maybeAdvanceOnlineLevel()
            }
            "next_level" -> {
                val nextLvl = payload.optInt("level", _uiState.value.level + 1)
                if (_uiState.value.phase == GamePhase.SHOP) {
                    beginCountdown(level = nextLvl)
                }
            }
            "forfeit" -> {
                val oppScore = payload.optInt("score", _uiState.value.opponent?.score ?: 0)
                val oppHits = payload.optInt("discsShot", _uiState.value.opponent?.discsShot ?: 0)
                _uiState.update { state ->
                    val opp = (state.opponent ?: OpponentSnapshot()).copy(
                        score = oppScore,
                        lives = 0,
                        discsShot = oppHits,
                        forfeited = true,
                        finished = true,
                    )
                    state.copy(
                        opponent = opp,
                        toastMessage = "${opp.name} forfeited the round!",
                    )
                }
                toastClearTimerSec = 3.0f
                if (_uiState.value.phase == GamePhase.SHOP && _uiState.value.localReadyForNext) {
                    finishMatch("Opponent forfeited — victory by finish!")
                }
            }
            "finish" -> {
                _uiState.update { state ->
                    val opp = (state.opponent ?: OpponentSnapshot()).copy(
                        score = payload.optInt("score", state.opponent?.score ?: 0),
                        discsShot = payload.optInt("discsShot", state.opponent?.discsShot ?: 0),
                        longestStreak = payload.optInt("longestStreak", state.opponent?.longestStreak ?: 0),
                        lives = payload.optInt("lives", state.opponent?.lives ?: 0),
                        accuracyPct = payload.optInt("accuracyPct", state.opponent?.accuracyPct ?: 0),
                        finished = true,
                    )
                    state.copy(opponent = opp)
                }
            }
            "sabotage" -> {
                if (_uiState.value.phase != GamePhase.PLAYING) return
                val rawType = payload.optString("effect", SabotageType.SMOKE_CLOUD.name)
                val sabType = SabotageType.entries.firstOrNull { it.name == rawType } ?: SabotageType.SMOKE_CLOUD
                soundEngine.play(SoundEngine.Effect.MISS, volume = 0.7f, pitchRate = 0.85f)
                _uiState.update {
                    it.copy(
                        activeSabotage = sabType,
                        sabotageTimeLeftSec = 4.0f,
                        screenShake = 0.45f,
                        toastMessage = "⚡ ${sabType.label} (4s)",
                    )
                }
                toastClearTimerSec = 2.4f
            }
            "taunt" -> {
                val emoji = payload.optString("emoji").take(4)
                val allowed = setOf("😂", "🎯", "😱", "🔥")
                if (emoji !in allowed) return
                val sender = payload.optString("name", _uiState.value.opponent?.name ?: "Opponent").ifBlank { "Opponent" }
                soundEngine.play(SoundEngine.Effect.COIN, volume = 0.35f, pitchRate = 1.45f)
                _uiState.update {
                    it.copy(
                        activeTaunt = ActiveTaunt(
                            id = nextEntityId++,
                            emoji = emoji,
                            senderName = sender,
                        )
                    )
                }
            }
            "play_again" -> {
                val state = _uiState.value
                _uiState.update {
                    it.copy(
                        opponent = (it.opponent ?: OpponentSnapshot()).copy(wantsRematch = true),
                        toastMessage = "${it.opponent?.name ?: "Opponent"} wants an instant rematch!",
                    )
                }
                toastClearTimerSec = 3.0f
                if (state.mode == GameMode.ONLINE_HOST && state.localWantsRematch && state.connectionState == ConnectionState.CONNECTED) {
                    hostStartOnlineMatch()
                }
            }
            "leave" -> {
                _uiState.update { state ->
                    state.copy(
                        connectionState = ConnectionState.ERROR,
                        connectionMessage = "Opponent left the room.",
                        toastMessage = "Opponent disconnected.",
                    )
                }
                toastClearTimerSec = 3.0f
            }
        }
    }

    private fun resetRunState(
        mode: GameMode,
        roomCode: String,
        opponent: OpponentSnapshot?,
        isDaily: Boolean = false,
    ) {
        localFinishedMatch = false
        val g = growthManager.state.value
        _uiState.update {
            GameUiState(
                phase = GamePhase.COUNTDOWN,
                mode = mode,
                playerName = it.playerName,
                totalRoundsOnline = it.totalRoundsOnline,
                roomCode = roomCode,
                connectionState = if (mode == GameMode.SOLO) ConnectionState.IDLE else ConnectionState.CONNECTED,
                opponent = opponent,
                isMuted = it.isMuted,
                highScore = it.highScore,
                purchasedWalletCoins = it.purchasedWalletCoins,
                lifetimeMatchesPlayed = it.lifetimeMatchesPlayed,
                lifetimeWins = it.lifetimeWins,
                lifetimeDiscsShot = it.lifetimeDiscsShot,
                lifetimeBestCombo = it.lifetimeBestCombo,
                inviteLinksCopiedTotal = it.inviteLinksCopiedTotal,
                firstMatchCompleted = it.firstMatchCompleted,
                firstMatchInviteCopied = it.firstMatchInviteCopied,
                isDailyChallenge = isDaily,
                dailyDateKey = if (isDaily) DailyChallengeHelper.todayKey() else "",
                equippedSkin = g.equippedSkin,
                equippedShatter = g.equippedShatter,
                equippedReticle = g.equippedReticle,
                coinBoosterMatchesLeft = g.coinBoosterMatchesLeft,
                isVip = g.isVipSupporter,
                hasCompletedOnboarding = g.hasCompletedOnboarding,
                shouldShowStarterOffer = g.shouldNudgeStarterBundle && !g.starterBundlePurchased,
                level = 1,
                timeRemainingSec = LEVEL_DURATION_SECONDS.toFloat(),
                score = 0,
                coins = 0,
                lives = MAX_LIVES,
                equippedWeapon = WeaponTier.PISTOL,
                highestOwnedWeapon = WeaponTier.PISTOL,
            )
        }
    }

    private fun beginCountdown(level: Int) {
        countdownAccumSec = 0f
        lastSecondAnnounced = LEVEL_DURATION_SECONDS
        spawnTimerSec = 0.55f
        targetWind = if (level == 1) 0f else (Random.nextFloat() * 2f - 1f) * (0.28f + (level - 1) * 0.14f).coerceAtMost(0.82f)
        windShiftTimerSec = (7.5f - level * 0.4f).coerceAtLeast(3.8f)
        botEngine?.resetForNewLevel()

        _uiState.update {
            it.copy(
                phase = GamePhase.COUNTDOWN,
                level = level,
                countdownNumber = 3,
                timeRemainingSec = LEVEL_DURATION_SECONDS.toFloat(),
                discs = emptyList(),
                particles = emptyList(),
                popups = emptyList(),
                beams = emptyList(),
                combo = 0,
                windForce = targetWind * 0.4f,
                missFlashAlpha = 0f,
                screenShake = 0f,
                localReadyForNext = false,
                opponent = it.opponent?.copy(readyForNext = false),
                roundStats = RoundStats(level = level),
            )
        }
        soundEngine.play(SoundEngine.Effect.TICK, volume = 0.65f, pitchRate = 1.0f)
    }

    // --- Main Physics & Loop Tick ---

    fun stepFrame(dtSecRaw: Float, aspectRatio: Float) {
        val dt = dtSecRaw.coerceIn(0f, 0.05f)
        if (aspectRatio > 0.1f) cachedAspectRatio = aspectRatio

        // Toast auto-clear timer
        if (toastClearTimerSec > 0f) {
            toastClearTimerSec -= dt
            if (toastClearTimerSec <= 0f) {
                _uiState.update { it.copy(toastMessage = null) }
            }
        }

        val current = _uiState.value
        when (current.phase) {
            GamePhase.LOBBY, GamePhase.ROOM_WAITING -> stepAmbientSky(dt)
            GamePhase.COUNTDOWN -> stepCountdown(dt)
            GamePhase.PLAYING -> stepPlaying(dt)
            GamePhase.OUT_OF_LIVES, GamePhase.SHOP, GamePhase.SUMMARY -> stepVisualFXOnly(dt)
        }
    }

    private fun stepAmbientSky(dt: Float) {
        ambientSpawnTimerSec -= dt
        var discs = _uiState.value.discs
        if (ambientSpawnTimerSec <= 0f && discs.size < 4) {
            val fromLeft = Random.nextBoolean()
            discs = discs + spawnDisc(fromLeft = fromLeft, level = 1, allowGold = true)
            ambientSpawnTimerSec = Random.nextFloat() * 1.4f + 1.1f
        }
        val moved = discs.mapNotNull { d ->
            val age = d.ageSec + dt
            val ny = d.y + d.vy * dt + 0.5f * gravityNorm * dt * dt
            val nx = d.x + d.vx * dt
            val nvy = d.vy + gravityNorm * dt
            if (ny > 1.06f || nx < -0.15f || nx > 1.15f) null
            else d.copy(
                x = nx,
                y = ny,
                vy = nvy,
                ageSec = age,
                rotationRad = d.rotationRad + d.spinSpeed * dt,
                trail = (d.trail + (nx to ny)).takeLast(8),
            )
        }
        _uiState.update { it.copy(discs = moved, frameTick = it.frameTick + 1) }
    }

    private fun stepCountdown(dt: Float) {
        countdownAccumSec += dt
        val remaining = 3 - countdownAccumSec.toInt()
        val prev = _uiState.value.countdownNumber
        if (remaining <= 0) {
            _uiState.update { it.copy(phase = GamePhase.PLAYING, countdownNumber = 0) }
            soundEngine.play(SoundEngine.Effect.LAUNCH, volume = 0.7f, pitchRate = 1.25f)
            return
        }
        if (remaining != prev) {
            soundEngine.play(SoundEngine.Effect.TICK, volume = 0.75f, pitchRate = if (remaining == 1) 1.3f else 1.0f)
            _uiState.update { it.copy(countdownNumber = remaining) }
        }
    }

    private fun stepPlaying(dt: Float) {
        val state = _uiState.value

        // Brief hit-stop freeze on rare Golden Disc hits for crisp arcade juice
        if (state.hitStopSec > 0f) {
            _uiState.update {
                it.copy(
                    hitStopSec = (it.hitStopSec - dt).coerceAtLeast(0f),
                    screenShake = (it.screenShake - dt * 4.8f).coerceAtLeast(0f),
                    frameTick = it.frameTick + 1,
                )
            }
            return
        }

        val nextTime = (state.timeRemainingSec - dt).coerceAtLeast(0f)

        // Update active sabotage timer
        val nextSabLeft = (state.sabotageTimeLeftSec - dt).coerceAtLeast(0f)
        val nextSabType = if (nextSabLeft > 0f) state.activeSabotage else null
        val speedSurgeMult = if (nextSabType == SabotageType.SPEED_SURGE) 1.55f else 1.0f

        // Update active taunt popup
        val nextTaunt = state.activeTaunt?.let { t ->
            val na = t.ageSec + dt
            if (na >= t.maxAgeSec) null else t.copy(ageSec = na)
        }

        // Countdown audio ticks under 5 seconds
        val ceilSec = nextTime.toInt()
        if (ceilSec in 1..5 && ceilSec < lastSecondAnnounced) {
            lastSecondAnnounced = ceilSec
            soundEngine.play(SoundEngine.Effect.TICK, volume = 0.6f, pitchRate = 1.15f)
        }

        // Progressive wind shifts
        windShiftTimerSec -= dt
        if (windShiftTimerSec <= 0f && state.level >= 2) {
            val maxWind = (0.30f + (state.level - 1) * 0.14f).coerceAtMost(0.88f)
            targetWind = (matchRng.nextFloat() * 2f - 1f) * maxWind
            windShiftTimerSec = (7.2f - state.level * 0.45f).coerceAtLeast(3.4f)
        }
        val smoothWind = state.windForce + (targetWind - state.windForce) * (dt * 1.4f).coerceAtMost(1f)

        // Disc spawning
        var newDiscs = state.discs.toMutableList()
        var leftRecoil = (state.leftLauncherRecoil - dt * 5.5f).coerceAtLeast(0f)
        var rightRecoil = (state.rightLauncherRecoil - dt * 5.5f).coerceAtLeast(0f)
        val newParticles = state.particles.toMutableList()

        spawnTimerSec -= dt
        if (spawnTimerSec <= 0f) {
            val burstCount = when {
                state.level == 1 -> if (matchRng.nextFloat() < 0.25f) 2 else 1
                state.level == 2 -> if (matchRng.nextFloat() < 0.45f) 2 else 1
                else -> when {
                    matchRng.nextFloat() < 0.18f + (state.level - 3) * 0.05f -> 3
                    matchRng.nextFloat() < 0.56f -> 2
                    else -> 1
                }
            }
            repeat(burstCount) { burstIdx ->
                val fromLeft = if (burstCount >= 2 && burstIdx == 1) {
                    !((newDiscs.lastOrNull()?.vx ?: 0f) > 0f)
                } else {
                    matchRng.nextBoolean()
                }
                val spawned = spawnDisc(
                    fromLeft = fromLeft,
                    level = state.level,
                    allowGold = true,
                    allowSpecials = true,
                    isOnline = state.isOnline,
                )
                newDiscs.add(spawned)
                if (fromLeft) {
                    leftRecoil = 1f
                    addLaunchSmoke(newParticles, 0.06f, 0.85f, dirX = 1f)
                } else {
                    rightRecoil = 1f
                    addLaunchSmoke(newParticles, 0.94f, 0.85f, dirX = -1f)
                }
            }
            soundEngine.play(SoundEngine.Effect.LAUNCH, volume = 0.5f, pitchRate = 0.92f + Random.nextFloat() * 0.22f)

            val baseInterval = (1.76f - (state.level - 1) * 0.20f).coerceAtLeast(0.82f)
            spawnTimerSec = baseInterval * (0.78f + matchRng.nextFloat() * 0.44f)
        }

        // Advance discs & detect misses (Gold, Bomb, Sabotage never cost a life on fall!)
        var livesLost = 0
        val newPopups = state.popups.toMutableList()
        val survivingDiscs = ArrayList<ClayDisc>(newDiscs.size)
        val discDt = dt * speedSurgeMult

        for (d in newDiscs) {
            val age = d.ageSec + discDt
            val curveAccel = sin((age * 2.8f + d.windCurvePhase).toDouble()).toFloat() * d.windCurveAmp
            val windAccel = smoothWind * 0.20f + curveAccel
            val nvx = d.vx + windAccel * discDt
            val nvy = d.vy + gravityNorm * discDt
            val nx = d.x + nvx * discDt
            val ny = d.y + nvy * discDt

            // Off-bottom or far off-side after launching
            val fellOut = (ny > 0.94f && nvy > 0f && age > 0.55f) || ((nx < -0.09f || nx > 1.09f) && age > 0.8f)

            if (fellOut) {
                if (d.kind.missCostsLife) {
                    livesLost++
                    newPopups.add(
                        FloatingPopup(
                            id = nextEntityId++,
                            text = "-1 LIFE",
                            x = nx.coerceIn(0.14f, 0.86f),
                            y = ny.coerceIn(0.72f, 0.84f),
                            color = HeartRed,
                            maxAgeSec = 0.9f,
                            scale = 1.05f,
                        )
                    )
                }
            } else {
                survivingDiscs.add(
                    d.copy(
                        x = nx,
                        y = ny,
                        vx = nvx,
                        vy = nvy,
                        ageSec = age,
                        rotationRad = d.rotationRad + d.spinSpeed * discDt,
                        trail = (d.trail + (nx to ny)).takeLast(10),
                    )
                )
            }
        }

        var nextLives = (state.lives - livesLost).coerceAtLeast(0)
        var nextCombo = state.combo
        var nextMissFlash = state.missFlashAlpha
        if (livesLost > 0) {
            nextCombo = 0
            nextMissFlash = 0.65f
            soundEngine.play(SoundEngine.Effect.MISS, volume = 0.72f)
        } else {
            nextMissFlash = (nextMissFlash - dt * 2.1f).coerceAtLeast(0f)
        }

        // Advance particles, popups, beams
        val survivingParticles = stepParticles(newParticles, dt)
        val survivingPopups = stepPopups(newPopups, dt)
        val survivingBeams = stepBeams(state.beams, dt)

        val reloadFrac = if (state.equippedWeapon.cooldownMs <= 0L) {
            1f
        } else {
            ((System.currentTimeMillis() - lastShotTimeMs).toFloat() / state.equippedWeapon.cooldownMs).coerceIn(0f, 1f)
        }

        val shake = (state.screenShake - dt * 4.8f).coerceAtLeast(0f)
        val crossRecoil = (state.crosshairRecoil - dt * 6.5f).coerceAtLeast(0f)

        val nextPhase = when {
            nextLives <= 0 -> GamePhase.OUT_OF_LIVES
            nextTime <= 0f -> GamePhase.PLAYING // handled below
            else -> GamePhase.PLAYING
        }

        if (nextLives <= 0) {
            _uiState.update {
                it.copy(
                    phase = GamePhase.OUT_OF_LIVES,
                    timeRemainingSec = nextTime,
                    lives = 0,
                    combo = 0,
                    windForce = smoothWind,
                    leftLauncherRecoil = leftRecoil,
                    rightLauncherRecoil = rightRecoil,
                    missFlashAlpha = 0.55f,
                    screenShake = 0.35f,
                    crosshairRecoil = 0f,
                    reloadFraction = reloadFrac,
                    discs = emptyList(),
                    particles = survivingParticles,
                    popups = survivingPopups,
                    beams = survivingBeams,
                    frameTick = it.frameTick + 1,
                )
            }
            syncOnlineState(force = true)
            return
        }

        _uiState.update {
            it.copy(
                phase = nextPhase,
                timeRemainingSec = nextTime,
                lives = nextLives,
                combo = nextCombo,
                windForce = smoothWind,
                leftLauncherRecoil = leftRecoil,
                rightLauncherRecoil = rightRecoil,
                missFlashAlpha = nextMissFlash,
                screenShake = shake,
                crosshairRecoil = crossRecoil,
                reloadFraction = reloadFrac,
                discs = survivingDiscs,
                particles = survivingParticles,
                popups = survivingPopups,
                beams = survivingBeams,
                activeSabotage = nextSabType,
                sabotageTimeLeftSec = nextSabLeft,
                activeTaunt = nextTaunt,
                frameTick = it.frameTick + 1,
            )
        }

        // Advance simulated Quick Match bot opponent locally (0 API cost)
        val activeEngine = botEngine
        val currentOpp = _uiState.value.opponent
        if (activeEngine != null && currentOpp != null && currentOpp.isBot) {
            val outcome = activeEngine.stepTick(
                dt = dt,
                level = state.level,
                opponent = currentOpp,
                playerScore = _uiState.value.score,
            )
            _uiState.update { curState ->
                var updated = curState.copy(opponent = outcome.updatedOpponent)
                if (outcome.tauntEmoji != null && curState.activeTaunt == null) {
                    soundEngine.play(SoundEngine.Effect.COIN, volume = 0.35f, pitchRate = 1.45f)
                    updated = updated.copy(
                        activeTaunt = ActiveTaunt(
                            id = nextEntityId++,
                            emoji = outcome.tauntEmoji,
                            senderName = currentOpp.name,
                        )
                    )
                }
                if (outcome.sabotageType != null && curState.activeSabotage == null) {
                    soundEngine.play(SoundEngine.Effect.MISS, volume = 0.65f, pitchRate = 0.85f)
                    updated = updated.copy(
                        activeSabotage = outcome.sabotageType,
                        sabotageTimeLeftSec = 4.0f,
                        screenShake = 0.42f,
                        toastMessage = "⚡ ${outcome.sabotageType.label} (4s)",
                    )
                    toastClearTimerSec = 2.2f
                }
                updated
            }
        }

        syncOnlineState(force = livesLost > 0)

        // End of 45-second timed level!
        if (nextTime <= 0f) {
            onLevelTimerExpired()
        }
    }

    private fun stepVisualFXOnly(dt: Float) {
        _uiState.update {
            it.copy(
                particles = stepParticles(it.particles, dt),
                popups = stepPopups(it.popups, dt),
                beams = stepBeams(it.beams, dt),
                missFlashAlpha = (it.missFlashAlpha - dt * 2.0f).coerceAtLeast(0f),
                screenShake = (it.screenShake - dt * 4.5f).coerceAtLeast(0f),
                frameTick = it.frameTick + 1,
            )
        }
    }

    private fun stepParticles(list: List<ShardParticle>, dt: Float): List<ShardParticle> {
        val out = ArrayList<ShardParticle>(list.size)
        for (p in list) {
            val nextLife = p.life - dt
            if (nextLife <= 0f) continue
            val gravity = if (p.isSmoke) -0.06f else if (p.isCoin) 0.42f else 0.72f
            out.add(
                p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + gravity * dt,
                    life = nextLife,
                    alpha = (nextLife / p.maxLife).coerceIn(0f, 1f),
                    rotation = p.rotation + p.spin * dt,
                )
            )
        }
        return out
    }

    private fun stepPopups(list: List<FloatingPopup>, dt: Float): List<FloatingPopup> {
        val out = ArrayList<FloatingPopup>(list.size)
        for (p in list) {
            val age = p.ageSec + dt
            if (age >= p.maxAgeSec) continue
            out.add(
                p.copy(
                    y = p.y - dt * 0.085f,
                    ageSec = age,
                )
            )
        }
        return out
    }

    private fun stepBeams(list: List<LaserBeamEffect>, dt: Float): List<LaserBeamEffect> {
        val out = ArrayList<LaserBeamEffect>(list.size)
        for (b in list) {
            val age = b.ageSec + dt
            if (age >= b.maxAgeSec) continue
            out.add(b.copy(ageSec = age))
        }
        return out
    }

    // --- Shooting Interaction ---

    fun updateHoverPosition(normX: Float, normY: Float) {
        _uiState.update {
            it.copy(
                crosshairX = normX.coerceIn(0.02f, 0.98f),
                crosshairY = normY.coerceIn(0.04f, 0.95f),
                crosshairVisible = true,
            )
        }
    }

    fun onShootTap(normX: Float, normY: Float): Boolean {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return false

        val now = System.currentTimeMillis()
        val weapon = state.equippedWeapon
        if (weapon.cooldownMs > 0L && (now - lastShotTimeMs) < weapon.cooldownMs) {
            // Still update crosshair position so rapid taps feel responsive
            _uiState.update { it.copy(crosshairX = normX, crosshairY = normY, crosshairVisible = true) }
            return false
        }
        lastShotTimeMs = now

        // Play weapon sound
        when (weapon) {
            WeaponTier.PISTOL -> soundEngine.play(SoundEngine.Effect.PISTOL, volume = 0.65f, pitchRate = 0.96f + Random.nextFloat() * 0.08f)
            WeaponTier.SHOTGUN -> soundEngine.play(SoundEngine.Effect.SHOTGUN, volume = 0.78f, pitchRate = 0.94f + Random.nextFloat() * 0.08f)
            WeaponTier.LASER -> soundEngine.play(SoundEngine.Effect.LASER, volume = 0.62f, pitchRate = 0.96f + Random.nextFloat() * 0.14f)
        }

        // Aspect-correct hit detection against visual circles
        val ar = cachedAspectRatio
        val hitCandidates = state.discs.mapNotNull { disc ->
            val dx = (normX - disc.x) * ar
            val dy = normY - disc.y
            val dist = hypot(dx, dy)
            val hitRadius = disc.radiusNorm * weapon.hitRadiusMultiplier
            if (dist <= hitRadius) disc to dist else null
        }.sortedBy { it.second }

        val hitDiscs = if (weapon.canMultiHit) {
            hitCandidates.map { it.first }
        } else {
            hitCandidates.take(1).map { it.first }
        }

        val newBeams = state.beams.toMutableList()
        if (weapon == WeaponTier.LASER || weapon == WeaponTier.SHOTGUN) {
            newBeams.add(
                LaserBeamEffect(
                    id = nextEntityId++,
                    startX = 0.5f,
                    startY = 0.98f,
                    endX = normX,
                    endY = normY,
                    color = weapon.accentColor,
                    maxAgeSec = if (weapon == WeaponTier.LASER) 0.15f else 0.10f,
                    isShotgun = weapon == WeaponTier.SHOTGUN,
                )
            )
        }

        val newParticles = state.particles.toMutableList()
        val newPopups = state.popups.toMutableList()
        var scoreGain = 0
        var coinsGain = 0
        var goldCount = 0
        var combo = state.combo
        var bestCombo = state.bestComboTotal
        var roundBestCombo = state.roundStats.bestCombo

        if (hitDiscs.isEmpty()) {
            combo = 0
            // Small dust/spark puff at tap point
            repeat(5) {
                val angle = Random.nextFloat() * (2f * PI.toFloat())
                val spd = 0.08f + Random.nextFloat() * 0.12f
                newParticles.add(
                    ShardParticle(
                        x = normX,
                        y = normY,
                        vx = cos(angle) * spd / ar,
                        vy = sin(angle) * spd,
                        sizeNorm = 0.006f,
                        color = if (weapon == WeaponTier.LASER) LaserCyan else Color.White,
                        alpha = 0.85f,
                        life = 0.24f,
                        maxLife = 0.24f,
                        rotation = angle,
                        spin = 4f,
                        isSmoke = true,
                    )
                )
            }
        } else {
            val hitIds = hitDiscs.map { it.id }.toSet()
            var anyGold = false
            var anyBomb = false
            var validHits = 0
            var bombLivesLost = 0

            for (disc in hitDiscs) {
                if (disc.kind == DiscKind.BOMB) {
                    anyBomb = true
                    bombLivesLost++
                    combo = 0
                    addShatterBurst(newParticles, disc, ar)
                    newPopups.add(
                        FloatingPopup(
                            id = nextEntityId++,
                            text = "BOOM! -1 LIFE",
                            subText = "Streak reset",
                            x = disc.x.coerceIn(0.14f, 0.86f),
                            y = disc.y.coerceIn(0.12f, 0.82f),
                            color = HeartRed,
                            maxAgeSec = 1.0f,
                            scale = 1.25f,
                        )
                    )
                    continue
                }

                validHits++
                combo++
                if (combo > bestCombo) bestCombo = combo
                if (combo > roundBestCombo) roundBestCombo = combo

                val feverActive = combo >= FEVER_STREAK_THRESHOLD
                val feverCoinMult = if (feverActive) 2 else 1
                val boosterMult = if (state.coinBoosterMatchesLeft > 0) 2 else 1
                val vipMult = if (state.isVip) 1.25f else 1f
                val isClutchSave = disc.kind.missCostsLife && disc.y >= 0.79f && disc.vy > 0f
                val clutchBonus = if (isClutchSave) CLUTCH_SAVE_BONUS_PTS else 0

                val comboBonus = (1f + ((combo - 1).coerceAtMost(8) * 0.1f))
                val pts = (disc.kind.basePoints * weapon.scoreMultiplier * comboBonus).toInt() + clutchBonus
                val baseCoinDrop = (disc.kind.coinDrop * feverCoinMult * boosterMult) + if (combo > 0 && combo % 5 == 0) 2 else 0
                val coinDrop = (baseCoinDrop * vipMult).toInt().coerceAtLeast(1)
                scoreGain += pts
                coinsGain += coinDrop
                if (state.isDailyChallenge && dailyHitTiles.size < 12) {
                    dailyHitTiles.add(
                        when (disc.kind) {
                            DiscKind.GOLD -> "🟨"
                            DiscKind.EMERALD -> "🟩"
                            DiscKind.COBALT -> "🟦"
                            DiscKind.TERRACOTTA -> "🟧"
                            else -> "🔥"
                        }
                    )
                }
                if (disc.kind == DiscKind.GOLD) {
                    goldCount++
                    anyGold = true
                }
                if (disc.kind == DiscKind.SABOTAGE && state.isOnline) {
                    val effect = if (Random.nextBoolean()) SabotageType.SMOKE_CLOUD else SabotageType.SPEED_SURGE
                    onlineClient?.send("sabotage") {
                        put("effect", effect.name)
                    }
                    newPopups.add(
                        FloatingPopup(
                            id = nextEntityId++,
                            text = "SABOTAGE SENT!",
                            subText = effect.label,
                            x = disc.x.coerceIn(0.18f, 0.82f),
                            y = (disc.y - 0.08f).coerceIn(0.12f, 0.76f),
                            color = Color(0xFFC084FC),
                            maxAgeSec = 1.1f,
                            scale = 1.15f,
                        )
                    )
                }

                addShatterBurst(newParticles, disc, ar)
                val popupTitle = when {
                    disc.kind == DiscKind.GOLD -> "+$pts GOLD!"
                    isClutchSave -> "CLUTCH SAVE! +$pts"
                    feverActive -> "+$pts FEVER!"
                    else -> "+$pts"
                }
                val sub = buildString {
                    append("+$coinDrop coin")
                    if (coinDrop > 1) append("s")
                    if (feverActive) append(" (2x)")
                    if (combo >= 3) append(" • x$combo")
                }
                newPopups.add(
                    FloatingPopup(
                        id = nextEntityId++,
                        text = popupTitle,
                        subText = sub,
                        x = disc.x.coerceIn(0.14f, 0.86f),
                        y = disc.y.coerceIn(0.12f, 0.82f),
                        color = when {
                            disc.kind == DiscKind.GOLD -> GoldCoin
                            isClutchSave -> Color(0xFF4ADE80)
                            feverActive -> Color(0xFFFBBF24)
                            else -> Color.White
                        },
                        maxAgeSec = if (disc.kind == DiscKind.GOLD || isClutchSave) 1.08f else 0.84f,
                        scale = if (disc.kind == DiscKind.GOLD || isClutchSave) 1.24f else if (combo >= 4) 1.12f else 1.0f,
                    )
                )
            }

            if (anyBomb) {
                soundEngine.play(SoundEngine.Effect.MISS, volume = 0.9f, pitchRate = 0.75f)
            }
            if (anyGold) {
                soundEngine.play(SoundEngine.Effect.GOLD_SHATTER, volume = 0.85f)
                soundEngine.play(SoundEngine.Effect.COIN, volume = 0.78f, pitchRate = 1.28f)
            } else if (validHits > 0) {
                // Rising pitch in Fever mode per consecutive streak hit!
                val pitchBoost = if (combo >= FEVER_STREAK_THRESHOLD) {
                    (1.05f + ((combo - FEVER_STREAK_THRESHOLD).coerceAtMost(8) * 0.06f))
                } else {
                    0.94f + Random.nextFloat() * 0.16f
                }
                soundEngine.play(SoundEngine.Effect.SHATTER, volume = 0.72f, pitchRate = pitchBoost)
                soundEngine.play(SoundEngine.Effect.COIN, volume = 0.48f, pitchRate = 1.0f + (combo.coerceAtMost(10) * 0.05f))
            }

            val remainingDiscs = state.discs.filterNot { it.id in hitIds }
            val nextLives = (state.lives - bombLivesLost).coerceAtLeast(0)
            val nextScore = state.score + scoreGain
            val newHighScore = maxOf(state.highScore, nextScore)
            if (newHighScore > state.highScore) {
                prefs.edit().putInt("high_score", newHighScore).apply()
            }

            val outOfLivesNow = nextLives <= 0
            _uiState.update {
                it.copy(
                    phase = if (outOfLivesNow) GamePhase.OUT_OF_LIVES else it.phase,
                    discs = if (outOfLivesNow) emptyList() else remainingDiscs,
                    particles = newParticles,
                    popups = newPopups,
                    beams = newBeams,
                    score = nextScore,
                    highScore = newHighScore,
                    coins = it.coins + coinsGain,
                    lives = nextLives,
                    discsShotTotal = it.discsShotTotal + validHits,
                    shotsFiredTotal = it.shotsFiredTotal + 1,
                    combo = combo,
                    bestComboTotal = bestCombo,
                    crosshairX = normX,
                    crosshairY = normY,
                    crosshairVisible = true,
                    crosshairRecoil = 1f,
                    reloadFraction = if (weapon.cooldownMs == 0L) 1f else 0f,
                    hitStopSec = if (anyGold && !outOfLivesNow) 0.052f else it.hitStopSec,
                    missFlashAlpha = if (anyBomb) 0.85f else it.missFlashAlpha,
                    screenShake = when {
                        anyBomb -> 0.78f
                        anyGold -> 0.56f
                        weapon == WeaponTier.SHOTGUN -> 0.38f
                        else -> 0.24f
                    },
                    roundStats = it.roundStats.copy(
                        hits = it.roundStats.hits + validHits,
                        shotsFired = it.roundStats.shotsFired + 1,
                        coinsEarned = it.roundStats.coinsEarned + coinsGain,
                        goldHits = it.roundStats.goldHits + goldCount,
                        bestCombo = roundBestCombo,
                    ),
                )
            }
            syncOnlineState(force = true)
            return validHits > 0
        }

        // Miss click
        _uiState.update {
            it.copy(
                particles = newParticles,
                beams = newBeams,
                combo = 0,
                shotsFiredTotal = it.shotsFiredTotal + 1,
                crosshairX = normX,
                crosshairY = normY,
                crosshairVisible = true,
                crosshairRecoil = 0.7f,
                reloadFraction = if (weapon.cooldownMs == 0L) 1f else 0f,
                screenShake = if (weapon == WeaponTier.SHOTGUN) 0.25f else 0.12f,
                roundStats = it.roundStats.copy(shotsFired = it.roundStats.shotsFired + 1),
            )
        }
        return false
    }

    // --- Revive & Forfeit ---

    fun reviveWithCoins() {
        val state = _uiState.value
        if (state.phase != GamePhase.OUT_OF_LIVES || state.totalCoins < REVIVE_LIFE_COST) return
        val (newMatchCoins, newWalletCoins) = deductCoins(state, REVIVE_LIFE_COST)
        soundEngine.play(SoundEngine.Effect.UPGRADE, volume = 0.8f)
        spawnTimerSec = 0.85f
        _uiState.update {
            it.copy(
                phase = GamePhase.PLAYING,
                coins = newMatchCoins,
                purchasedWalletCoins = newWalletCoins,
                lives = 1,
                discs = emptyList(),
                missFlashAlpha = 0f,
                toastMessage = "Revived! Back in action!",
            )
        }
        toastClearTimerSec = 2.0f
        syncOnlineState(force = true)
    }

    fun forfeitRound() {
        val state = _uiState.value
        _uiState.update { it.copy(localForfeited = true) }
        if (state.isOnline) {
            onlineClient?.send("forfeit") {
                put("score", state.score)
                put("discsShot", state.discsShotTotal)
                put("accuracyPct", state.accuracyTotalPct)
            }
        }
        finishMatch(reason = if (state.isOnline) "You forfeited the match." else "Out of lives — round ended.")
    }

    // --- Between-Level Shop ---

    private fun onLevelTimerExpired() {
        val state = _uiState.value
        soundEngine.play(SoundEngine.Effect.LEVEL_CLEAR, volume = 0.85f)
        syncOnlineState(force = true)

        if (state.isOnline && state.level >= state.totalRoundsOnline) {
            finishMatch(reason = "All ${state.totalRoundsOnline} rounds completed!")
            return
        }

        _uiState.update {
            it.copy(
                phase = GamePhase.SHOP,
                discs = emptyList(),
                beams = emptyList(),
                localReadyForNext = false,
                opponent = it.opponent?.copy(readyForNext = false),
            )
        }

        if (state.opponent?.isBot == true) {
            botReadyJob?.cancel()
            botReadyJob = viewModelScope.launch {
                delay(2200L + Random.nextLong(1400L))
                if (_uiState.value.phase == GamePhase.SHOP && _uiState.value.opponent?.isBot == true) {
                    _uiState.update { cur ->
                        cur.copy(opponent = cur.opponent?.copy(readyForNext = true))
                    }
                    maybeAdvanceOnlineLevel()
                }
            }
        }
    }

    fun purchaseOrEquipWeapon(tier: WeaponTier) {
        val state = _uiState.value
        if (tier.level <= state.highestOwnedWeapon.level) {
            _uiState.update { it.copy(equippedWeapon = tier) }
            soundEngine.play(SoundEngine.Effect.TICK, volume = 0.6f, pitchRate = 1.2f)
            return
        }
        if (state.totalCoins < tier.costCoins) {
            _uiState.update { it.copy(toastMessage = "Need ${tier.costCoins - state.totalCoins} more coins!") }
            toastClearTimerSec = 2.0f
            return
        }
        val (newMatchCoins, newWalletCoins) = deductCoins(state, tier.costCoins)
        soundEngine.play(SoundEngine.Effect.UPGRADE, volume = 0.85f)
        _uiState.update {
            it.copy(
                coins = newMatchCoins,
                purchasedWalletCoins = newWalletCoins,
                highestOwnedWeapon = tier,
                equippedWeapon = tier,
                toastMessage = "${tier.displayName} equipped!",
            )
        }
        toastClearTimerSec = 2.2f
    }

    fun buyExtraLife() {
        val state = _uiState.value
        if (state.lives >= MAX_LIVES) {
            _uiState.update { it.copy(toastMessage = "Already at max lives ($MAX_LIVES)!") }
            toastClearTimerSec = 1.8f
            return
        }
        if (state.totalCoins < SHOP_EXTRA_LIFE_COST) {
            _uiState.update { it.copy(toastMessage = "Need ${SHOP_EXTRA_LIFE_COST - state.totalCoins} more coins!") }
            toastClearTimerSec = 2.0f
            return
        }
        val (newMatchCoins, newWalletCoins) = deductCoins(state, SHOP_EXTRA_LIFE_COST)
        soundEngine.play(SoundEngine.Effect.UPGRADE, volume = 0.8f, pitchRate = 1.15f)
        _uiState.update {
            it.copy(
                coins = newMatchCoins,
                purchasedWalletCoins = newWalletCoins,
                lives = (it.lives + 1).coerceAtMost(MAX_LIVES),
                toastMessage = "+1 Life purchased!",
            )
        }
        toastClearTimerSec = 1.8f
        syncOnlineState(force = true)
    }

    fun startNextLevelFromShop() {
        val state = _uiState.value
        if (!state.isOnline) {
            beginCountdown(level = state.level + 1)
            return
        }

        if (state.opponent?.isBot == true) {
            botReadyJob?.cancel()
            beginCountdown(level = state.level + 1)
            return
        }

        _uiState.update { it.copy(localReadyForNext = true) }
        onlineClient?.send("ready") {
            put("level", state.level + 1)
        }
        if (state.opponent?.forfeited == true) {
            finishMatch("Opponent forfeited — match complete!")
            return
        }
        maybeAdvanceOnlineLevel()
    }

    private fun maybeAdvanceOnlineLevel() {
        val state = _uiState.value
        if (state.phase == GamePhase.SHOP && state.localReadyForNext && state.opponent?.readyForNext == true) {
            val nextLvl = state.level + 1
            if (state.mode == GameMode.ONLINE_HOST) {
                if (state.opponent.isBot != true) {
                    onlineClient?.send("next_level") {
                        put("level", nextLvl)
                    }
                }
                beginCountdown(level = nextLvl)
            }
        }
    }

    private fun finishMatch(reason: String) {
        if (localFinishedMatch) return
        localFinishedMatch = true
        val state = _uiState.value
        val opp = state.opponent
        val didWin = if (!state.isOnline) {
            !state.localForfeited
        } else {
            when {
                state.localForfeited -> false
                opp?.forfeited == true -> true
                state.score > (opp?.score ?: 0) -> true
                state.score == (opp?.score ?: 0) && state.discsShotTotal >= (opp?.discsShot ?: 0) -> true
                else -> false
            }
        }

        soundEngine.play(
            if (didWin) SoundEngine.Effect.VICTORY else SoundEngine.Effect.DEFEAT,
            volume = 0.85f,
        )

        if (state.isOnline) {
            onlineClient?.send("finish") {
                put("score", state.score)
                put("discsShot", state.discsShotTotal)
                put("longestStreak", state.bestComboTotal)
                put("lives", state.lives)
                put("accuracyPct", state.accuracyTotalPct)
            }
        }

        val nextMatches = state.lifetimeMatchesPlayed + 1
        val nextWins = state.lifetimeWins + if (didWin) 1 else 0
        val nextDiscs = state.lifetimeDiscsShot + state.discsShotTotal
        val nextBestCombo = maxOf(state.lifetimeBestCombo, state.bestComboTotal)
        val nextHighScore = maxOf(state.highScore, state.score)
        val shareRoomCode = state.roomCode.takeIf { state.isOnline && state.opponent?.isBot != true && it.length >= 4 }
            ?: OnlineRoomClient.generateRoomCode(5)
        val dailyGrid = if (state.isDailyChallenge) {
            DailyChallengeHelper.buildEmojiGrid(
                hitHistory = dailyHitTiles,
                score = state.score,
                accuracyPct = state.accuracyTotalPct,
                bestCombo = state.bestComboTotal,
                dateKey = state.dailyDateKey.ifBlank { DailyChallengeHelper.todayKey() },
            )
        } else {
            ""
        }
        growthManager.recordMatchCompleted(
            discsHit = state.discsShotTotal,
            goldHits = state.roundStats.goldHits,
            bestCombo = state.bestComboTotal,
            accuracyPct = state.accuracyTotalPct,
            isDailyChallenge = state.isDailyChallenge,
            score = state.score,
            dailyEmojiGrid = dailyGrid,
            matchesPlayedTotal = nextMatches,
        )
        val referralBonus = growthManager.claimReferralBonusIfEligible(firstMatchCompleted = true)
        val nextWalletCoins = state.purchasedWalletCoins + referralBonus
        if (referralBonus > 0) {
            prefs.edit().putInt("purchased_wallet_coins", nextWalletCoins).apply()
            showToast("Referral Bonus Unlocked! +$referralBonus coins!")
        }

        prefs.edit()
            .putInt("high_score", nextHighScore)
            .putInt("lifetime_matches_played", nextMatches)
            .putInt("lifetime_wins", nextWins)
            .putInt("lifetime_discs_shot", nextDiscs)
            .putInt("lifetime_best_combo", nextBestCombo)
            .putBoolean("first_match_completed", true)
            .apply()

        val g = growthManager.state.value
        _uiState.update {
            it.copy(
                phase = GamePhase.SUMMARY,
                highScore = nextHighScore,
                purchasedWalletCoins = nextWalletCoins,
                lifetimeMatchesPlayed = nextMatches,
                lifetimeWins = nextWins,
                lifetimeDiscsShot = nextDiscs,
                lifetimeBestCombo = nextBestCombo,
                firstMatchCompleted = true,
                summaryChallengeRoomCode = shareRoomCode,
                dailyEmojiGrid = dailyGrid,
                coinBoosterMatchesLeft = g.coinBoosterMatchesLeft,
                hasCompletedOnboarding = true,
                shouldShowStarterOffer = g.shouldNudgeStarterBundle && !g.starterBundlePurchased,
                discs = emptyList(),
                beams = emptyList(),
                localWantsRematch = false,
                activeSabotage = null,
                sabotageTimeLeftSec = 0f,
                summaryReason = reason,
            )
        }
        syncCloudProgressNow(if (referralBonus > 0) nextWalletCoins else null)
        syncPublicCardIfSignedIn()
    }

    fun playAgain() {
        val state = _uiState.value
        if (!state.isOnline) {
            startSoloMode()
            return
        }
        val currentBot = activeBotProfile
        val currentBotEngine = botEngine
        if (state.opponent?.isBot == true && currentBot != null && currentBotEngine != null) {
            currentBotEngine.resetForNewMatch()
            val freshOpp = OpponentSnapshot(
                name = currentBot.name,
                score = 0,
                lives = MAX_LIVES,
                skillRating = currentBot.skillRating,
                rankTier = currentBot.rankTier.name,
                isBot = true,
            )
            resetRunState(
                mode = GameMode.ONLINE_HOST,
                roomCode = state.roomCode,
                opponent = freshOpp,
            )
            beginCountdown(level = 1)
            return
        }
        _uiState.update { it.copy(localWantsRematch = true) }
        onlineClient?.send("play_again")
        if (state.mode == GameMode.ONLINE_HOST && state.connectionState == ConnectionState.CONNECTED) {
            if (state.opponent?.wantsRematch == true || state.opponent?.finished == true) {
                hostStartOnlineMatch()
            } else {
                _uiState.update { it.copy(toastMessage = "Rematch ready — waiting for opponent...") }
                toastClearTimerSec = 2.8f
            }
        } else {
            _uiState.update {
                it.copy(toastMessage = "Rematch requested! Waiting for host...")
            }
            toastClearTimerSec = 2.8f
        }
    }

    private fun syncOnlineState(force: Boolean) {
        val state = _uiState.value
        if (!state.isOnline || onlineClient == null) return
        val now = System.currentTimeMillis()
        if (!force && (now - lastSyncSentMs) < 420L) return
        lastSyncSentMs = now
        onlineClient?.send("state") {
            put("name", state.playerName.ifBlank { "Player" })
            put("score", state.score)
            put("lives", state.lives)
            put("discsShot", state.discsShotTotal)
            put("longestStreak", state.bestComboTotal)
            put("level", state.level)
            put("accuracyPct", state.accuracyTotalPct)
        }
    }

    // --- Disc & Particle Spawners ---

    private fun spawnDisc(
        fromLeft: Boolean,
        level: Int,
        allowGold: Boolean,
        allowSpecials: Boolean = false,
        isOnline: Boolean = false,
    ): ClayDisc {
        val kindRoll = matchRng.nextFloat()
        val kind = when {
            allowSpecials && isOnline && kindRoll < 0.09f -> DiscKind.SABOTAGE
            allowSpecials && kindRoll < (if (isOnline) 0.21f else 0.13f) -> DiscKind.BOMB
            allowGold && kindRoll < (if (allowSpecials && isOnline) 0.30f else if (allowSpecials) 0.23f else 0.11f) -> DiscKind.GOLD
            level >= 3 && kindRoll < 0.48f -> DiscKind.EMERALD
            kindRoll < 0.72f -> DiscKind.COBALT
            else -> DiscKind.TERRACOTTA
        }

        val startX = if (fromLeft) 0.055f else 0.945f
        val startY = 0.855f

        // Solve upward velocity so disc apex stays cleanly between y = 0.16 and y = 0.44
        val apexY = 0.17f + matchRng.nextFloat() * 0.26f
        val deltaY = (startY - apexY).coerceAtLeast(0.32f)
        val vyBase = -sqrt(2f * gravityNorm * deltaY)
        val speedBoost = (1f + (level - 1) * 0.055f).coerceAtMost(1.32f) * kind.speedScale
        val vy = vyBase * (0.95f + matchRng.nextFloat() * 0.08f)

        // Horizontal flight duration approx 2 * |vy| / g
        val flightDuration = (2f * (-vy) / gravityNorm).coerceAtLeast(1.3f)
        val targetEndX = if (fromLeft) {
            0.55f + matchRng.nextFloat() * 0.46f
        } else {
            -0.01f + matchRng.nextFloat() * 0.46f
        }
        val vx = ((targetEndX - startX) / flightDuration) * (0.90f + speedBoost * 0.14f)

        // Radius scales gently down with level
        val baseRadius = (0.044f - (level - 1) * 0.0022f).coerceAtLeast(0.032f)
        val radiusNorm = baseRadius * kind.radiusScale

        val curveAmp = if (level <= 1) 0f else ((level - 1) * 0.055f + matchRng.nextFloat() * 0.05f).coerceAtMost(0.34f)

        return ClayDisc(
            id = nextEntityId++,
            kind = kind,
            x = startX,
            y = startY,
            vx = vx,
            vy = vy,
            radiusNorm = radiusNorm,
            windCurvePhase = matchRng.nextFloat() * (2f * PI.toFloat()),
            windCurveAmp = curveAmp,
            rotationRad = matchRng.nextFloat() * (2f * PI.toFloat()),
            spinSpeed = (if (fromLeft) 1f else -1f) * (2.6f + matchRng.nextFloat() * 3.0f),
            tiltAspect = 0.62f + matchRng.nextFloat() * 0.25f,
        )
    }

    private fun addLaunchSmoke(list: MutableList<ShardParticle>, x: Float, y: Float, dirX: Float) {
        repeat(6) {
            list.add(
                ShardParticle(
                    x = x + dirX * (0.01f + Random.nextFloat() * 0.02f),
                    y = y - Random.nextFloat() * 0.02f,
                    vx = dirX * (0.05f + Random.nextFloat() * 0.12f),
                    vy = -(0.06f + Random.nextFloat() * 0.12f),
                    sizeNorm = 0.012f + Random.nextFloat() * 0.016f,
                    color = Color.White,
                    alpha = 0.72f,
                    life = 0.45f + Random.nextFloat() * 0.22f,
                    maxLife = 0.67f,
                    rotation = Random.nextFloat() * 3f,
                    spin = Random.nextFloat() * 2f - 1f,
                    isSmoke = true,
                )
            )
        }
    }

    private fun addShatterBurst(list: MutableList<ShardParticle>, disc: ClayDisc, ar: Float) {
        val count = if (disc.kind == DiscKind.GOLD) 20 else 14
        val customPalette = _uiState.value.equippedShatter.palette
        repeat(count) { i ->
            val angle = (2f * PI.toFloat() * i / count) + (Random.nextFloat() - 0.5f) * 0.35f
            val speed = 0.16f + Random.nextFloat() * 0.28f
            val shardColor = when {
                customPalette.isNotEmpty() && disc.kind != DiscKind.GOLD -> customPalette[i % customPalette.size]
                disc.kind == DiscKind.GOLD -> if (i % 2 == 0) GoldCoin else Color(0xFFFFF3BF)
                i % 3 == 0 -> disc.kind.rimColor
                else -> disc.kind.primaryColor
            }
            list.add(
                ShardParticle(
                    x = disc.x,
                    y = disc.y,
                    vx = cos(angle) * speed / ar,
                    vy = sin(angle) * speed - 0.08f,
                    sizeNorm = 0.011f + Random.nextFloat() * 0.013f,
                    color = shardColor,
                    alpha = 1f,
                    life = 0.45f + Random.nextFloat() * 0.32f,
                    maxLife = 0.77f,
                    rotation = Random.nextFloat() * 6.28f,
                    spin = (Random.nextFloat() - 0.5f) * 14f,
                )
            )
        }

        // Dust puff ring
        repeat(5) {
            val angle = Random.nextFloat() * 6.28f
            list.add(
                ShardParticle(
                    x = disc.x,
                    y = disc.y,
                    vx = cos(angle) * 0.07f / ar,
                    vy = sin(angle) * 0.07f,
                    sizeNorm = 0.022f + Random.nextFloat() * 0.014f,
                    color = if (disc.kind == DiscKind.GOLD) Color(0xFFFEF08A) else ClayOrange.copy(alpha = 0.65f),
                    alpha = 0.65f,
                    life = 0.36f,
                    maxLife = 0.36f,
                    rotation = angle,
                    spin = 1f,
                    isSmoke = true,
                )
            )
        }

        // Popping golden coin sparkle particles
        val coinParticles = if (disc.kind == DiscKind.GOLD) 6 else 2
        repeat(coinParticles) { idx ->
            list.add(
                ShardParticle(
                    x = disc.x,
                    y = disc.y,
                    vx = ((Random.nextFloat() - 0.5f) * 0.16f) / ar,
                    vy = -(0.22f + Random.nextFloat() * 0.14f + idx * 0.015f),
                    sizeNorm = 0.013f,
                    color = GoldCoin,
                    alpha = 1f,
                    life = 0.62f,
                    maxLife = 0.62f,
                    rotation = 0f,
                    spin = 8f,
                    isCoin = true,
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        clearBotSession()
        searchTimerJob?.cancel()
        stopProfileObserver()
        matchmakingClient.disconnectAll()
        onlineClient?.disconnect(sendLeave = true)
        billingManager.release()
        soundEngine.release()
    }
}
