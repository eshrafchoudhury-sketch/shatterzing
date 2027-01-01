package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.social.CoinGift
import com.example.social.FriendEntry
import com.example.social.FriendRequest
import com.example.social.LobbyPeer
import com.example.social.LobbyTab
import com.example.social.MatchInvite
import com.example.social.RankTier
import com.example.social.SkillRatingHelper
import com.example.social.SocialUiState
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.HeartRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RangeCream
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.SlateMuted
import kotlin.math.abs

@Composable
fun LobbyTabBar(
    selectedTab: LobbyTab,
    incomingBadgeCount: Int,
    onSelectTab: (LobbyTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EspressoInk.copy(alpha = 0.08f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LobbyTabButton(
                label = stringResource(R.string.tab_play),
                icon = Icons.Default.TrackChanges,
                selected = selectedTab == LobbyTab.PLAY,
                badgeCount = 0,
                onClick = { onSelectTab(LobbyTab.PLAY) },
                testTag = "lobby_tab_play",
                modifier = Modifier.weight(1f),
            )
            LobbyTabButton(
                label = stringResource(R.string.tab_online_lobby),
                icon = Icons.Default.Public,
                selected = selectedTab == LobbyTab.ONLINE_LOBBY,
                badgeCount = 0,
                onClick = { onSelectTab(LobbyTab.ONLINE_LOBBY) },
                testTag = "lobby_tab_online",
                modifier = Modifier.weight(1f),
            )
            LobbyTabButton(
                label = stringResource(R.string.tab_friends),
                icon = Icons.Default.Group,
                selected = selectedTab == LobbyTab.FRIENDS,
                badgeCount = incomingBadgeCount,
                onClick = { onSelectTab(LobbyTab.FRIENDS) },
                testTag = "lobby_tab_friends",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LobbyTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        label = "tab_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) EspressoInk else SlateMuted,
        label = "tab_fg",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ClayOrange else contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = contentColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badgeCount > 0) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(HeartRed, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun OnlineLobbyPanel(
    socialState: SocialUiState,
    isSignedIn: Boolean,
    myUid: String?,
    onStartSearch: () -> Unit,
    onStopSearch: () -> Unit,
    onChallengePeer: (LobbyPeer) -> Unit,
    onAddFriend: (uid: String, name: String) -> Unit,
    onCreatePrivateRoom: () -> Unit,
) {
    val pulseTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "radar_scale",
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Skill Rank Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = socialState.myRankTier.color.copy(alpha = 0.12f),
            border = BorderStroke(1.5.dp, socialState.myRankTier.color.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "YOUR SKILL BRACKET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = socialState.myRankTier.color,
                            letterSpacing = 0.8.sp,
                        ),
                    )
                    Text(
                        text = "${socialState.myRankTier.label}  •  ${socialState.mySkillRating} SR",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FredokaFontFamily,
                            color = EspressoInk,
                        ),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = socialState.myRankTier.color,
                ) {
                    Text(
                        text = socialState.myRankTier.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Primary Auto-Match Button
        if (socialState.isAutoMatchSearching) {
            Button(
                onClick = onStopSearch,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HeartRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cancel_auto_match_button"),
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier
                        .size(20.dp)
                        .scale(pulseScale),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${stringResource(R.string.btn_cancel_search)} (${socialState.searchElapsedSec}s)",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FredokaFontFamily),
                )
            }
        } else {
            Button(
                onClick = onStartSearch,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkyZenith),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("find_skill_match_button"),
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_find_skill_match),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FredokaFontFamily),
                )
            }
        }

        Text(
            text = socialState.lobbyConnectionStatus +
                if (socialState.expandedToOpenPool) " (Open Pool)" else "",
            style = MaterialTheme.typography.labelMedium.copy(color = SlateMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        HorizontalDivider(color = EspressoInk.copy(alpha = 0.10f))

        // Live Online Players List
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "PLAYERS IN LOBBY (${socialState.lobbyPeers.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = SlateMuted,
                    letterSpacing = 0.8.sp,
                ),
            )
            if (socialState.isAutoMatchSearching) {
                Text(
                    text = "Auto-pairing on skill",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF059669)),
                )
            }
        }

        if (socialState.lobbyPeers.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Default.Public,
                        contentDescription = null,
                        tint = SkyZenith.copy(alpha = 0.65f),
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = if (socialState.isAutoMatchSearching) {
                            "Waiting for another shooter to join your bracket..."
                        } else {
                            "Tap Find Skill Match to enter the live queue."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(
                        onClick = onCreatePrivateRoom,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("lobby_create_private_room_button"),
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Private Room Instead")
                    }
                }
            }
        } else {
            socialState.lobbyPeers.forEach { peer ->
                val diff = abs(peer.skillRating - socialState.mySkillRating)
                val alreadyFriend = peer.uid != null && socialState.friends.any { it.friendUid == peer.uid }
                val canAdd = isSignedIn && !peer.uid.isNullOrBlank() && peer.uid != myUid && !alreadyFriend
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, peer.rankTier.color.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = peer.name,
                                style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                RankBadgeSmall(peer.rankTier)
                                Text(
                                    text = "${peer.skillRating} SR (${if (diff <= 150) "Even match" else "±$diff"})",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                )
                            }
                        }
                        if (canAdd) {
                            IconButton(
                                onClick = { onAddFriend(peer.uid!!, peer.name) },
                                modifier = Modifier.testTag("peer_add_friend_${peer.clientId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = stringResource(R.string.btn_add_friend),
                                    tint = SkyZenith,
                                )
                            }
                        }
                        Button(
                            onClick = { onChallengePeer(peer) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("peer_challenge_${peer.clientId}"),
                        ) {
                            Text(
                                text = stringResource(R.string.btn_challenge),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendsPanel(
    socialState: SocialUiState,
    isSignedIn: Boolean,
    walletCoins: Int,
    onSignInClick: () -> Unit,
    onFriendCodeInputChange: (String) -> Unit,
    onSendFriendRequestByCode: () -> Unit,
    onCopyFriendCode: () -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onClaimGift: (CoinGift) -> Unit,
    onChallengeFriend: (FriendEntry) -> Unit,
    onOpenGiftModal: (FriendEntry) -> Unit,
    onRemoveFriend: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current

    if (!isSignedIn) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, SkyZenith.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Group,
                    contentDescription = null,
                    tint = SkyZenith,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = "Play & Share With Friends",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FredokaFontFamily,
                        color = EspressoInk,
                    ),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Sign in with Google for free to get a Friend Code, add players you meet, send direct match invites, and gift wallet coins.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("friends_sign_in_button"),
                ) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_sign_in_google))
                }
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // My Friend Code Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFEFF6FF),
            border = BorderStroke(1.5.dp, SkyZenith.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "YOUR FRIEND CODE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = SkyZenith,
                            letterSpacing = 1.sp,
                        ),
                    )
                    Text(
                        text = socialState.myFriendCode.ifBlank { "------" },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EspressoInk,
                            letterSpacing = 3.sp,
                        ),
                        modifier = Modifier.testTag("my_friend_code_text"),
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (socialState.myFriendCode.isNotBlank()) {
                            clipboard.setText(AnnotatedString(socialState.myFriendCode))
                            onCopyFriendCode()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("copy_friend_code_button"),
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_friend_code),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }

        // Add Friend by Code
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = socialState.friendCodeInput,
                onValueChange = onFriendCodeInputChange,
                placeholder = { Text(stringResource(R.string.hint_friend_code)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    letterSpacing = 2.sp,
                    color = EspressoInk,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(onSend = { onSendFriendRequestByCode() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SkyZenith,
                    unfocusedBorderColor = EspressoInk.copy(alpha = 0.25f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("friend_code_input"),
            )
            Button(
                onClick = onSendFriendRequestByCode,
                enabled = !socialState.isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkyZenith),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("add_friend_by_code_button"),
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }

        socialState.errorMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium.copy(color = HeartRed),
            )
        }
        socialState.infoMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFF059669)),
            )
        }

        // Incoming Coin Gifts
        if (socialState.incomingGifts.isNotEmpty()) {
            Text(
                text = "COIN GIFTS (${socialState.incomingGifts.size})",
                style = MaterialTheme.typography.labelSmall.copy(color = GoldDeep, letterSpacing = 0.8.sp),
            )
            socialState.incomingGifts.forEach { gift ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.5.dp, GoldCoin),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint = GoldDeep,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${gift.fromName} sent ${gift.amount} coins",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = EspressoInk,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            if (!gift.note.isNullOrBlank()) {
                                Text(
                                    text = "\"${gift.note}\"",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Button(
                            onClick = { onClaimGift(gift) },
                            enabled = !socialState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_gift_${gift.id}"),
                        ) {
                            Text("Claim +${gift.amount}c")
                        }
                    }
                }
            }
        }

        // Pending Friend Requests
        if (socialState.incomingRequests.isNotEmpty()) {
            Text(
                text = "FRIEND REQUESTS (${socialState.incomingRequests.size})",
                style = MaterialTheme.typography.labelSmall.copy(color = SkyZenith, letterSpacing = 0.8.sp),
            )
            socialState.incomingRequests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SkyZenith.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = req.fromName,
                                style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${req.fromFriendCode} • ${req.fromSkill} SR",
                                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                            )
                        }
                        IconButton(
                            onClick = { onDeclineRequest(req.id) },
                            modifier = Modifier.testTag("decline_req_${req.id}"),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_decline), tint = HeartRed)
                        }
                        Button(
                            onClick = { onAcceptRequest(req) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("accept_req_${req.id}"),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_accept))
                        }
                    }
                }
            }
        }

        // Friends List
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "FRIENDS (${socialState.friends.size})",
                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted, letterSpacing = 0.8.sp),
            )
            Text(
                text = "Wallet: ${walletCoins}c",
                style = MaterialTheme.typography.labelSmall.copy(color = GoldDeep, fontWeight = FontWeight.Bold),
            )
        }

        if (socialState.friends.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No friends yet. Share your Friend Code or tap Add Friend after an online match!",
                    style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            socialState.friends.forEach { friend ->
                val rank = SkillRatingHelper.rankTierFor(friend.skillRating.toInt())
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = friend.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                RankBadgeSmall(rank)
                                Text(
                                    text = "${friend.skillRating} SR",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onChallengeFriend(friend) },
                            modifier = Modifier.testTag("friend_challenge_${friend.friendUid}"),
                        ) {
                            Icon(
                                Icons.Default.SportsEsports,
                                contentDescription = stringResource(R.string.btn_challenge),
                                tint = SkyZenith,
                            )
                        }
                        IconButton(
                            onClick = { onOpenGiftModal(friend) },
                            modifier = Modifier.testTag("friend_gift_${friend.friendUid}"),
                        ) {
                            Icon(
                                Icons.Default.CardGiftcard,
                                contentDescription = stringResource(R.string.btn_gift_coins),
                                tint = GoldDeep,
                            )
                        }
                        IconButton(
                            onClick = { onRemoveFriend(friend.friendUid) },
                            modifier = Modifier.testTag("friend_remove_${friend.friendUid}"),
                        ) {
                            Icon(
                                Icons.Default.PersonRemove,
                                contentDescription = stringResource(R.string.cd_remove_friend),
                                tint = SlateMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankBadgeSmall(rank: RankTier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = rank.color.copy(alpha = 0.16f),
    ) {
        Text(
            text = rank.label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = rank.color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun GiftCoinsModal(
    friend: FriendEntry,
    walletCoins: Int,
    selectedAmount: Int,
    noteInput: String,
    isBusy: Boolean,
    errorMessage: String?,
    onSelectAmount: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onConfirmSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    val amounts = listOf(5, 10, 25, 50, 100)
    val canSend = walletCoins >= selectedAmount && !isBusy

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.62f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream,
            border = BorderStroke(2.dp, GoldCoin),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = GoldDeep)
                        Text(
                            text = "Gift to ${friend.displayName}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FredokaFontFamily,
                                color = EspressoInk,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_cancel), tint = EspressoInk)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldDeep)
                        Text(
                            text = "Your Wallet: $walletCoins coins",
                            style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    amounts.forEach { amt ->
                        FilterChip(
                            selected = selectedAmount == amt,
                            onClick = { onSelectAmount(amt) },
                            label = {
                                Text(
                                    text = "${amt}c",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldDeep,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gift_amount_$amt"),
                        )
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = onNoteChange,
                    placeholder = { Text(stringResource(R.string.hint_gift_note)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_note_input"),
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium.copy(color = HeartRed),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                    Button(
                        onClick = onConfirmSend,
                        enabled = canSend,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldDeep),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("confirm_send_gift_button"),
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBusy) "Sending..." else "Send ${selectedAmount}c")
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingInviteBanner(
    invite: MatchInvite,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = EspressoInk.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, GoldCoin),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Default.SportsEsports,
                contentDescription = null,
                tint = GoldCoin,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${invite.fromName} challenged you!",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Room ${invite.roomCode} • ${invite.rounds} rounds",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.78f)),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_invite_button"),
            ) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_dismiss), tint = Color.White.copy(alpha = 0.8f))
            }
            Button(
                onClick = onAccept,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("accept_invite_button"),
            ) {
                Text(stringResource(R.string.btn_join_invite))
            }
        }
    }
}
