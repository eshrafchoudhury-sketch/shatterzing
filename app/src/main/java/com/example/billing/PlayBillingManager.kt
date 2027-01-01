package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

data class CoinPackSpec(
    val productId: String,
    val title: String,
    val description: String,
    val coinAmount: Int,
    val badge: String? = null,
)

data class CoinPackUi(
    val spec: CoinPackSpec,
    val formattedPrice: String?,
    val isAvailable: Boolean,
)

enum class StoreStatus {
    CONNECTING,
    READY,
    UNAVAILABLE,
    ERROR,
}

data class BillingUiState(
    val status: StoreStatus = StoreStatus.CONNECTING,
    val statusMessage: String = "Connecting to Google Play...",
    val packs: List<CoinPackUi> = PlayBillingManager.COIN_PACKS.map {
        CoinPackUi(spec = it, formattedPrice = null, isAvailable = false)
    },
    val purchaseInFlightProductId: String? = null,
)

/**
 * Handles Google Play Billing for consumable coin packs so players can safely pay
 * with credit cards, debit cards, or other payment methods stored in Google Play.
 * Raw card details are never collected or handled by this app.
 */
class PlayBillingManager(
    context: Context,
    private val onCoinsGranted: (amount: Int, message: String) -> Unit,
    private val onBillingNotice: (message: String) -> Unit,
    private val onSpecialProductGranted: (productId: String) -> Unit = {},
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("clay_disc_blitz_billing", Context.MODE_PRIVATE)
    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryProducts()
            queryExistingPurchases()
            return
        }
        _state.update {
            it.copy(
                status = StoreStatus.CONNECTING,
                statusMessage = "Connecting to Google Play...",
            )
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingResponseCode.OK) {
                    queryProducts()
                    queryExistingPurchases()
                } else {
                    val reason = when (billingResult.responseCode) {
                        BillingResponseCode.BILLING_UNAVAILABLE ->
                            "Google Play Billing is unavailable on this device. Install from Google Play with a Google account to purchase coins."
                        else ->
                            billingResult.debugMessage.ifBlank { "Unable to connect to Google Play Billing." }
                    }
                    _state.update {
                        it.copy(
                            status = StoreStatus.UNAVAILABLE,
                            statusMessage = reason,
                            packs = COIN_PACKS.map { spec ->
                                CoinPackUi(spec = spec, formattedPrice = null, isAvailable = false)
                            },
                        )
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.update {
                    it.copy(
                        status = StoreStatus.ERROR,
                        statusMessage = "Disconnected from Google Play. Tap Refresh Store to reconnect.",
                    )
                }
            }
        })
    }

    fun queryProducts() {
        if (!billingClient.isReady) {
            startConnection()
            return
        }

        val productList = COIN_PACKS.map { spec ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(spec.productId)
                .setProductType(ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            if (billingResult.responseCode == BillingResponseCode.OK) {
                val detailsList = productDetailsResult.productDetailsList
                productDetailsMap.clear()
                detailsList.forEach { productDetailsMap[it.productId] = it }

                val packs = COIN_PACKS.map { spec ->
                    val details = productDetailsMap[spec.productId]
                    val price = details?.oneTimePurchaseOfferDetails?.formattedPrice
                    CoinPackUi(
                        spec = spec,
                        formattedPrice = price,
                        isAvailable = details != null && price != null,
                    )
                }
                val anyAvailable = packs.any { it.isAvailable }
                _state.update {
                    it.copy(
                        status = if (anyAvailable) StoreStatus.READY else StoreStatus.UNAVAILABLE,
                        statusMessage = if (anyAvailable) {
                            "Checkout securely with credit card, debit card, or Google Play balance."
                        } else {
                            "No active Play Console products found yet. Create in-app product IDs coins_pack_starter, coins_pack_pro, coins_pack_champion, coins_bundle_starter, vip_supporter_pass, or zing_pass_premium in Google Play Console to enable live checkout."
                        },
                        packs = packs,
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        status = StoreStatus.ERROR,
                        statusMessage = "Could not load coin packs. Please try again.",
                    )
                }
            }
        }
    }

    fun queryExistingPurchases() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingResponseCode.OK) {
                purchases.forEach { processPurchase(it) }
            }
        }
    }

    fun launchPurchase(activity: Activity, productId: String) {
        val details = productDetailsMap[productId]
        if (details == null || !billingClient.isReady) {
            onBillingNotice("This coin pack is not available from Google Play yet.")
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        _state.update { it.copy(purchaseInFlightProductId = productId) }
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingResponseCode.OK) {
            _state.update { it.copy(purchaseInFlightProductId = null) }
            onBillingNotice(result.debugMessage.ifBlank { "Unable to start Google Play checkout." })
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        _state.update { it.copy(purchaseInFlightProductId = null) }
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                purchases?.forEach { processPurchase(it) }
            }
            BillingResponseCode.USER_CANCELED -> {
                onBillingNotice("Purchase canceled.")
            }
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases()
            }
            else -> {
                onBillingNotice(billingResult.debugMessage.ifBlank { "Purchase could not be completed." })
            }
        }
    }

    private fun processPurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                onBillingNotice("Payment is pending. Coins will be added automatically once confirmed.")
            }
            Purchase.PurchaseState.PURCHASED -> {
                val token = purchase.purchaseToken
                if (isTokenConsumed(token)) return

                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()

                billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
                    if (consumeResult.responseCode == BillingResponseCode.OK) {
                        if (markTokenConsumed(token)) {
                            val quantity = purchase.quantity.coerceAtLeast(1)
                            var coinsToAdd = 0
                            for (pid in purchase.products) {
                                val pack = COIN_PACKS.firstOrNull { it.productId == pid }
                                if (pack != null) {
                                    coinsToAdd += pack.coinAmount * quantity
                                }
                                if (pid in SPECIAL_PRODUCT_IDS) {
                                    onSpecialProductGranted(pid)
                                }
                            }
                            if (coinsToAdd > 0) {
                                onCoinsGranted(coinsToAdd, "+$coinsToAdd coins added to your wallet!")
                            }
                        }
                    } else {
                        onBillingNotice("Purchase received — coins will sync when reconnected.")
                    }
                }
            }
            else -> Unit
        }
    }

    private fun isTokenConsumed(token: String): Boolean {
        val set = prefs.getStringSet(KEY_CONSUMED_TOKENS, emptySet()) ?: emptySet()
        return set.contains(token)
    }

    private fun markTokenConsumed(token: String): Boolean {
        val current = prefs.getStringSet(KEY_CONSUMED_TOKENS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!current.add(token)) return false
        prefs.edit().putStringSet(KEY_CONSUMED_TOKENS, current).apply()
        return true
    }

    fun release() {
        try {
            billingClient.endConnection()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val KEY_CONSUMED_TOKENS = "consumed_purchase_tokens"
        const val PRODUCT_STARTER_BUNDLE = "coins_bundle_starter"
        const val PRODUCT_VIP_SUPPORTER = "vip_supporter_pass"
        const val PRODUCT_ZING_PASS = "zing_pass_premium"

        private val SPECIAL_PRODUCT_IDS = setOf(
            PRODUCT_STARTER_BUNDLE,
            PRODUCT_VIP_SUPPORTER,
            PRODUCT_ZING_PASS,
        )

        val COIN_PACKS = listOf(
            CoinPackSpec(
                productId = PRODUCT_STARTER_BUNDLE,
                title = "Starter Bundle (1-Time)",
                description = "250 Coins + Twin-Barrel Shotgun + Tactical Diamond Reticle.",
                coinAmount = 250,
                badge = "NEW PLAYER DEAL",
            ),
            CoinPackSpec(
                productId = "coins_pack_starter",
                title = "Starter Pouch",
                description = "100 Coins • Quick extra lives, boosters & revives.",
                coinAmount = 100,
            ),
            CoinPackSpec(
                productId = "coins_pack_pro",
                title = "Pro Crate",
                description = "350 + 50 Bonus Coins • Cosmetics & upgrades ready.",
                coinAmount = 400,
                badge = "MOST POPULAR",
            ),
            CoinPackSpec(
                productId = "coins_pack_champion",
                title = "Champion Vault",
                description = "1,000 + 200 Bonus Coins • Skins, arenas & Zing Pass.",
                coinAmount = 1200,
                badge = "BEST VALUE",
            ),
            CoinPackSpec(
                productId = PRODUCT_VIP_SUPPORTER,
                title = "VIP Supporter Pass",
                description = "Permanent +25% earned coins, VIP crown & Solar Crown reticle.",
                coinAmount = 150,
                badge = "PERMANENT PERK",
            ),
            CoinPackSpec(
                productId = PRODUCT_ZING_PASS,
                title = "Zing Pass Premium",
                description = "Unlock all 8 monthly reward tiers, Frost Cryo skin & Plasma burst.",
                coinAmount = 0,
                badge = "SEASON PASS",
            ),
        )
    }
}
