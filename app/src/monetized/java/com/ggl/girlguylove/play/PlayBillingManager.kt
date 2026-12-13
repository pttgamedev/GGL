package com.ggl.girlguylove.play

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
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
import com.ggl.girlguylove.domain.AppBillingController
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.BillingConnectionState
import com.ggl.girlguylove.domain.BillingErrorCode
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
 * Google Play Billing 8.0 controller compiled exclusively into the `monetized` flavor.
 *
 * Enhancements for future monetized releases (Phase 14):
 * - Reactive [BillingConnectionState] and localized Play [formattedPrices].
 * - Bounded reconnect attempts (max 5) to avoid battery-draining reconnect loops.
 * - Per-SKU persisted pending metadata in SharedPreferences so relationship IDs survive
 *   process death and concurrent launches cannot clobber another SKU's target context.
 * - Reconciles `ITEM_NOT_OWNED` via active purchase query instead of blindly assuming delivery.
 */
class PlayBillingManager(context: Context) : PurchasesUpdatedListener, AppBillingController {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val pendingPrefs: SharedPreferences =
        appContext.getSharedPreferences(PENDING_CONTEXT_PREFS, Context.MODE_PRIVATE)

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _availableProductIds = MutableStateFlow<Set<String>>(emptySet())
    override val availableProductIds: StateFlow<Set<String>> = _availableProductIds.asStateFlow()

    private val _connectionState = MutableStateFlow(BillingConnectionState.LOADING)
    override val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _formattedPrices = MutableStateFlow<Map<String, String>>(emptyMap())
    override val formattedPrices: StateFlow<Map<String, String>> = _formattedPrices.asStateFlow()

    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()
    private var reconnectJob: Job? = null
    private var reconnectAttempt = 0
    private var queryInFlight = false

    @Volatile
    private var purchaseProcessor: PurchaseProcessor? = null

    @Volatile
    var explicitDebugDemoPurchasesEnabled: Boolean = false

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    override fun attachProcessor(processor: PurchaseProcessor) {
        this.purchaseProcessor = processor
    }

    override fun startConnection() {
        if (!AppConfig.isBillingConfigured()) {
            _connectionState.value = BillingConnectionState.DISCONNECTED
            return
        }
        if (billingClient.isReady) {
            _isConnected.value = true
            _connectionState.value = BillingConnectionState.READY
            scope.launch {
                queryGiftProducts()
                purchaseProcessor?.syncAndRecoverActivePurchases()
            }
            return
        }
        if (_connectionState.value == BillingConnectionState.CONNECTING) return
        _connectionState.value = BillingConnectionState.CONNECTING

        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        reconnectAttempt = 0
                        _isConnected.value = true
                        _connectionState.value = BillingConnectionState.READY
                        scope.launch {
                            queryGiftProducts()
                            purchaseProcessor?.syncAndRecoverActivePurchases()
                        }
                    } else {
                        _isConnected.value = false
                        _connectionState.value = BillingConnectionState.ERROR
                        scheduleReconnect()
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isConnected.value = false
                    _connectionState.value = BillingConnectionState.DISCONNECTED
                    scheduleReconnect()
                }
            })
        }.onFailure {
            _isConnected.value = false
            _connectionState.value = BillingConnectionState.ERROR
        }
    }

    private fun scheduleReconnect() {
        if (reconnectJob?.isActive == true) return
        if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) {
            _connectionState.value = BillingConnectionState.DISCONNECTED
            return
        }
        val delayMs = (2_000L shl reconnectAttempt.coerceAtMost(4)).coerceAtMost(30_000L)
        reconnectAttempt += 1
        reconnectJob = scope.launch {
            delay(delayMs)
            if (!billingClient.isReady) {
                startConnection()
            }
        }
    }

    override fun endConnection() {
        reconnectJob?.cancel()
        _isConnected.value = false
        _connectionState.value = BillingConnectionState.DISCONNECTED
        runCatching { billingClient.endConnection() }
    }

    private fun queryGiftProducts() {
        if (queryInFlight || !billingClient.isReady) return
        queryInFlight = true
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
            queryInFlight = false
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val priceMap = LinkedHashMap<String, String>()
                queryResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                    details.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                        priceMap[details.productId] = price
                    }
                }
                _availableProductIds.value = productDetailsMap.keys.toSet()
                _formattedPrices.value = priceMap
                _connectionState.value = if (productDetailsMap.isEmpty()) {
                    BillingConnectionState.PRODUCT_UNAVAILABLE
                } else {
                    BillingConnectionState.READY
                }
            } else {
                _connectionState.value = BillingConnectionState.ERROR
            }
        }
    }

    override fun launchCurrencyPackPurchase(activity: Activity?, packs: Int) {
        launchSkuPurchase(
            activity = activity,
            targetSku = AppConfig.CURRENCY_PACK_10_PRODUCT_ID,
            action = BillingActionKind.CURRENCY_PACK_10,
            desiredQuantity = packs.coerceAtLeast(1),
            metadataJson = ""
        )
    }

    override fun launchStreakRestorePurchase(activity: Activity?, relId: String) {
        val cleanRelId = relId.trim()
        if (cleanRelId.isBlank()) {
            purchaseProcessor?.emitFailure(BillingErrorCode.TARGET_MISSING)
            return
        }
        launchSkuPurchase(
            activity = activity,
            targetSku = AppConfig.STREAK_RESTORE_PRODUCT_ID,
            action = BillingActionKind.STREAK_RESTORE,
            desiredQuantity = 1,
            metadataJson = cleanRelId
        )
    }

    override fun launchSupportDevPurchase(activity: Activity?) {
        launchSkuPurchase(
            activity = activity,
            targetSku = AppConfig.SUPPORT_DEV_5EUR_PRODUCT_ID,
            action = BillingActionKind.SUPPORT_DEV_5EUR,
            desiredQuantity = 1,
            metadataJson = ""
        )
    }

    private fun savePendingMetadata(productId: String, metadataJson: String) {
        pendingPrefs.edit().putString(productId, metadataJson).apply()
    }

    private fun readPendingMetadata(productId: String): String =
        pendingPrefs.getString(productId, "") ?: ""

    private fun clearPendingMetadata(productId: String) {
        pendingPrefs.edit().remove(productId).apply()
    }

    private fun launchSkuPurchase(
        activity: Activity?,
        targetSku: String,
        action: BillingActionKind,
        desiredQuantity: Int,
        metadataJson: String
    ) {
        val processor = purchaseProcessor
        if (!AppConfig.isBillingConfigured() || !AppConfig.isValidProductId(targetSku)) {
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
            _connectionState.value = BillingConnectionState.PRODUCT_UNAVAILABLE
            queryGiftProducts()
            processor?.emitFailure(BillingErrorCode.PRODUCT_NOT_FOUND, targetSku)
            return
        }

        savePendingMetadata(targetSku, metadataJson)
        _connectionState.value = BillingConnectionState.PURCHASING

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
                    val meta = readPendingMetadata(record.productId)
                    if (record.state == PlatformPurchaseState.PENDING) {
                        _connectionState.value = BillingConnectionState.PENDING
                    } else if (record.state == PlatformPurchaseState.PURCHASED) {
                        _connectionState.value = BillingConnectionState.READY
                    }
                    scope.launch {
                        processor.processPurchase(
                            record = record,
                            fallbackAction = PurchaseProcessor.actionKindForProduct(record.productId),
                            metadataJson = meta
                        )
                        if (record.state == PlatformPurchaseState.PURCHASED) {
                            clearPendingMetadata(record.productId)
                        }
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _connectionState.value = BillingConnectionState.READY
                processor.emitCancelled()
            }
            else -> {
                _connectionState.value = BillingConnectionState.ERROR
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
        val code = suspendCancellableCoroutine { cont ->
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchaseToken)
                .build()
            billingClient.consumeAsync(consumeParams) { result, _ ->
                if (cont.isActive) {
                    cont.resume(result.responseCode)
                }
            }
        }
        return when (code) {
            BillingClient.BillingResponseCode.OK -> true
            BillingClient.BillingResponseCode.ITEM_NOT_OWNED -> {
                // Reconcile against active Play inventory rather than assuming delivery blindly.
                val stillOwned = queryActivePurchases().any { it.purchaseToken == purchaseToken }
                !stillOwned
            }
            else -> false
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

    companion object {
        private const val PENDING_CONTEXT_PREFS = "ggl_billing_pending_ctx"
        private const val MAX_RECONNECT_ATTEMPTS = 5
    }
}
