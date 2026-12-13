package com.ggl.girlguylove.domain

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class BillingActionKind {
    FLOWER,
    PINT,
    CURRENCY_PACK_10,
    STREAK_RESTORE,
    SUPPORT_DEV_5EUR
}

enum class PlatformPurchaseState {
    PURCHASED,
    PENDING,
    UNSPECIFIED
}

enum class BillingConnectionState {
    LOADING,
    CONNECTING,
    READY,
    PURCHASING,
    PENDING,
    DISCONNECTED,
    PRODUCT_UNAVAILABLE,
    ERROR
}

enum class BillingErrorCode {
    UNAVAILABLE,
    PRODUCT_NOT_FOUND,
    INVALID_PRODUCT,
    PLAY_ERROR,
    CONSUMPTION_DEFERRED,
    DEMO_DISABLED_IN_RELEASE,
    TARGET_MISSING
}

sealed class RewardDeliveryResult {
    data object Granted : RewardDeliveryResult()
    data object AlreadyGranted : RewardDeliveryResult()
    data class RetryableFailure(val reason: String = "") : RewardDeliveryResult()
    data class MissingTarget(val targetId: String = "") : RewardDeliveryResult()
    data class NeedsUserResolution(val reason: String = "") : RewardDeliveryResult()
}

data class BillingPurchaseRecord(
    val purchaseToken: String,
    val orderId: String,
    val productId: String,
    val quantity: Int,
    val state: PlatformPurchaseState,
    val isDemo: Boolean = false
)

sealed class PurchaseUiNotice {
    data class Pending(val productId: String) : PurchaseUiNotice()
    data class Granted(
        val orderId: String,
        val actionKind: BillingActionKind,
        val quantity: Int,
        val isDemo: Boolean
    ) : PurchaseUiNotice()
    data object Cancelled : PurchaseUiNotice()
    data class Failed(val errorCode: BillingErrorCode, val detail: String = "") : PurchaseUiNotice()
}

interface BillingGateway {
    val isConnected: StateFlow<Boolean>
    val availableProductIds: StateFlow<Set<String>>
    suspend fun queryActivePurchases(): List<BillingPurchaseRecord>
    suspend fun consumePurchase(purchaseToken: String): Boolean
}

interface AppBillingController : BillingGateway {
    val connectionState: StateFlow<BillingConnectionState>
    val formattedPrices: StateFlow<Map<String, String>>

    fun attachProcessor(processor: PurchaseProcessor)
    fun startConnection()
    fun endConnection()
    fun launchCurrencyPackPurchase(activity: Activity?, packs: Int = 1)
    fun launchStreakRestorePurchase(activity: Activity?, relId: String)
    fun launchSupportDevPurchase(activity: Activity?)
}

interface RewardGranter {
    suspend fun grantPurchaseReward(
        orderId: String,
        productId: String,
        quantity: Int,
        actionKind: BillingActionKind,
        metadataJson: String
    ): RewardDeliveryResult
}
