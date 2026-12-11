package com.ggl.girlguylove.play

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.ggl.girlguylove.BuildConfig
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.GiftKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed class FlowerPurchaseOutcome {
    data class Success(
        val orderId: String,
        val quantity: Int,
        val giftKind: GiftKind,
        val isDemo: Boolean
    ) : FlowerPurchaseOutcome()

    data object Cancelled : FlowerPurchaseOutcome()
    data class Failed(val message: String) : FlowerPurchaseOutcome()
}

class PlayBillingManager(context: Context) : PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _events = MutableSharedFlow<FlowerPurchaseOutcome>(extraBufferCapacity = 4)
    val events: SharedFlow<FlowerPurchaseOutcome> = _events.asSharedFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var activeGiftKind: GiftKind = GiftKind.FLOWER

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (!AppConfig.isBillingConfigured()) return
        if (billingClient.isReady) {
            queryGiftProducts()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryGiftProducts()
                }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }

    private fun queryGiftProducts() {
        val products = listOf(AppConfig.FLOWER_PRODUCT_ID, AppConfig.PINT_PRODUCT_ID).map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                queryResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                }
            }
        }
    }

    fun launchGiftPurchase(
        activity: Activity?,
        desiredQuantity: Int,
        giftKind: GiftKind = GiftKind.FLOWER
    ) {
        val safeQty = desiredQuantity.coerceAtLeast(1)
        activeGiftKind = giftKind
        val targetSku = when (giftKind) {
            GiftKind.FLOWER -> AppConfig.FLOWER_PRODUCT_ID
            GiftKind.PINT -> AppConfig.PINT_PRODUCT_ID
        }

        if (!AppConfig.isBillingConfigured()) {
            if (BuildConfig.DEBUG) {
                scope.launch {
                    _events.emit(
                        FlowerPurchaseOutcome.Success(
                            orderId = "demo_${UUID.randomUUID().toString().take(8)}",
                            quantity = safeQty,
                            giftKind = giftKind,
                            isDemo = true
                        )
                    )
                }
            } else {
                scope.launch {
                    _events.emit(FlowerPurchaseOutcome.Failed("Google Play Billing SKU not configured."))
                }
            }
            return
        }

        if (activity == null || !billingClient.isReady) {
            scope.launch {
                _events.emit(FlowerPurchaseOutcome.Failed("Google Play Store not ready."))
            }
            return
        }

        val details = productDetailsMap[targetSku] ?: productDetailsMap[AppConfig.FLOWER_PRODUCT_ID]
        if (details == null) {
            queryGiftProducts()
            scope.launch {
                _events.emit(FlowerPurchaseOutcome.Failed("Loading product from Google Play..."))
            }
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        consumeAndGrant(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                scope.launch { _events.emit(FlowerPurchaseOutcome.Cancelled) }
            }
            else -> {
                scope.launch {
                    _events.emit(FlowerPurchaseOutcome.Failed(billingResult.debugMessage))
                }
            }
        }
    }

    private fun consumeAndGrant(purchase: Purchase) {
        val qty = purchase.quantity.coerceAtLeast(1)
        val orderId = purchase.orderId ?: purchase.purchaseToken.take(16)
        val kind = if (purchase.products.contains(AppConfig.PINT_PRODUCT_ID)) {
            GiftKind.PINT
        } else {
            activeGiftKind
        }
        val consumeParams = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient.consumeAsync(consumeParams) { result, _ ->
            scope.launch {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _events.emit(
                        FlowerPurchaseOutcome.Success(
                            orderId = orderId,
                            quantity = qty,
                            giftKind = kind,
                            isDemo = false
                        )
                    )
                } else {
                    _events.emit(FlowerPurchaseOutcome.Failed(result.debugMessage))
                }
            }
        }
    }
}
