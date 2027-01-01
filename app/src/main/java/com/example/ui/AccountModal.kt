package com.example.ui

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.account.AccountUiState
import com.example.game.GameUiState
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

@Composable
fun AccountModal(
    accountState: AccountUiState,
    gameState: GameUiState,
    onGoogleSignInClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onCancelDeleteAccount: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openLegalSheet by remember { mutableStateOf<Boolean?>(null) } // false = privacy, true = deletion
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EspressoInk.copy(alpha = 0.62f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream.copy(alpha = 0.98f),
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SkyZenith.copy(alpha = 0.14f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = SkyZenith,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(28.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.account_title),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = EspressoInk,
                                ),
                            )
                            Text(
                                text = stringResource(R.string.account_subtitle),
                                style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("account_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close_account),
                            tint = EspressoInk,
                        )
                    }
                }

                // Error banner if any
                if (!accountState.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HeartRed.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, HeartRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = accountState.errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(color = HeartRed),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (!accountState.isSignedIn) {
                    // Signed-out view
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = ClayOrange,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Save Your Range Progress",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = EspressoInk,
                                ),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Back up your high score, purchased coins, best streak, and lifetime stats to your private cloud account. Playing as a guest stays saved locally on this device.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = SlateMuted),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(4.dp))

                            Button(
                                onClick = onGoogleSignInClick,
                                enabled = !accountState.isAuthLoading,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkyZenith,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button"),
                            ) {
                                if (accountState.isAuthLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Signing in...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.btn_sign_in_google),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FredokaFontFamily,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    // Honest zero-cost & Facebook Login configuration notice
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = SkyZenith,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Facebook Account Integration",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = EspressoInk,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                Text(
                                    text = "To add Facebook Login, enable the Facebook provider in your Firebase console and supply your Meta App ID and Client Token in Secrets. Google Sign-In works immediately with zero AI API cost.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
                                )
                            }
                        }
                    }
                } else {
                    // Signed-in Profile Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.5.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(30.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = accountState.displayName?.ifBlank { gameState.playerName } ?: gameState.playerName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FredokaFontFamily,
                                        color = EspressoInk,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!accountState.email.isNullOrBlank()) {
                                    Text(
                                        text = accountState.email,
                                        style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = if (accountState.isSyncing) "Syncing progress..." else accountState.lastSyncedStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF047857),
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }

                    // Cloud-Synced Lifetime Stats Grid
                    Text(
                        text = "CLOUD-SAVED STATS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = SlateMuted,
                            letterSpacing = 1.sp,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatBadgeCard(
                            icon = Icons.Default.EmojiEvents,
                            label = "Best Score",
                            value = "${gameState.highScore}",
                            accent = ClayOrange,
                            modifier = Modifier.weight(1f),
                        )
                        StatBadgeCard(
                            icon = Icons.Default.MonetizationOn,
                            label = "Wallet Coins",
                            value = "${gameState.purchasedWalletCoins}",
                            accent = GoldDeep,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatBadgeCard(
                            icon = Icons.Default.TrackChanges,
                            label = "Discs Shot",
                            value = "${gameState.lifetimeDiscsShot}",
                            accent = SkyZenith,
                            modifier = Modifier.weight(1f),
                        )
                        StatBadgeCard(
                            icon = Icons.Default.CloudDone,
                            label = "Best Streak",
                            value = "${gameState.lifetimeBestCombo}",
                            accent = Color(0xFF059669),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatBadgeCard(
                            icon = Icons.Default.EmojiEvents,
                            label = "Matches",
                            value = "${gameState.lifetimeMatchesPlayed}",
                            accent = EspressoInk,
                            modifier = Modifier.weight(1f),
                        )
                        StatBadgeCard(
                            icon = Icons.Default.CheckCircle,
                            label = "Wins",
                            value = "${gameState.lifetimeWins}",
                            accent = GoldDeep,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Actions
                    Button(
                        onClick = onSyncNowClick,
                        enabled = !accountState.isSyncing,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("account_sync_now_button"),
                    ) {
                        if (accountState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (accountState.isSyncing) "Syncing..." else stringResource(R.string.btn_sync_now),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FredokaFontFamily),
                        )
                    }

                    OutlinedButton(
                        onClick = onSignOutClick,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, EspressoInk.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("account_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_sign_out),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }

                    HorizontalDivider(color = EspressoInk.copy(alpha = 0.1f))

                    if (!accountState.confirmDeleteOpen) {
                        TextButton(
                            onClick = onRequestDeleteAccount,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .height(48.dp)
                                .testTag("account_delete_request_button"),
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = HeartRed,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_delete_cloud_data),
                                color = HeartRed,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HeartRed.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, HeartRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Delete saved cloud profile and sign out?",
                                    style = MaterialTheme.typography.labelLarge.copy(color = HeartRed),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onCancelDeleteAccount,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("account_delete_cancel_button"),
                                    ) {
                                        Text("Cancel")
                                    }
                                    Button(
                                        onClick = onConfirmDeleteAccount,
                                        colors = ButtonDefaults.buttonColors(containerColor = HeartRed),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("account_delete_confirm_button"),
                                    ) {
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }

                // Core Organic Growth Metric (stored locally, zero API cost)
                HorizontalDivider(color = EspressoInk.copy(alpha = 0.08f))
                val matchOneStatus = when {
                    gameState.firstMatchInviteCopied -> "Converted"
                    gameState.firstMatchCompleted -> "Pending"
                    else -> "Not played yet"
                }
                val matchOneStatusColor = when {
                    gameState.firstMatchInviteCopied -> Color(0xFF059669)
                    gameState.firstMatchCompleted -> GoldDeep
                    else -> SlateMuted
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SkyZenith.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("organic_invite_metric_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = SkyZenith,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.label_core_metric),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = EspressoInk,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = matchOneStatusColor.copy(alpha = 0.12f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Match 1 Invite",
                                        style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                    )
                                    Text(
                                        text = matchOneStatus,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = matchOneStatusColor,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Links Copied",
                                        style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                    )
                                    Text(
                                        text = "${gameState.inviteLinksCopiedTotal}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = EspressoInk,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Target: 15%–20% of new players copying a challenge link after Match 1.",
                            style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
                        )
                    }
                }

                // Offline-readable Privacy Policy & Account Deletion guides (0 API cost)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { openLegalSheet = false },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_privacy_policy_button"),
                    ) {
                        Text("Privacy Policy", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { openLegalSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_account_deletion_button"),
                    ) {
                        Text("Delete Account", maxLines = 1)
                    }
                }
            }
        }
    }

    openLegalSheet?.let { showDeletion ->
        LegalInfoModal(
            showDeletionGuide = showDeletion,
            onDismiss = { openLegalSheet = null },
        )
    }
}

@Composable
private fun StatBadgeCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.08f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = EspressoInk,
                    ),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
