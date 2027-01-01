package com.example.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.account.AccountUiState
import com.example.game.ConnectionState
import com.example.game.GameMode
import com.example.game.GameUiState
import com.example.game.GrowthHubTab
import com.example.game.GrowthUiState
import com.example.game.buildWebChallengeLink
import com.example.social.CoinGift
import com.example.social.FriendEntry
import com.example.social.FriendRequest
import com.example.social.LobbyPeer
import com.example.social.LobbyTab
import com.example.social.SocialUiState
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RangeCream
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.SlateMuted

@Composable
fun LobbyOverlay(
    state: GameUiState,
    accountState: AccountUiState,
    socialState: SocialUiState,
    growthState: GrowthUiState = GrowthUiState(),
    onNameChange: (String) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onSoloClick: () -> Unit,
    onQuickFirstShot: () -> Unit = onSoloClick,
    onStartDailyChallenge: () -> Unit = onSoloClick,
    onOpenGrowthHub: (GrowthHubTab) -> Unit = {},
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onOpenCoinStore: () -> Unit,
    onOpenAccount: () -> Unit,
    onToggleMute: () -> Unit,
    onSelectTab: (LobbyTab) -> Unit,
    onStartAutoMatch: () -> Unit,
    onStopAutoMatch: () -> Unit,
    onChallengePeer: (LobbyPeer) -> Unit,
    onAddFriendToPlayer: (uid: String, name: String) -> Unit,
    onSignInClick: () -> Unit,
    onFriendCodeInputChange: (String) -> Unit,
    onSendFriendRequestByCode: () -> Unit,
    onCopyFriendCode: () -> Unit,
    onAcceptFriendRequest: (FriendRequest) -> Unit,
    onDeclineFriendRequest: (String) -> Unit,
    onClaimCoinGift: (CoinGift) -> Unit,
    onChallengeFriend: (FriendEntry) -> Unit,
    onOpenGiftModal: (FriendEntry) -> Unit,
    onRemoveFriend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Coin Store wallet pill top-left
        Surface(
            onClick = onOpenCoinStore,
            shape = RoundedCornerShape(24.dp),
            color = GoldDeep.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, GoldCoin),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .height(48.dp)
                .testTag("lobby_coin_store_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.MonetizationOn,
                    contentDescription = null,
                    tint = GoldCoin,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "${state.purchasedWalletCoins} +",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FredokaFontFamily,
                        color = Color.White,
                    ),
                )
            }
        }

        // Account & Sound controls top-right
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onOpenAccount,
                shape = RoundedCornerShape(24.dp),
                color = if (accountState.isSignedIn) {
                    Color(0xFF065F46).copy(alpha = 0.92f)
                } else {
                    EspressoInk.copy(alpha = 0.78f)
                },
                border = BorderStroke(
                    1.5.dp,
                    if (accountState.isSignedIn) Color(0xFF34D399) else Color.White.copy(alpha = 0.35f),
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("lobby_account_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (accountState.isSignedIn) Icons.Default.CloudDone else Icons.Default.AccountCircle,
                        contentDescription = stringResource(R.string.cd_open_account),
                        tint = if (accountState.isSignedIn) Color(0xFF6EE7B7) else Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (accountState.isSignedIn) "Synced" else stringResource(R.string.btn_account_short),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                        ),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = EspressoInk.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("lobby_mute_button"),
                ) {
                    Icon(
                        imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 52.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(12.dp))

            // Hero Title Badge
            Surface(
                shape = CircleShape,
                color = ClayOrange,
                border = BorderStroke(3.dp, Color.White),
                shadowElevation = 8.dp,
            ) {
                Icon(
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(40.dp),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FredokaFontFamily,
                        fontSize = 40.sp,
                        lineHeight = 44.sp,
                        color = Color.White,
                    ),
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EspressoInk.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = if (state.highScore > 0) {
                            "Best Score: ${state.highScore}  •  45s Rounds"
                        } else {
                            "Vibrant Outdoor Range  •  45s Rounds"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(color = GoldCoin),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }
            }

            // Main Lobby Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RangeCream.copy(alpha = 0.96f),
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val incomingBadge = socialState.incomingRequests.size + socialState.incomingGifts.size
                    LobbyTabBar(
                        selectedTab = socialState.selectedTab,
                        incomingBadgeCount = incomingBadge,
                        onSelectTab = onSelectTab,
                    )

                    when (socialState.selectedTab) {
                        LobbyTab.PLAY -> {
                            // Instant first-launch warm-up CTA
                            if (!growthState.hasCompletedOnboarding) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ClayOrange.copy(alpha = 0.14f),
                                    border = BorderStroke(1.5.dp, ClayOrange),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "New Shooter Warm-Up",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = EspressoInk,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            )
                                            Text(
                                                text = "Jump straight into your first clay barrage!",
                                                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                            )
                                        }
                                        Button(
                                            onClick = onQuickFirstShot,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("quick_first_shot_button"),
                                        ) {
                                            Text(stringResource(R.string.btn_quick_warmup))
                                        }
                                    }
                                }
                            }

                            // Daily Challenge + Rewards & Shop quick entry pills
                            val hasUnclaimedDaily = growthState.streakReminderEnabled &&
                                (!growthState.loginClaimedToday || growthState.dailyMissions.any { it.isComplete && !it.claimed })
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onStartDailyChallenge,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, GoldDeep.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldDeep),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lobby_daily_challenge_button"),
                                ) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (growthState.dailyCompleted) "Daily ✓" else "Daily Run",
                                        maxLines = 1,
                                    )
                                }
                                Button(
                                    onClick = { onOpenGrowthHub(if (hasUnclaimedDaily) GrowthHubTab.DAILY else GrowthHubTab.SHOP) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasUnclaimedDaily) Color(0xFF059669) else EspressoInk,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lobby_rewards_shop_button"),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (hasUnclaimedDaily) "Rewards •" else "Shop & Pass",
                                        maxLines = 1,
                                    )
                                }
                            }

                            // Display Name Input
                            OutlinedTextField(
                                value = state.playerName,
                                onValueChange = onNameChange,
                                label = { Text(stringResource(R.string.label_player_name)) },
                                placeholder = { Text(stringResource(R.string.hint_player_name)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = ClayOrange,
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ClayOrange,
                                    unfocusedBorderColor = EspressoInk.copy(alpha = 0.25f),
                                    focusedTextColor = EspressoInk,
                                    unfocusedTextColor = EspressoInk,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lobby_name_input"),
                            )

                            // Primary Online Action: Auto-Match by Skill
                            Button(
                                onClick = onStartAutoMatch,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkyZenith,
                                    contentColor = Color.White,
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("quick_skill_match_button"),
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(R.string.btn_find_skill_match)} (${socialState.myRankTier.label})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FredokaFontFamily),
                                )
                            }

                            // Solo Practice
                            Button(
                                onClick = onSoloClick,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClayOrange,
                                    contentColor = Color.White,
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("solo_mode_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_solo_mode),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FredokaFontFamily),
                                )
                            }

                            // Divider
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = EspressoInk.copy(alpha = 0.14f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Group,
                                        contentDescription = null,
                                        tint = SkyZenith,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "PRIVATE ROOM FOR FRIENDS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = SlateMuted,
                                            letterSpacing = 0.8.sp,
                                        ),
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.weight(1f), color = EspressoInk.copy(alpha = 0.14f))
                            }

                            // Online Match Length Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Rounds:",
                                    style = MaterialTheme.typography.labelLarge.copy(color = EspressoInk),
                                )
                                listOf(1, 3, 5).forEach { rounds ->
                                    FilterChip(
                                        selected = state.totalRoundsOnline == rounds,
                                        onClick = { onSelectRounds(rounds) },
                                        label = {
                                            Text(
                                                text = "$rounds",
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SkyZenith,
                                            selectedLabelColor = Color.White,
                                        ),
                                        modifier = Modifier.testTag("rounds_chip_$rounds"),
                                    )
                                }
                            }

                            // Create Online Room
                            OutlinedButton(
                                onClick = onCreateRoomClick,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, SkyZenith),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyZenith),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("create_room_button"),
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_create_room),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            // Join Online Room Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = state.joinCodeInput,
                                    onValueChange = onJoinCodeChange,
                                    placeholder = { Text(stringResource(R.string.hint_room_code)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        letterSpacing = 2.sp,
                                        color = EspressoInk,
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Go,
                                    ),
                                    keyboardActions = KeyboardActions(onGo = { onJoinRoomClick() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = SkyZenith,
                                        unfocusedBorderColor = EspressoInk.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_room_code_input"),
                                )

                                Button(
                                    onClick = onJoinRoomClick,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SkyZenith,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("join_room_button"),
                                ) {
                                    Text(
                                        text = "Join",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                MiniFeatureLabel(Icons.Default.Public, "Skill Match")
                                MiniFeatureLabel(Icons.Default.EmojiEvents, "3 Weapons")
                                MiniFeatureLabel(Icons.Default.Group, "Gift Coins")
                            }
                        }

                        LobbyTab.ONLINE_LOBBY -> {
                            OnlineLobbyPanel(
                                socialState = socialState,
                                isSignedIn = accountState.isSignedIn,
                                myUid = accountState.userId,
                                onStartSearch = onStartAutoMatch,
                                onStopSearch = onStopAutoMatch,
                                onChallengePeer = onChallengePeer,
                                onAddFriend = onAddFriendToPlayer,
                                onCreatePrivateRoom = onCreateRoomClick,
                            )
                        }

                        LobbyTab.FRIENDS -> {
                            FriendsPanel(
                                socialState = socialState,
                                isSignedIn = accountState.isSignedIn,
                                walletCoins = state.purchasedWalletCoins,
                                onSignInClick = onSignInClick,
                                onFriendCodeInputChange = onFriendCodeInputChange,
                                onSendFriendRequestByCode = onSendFriendRequestByCode,
                                onCopyFriendCode = onCopyFriendCode,
                                onAcceptRequest = onAcceptFriendRequest,
                                onDeclineRequest = onDeclineFriendRequest,
                                onClaimGift = onClaimCoinGift,
                                onChallengeFriend = onChallengeFriend,
                                onOpenGiftModal = onOpenGiftModal,
                                onRemoveFriend = onRemoveFriend,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFeatureLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted))
    }
}

@Composable
fun RoomWaitingOverlay(
    state: GameUiState,
    canAddOpponentAsFriend: Boolean,
    onAddOpponentAsFriend: (uid: String, name: String) -> Unit,
    onCopyCode: () -> Unit,
    onCopyChallengeLink: () -> Unit,
    onHostStart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isHost = state.mode == GameMode.ONLINE_HOST
    val opponent = state.opponent

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream.copy(alpha = 0.96f),
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("room_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back_to_lobby),
                            tint = EspressoInk,
                        )
                    }
                    Text(
                        text = if (isHost) "Online Room Ready" else "Joining Room",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FredokaFontFamily,
                            color = EspressoInk,
                        ),
                    )
                    Spacer(Modifier.size(48.dp))
                }

                // Room Code Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(2.dp, SkyZenith.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "ROOM CODE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = SkyZenith,
                                letterSpacing = 1.6.sp,
                            ),
                        )
                        Text(
                            text = state.roomCode,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = EspressoInk,
                                letterSpacing = 6.sp,
                            ),
                            modifier = Modifier.testTag("room_code_display"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(state.roomCode))
                                    onCopyCode()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("copy_room_code_button"),
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Code")
                            }
                            OutlinedButton(
                                onClick = {
                                    val challengeLink = buildWebChallengeLink(state.roomCode)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Join my ShatterZing match!")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Play ShatterZing with me! Tap to play on iPhone, Android, or web: $challengeLink (Room Code: ${state.roomCode})",
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Challenge Link"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("share_room_code_button"),
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }

                        Button(
                            onClick = {
                                val challengeLink = buildWebChallengeLink(state.roomCode)
                                clipboard.setText(AnnotatedString(challengeLink))
                                onCopyChallengeLink()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyZenith),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_challenge_link_button"),
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_copy_challenge_link))
                        }

                        Text(
                            text = "Works on iPhone Safari, Android & web!",
                            style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Connection / Opponent status
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (opponent != null) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                    border = BorderStroke(
                        1.dp,
                        if (opponent != null) Color(0xFF10B981) else EspressoInk.copy(alpha = 0.14f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when {
                            opponent != null -> {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            state.connectionState == ConnectionState.CONNECTING ||
                                state.connectionState == ConnectionState.WAITING_FOR_OPPONENT -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 3.dp,
                                    color = SkyZenith,
                                )
                            }
                            else -> {
                                Icon(
                                    Icons.Default.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    opponent != null -> "${opponent.name} is ready!"
                                    else -> "Waiting for player"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                            )
                            Text(
                                text = state.connectionMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                            )
                            if (opponent?.isBot == true) {
                                Text(
                                    text = "Quick Match rival (skill-matched)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = SkyZenith,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                        if (canAddOpponentAsFriend && opponent != null && !opponent.userId.isNullOrBlank()) {
                            IconButton(
                                onClick = { onAddOpponentAsFriend(opponent.userId, opponent.name) },
                                modifier = Modifier.testTag("room_add_friend_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = stringResource(R.string.btn_add_friend),
                                    tint = SkyZenith,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Match Format: ${state.totalRoundsOnline} ${if (state.totalRoundsOnline == 1) "round" else "rounds"} × 45s",
                    style = MaterialTheme.typography.labelLarge.copy(color = SlateMuted),
                )

                if (isHost) {
                    Button(
                        onClick = onHostStart,
                        enabled = opponent != null,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("host_start_match_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_start_match),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FredokaFontFamily),
                        )
                    }
                } else {
                    Text(
                        text = if (opponent != null) "Waiting for host to launch..." else "Connecting...",
                        style = MaterialTheme.typography.bodyMedium.copy(color = SkyZenith, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
