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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.billing.BillingUiState
import com.example.billing.StoreStatus
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.RangeCream
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.SlateMuted

@Composable
fun CoinStoreModal(
    billingState: BillingUiState,
    currentCoins: Int,
    freeBonusDropsRemaining: Int = 0,
    onClaimFreeBonusCoins: () -> Unit = {},
    onBuyPack: (productId: String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.68f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RangeCream,
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 18.dp,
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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(shape = CircleShape, color = Color(0xFFFEF3C7)) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = GoldDeep,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(26.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.coin_store_title),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FredokaFontFamily,
                                    color = EspressoInk,
                                ),
                            )
                            Text(
                                text = "Wallet: $currentCoins coins",
                                style = MaterialTheme.typography.labelLarge.copy(color = GoldDeep),
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_coin_store_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close_store),
                            tint = EspressoInk,
                        )
                    }
                }

                // Trust / payment method notice
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, SkyZenith.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = SkyZenith,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.coin_store_subtitle),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = EspressoInk,
                                lineHeight = 16.sp,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Creator-Program-compliant ad-free Bonus Coins Drop (up to 3x/day)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (freeBonusDropsRemaining > 0) Color(0xFFECFDF5) else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        1.5.dp,
                        if (freeBonusDropsRemaining > 0) Color(0xFF10B981) else EspressoInk.copy(alpha = 0.12f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Free Bonus Drop (+25 Coins)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = EspressoInk,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = if (freeBonusDropsRemaining > 0) {
                                    "$freeBonusDropsRemaining of 3 drops left today • Ad-free"
                                } else {
                                    "All 3 claimed today — resets tomorrow!"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                            )
                        }
                        Button(
                            onClick = onClaimFreeBonusCoins,
                            enabled = freeBonusDropsRemaining > 0,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_free_bonus_coins_button"),
                        ) {
                            Text(if (freeBonusDropsRemaining > 0) "Claim" else "Done")
                        }
                    }
                }

                // Status banner when connecting / Play Console setup needed / error
                if (billingState.status != StoreStatus.READY) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (billingState.status == StoreStatus.CONNECTING) Color(0xFFF1F5F9) else Color(0xFFFFF7ED),
                        border = BorderStroke(
                            1.dp,
                            if (billingState.status == StoreStatus.CONNECTING) EspressoInk.copy(alpha = 0.14f) else ClayOrange.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (billingState.status == StoreStatus.CONNECTING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = SkyZenith,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = ClayOrange,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = billingState.statusMessage,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = EspressoInk,
                                    lineHeight = 16.sp,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Coin Pack Cards
                billingState.packs.forEach { pack ->
                    val inFlight = billingState.purchaseInFlightProductId == pack.spec.productId
                    val buyEnabled = pack.isAvailable && billingState.purchaseInFlightProductId == null
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(
                            width = if (pack.spec.badge != null) 2.dp else 1.dp,
                            color = if (pack.spec.badge != null) GoldCoin else EspressoInk.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coin_pack_${pack.spec.productId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFEF3C7),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    tint = GoldDeep,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(24.dp),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "${pack.spec.coinAmount} Coins",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FredokaFontFamily,
                                            color = EspressoInk,
                                        ),
                                    )
                                    if (pack.spec.badge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ClayOrange,
                                        ) {
                                            Text(
                                                text = pack.spec.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${pack.spec.title} • ${pack.spec.description}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SlateMuted),
                                )
                            }

                            Button(
                                onClick = { onBuyPack(pack.spec.productId) },
                                enabled = buyEnabled,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (pack.isAvailable) GoldDeep else Color(0xFFE2E8F0),
                                    contentColor = if (pack.isAvailable) Color.White else SlateMuted,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("buy_${pack.spec.productId}_button"),
                            ) {
                                if (inFlight) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                } else {
                                    Text(
                                        text = pack.formattedPrice ?: "Play N/A",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("refresh_coin_store_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_retry_store),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
