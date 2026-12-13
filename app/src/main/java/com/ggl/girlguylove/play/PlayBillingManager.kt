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
import com.android.billingclient.api.QueryPurchasesParams
import com.ggl.girlguylove.BuildConfig
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.BillingErrorCode
import com.ggl.girlguylove.domain.BillingGateway
import com.ggl.girlguylove.domain.BillingPurchaseRecord
import com.ggl.girlguylove.domain.PlatformPurchaseState
import com.ggl.girlguylove.domain.PurchaseProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * Google Play Billing 8.0 wrapper implementing [BillingGateway].
 *
 * Responsibilities:
 * - Connects with exponential backoff and handles Play service disconnections safely.
 * - Exposes live connection state and queried SKU availability independently of Play Games.
 * - Routes every PURCHASED and PENDING transaction through durable [PurchaseProcessor].
 * - Never grants rewards directly and never logs complete purchase tokens.
 */
class PlayBillingManager(context: Context) : PurchasesUpdatedListener, BillingGateway {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _availableProductIds = MutableStateFlow<Set<String>>(emptySet())
    override val availableProductIds: StateFlow<Set<String>> = _availableProductIds.asStateFlow()

    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()
    private var pendingLaunchAction: BillingActionKind = BillingActionKind.FLOWER
    private var pendingLaunchMetadata: String = ""
    private var reconnectJob: Job? = null
    private var reconnectAttempt = 0

    @Volatile
    private var purchaseProcessor: PurchaseProcessor? = null

    /**
     * Explicit debug-only opt-in flag. Always ignored when BuildConfig.DEBUG is false.
     */
    @Volatile
    var explicitDebugDemoPurchasesEnabled: Boolean = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun attachProcessor(processor: PurchaseProcessor) {
        this.purchaseProcessor = processor
    }

    fun startConnection() {
        if (!AppConfig.isBillingConfigured()) return
        if (billingClient.isReady) {
            _isConnected.value = true
            scope.launch {
                queryGiftProducts()
                purchaseProcessor?.syncAndRecoverActivePurchases()
            }
            return
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        reconnectAttempt = 0
                        _isConnected.value = true
                        scope.launch {
                            queryGiftProducts()
                            purchaseProcessor?.syncAndRecoverActivePurchases()
                        }
                    } else {
                        _isConnected.value = false
                        scheduleReconnect()
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isConnected.value = false
                    scheduleReconnect()
                }
            })
        }.onFailure {
            _isConnected.value = false
        }
    }

    private fun scheduleReconnect() {
        if (reconnectJob?.isActive == true) return
        val delayMs = (2_000L shl reconnectAttempt.coerceAtMost(4)).coerceAtMost(30_000L)
        reconnectAttempt += 1
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!billingClient.isReady) {
                startConnection()
            }
        }
    }

    fun endConnection() {
        reconnectJob?.cancel()
        _isConnected.value = false
        runCatching { billingClient.endConnection() }
    }

    fun isProductReadyForPurchase(productId: String): Boolean =
        _isConnected.value && productDetailsMap.containsKey(productId)

    private fun queryGiftProducts() {
        val products = AppConfig.ALL_BILLING_PRODUCT_IDS.map { sku ->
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
                _availableProductIds.value = productDetailsMap.keys.toSet()
            }
        }
    }

    fun launchCurrencyPackPurchase(activity: Activity?, packs: Int = 1) {
        launchSkuPurchase(
            activity = activity,
            targetSku = AppConfig.CURRENCY_PACK_10_PRODUCT_ID,
            action = BillingActionKind.CURRENCY_PACK_10,
            desiredQuantity = packs.coerceAtLeast(1),
            metadataJson = ""
        )
    }

    fun launchStreakRestorePurchase(activity: Activity?, relId: String) {
        launchSkuPurchase(
            activity = activity,
            targetSku = AppConfig.STREAK_RESTORE_PRODUCT_ID,
            action = BillingActionKind.STREAK_RESTORE,
            desiredQuantity = 1,
            metadataJson = relId
        )
    }

    fun launchSupportDevPurchase(activity: Activity?) {
        launchSkuPurchase(
            activity = activity,
            targetSku = AppConfig.SUPPORT_DEV_5EUR_PRODUCT_ID,
            action = BillingActionKind.SUPPORT_DEV_5EUR,
            desiredQuantity = 1,
            metadataJson = ""
        )
    }

    private fun launchSkuPurchase(
        activity: Activity?,
        targetSku: String,
        action: BillingActionKind,
        desiredQuantity: Int,
        metadataJson: String
    ) {
        val processor = purchaseProcessor
        if (!AppConfig.isValidProductId(targetSku)) {
            processor?.emitFailure(BillingErrorCode.INVALID_PRODUCT, targetSku)
            return
        }

        if (activity == null || !billingClient.isReady) {
            if (AppConfig.allowDebugDemoPurchases(BuildConfig.DEBUG, explicitDebugDemoPurchasesEnabled) && processor != null) {
                scope.launch {
                    val demoToken = "demo_${UUID.randomUUID()}"
                    processor.processPurchase(
                        record = BillingPurchaseRecord(
                            purchaseToken = demoToken,
                            orderId = "demo_${UUID.randomUUID().toString().take(8)}",
                            productId = targetSku,
                            quantity = desiredQuantity.coerceAtLeast(1),
                            state = PlatformPurchaseState.PURCHASED,
                            isDemo = true
                        ),
                        fallbackAction = action,
                        metadataJson = metadataJson
                    )
                }
            } else {
                startConnection()
                processor?.emitFailure(BillingErrorCode.UNAVAILABLE)
            }
            return
        }

        val details = productDetailsMap[targetSku]
        if (details == null) {
            queryGiftProducts()
            processor?.emitFailure(BillingErrorCode.PRODUCT_NOT_FOUND, targetSku)
            return
        }

        pendingLaunchAction = action
        pendingLaunchMetadata = metadataJson

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        val processor = purchaseProcessor ?: return
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    val record = purchase.toRecord() ?: return@forEach
                    val fallback = pendingLaunchAction
                    val meta = pendingLaunchMetadata
                    scope.launch {
                        processor.processPurchase(
                            record = record,
                            fallbackAction = fallback,
                            metadataJson = meta
                        )
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                processor.emitCancelled()
            }
            else -> {
                processor.emitFailure(BillingErrorCode.PLAY_ERROR, billingResult.debugMessage)
            }
        }
    }

    override suspend fun queryActivePurchases(): List<BillingPurchaseRecord> {
        if (!billingClient.isReady) return emptyList()
        return suspendCancellableCoroutine { cont ->
            val params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            billingClient.queryPurchasesAsync(params) { result, purchases ->
                if (cont.isActive) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        cont.resume(purchases.mapNotNull { it.toRecord() })
                    } else {
                        cont.resume(emptyList())
                    }
                }
            }
        }
    }

    override suspend fun consumePurchase(purchaseToken: String): Boolean {
        if (!billingClient.isReady || purchaseToken.isBlank()) return false
        return suspendCancellableCoroutine { cont ->
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchaseToken)
                .build()
            billingClient.consumeAsync(consumeParams) { result, _ ->
                if (cont.isActive) {
                    cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }
            }
        }
    }

    private fun Purchase.toRecord(): BillingPurchaseRecord? {
        val sku = products.firstOrNull { AppConfig.isValidProductId(it) } ?: return null
        val mappedState = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> PlatformPurchaseState.PURCHASED
            Purchase.PurchaseState.PENDING -> PlatformPurchaseState.PENDING
            else -> PlatformPurchaseState.UNSPECIFIED
        }
        return BillingPurchaseRecord(
            purchaseToken = purchaseToken,
            orderId = orderId ?: "",
            productId = sku,
            quantity = quantity.coerceAtLeast(1),
            state = mappedState,
            isDemo = false
        )
    }
}
