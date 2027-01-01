package com.example.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ArenaUnlock
import com.example.game.DailyChallengeHelper
import com.example.game.DailyMission
import com.example.game.GameUiState
import com.example.game.GrowthHubTab
import com.example.game.GrowthUiState
import com.example.game.LOGIN_STREAK_REWARDS
import com.example.game.ReticleStyle
import com.example.game.ShatterEffect
import com.example.game.WEB_CHALLENGE_BASE_URL
import com.example.game.WeaponSkin
import com.example.game.ZingPassHelper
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
fun GrowthHubModal(
    growthState: GrowthUiState,
    gameState: GameUiState,
    myFriendCode: String,
    isSignedIn: Boolean,
    onSelectTab: (GrowthHubTab) -> Unit,
    onStartDailyChallenge: () -> Unit,
    onClaimLoginStreak: () -> Unit,
    onClaimMission: (String) -> Unit,
    onToggleStreakReminder: (Boolean) -> Unit,
    onSelectSkin: (WeaponSkin) -> Unit,
    onSelectShatter: (ShatterEffect) -> Unit,
    onSelectReticle: (ReticleStyle) -> Unit,
    onSelectArena: (ArenaUnlock) -> Unit,
    onBuyCoinBooster: () -> Unit,
    onOpenCoinStore: () -> Unit,
    onUnlockPassWithCoins: () -> Unit,
    onClaimPassTier: (tier: Int, premium: Boolean) -> Unit,
    onRefreshLeaderboard: () -> Unit,
    onReferralInputChange: (String) -> Unit,
    onApplyReferralCode: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.68f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream,
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 20.dp,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(shape = CircleShape, color = ClayOrange.copy(alpha = 0.14f)) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = ClayOrange,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Rewards & Shop",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = EspressoInk,
                                ),
                            )
                            Text(
                                text = "${gameState.totalCoins} coins • ${if (growthState.isVipSupporter) "VIP ★" else "Standard"}",
                                style = MaterialTheme.typography.labelSmall.copy(color = GoldDeep, fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("growth_hub_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close rewards hub", tint = EspressoInk)
                    }
                }

                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GrowthHubTab.entries.forEach { tab ->
                        val selected = growthState.selectedTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            label = {
                                Text(
                                    tab.label,
                                    maxLines = 1,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EspressoInk,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("growth_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (growthState.selectedTab) {
                        GrowthHubTab.DAILY -> DailyTabContent(
                            growthState = growthState,
                            onStartDailyChallenge = onStartDailyChallenge,
                            onClaimLoginStreak = onClaimLoginStreak,
                            onClaimMission = onClaimMission,
                            onToggleStreakReminder = onToggleStreakReminder,
                        )
                        GrowthHubTab.SHOP -> CosmeticsShopTabContent(
                            growthState = growthState,
                            totalCoins = gameState.totalCoins,
                            onSelectSkin = onSelectSkin,
                            onSelectShatter = onSelectShatter,
                            onSelectReticle = onSelectReticle,
                            onSelectArena = onSelectArena,
                            onBuyCoinBooster = onBuyCoinBooster,
                            onOpenCoinStore = onOpenCoinStore,
                        )
                        GrowthHubTab.PASS -> PassAndRanksTabContent(
                            growthState = growthState,
                            gameState = gameState,
                            myFriendCode = myFriendCode,
                            isSignedIn = isSignedIn,
                            onUnlockPassWithCoins = onUnlockPassWithCoins,
                            onOpenCoinStore = onOpenCoinStore,
                            onClaimPassTier = onClaimPassTier,
                            onRefreshLeaderboard = onRefreshLeaderboard,
                            onReferralInputChange = onReferralInputChange,
                            onApplyReferralCode = onApplyReferralCode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTabContent(
    growthState: GrowthUiState,
    onStartDailyChallenge: () -> Unit,
    onClaimLoginStreak: () -> Unit,
    onClaimMission: (String) -> Unit,
    onToggleStreakReminder: (Boolean) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    // Daily Seeded Challenge Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F172A),
        border = BorderStroke(1.5.dp, GoldCoin.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(18.dp))
                Text(
                    text = "DAILY SEEDED BARRAGE",
                    style = MaterialTheme.typography.labelLarge.copy(color = GoldCoin, letterSpacing = 1.sp),
                )
            }
            Text(
                text = "Everyone plays the exact same 45s sequence & wind today (${growthState.todayKey}).",
                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFE2E8F0)),
            )
            if (growthState.dailyCompleted) {
                Text(
                    text = "Today's Best: ${growthState.dailyBestScore} pts  •  Runs: ${growthState.dailyAttempts}",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFF34D399)),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartDailyChallenge,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("start_daily_challenge_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (growthState.dailyCompleted) "Retry Daily" else "Play Daily")
                }
                if (growthState.dailyLastEmojiGrid.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(growthState.dailyLastEmojiGrid))
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, growthState.dailyLastEmojiGrid)
                            }
                            context.startActivity(Intent.createChooser(share, "Share Daily Result"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldCoin),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldCoin),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("share_daily_grid_button"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share daily result", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
        }
    }

    // 7-Day Login Streak Calendar
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "7-Day Login Streak (Day ${growthState.loginStreakDay}/7)",
                    style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold),
                )
                if (growthState.loginClaimedToday) {
                    Text("Claimed ✓", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF059669), fontWeight = FontWeight.Bold))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LOGIN_STREAK_REWARDS.forEach { r ->
                    val isToday = r.day == growthState.loginStreakDay
                    val isPast = r.day < growthState.loginStreakDay || (isToday && growthState.loginClaimedToday)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isPast -> Color(0xFFECFDF5)
                            isToday -> GoldCoin.copy(alpha = 0.28f)
                            else -> Color(0xFFF1F5F9)
                        },
                        border = BorderStroke(
                            if (isToday) 1.5.dp else 1.dp,
                            if (isToday) GoldDeep else if (isPast) Color(0xFF10B981) else EspressoInk.copy(alpha = 0.08f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("D${r.day}", style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted))
                            Text(
                                text = if (r.grantsBoosterMatch) "${r.coins}c+" else r.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = EspressoInk,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onClaimLoginStreak,
                enabled = !growthState.loginClaimedToday,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_login_streak_button"),
            ) {
                Text(
                    if (growthState.loginClaimedToday) "Come back tomorrow for Day ${(growthState.loginStreakDay % 7) + 1}"
                    else "Claim Day ${growthState.loginStreakDay} Reward",
                )
            }
        }
    }

    // 3 Daily Missions
    Text(
        text = "DAILY MISSIONS",
        style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted, letterSpacing = 1.sp),
    )
    growthState.dailyMissions.forEach { mission ->
        MissionCard(mission = mission, onClaim = { onClaimMission(mission.id) })
    }

    // In-App Streak Reminder Toggle (zero permissions)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF1F5F9),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Streak Reminder Banner", style = MaterialTheme.typography.labelLarge.copy(color = EspressoInk))
                Text("Shows a lobby reminder until today's Daily Run is claimed", style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted))
            }
            Switch(
                checked = growthState.streakReminderEnabled,
                onCheckedChange = onToggleStreakReminder,
            )
        }
    }
}

@Composable
private fun MissionCard(mission: DailyMission, onClaim: () -> Unit) {
    val pct = (mission.progress.toFloat() / mission.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (mission.isComplete && !mission.claimed) Color(0xFF10B981) else EspressoInk.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(mission.title, style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold))
                LinearProgressIndicator(
                    progress = { pct },
                    color = if (mission.isComplete) Color(0xFF059669) else SkyZenith,
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
                Text(
                    "${mission.progress}/${mission.target}  •  +${mission.rewardCoins}c  +${mission.rewardXp} XP",
                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                )
            }
            when {
                mission.claimed -> Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = Color(0xFF059669))
                mission.isComplete -> Button(
                    onClick = onClaim,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Claim")
                }
                else -> Text(
                    "${(pct * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, color = SlateMuted),
                )
            }
        }
    }
}

@Composable
private fun CosmeticsShopTabContent(
    growthState: GrowthUiState,
    totalCoins: Int,
    onSelectSkin: (WeaponSkin) -> Unit,
    onSelectShatter: (ShatterEffect) -> Unit,
    onSelectReticle: (ReticleStyle) -> Unit,
    onSelectArena: (ArenaUnlock) -> Unit,
    onBuyCoinBooster: () -> Unit,
    onOpenCoinStore: () -> Unit,
) {
    // Promo Banner: Starter Bundle / VIP / Coin Store
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFEF3C7),
        border = BorderStroke(1.5.dp, GoldDeep.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.Storefront, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (!growthState.starterBundlePurchased) "Starter Bundle & VIP Pass" else "Need More Coins?",
                    style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold),
                )
                Text(
                    if (!growthState.starterBundlePurchased) "250c + Shotgun + Diamond Reticle deal in Coin Store."
                    else "Grab Pro Crate or Champion Vault via Play Billing.",
                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                )
            }
            Button(
                onClick = onOpenCoinStore,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldDeep),
                modifier = Modifier.height(48.dp),
            ) {
                Text("Store")
            }
        }
    }

    // 2× Coin Booster Sink
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClayOrange.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = ClayOrange, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("2× Coin Booster (3 Matches)", style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold))
                Text(
                    if (growthState.coinBoosterMatchesLeft > 0) "Active: ${growthState.coinBoosterMatchesLeft} matches left!"
                    else "Double coins earned from every disc shattered.",
                    style = MaterialTheme.typography.labelSmall.copy(color = if (growthState.coinBoosterMatchesLeft > 0) Color(0xFF059669) else SlateMuted),
                )
            }
            Button(
                onClick = onBuyCoinBooster,
                enabled = totalCoins >= ZingPassHelper.BOOSTER_COIN_COST,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                modifier = Modifier.height(48.dp),
            ) {
                Text("${ZingPassHelper.BOOSTER_COIN_COST}c")
            }
        }
    }

    ShopSectionTitle("WEAPON SKINS")
    WeaponSkin.entries.forEach { skin ->
        val owned = skin.id in growthState.ownedSkinIds
        val equipped = growthState.equippedSkin == skin
        CosmeticItemRow(
            title = skin.displayName,
            subtitle = if (skin.passTierUnlock != null) "Zing Pass Tier ${skin.passTierUnlock} or shop" else "Beam & blast color theme",
            swatch = skin.primaryColor,
            costCoins = skin.costCoins,
            owned = owned,
            equipped = equipped,
            canAfford = totalCoins >= skin.costCoins,
            onClick = { onSelectSkin(skin) },
        )
    }

    ShopSectionTitle("SHATTER EFFECTS")
    ShatterEffect.entries.forEach { fx ->
        val owned = fx.id in growthState.ownedShatterIds
        val equipped = growthState.equippedShatter == fx
        CosmeticItemRow(
            title = fx.displayName,
            subtitle = if (fx.passTierUnlock != null) "Zing Pass Tier ${fx.passTierUnlock} or shop" else "Custom impact particle burst",
            swatch = fx.palette.firstOrNull() ?: ClayOrange,
            costCoins = fx.costCoins,
            owned = owned,
            equipped = equipped,
            canAfford = totalCoins >= fx.costCoins,
            onClick = { onSelectShatter(fx) },
        )
    }

    ShopSectionTitle("CROSSHAIR RETICLES")
    ReticleStyle.entries.forEach { style ->
        val owned = style.id in growthState.ownedReticleIds
        val equipped = growthState.equippedReticle == style
        CosmeticItemRow(
            title = style.displayName,
            subtitle = when {
                style.isStarterBonus -> "Included in Starter Bundle or shop"
                style.isVipBonus -> "Included in VIP Pass or shop"
                else -> "Aiming sight geometry"
            },
            swatch = if (style.accentColor == Color.White) EspressoInk else style.accentColor,
            costCoins = style.costCoins,
            owned = owned,
            equipped = equipped,
            canAfford = totalCoins >= style.costCoins,
            onClick = { onSelectReticle(style) },
        )
    }

    ShopSectionTitle("SOLO ARENA UNLOCKS")
    ArenaUnlock.entries.forEach { arena ->
        val owned = arena.levelNumber in growthState.unlockedArenaLevels
        val equipped = growthState.selectedArenaLevel == arena.levelNumber
        CosmeticItemRow(
            title = arena.displayName,
            subtitle = arena.subtitle,
            swatch = atmosphereForLevel(arena.levelNumber).accentBadgeColor,
            costCoins = arena.costCoins,
            owned = owned,
            equipped = equipped,
            canAfford = totalCoins >= arena.costCoins,
            onClick = { onSelectArena(arena) },
        )
    }
}

@Composable
private fun ShopSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted, letterSpacing = 1.sp),
    )
}

@Composable
private fun CosmeticItemRow(
    title: String,
    subtitle: String,
    swatch: Color,
    costCoins: Int,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (equipped) swatch.copy(alpha = 0.12f) else Color.White,
        border = BorderStroke(if (equipped) 1.5.dp else 1.dp, if (equipped) swatch else EspressoInk.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatch),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    equipped -> EspressoInk
                    owned -> Color(0xFF059669)
                    canAfford -> GoldDeep
                    else -> Color(0xFFE2E8F0)
                },
            ) {
                Text(
                    text = when {
                        equipped -> "Active"
                        owned -> "Equip"
                        else -> "${costCoins}c"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (owned || equipped || canAfford) Color.White else SlateMuted,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun PassAndRanksTabContent(
    growthState: GrowthUiState,
    gameState: GameUiState,
    myFriendCode: String,
    isSignedIn: Boolean,
    onUnlockPassWithCoins: () -> Unit,
    onOpenCoinStore: () -> Unit,
    onClaimPassTier: (Int, Boolean) -> Unit,
    onRefreshLeaderboard: () -> Unit,
    onReferralInputChange: (String) -> Unit,
    onApplyReferralCode: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val currentTier = ZingPassHelper.currentTierForXp(growthState.passXp)

    // 30-Day Seasonal Zing Pass
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF1E1B4B),
        border = BorderStroke(1.5.dp, Color(0xFFA78BFA)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = DailyChallengeHelper.seasonLabel(growthState.seasonKey),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FredokaFontFamily, color = Color.White),
                )
                Text(
                    text = "Tier $currentTier/8 • ${growthState.passXp} XP",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFFFDE047)),
                )
            }
            LinearProgressIndicator(
                progress = { (growthState.passXp / 1000f).coerceIn(0f, 1f) },
                color = Color(0xFFFACC15),
                trackColor = Color.White.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
            if (!growthState.passPremiumUnlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onUnlockPassWithCoins,
                        enabled = gameState.totalCoins >= ZingPassHelper.PREMIUM_PASS_COIN_COST,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Unlock (${ZingPassHelper.PREMIUM_PASS_COIN_COST}c)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenCoinStore,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFC4B5FD)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Pass Store")
                    }
                }
            } else {
                Text("Premium Track Active ★", style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFF34D399)))
            }
        }
    }

    growthState.passTiers.forEach { tier ->
        val unlocked = growthState.passXp >= tier.requiredXp
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, if (unlocked) Color(0xFF8B5CF6).copy(alpha = 0.4f) else EspressoInk.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = CircleShape, color = if (unlocked) Color(0xFF7C3AED) else Color(0xFFE2E8F0)) {
                    Text(
                        "${tier.tier}",
                        style = MaterialTheme.typography.labelLarge.copy(color = if (unlocked) Color.White else SlateMuted),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${tier.requiredXp} XP • Free: ${tier.freeCoins}c", style = MaterialTheme.typography.labelLarge.copy(color = EspressoInk))
                    Text("Prem: ${tier.premiumLabel}", style = MaterialTheme.typography.labelSmall.copy(color = GoldDeep))
                }
                if (unlocked && !tier.freeClaimed) {
                    Button(
                        onClick = { onClaimPassTier(tier.tier, false) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Free") }
                }
                if (unlocked && growthState.passPremiumUnlocked && !tier.premiumClaimed) {
                    Button(
                        onClick = { onClaimPassTier(tier.tier, true) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Prem") }
                } else if (!growthState.passPremiumUnlocked && unlocked) {
                    Icon(Icons.Default.Lock, contentDescription = "Premium locked", tint = SlateMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    HorizontalDivider(color = EspressoInk.copy(alpha = 0.1f))

    // Two-Sided Referral Rewards
    val refCode = myFriendCode.ifBlank { "SZ${gameState.playerName.take(2).uppercase()}" }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFECFDF5),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Refer Friends (+${ZingPassHelper.REFERRAL_BONUS_COINS}c Each)",
                style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold),
            )
            Text(
                "Share code $refCode — when a friend links it and plays 1 match, they unlock +${ZingPassHelper.REFERRAL_BONUS_COINS} bonus coins!",
                style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val refLink = "$WEB_CHALLENGE_BASE_URL/?ref=$refCode"
                        clipboard.setText(AnnotatedString(refLink))
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Play ShatterZing with my referral code $refCode for +50 bonus coins! $refLink")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Referral Link"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share $refCode")
                }
            }
            if (growthState.appliedReferralCode.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = growthState.referralInput,
                        onValueChange = onReferralInputChange,
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.hint_referral_code)) },
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onApplyReferralCode,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Link")
                    }
                }
            } else {
                Text(
                    text = if (growthState.referralRewardClaimed) "Referral bonus claimed (${growthState.appliedReferralCode}) ✓"
                    else "Linked ${growthState.appliedReferralCode} — finish 1 match to claim +${ZingPassHelper.REFERRAL_BONUS_COINS}c!",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFF047857)),
                )
            }
        }
    }

    HorizontalDivider(color = EspressoInk.copy(alpha = 0.1f))

    // Weekly Top-10 Leaderboard (Free-Tier Cached)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(18.dp))
            Text("Top 10 Shooters", style = MaterialTheme.typography.titleSmall.copy(color = EspressoInk, fontWeight = FontWeight.Bold))
        }
        IconButton(onClick = onRefreshLeaderboard) {
            Icon(Icons.Default.Refresh, contentDescription = "Refresh leaderboard", tint = SkyZenith)
        }
    }
    when {
        growthState.isLeaderboardLoading -> Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
        }
        !isSignedIn -> Text(
            text = "Sign in via Account to load live Top-10 global rankings. Your local high score: ${gameState.highScore}.",
            style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
        )
        growthState.leaderboard.isEmpty() -> Text(
            text = growthState.leaderboardStatus.ifBlank { "Tap refresh to load cached Top-10 rankings." },
            style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
        )
        else -> growthState.leaderboard.forEach { entry ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (entry.isMe) SkyZenith.copy(alpha = 0.12f) else Color.White,
                border = BorderStroke(1.dp, if (entry.isMe) SkyZenith else EspressoInk.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "#${entry.rank}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (entry.rank <= 3) GoldDeep else EspressoInk,
                        ),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (entry.isMe) "${entry.displayName} (You)" else entry.displayName,
                            style = MaterialTheme.typography.labelLarge.copy(color = EspressoInk, fontWeight = FontWeight.Bold),
                        )
                        Text("${entry.rankTier} • ${entry.totalWins} wins", style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted))
                    }
                    Text(
                        "${entry.skillRating}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = SkyZenith,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}
