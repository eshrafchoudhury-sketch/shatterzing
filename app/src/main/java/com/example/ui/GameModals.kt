package com.example.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameUiState
import com.example.game.MAX_LIVES
import com.example.game.REVIVE_LIFE_COST
import com.example.game.SHOP_EXTRA_LIFE_COST
import com.example.game.WeaponTier
import com.example.game.buildWebChallengeLink
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.HeartRed
import com.example.ui.theme.RangeCream
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.SlateMuted

@Composable
fun OutOfLivesModal(
    state: GameUiState,
    freeBonusDropsRemaining: Int = 0,
    onClaimFreeBonusCoins: () -> Unit = {},
    onRevive: () -> Unit,
    onOpenCoinStore: () -> Unit,
    onForfeit: () -> Unit,
) {
    val canAfford = state.totalCoins >= REVIVE_LIFE_COST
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
            border = BorderStroke(3.dp, HeartRed),
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(shape = CircleShape, color = HeartRed.copy(alpha = 0.14f)) {
                    Icon(
                        imageVector = Icons.Default.HeartBroken,
                        contentDescription = null,
                        tint = HeartRed,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(40.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.out_of_lives_title),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FredokaFontFamily,
                        color = EspressoInk,
                    ),
                )

                Text(
                    text = stringResource(R.string.out_of_lives_body),
                    style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, GoldDeep.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldDeep)
                        Text(
                            text = "Your Wallet: ${state.totalCoins} coins",
                            style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                        )
                    }
                }

                Button(
                    onClick = onRevive,
                    enabled = canAfford,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("revive_life_button"),
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (canAfford) {
                            "Revive (+1 Life) — $REVIVE_LIFE_COST Coins"
                        } else {
                            "Need $REVIVE_LIFE_COST Coins to Revive"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (freeBonusDropsRemaining > 0) {
                    Button(
                        onClick = onClaimFreeBonusCoins,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("revive_free_bonus_coins_button"),
                    ) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Claim +25 Free Coins ($freeBonusDropsRemaining left)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenCoinStore,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, GoldDeep),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("revive_buy_coins_button"),
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_get_coins),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                OutlinedButton(
                    onClick = onForfeit,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, HeartRed.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HeartRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("forfeit_round_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_forfeit),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
fun UpgradeShopModal(
    state: GameUiState,
    onSelectWeapon: (WeaponTier) -> Unit,
    onBuyExtraLife: () -> Unit,
    onOpenCoinStore: () -> Unit,
    onContinue: () -> Unit,
) {
    val stats = state.roundStats
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.62f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream,
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header with Wallet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = ClayOrange, modifier = Modifier.size(26.dp))
                        Column {
                            Text(
                                text = "Level ${stats.level} Clear!",
                                style = MaterialTheme.typography.labelLarge.copy(color = ClayOrange),
                            )
                            Text(
                                text = stringResource(R.string.shop_title),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = EspressoInk,
                                ),
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenCoinStore,
                        shape = RoundedCornerShape(20.dp),
                        color = GoldDeep,
                        border = BorderStroke(1.dp, GoldCoin),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("shop_buy_coins_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${state.totalCoins} +",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = Color.White,
                                ),
                                modifier = Modifier.testTag("shop_coins_text"),
                            )
                        }
                    }
                }

                // Compact Round Stats Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatBadge("Score", "${state.score}")
                        StatBadge("Hits", "${stats.hits}")
                        StatBadge("Acc.", "${stats.accuracyPct}%")
                        StatBadge("Earned", "+${stats.coinsEarned}c")
                    }
                }

                Text(
                    text = "WEAPONS",
                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted, letterSpacing = 1.sp),
                )

                WeaponTier.entries.forEach { tier ->
                    val owned = tier.level <= state.highestOwnedWeapon.level
                    val equipped = tier == state.equippedWeapon
                    val canBuy = state.totalCoins >= tier.costCoins

                    Surface(
                        onClick = { onSelectWeapon(tier) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (equipped) tier.accentColor.copy(alpha = 0.14f) else Color.White,
                        border = BorderStroke(
                            width = if (equipped) 2.dp else 1.dp,
                            color = if (equipped) tier.accentColor else EspressoInk.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_weapon_${tier.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tier.accentColor.copy(alpha = 0.2f),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = if (tier == WeaponTier.SHOTGUN) GoldDeep else tier.accentColor,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Lv.${tier.level} ${tier.displayName}",
                                    style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                                )
                                Text(
                                    text = tier.description,
                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    equipped -> EspressoInk
                                    owned -> Color(0xFF059669)
                                    canBuy -> GoldDeep
                                    else -> Color(0xFFE2E8F0)
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    when {
                                        equipped -> {
                                            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Text("Equipped", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                        }
                                        owned -> {
                                            Text("Equip", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                        }
                                        else -> {
                                            Text(
                                                "${tier.costCoins}c",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = if (canBuy) Color.White else SlateMuted,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Extra Life Card
                val needsLife = state.lives < MAX_LIVES
                val canBuyLife = needsLife && state.totalCoins >= SHOP_EXTRA_LIFE_COST
                Surface(
                    onClick = onBuyExtraLife,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, if (canBuyLife) HeartRed else EspressoInk.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_buy_life_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(shape = CircleShape, color = HeartRed.copy(alpha = 0.14f)) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = HeartRed,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Extra Life (${state.lives}/$MAX_LIVES)",
                                style = MaterialTheme.typography.titleMedium.copy(color = EspressoInk),
                            )
                            Text(
                                text = "Restore +1 heart before the next barrage.",
                                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (canBuyLife) HeartRed else Color(0xFFE2E8F0),
                        ) {
                            Text(
                                text = if (!needsLife) "MAX" else "${SHOP_EXTRA_LIFE_COST}c",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (canBuyLife) Color.White else SlateMuted,
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                val nextAtmo = atmosphereForLevel(state.level + 1)
                if (!state.localReadyForNext) {
                    Text(
                        text = "Next Arena: ${nextAtmo.title}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = nextAtmo.accentBadgeColor,
                            fontWeight = FontWeight.Bold,
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Button(
                    onClick = onContinue,
                    enabled = !state.localReadyForNext,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("shop_next_level_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            state.localReadyForNext -> "Waiting for opponent..."
                            else -> "Start Level ${state.level + 1}"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FredokaFontFamily),
                    )
                }
            }
        }
    }
}

@Composable
fun SummaryModal(
    state: GameUiState,
    canAddOpponentAsFriend: Boolean = false,
    onAddOpponentAsFriend: (uid: String, name: String) -> Unit = { _, _ -> },
    onCopyChallengeLink: () -> Unit = {},
    onOpenCoinStore: () -> Unit = {},
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val opp = state.opponent
    val challengeRoomCode = state.summaryChallengeRoomCode.ifBlank { state.roomCode }
    val challengeLink = buildWebChallengeLink(challengeRoomCode)
    val outcomeTitle: String
    val outcomeColor: Color
    when {
        !state.isOnline -> {
            outcomeTitle = if (state.localForfeited) "Round Complete" else "Great Shooting!"
            outcomeColor = ClayOrange
        }
        state.localForfeited -> {
            outcomeTitle = "Defeat"
            outcomeColor = HeartRed
        }
        opp?.forfeited == true -> {
            outcomeTitle = "Victory!"
            outcomeColor = Color(0xFF059669)
        }
        state.score > (opp?.score ?: 0) -> {
            outcomeTitle = "Victory!"
            outcomeColor = Color(0xFF059669)
        }
        state.score < (opp?.score ?: 0) -> {
            outcomeTitle = "Defeat"
            outcomeColor = HeartRed
        }
        state.discsShotTotal > (opp?.discsShot ?: 0) -> {
            outcomeTitle = "Victory! (Tie-break)"
            outcomeColor = Color(0xFF059669)
        }
        state.discsShotTotal < (opp?.discsShot ?: 0) -> {
            outcomeTitle = "Defeat (Tie-break)"
            outcomeColor = HeartRed
        }
        else -> {
            outcomeTitle = "It's a Draw!"
            outcomeColor = SkyZenith
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.68f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream,
            border = BorderStroke(3.dp, outcomeColor),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(shape = CircleShape, color = outcomeColor.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = if (outcomeTitle.startsWith("Defeat")) Icons.Default.TrackChanges else Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = outcomeColor,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(44.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = outcomeTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FredokaFontFamily,
                            color = outcomeColor,
                        ),
                        textAlign = TextAlign.Center,
                    )
                    if (state.summaryReason.isNotBlank()) {
                        Text(
                            text = state.summaryReason,
                            style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                if (state.isOnline && opp != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ScoreComparisonCard(
                            title = state.playerName.ifBlank { "You" },
                            score = state.score,
                            hits = state.discsShotTotal,
                            longestStreak = state.bestComboTotal,
                            highlight = state.score >= opp.score && !state.localForfeited,
                            modifier = Modifier.weight(1f),
                        )
                        ScoreComparisonCard(
                            title = opp.name,
                            score = opp.score,
                            hits = opp.discsShot,
                            longestStreak = opp.longestStreak,
                            highlight = opp.score > state.score && !opp.forfeited,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (canAddOpponentAsFriend && !opp.userId.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onAddOpponentAsFriend(opp.userId, opp.name) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, SkyZenith),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyZenith),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("summary_add_friend_button"),
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add ${opp.name} as Friend")
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "${state.score}",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = EspressoInk,
                                ),
                            )
                            Text(
                                text = "FINAL SCORE  •  BEST: ${state.highScore}",
                                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted, letterSpacing = 1.sp),
                            )
                            HorizontalDivider(color = EspressoInk.copy(alpha = 0.1f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                StatBadge("Level", "${state.level}")
                                StatBadge("Discs", "${state.discsShotTotal}")
                                StatBadge("Acc.", "${state.accuracyTotalPct}%")
                                StatBadge("Best Combo", "x${state.bestComboTotal}")
                            }
                        }
                    }
                }

                // Clickable Web Challenge Link Invite Card (Core Growth Metric CTA)
                val emphasizeInvite = state.firstMatchCompleted && !state.firstMatchInviteCopied
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (emphasizeInvite) SkyZenith.copy(alpha = 0.12f) else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        width = if (emphasizeInvite) 1.5.dp else 1.dp,
                        color = if (emphasizeInvite) SkyZenith.copy(alpha = 0.55f) else EspressoInk.copy(alpha = 0.12f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.summary_invite_prompt),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = EspressoInk,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(challengeLink))
                                    onCopyChallengeLink()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyZenith),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_summary_challenge_link_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_copy_challenge_link),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, SkyZenith.copy(alpha = 0.45f)),
                            ) {
                                IconButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Join my ShatterZing match!")
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "I scored ${state.score} in ShatterZing! Beat me on iPhone, Android, or web: $challengeLink",
                                            )
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share Challenge Link"),
                                        )
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("share_summary_challenge_link_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = stringResource(R.string.cd_share_room_code),
                                        tint = SkyZenith,
                                    )
                                }
                            }
                        }
                    }
                }

                // Visual Victory Card Image Share + Daily Wordle Emoji Grid Copy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { VictoryCardGenerator.shareScoreCard(context, state) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, ClayOrange),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ClayOrange),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_victory_card_button"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_share_victory_card), maxLines = 1)
                    }
                    if (state.isDailyChallenge && state.dailyEmojiGrid.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(state.dailyEmojiGrid))
                                onCopyChallengeLink()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, GoldDeep),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldDeep),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("copy_daily_grid_button"),
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Grid")
                        }
                    }
                }

                // One-Time Starter Bundle gentle offer after close loss or Match 2
                if (state.shouldShowStarterOffer) {
                    Surface(
                        onClick = onOpenCoinStore,
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(1.5.dp, GoldDeep.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_starter_bundle_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Starter Bundle (1-Time Deal)",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = EspressoInk,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                Text(
                                    text = "250 coins + Shotgun + Tactical Diamond reticle",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                )
                            }
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelLarge.copy(color = GoldDeep, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                // Zero-API Play Store Review Link after Victory or New High Score
                if (outcomeTitle.startsWith("Victory") || (state.score > 0 && state.score >= state.highScore)) {
                    OutlinedButton(
                        onClick = {
                            val pkg = context.packageName
                            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                            runCatching { context.startActivity(marketIntent) }
                                .onFailure { runCatching { context.startActivity(webIntent) } }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldDeep.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rate_app_button"),
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_rate_app))
                    }
                }

                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_again_button"),
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            state.isOnline && state.localWantsRematch -> "Waiting for Rematch..."
                            state.isOnline -> "Instant Rematch"
                            else -> stringResource(R.string.btn_play_again)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FredokaFontFamily),
                    )
                }

                OutlinedButton(
                    onClick = onBackToLobby,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("back_to_lobby_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_back_to_lobby),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreComparisonCard(
    title: String,
    score: Int,
    hits: Int,
    longestStreak: Int,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (highlight) Color(0xFFECFDF5) else Color(0xFFF1F5F9),
        border = BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) Color(0xFF10B981) else EspressoInk.copy(alpha = 0.14f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(color = EspressoInk),
                maxLines = 1,
            )
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FredokaFontFamily,
                    color = EspressoInk,
                ),
            )
            Text(
                text = "$hits discs",
                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
            )
            Text(
                text = "Best streak: x$longestStreak",
                style = MaterialTheme.typography.labelSmall.copy(color = GoldDeep, fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FredokaFontFamily,
                color = EspressoInk,
                fontWeight = FontWeight.Bold,
            ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
        )
    }
}
