package com.example.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ActiveTaunt
import com.example.game.GameUiState
import com.example.game.MAX_LIVES
import com.example.game.WeaponTier
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.HeartRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RangeCream
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun GameHudOverlay(
    state: GameUiState,
    onToggleMute: () -> Unit,
    onExitClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val secLeft = ceil(state.timeRemainingSec.toDouble()).toInt().coerceAtLeast(0)
    val isUrgent = secLeft <= 10
    val pulseTransition = rememberInfiniteTransition(label = "timer_pulse")
    val timerScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isUrgent) 1.08f else 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "timer_scale",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary HUD row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Exit button + Level pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = EspressoInk.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    IconButton(
                        onClick = onExitClick,
                        modifier = Modifier.testTag("hud_exit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.cd_exit_match),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                val atmo = atmosphereForLevel(state.level)
                HudPill(
                    background = EspressoInk.copy(alpha = 0.84f),
                    borderColor = atmo.accentBadgeColor.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = if (state.isOnline) "R${state.level}/${state.totalRoundsOnline}" else "LV ${state.level}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                            fontSize = 14.sp,
                        ),
                    )
                }
            }

            // Center: Countdown Timer
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isUrgent) HeartRed.copy(alpha = 0.92f) else RangeCream.copy(alpha = 0.95f),
                border = BorderStroke(
                    2.dp,
                    if (isUrgent) Color.White else EspressoInk.copy(alpha = 0.22f),
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .scale(timerScale)
                    .testTag("hud_timer_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = if (isUrgent) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${secLeft}s",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (isUrgent) Color.White else EspressoInk,
                            fontSize = 18.sp,
                        ),
                    )
                }
            }

            // Right: Mute toggle
            Surface(
                shape = CircleShape,
                color = EspressoInk.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("hud_mute_button"),
                ) {
                    Icon(
                        imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Secondary stats row: Score, Coins, Lives, Wind, Weapon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Score + Coins
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudPill(background = EspressoInk.copy(alpha = 0.80f)) {
                    Icon(
                        imageVector = Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${state.score}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                        ),
                        modifier = Modifier.testTag("hud_score_text"),
                    )
                }

                HudPill(background = GoldDeep.copy(alpha = 0.90f)) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = GoldCoin,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${state.totalCoins}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                        ),
                        modifier = Modifier.testTag("hud_coins_text"),
                    )
                }
            }

            // Lives hearts
            HudPill(
                background = EspressoInk.copy(alpha = 0.78f),
                modifier = Modifier.semantics {
                    contentDescription = "${state.lives} of $MAX_LIVES lives remaining"
                },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..MAX_LIVES) {
                        val active = i <= state.lives
                        Icon(
                            imageVector = if (active) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = if (active) HeartRed else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Compact wind + weapon + combo strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Weapon chip
            HudPill(
                background = EspressoInk.copy(alpha = 0.72f),
                borderColor = state.equippedWeapon.accentColor.copy(alpha = 0.85f),
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = state.equippedWeapon.accentColor,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = state.equippedWeapon.shortName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            // Combo / Fever chip when active
            if (state.isFeverActive) {
                HudPill(
                    background = Color(0xFFD97706),
                    borderColor = GoldCoin,
                ) {
                    Text(
                        text = "FEVER! ${state.combo}x • 2x COINS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                            fontSize = 12.sp,
                        ),
                    )
                }
            } else if (state.combo >= 2) {
                HudPill(
                    background = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    borderColor = GoldCoin,
                ) {
                    Text(
                        text = "${state.combo}x COMBO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                            fontSize = 12.sp,
                        ),
                    )
                }
            }

            // Active Sabotage warning chip
            if (state.activeSabotage != null && state.sabotageTimeLeftSec > 0f) {
                HudPill(
                    background = Color(0xFF7C3AED).copy(alpha = 0.92f),
                    borderColor = Color(0xFFE9D5FF),
                ) {
                    Text(
                        text = "${state.activeSabotage.label} ${ceil(state.sabotageTimeLeftSec.toDouble()).toInt()}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FredokaFontFamily,
                            color = Color.White,
                        ),
                    )
                }
            }

            // Wind indicator
            val windStrength = (abs(state.windForce) * 100).toInt()
            if (windStrength >= 8 || state.level >= 2) {
                HudPill(
                    background = EspressoInk.copy(alpha = 0.68f),
                    modifier = Modifier.semantics {
                        contentDescription = "Wind strength $windStrength"
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = null,
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    if (windStrength >= 8) {
                        Icon(
                            imageVector = if (state.windForce >= 0f) {
                                Icons.AutoMirrored.Filled.ArrowForward
                            } else {
                                Icons.AutoMirrored.Filled.ArrowBack
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = if (windStrength < 8) "Calm" else "${windStrength / 5}kt",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                    )
                }
            }
        }

        // Live Opponent Sync Bar (Online Mode only)
        if (state.isOnline && state.opponent != null) {
            val opp = state.opponent
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.78f),
                border = BorderStroke(1.5.dp, Color(0xFF60A5FA).copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_opponent_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = opp.name,
                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (opp.forfeited) {
                            Text(
                                text = "(Forfeit)",
                                style = MaterialTheme.typography.labelSmall.copy(color = HeartRed),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${opp.score} pts",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FredokaFontFamily,
                                color = GoldCoin,
                            ),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            for (i in 1..MAX_LIVES) {
                                Icon(
                                    imageVector = if (i <= opp.lives) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (i <= opp.lives) HeartRed else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPill(
    background: Color,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.25f),
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = background,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
fun CountdownOverlay(
    level: Int,
    number: Int,
    weapon: WeaponTier,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        val atmo = atmosphereForLevel(level)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LEVEL $level",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FredokaFontFamily,
                    color = GoldCoin,
                    letterSpacing = 2.sp,
                ),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EspressoInk.copy(alpha = 0.72f),
                border = BorderStroke(1.5.dp, atmo.accentBadgeColor),
            ) {
                Text(
                    text = atmo.title.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FredokaFontFamily,
                        color = atmo.accentBadgeColor,
                        letterSpacing = 1.6.sp,
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            Text(
                text = if (number > 0) "$number" else "PULL!",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = FredokaFontFamily,
                    fontSize = 84.sp,
                    color = Color.White,
                ),
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EspressoInk.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, weapon.accentColor),
            ) {
                Text(
                    text = "Tap flying discs • ${weapon.displayName}",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun QuickTauntBar(
    onSendTaunt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val taunts = listOf("😂", "🎯", "😱", "🔥")
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = EspressoInk.copy(alpha = 0.76f),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.30f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            taunts.forEach { emoji ->
                Surface(
                    onClick = { onSendTaunt(emoji) },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("taunt_button_$emoji"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = emoji, fontSize = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveTauntPopup(
    taunt: ActiveTaunt,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0F172A).copy(alpha = 0.88f),
        border = BorderStroke(2.dp, GoldCoin),
        shadowElevation = 10.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = taunt.emoji, fontSize = 32.sp)
            Text(
                text = taunt.senderName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FredokaFontFamily,
                    color = Color.White,
                ),
            )
        }
    }
}
