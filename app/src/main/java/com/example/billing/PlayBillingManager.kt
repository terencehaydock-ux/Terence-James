package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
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

enum class BillingStatusMessage {
    NONE,
    CONNECTING,
    PENDING_PAYMENT,
    PURCHASE_SUCCESS,
    RESTORED_SUCCESS,
    NO_PURCHASE_FOUND,
    USER_CANCELED,
    STORE_PRODUCT_NOT_READY,
    ERROR
}

data class BillingUiState(
    val ownedProductIds: Set<String> = emptySet(),
    val pendingProductIds: Set<String> = emptySet(),
    val readyProductIds: Set<String> = emptySet(),
    val formattedPrices: Map<String, String> = PlayBillingManager.DEFAULT_DISPLAY_PRICES,
    val isPubTeamSeatUnlocked: Boolean = false,
    val isConnecting: Boolean = false,
    val lastAttemptedProductId: String? = null,
    val statusMessage: BillingStatusMessage = BillingStatusMessage.NONE
) {
    val isPubTeam10PackOwned: Boolean
        get() = PlayBillingManager.PUB_TEAM_10_PACK_PRODUCT_ID in ownedProductIds

    val isProUnlocked: Boolean
        get() = PlayBillingManager.PRO_PRODUCT_ID in ownedProductIds ||
            isPubTeam10PackOwned ||
            isPubTeamSeatUnlocked

    val isBoardPackUnlocked: Boolean
        get() = isProUnlocked ||
            PlayBillingManager.BOARD_PACK_PRODUCT_ID in ownedProductIds ||
            PlayBillingManager.COSMETIC_BUNDLE_PRODUCT_ID in ownedProductIds

    val isDartPackUnlocked: Boolean
        get() = isProUnlocked ||
            PlayBillingManager.DART_PACK_PRODUCT_ID in ownedProductIds ||
            PlayBillingManager.COSMETIC_BUNDLE_PRODUCT_ID in ownedProductIds

    val isPurchasePending: Boolean
        get() = (PlayBillingManager.PRO_PRODUCT_ID in pendingProductIds ||
            PlayBillingManager.PUB_TEAM_10_PACK_PRODUCT_ID in pendingProductIds) && !isProUnlocked

    val isAnyCosmeticPending: Boolean
        get() = (PlayBillingManager.BOARD_PACK_PRODUCT_ID in pendingProductIds && !isBoardPackUnlocked) ||
            (PlayBillingManager.DART_PACK_PRODUCT_ID in pendingProductIds && !isDartPackUnlocked) ||
            (PlayBillingManager.COSMETIC_BUNDLE_PRODUCT_ID in pendingProductIds && (!isBoardPackUnlocked || !isDartPackUnlocked))

    val formattedPrice: String
        get() = priceFor(PlayBillingManager.PRO_PRODUCT_ID)

    val formattedPubTeamPrice: String
        get() = priceFor(PlayBillingManager.PUB_TEAM_10_PACK_PRODUCT_ID)

    fun priceFor(productId: String): String =
        formattedPrices[productId] ?: PlayBillingManager.DEFAULT_DISPLAY_PRICES[productId] ?: "£1.99"
}

/**
 * Manages the real Google Play Billing connection for Crossline Pro, Pub Team 10-Pack, and Cosmetic Packs.
 * Entitlements are granted strictly when Play Billing reports PurchaseState.PURCHASED for a
 * recognized product ID, and purchases are acknowledged within Google Play's required window.
 */
class PlayBillingManager(context: Context) : PurchasesUpdatedListener {

    companion object {
        const val PRO_PRODUCT_ID = "crossline_pro_unlock"
        const val PUB_TEAM_10_PACK_PRODUCT_ID = "pub_team_10_pack"
        const val BOARD_PACK_PRODUCT_ID = "cosmetic_board_pack"
        const val DART_PACK_PRODUCT_ID = "cosmetic_dart_pack"
        const val COSMETIC_BUNDLE_PRODUCT_ID = "cosmetic_bundle_all"

        val ALL_PRODUCT_IDS: List<String> = listOf(
            PRO_PRODUCT_ID,
            PUB_TEAM_10_PACK_PRODUCT_ID,
            BOARD_PACK_PRODUCT_ID,
            DART_PACK_PRODUCT_ID,
            COSMETIC_BUNDLE_PRODUCT_ID
        )

        val DEFAULT_DISPLAY_PRICES: Map<String, String> = mapOf(
            PRO_PRODUCT_ID to "£1.99",
            PUB_TEAM_10_PACK_PRODUCT_ID to "£15.92",
            BOARD_PACK_PRODUCT_ID to "£0.99",
            DART_PACK_PRODUCT_ID to "£0.99",
            COSMETIC_BUNDLE_PRODUCT_ID to "£1.49"
        )

        /** Pure entitlement check helper for deterministic testing. */
        fun hasPurchasedPro(productIds: Collection<String>, purchaseState: Int): Boolean =
            hasPurchasedProduct(productIds, purchaseState, PRO_PRODUCT_ID) ||
                hasPurchasedProduct(productIds, purchaseState, PUB_TEAM_10_PACK_PRODUCT_ID)

        /** Pure entitlement check helper for any recognized in-app SKU. */
        fun hasPurchasedProduct(
            productIds: Collection<String>,
            purchaseState: Int,
            targetProductId: String
        ): Boolean = purchaseState == Purchase.PurchaseState.PURCHASED && targetProductId in productIds
    }

    private val _billingState = MutableStateFlow(BillingUiState())
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    @Volatile
    private var productDetailsMap: Map<String, ProductDetails> = emptyMap()
    @Volatile
    private var isDestroyed = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun connectAndSync() {
        if (isDestroyed) return
        if (billingClient.isReady) {
            queryProductDetails()
            queryExistingPurchases(userInitiatedRestore = false)
            return
        }
        _billingState.update { it.copy(isConnecting = true) }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (isDestroyed) return
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _billingState.update { it.copy(isConnecting = false) }
                    queryProductDetails()
                    queryExistingPurchases(userInitiatedRestore = false)
                } else {
                    _billingState.update {
                        it.copy(
                            isConnecting = false,
                            readyProductIds = emptySet()
                        )
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                if (isDestroyed) return
                _billingState.update { it.copy(isConnecting = false) }
            }
        })
    }

    fun onActivityResumed() {
        if (isDestroyed) return
        if (billingClient.isReady) {
            queryExistingPurchases(userInitiatedRestore = false)
        } else {
            connectAndSync()
        }
    }

    fun clearStatusMessage() {
        _billingState.update {
            it.copy(
                statusMessage = BillingStatusMessage.NONE,
                lastAttemptedProductId = null
            )
        }
    }

    fun launchPurchaseFlow(activity: Activity, productId: String = PRO_PRODUCT_ID) {
        if (isDestroyed) return
        if (productId !in ALL_PRODUCT_IDS) return
        _billingState.update { it.copy(lastAttemptedProductId = productId) }

        if (!billingClient.isReady) {
            _billingState.update {
                it.copy(statusMessage = BillingStatusMessage.STORE_PRODUCT_NOT_READY)
            }
            connectAndSync()
            return
        }
        val details = productDetailsMap[productId]
        if (details == null) {
            queryProductDetails()
            _billingState.update {
                it.copy(statusMessage = BillingStatusMessage.STORE_PRODUCT_NOT_READY)
            }
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _billingState.update {
                it.copy(statusMessage = BillingStatusMessage.ERROR)
            }
        }
    }

    fun restorePurchases() {
        if (isDestroyed) return
        if (!billingClient.isReady) {
            _billingState.update {
                it.copy(statusMessage = BillingStatusMessage.STORE_PRODUCT_NOT_READY)
            }
            connectAndSync()
            return
        }
        queryExistingPurchases(userInitiatedRestore = true)
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        if (isDestroyed) return
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    handlePurchases(purchases, userInitiatedRestore = false, fromPurchaseFlow = true)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.update {
                    it.copy(statusMessage = BillingStatusMessage.USER_CANCELED)
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(userInitiatedRestore = true)
            }
            else -> {
                _billingState.update {
                    it.copy(statusMessage = BillingStatusMessage.ERROR)
                }
            }
        }
    }

    private fun queryProductDetails() {
        val products = ALL_PRODUCT_IDS.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (isDestroyed) return@queryProductDetailsAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val mapped = productDetailsList.associateBy { it.productId }
                productDetailsMap = mapped
                val updatedPrices = DEFAULT_DISPLAY_PRICES.toMutableMap()
                mapped.forEach { (id, details) ->
                    details.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                        updatedPrices[id] = price
                    }
                }
                _billingState.update {
                    it.copy(
                        formattedPrices = updatedPrices,
                        readyProductIds = mapped.keys
                    )
                }
            }
        }
    }

    private fun queryExistingPurchases(userInitiatedRestore: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (isDestroyed) return@queryPurchasesAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(
                    purchases = purchases,
                    userInitiatedRestore = userInitiatedRestore,
                    fromPurchaseFlow = false
                )
            } else if (userInitiatedRestore) {
                _billingState.update {
                    it.copy(statusMessage = BillingStatusMessage.ERROR)
                }
            }
        }
    }

    private fun handlePurchases(
        purchases: List<Purchase>,
        userInitiatedRestore: Boolean,
        fromPurchaseFlow: Boolean
    ) {
        val newlyOwned = mutableSetOf<String>()
        val newlyPending = mutableSetOf<String>()

        purchases.forEach { purchase ->
            val recognizedProducts = purchase.products.filter { it in ALL_PRODUCT_IDS }
            if (recognizedProducts.isEmpty()) return@forEach

            val isPurchased = recognizedProducts.any { id ->
                hasPurchasedProduct(purchase.products, purchase.purchaseState, id)
            }
            if (isPurchased) {
                newlyOwned.addAll(recognizedProducts)
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { /* handled asynchronously */ }
                }
            } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                newlyPending.addAll(recognizedProducts)
            }
        }

        _billingState.update { current ->
            // On incremental onPurchasesUpdated, merge with existing owned set; on full query, replace cleanly
            val mergedOwned = if (fromPurchaseFlow) current.ownedProductIds + newlyOwned else newlyOwned
            val mergedPending = if (fromPurchaseFlow) {
                (current.pendingProductIds + newlyPending) - mergedOwned
            } else {
                newlyPending - mergedOwned
            }

            val nextStatus = when {
                newlyOwned.isNotEmpty() && fromPurchaseFlow -> BillingStatusMessage.PURCHASE_SUCCESS
                mergedOwned.isNotEmpty() && userInitiatedRestore -> BillingStatusMessage.RESTORED_SUCCESS
                newlyPending.isNotEmpty() -> BillingStatusMessage.PENDING_PAYMENT
                userInitiatedRestore && mergedOwned.isEmpty() -> BillingStatusMessage.NO_PURCHASE_FOUND
                else -> current.statusMessage
            }
            current.copy(
                ownedProductIds = mergedOwned,
                pendingProductIds = mergedPending,
                statusMessage = nextStatus
            )
        }
    }

    fun destroy() {
        isDestroyed = true
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
