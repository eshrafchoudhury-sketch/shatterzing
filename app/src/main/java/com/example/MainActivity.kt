package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import android.net.Uri
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.game.WEB_CHALLENGE_BASE_URL
import com.example.game.ZingPassHelper
import android.content.Intent
import com.example.ui.AccountModal
import com.example.ui.ActiveTauntPopup
import com.example.ui.CoinStoreModal
import com.example.ui.CountdownOverlay
import com.example.ui.GameHudOverlay
import com.example.ui.GiftCoinsModal
import com.example.ui.GrowthHubModal
import com.example.ui.IncomingInviteBanner
import com.example.ui.LobbyOverlay
import com.example.ui.OutOfLivesModal
import com.example.ui.QuickTauntBar
import com.example.ui.RangeCanvas
import com.example.ui.RoomWaitingOverlay
import com.example.ui.SummaryModal
import com.example.ui.UpgradeShopModal
import com.example.ui.theme.ClayDiscBlitzTheme
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GoldCoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialRoomCode = extractRoomCode(intent)
        val initialReferralCode = extractReferralCode(intent)
        setContent {
            ClayDiscBlitzTheme {
                ClayDiscBlitzApp(
                    initialRoomCode = initialRoomCode,
                    initialReferralCode = initialReferralCode,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val roomCode = extractRoomCode(intent)
        val referralCode = extractReferralCode(intent)
        if (!roomCode.isNullOrBlank() || !referralCode.isNullOrBlank()) {
            setContent {
                ClayDiscBlitzTheme {
                    ClayDiscBlitzApp(
                        initialRoomCode = roomCode,
                        initialReferralCode = referralCode,
                    )
                }
            }
        }
    }

    private fun extractRoomCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val isCustomDeepLink = data.scheme == "claydiscblitz" && data.host == "join"
        val hostedHost = Uri.parse(WEB_CHALLENGE_BASE_URL).host.orEmpty()
        val host = data.host.orEmpty()
        val isWebChallengeLink = data.scheme == "https" &&
            (host.equals(hostedHost, ignoreCase = true) || host.startsWith("ais-dev-"))
        if (!isCustomDeepLink && !isWebChallengeLink) return null
        return data.getQueryParameter("room")
            ?.trim()
            ?.uppercase()
            ?.filter { it.isLetterOrDigit() }
            ?.takeIf { it.length in 4..6 }
    }

    private fun extractReferralCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "https" && data.scheme != "claydiscblitz") return null
        return data.getQueryParameter("ref")
            ?.trim()
            ?.uppercase()
            ?.filter { it.isLetterOrDigit() }
            ?.takeIf { it.length in 4..8 }
    }
}

@Composable
fun ClayDiscBlitzApp(
    initialRoomCode: String? = null,
    initialReferralCode: String? = null,
    viewModel: GameViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val socialState by viewModel.socialState.collectAsStateWithLifecycle()
    val growthState by viewModel.growthState.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var aspectRatio by remember { mutableFloatStateOf(0.56f) }

    LaunchedEffect(Unit) {
        viewModel.trySilentAutoSignIn(context)
    }

    LaunchedEffect(initialReferralCode) {
        if (!initialReferralCode.isNullOrBlank()) {
            viewModel.applyReferralCode(initialReferralCode)
        }
    }

    LaunchedEffect(initialRoomCode) {
        if (!initialRoomCode.isNullOrBlank()) {
            viewModel.joinRoomFromDeepLink(initialRoomCode)
        }
    }

    // Recover any completed Google Play purchases when returning to foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Fixed-safe 60-120Hz frame loop synchronized to display vsync
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    viewModel.stepFrame(dtSec, aspectRatio)
                }
                lastNanos = frameNanos
            }
        }
    }

    // Back gesture closes modals first, otherwise returns to Lobby
    BackHandler(
        enabled = growthState.isHubOpen ||
            socialState.giftTargetFriend != null ||
            accountState.isAccountModalOpen ||
            state.isCoinStoreOpen ||
            state.phase != GamePhase.LOBBY
    ) {
        when {
            growthState.isHubOpen -> viewModel.closeGrowthHub()
            socialState.giftTargetFriend != null -> viewModel.closeGiftCoinsModal()
            accountState.isAccountModalOpen -> viewModel.closeAccountModal()
            state.isCoinStoreOpen -> viewModel.closeCoinStore()
            else -> viewModel.returnToLobby()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed live animated outdoor shooting range Canvas
        RangeCanvas(
            state = state,
            onShootTap = viewModel::onShootTap,
            onHoverMove = viewModel::updateHoverPosition,
            onAspectRatioChanged = { ar -> aspectRatio = ar },
            modifier = Modifier.fillMaxSize(),
        )

        val oppUid = state.opponent?.userId
        val canAddOpponent = accountState.isSignedIn &&
            !oppUid.isNullOrBlank() &&
            oppUid != accountState.userId &&
            socialState.friends.none { it.friendUid == oppUid }

        // Phase Overlays
        when (state.phase) {
            GamePhase.LOBBY -> {
                LobbyOverlay(
                    state = state,
                    accountState = accountState,
                    socialState = socialState,
                    growthState = growthState,
                    onNameChange = viewModel::updatePlayerName,
                    onJoinCodeChange = viewModel::updateJoinCodeInput,
                    onSelectRounds = viewModel::selectTotalRounds,
                    onSoloClick = viewModel::startSoloMode,
                    onQuickFirstShot = viewModel::startQuickFirstShot,
                    onStartDailyChallenge = viewModel::startDailyChallenge,
                    onOpenGrowthHub = viewModel::openGrowthHub,
                    onCreateRoomClick = viewModel::createOnlineRoom,
                    onJoinRoomClick = viewModel::joinOnlineRoom,
                    onOpenCoinStore = viewModel::openCoinStore,
                    onOpenAccount = viewModel::openAccountModal,
                    onToggleMute = viewModel::toggleMute,
                    onSelectTab = viewModel::selectLobbyTab,
                    onStartAutoMatch = viewModel::startAutoMatchmaking,
                    onStopAutoMatch = viewModel::stopAutoMatchmaking,
                    onChallengePeer = viewModel::challengeLobbyPeer,
                    onAddFriendToPlayer = viewModel::sendFriendRequestToPlayer,
                    onSignInClick = { viewModel.startGoogleSignIn(context) },
                    onFriendCodeInputChange = viewModel::updateFriendCodeInput,
                    onSendFriendRequestByCode = viewModel::sendFriendRequestByCode,
                    onCopyFriendCode = viewModel::notifyCopiedFriendCode,
                    onAcceptFriendRequest = viewModel::acceptFriendRequest,
                    onDeclineFriendRequest = viewModel::declineFriendRequest,
                    onClaimCoinGift = viewModel::claimCoinGift,
                    onChallengeFriend = viewModel::inviteFriendToMatch,
                    onOpenGiftModal = viewModel::openGiftCoinsModal,
                    onRemoveFriend = viewModel::removeFriend,
                )
            }

            GamePhase.ROOM_WAITING -> {
                RoomWaitingOverlay(
                    state = state,
                    canAddOpponentAsFriend = canAddOpponent,
                    onAddOpponentAsFriend = viewModel::sendFriendRequestToPlayer,
                    onCopyCode = viewModel::notifyCopiedRoomCode,
                    onCopyChallengeLink = { viewModel.notifyCopiedChallengeLink(fromSummary = false) },
                    onHostStart = viewModel::hostStartOnlineMatch,
                    onBack = viewModel::returnToLobby,
                )
            }

            GamePhase.COUNTDOWN -> {
                GameHudOverlay(
                    state = state,
                    onToggleMute = viewModel::toggleMute,
                    onExitClick = viewModel::returnToLobby,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                CountdownOverlay(
                    level = state.level,
                    number = state.countdownNumber,
                    weapon = state.equippedWeapon,
                )
            }

            GamePhase.PLAYING -> {
                GameHudOverlay(
                    state = state,
                    onToggleMute = viewModel::toggleMute,
                    onExitClick = viewModel::returnToLobby,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                if (state.isOnline) {
                    QuickTauntBar(
                        onSendTaunt = viewModel::sendTaunt,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                state.activeTaunt?.let { taunt ->
                    ActiveTauntPopup(
                        taunt = taunt,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 120.dp),
                    )
                }
            }

            GamePhase.OUT_OF_LIVES -> {
                GameHudOverlay(
                    state = state,
                    onToggleMute = viewModel::toggleMute,
                    onExitClick = viewModel::returnToLobby,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                OutOfLivesModal(
                    state = state,
                    freeBonusDropsRemaining = (ZingPassHelper.BONUS_DROPS_PER_DAY - growthState.bonusDropsClaimedToday).coerceAtLeast(0),
                    onClaimFreeBonusCoins = viewModel::claimFreeBonusCoins,
                    onRevive = viewModel::reviveWithCoins,
                    onOpenCoinStore = viewModel::openCoinStore,
                    onForfeit = viewModel::forfeitRound,
                )
            }

            GamePhase.SHOP -> {
                UpgradeShopModal(
                    state = state,
                    onSelectWeapon = viewModel::purchaseOrEquipWeapon,
                    onBuyExtraLife = viewModel::buyExtraLife,
                    onOpenCoinStore = viewModel::openCoinStore,
                    onContinue = viewModel::startNextLevelFromShop,
                )
            }

            GamePhase.SUMMARY -> {
                SummaryModal(
                    state = state,
                    canAddOpponentAsFriend = canAddOpponent,
                    onAddOpponentAsFriend = viewModel::sendFriendRequestToPlayer,
                    onCopyChallengeLink = { viewModel.notifyCopiedChallengeLink(fromSummary = true) },
                    onOpenCoinStore = viewModel::openCoinStore,
                    onPlayAgain = viewModel::playAgain,
                    onBackToLobby = viewModel::returnToLobby,
                )
            }
        }

        // Game Account & Cloud Save Overlay
        if (accountState.isAccountModalOpen) {
            AccountModal(
                accountState = accountState,
                gameState = state,
                onGoogleSignInClick = { viewModel.startGoogleSignIn(context) },
                onSyncNowClick = { viewModel.syncCloudProgressNow() },
                onSignOutClick = viewModel::signOutAccount,
                onRequestDeleteAccount = viewModel::requestDeleteAccountData,
                onConfirmDeleteAccount = viewModel::confirmDeleteAccountData,
                onCancelDeleteAccount = viewModel::cancelDeleteAccountData,
                onDismiss = viewModel::closeAccountModal,
            )
        }

        // Rewards, Daily Challenge, Cosmetics Shop, Zing Pass & Leaderboard Hub Overlay
        if (growthState.isHubOpen) {
            GrowthHubModal(
                growthState = growthState,
                gameState = state,
                myFriendCode = socialState.myFriendCode,
                isSignedIn = accountState.isSignedIn,
                onSelectTab = viewModel::selectGrowthTab,
                onStartDailyChallenge = viewModel::startDailyChallenge,
                onClaimLoginStreak = viewModel::claimLoginStreakReward,
                onClaimMission = viewModel::claimDailyMission,
                onToggleStreakReminder = viewModel::toggleStreakReminder,
                onSelectSkin = viewModel::selectOrBuySkin,
                onSelectShatter = viewModel::selectOrBuyShatter,
                onSelectReticle = viewModel::selectOrBuyReticle,
                onSelectArena = viewModel::selectOrBuyArena,
                onBuyCoinBooster = viewModel::buyCoinBooster,
                onOpenCoinStore = {
                    viewModel.closeGrowthHub()
                    viewModel.openCoinStore()
                },
                onUnlockPassWithCoins = viewModel::unlockPassWithCoins,
                onClaimPassTier = viewModel::claimPassTier,
                onRefreshLeaderboard = { viewModel.refreshLeaderboard(force = true) },
                onReferralInputChange = viewModel::updateReferralInput,
                onApplyReferralCode = { viewModel.applyReferralCode() },
                onDismiss = viewModel::closeGrowthHub,
            )
        }

        // Google Play Billing Coin Store Overlay
        if (state.isCoinStoreOpen) {
            CoinStoreModal(
                billingState = billingState,
                currentCoins = state.totalCoins,
                freeBonusDropsRemaining = (ZingPassHelper.BONUS_DROPS_PER_DAY - growthState.bonusDropsClaimedToday).coerceAtLeast(0),
                onClaimFreeBonusCoins = viewModel::claimFreeBonusCoins,
                onBuyPack = { productId ->
                    val activity = context as? Activity
                    if (activity != null) {
                        viewModel.purchaseCoinPack(activity, productId)
                    }
                },
                onRefresh = viewModel::refreshCoinStore,
                onDismiss = viewModel::closeCoinStore,
            )
        }

        // Gift Coins Modal Overlay
        socialState.giftTargetFriend?.let { targetFriend ->
            GiftCoinsModal(
                friend = targetFriend,
                walletCoins = state.purchasedWalletCoins,
                selectedAmount = socialState.selectedGiftAmount,
                noteInput = socialState.giftNoteInput,
                isBusy = socialState.isBusy,
                errorMessage = socialState.errorMessage,
                onSelectAmount = viewModel::selectGiftAmount,
                onNoteChange = viewModel::updateGiftNote,
                onConfirmSend = viewModel::confirmSendCoinGift,
                onDismiss = viewModel::closeGiftCoinsModal,
            )
        }

        // Incoming Live Friend Match Invite Banner
        AnimatedVisibility(
            visible = socialState.pendingInvite != null &&
                state.phase != GamePhase.PLAYING &&
                state.phase != GamePhase.COUNTDOWN,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 64.dp, start = 16.dp, end = 16.dp),
        ) {
            socialState.pendingInvite?.let { invite ->
                IncomingInviteBanner(
                    invite = invite,
                    onAccept = { viewModel.acceptMatchInvite(invite) },
                    onDismiss = viewModel::dismissMatchInvite,
                )
            }
        }

        // Transient feedback toast pill
        AnimatedVisibility(
            visible = !state.toastMessage.isNullOrBlank(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 24.dp, start = 20.dp, end = 20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = EspressoInk.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, GoldCoin.copy(alpha = 0.7f)),
                shadowElevation = 8.dp,
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}
