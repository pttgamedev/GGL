package com.ggl.girlguylove.domain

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

enum class BillingErrorCode {
    UNAVAILABLE,
    PRODUCT_NOT_FOUND,
    INVALID_PRODUCT,
    PLAY_ERROR,
    CONSUMPTION_DEFERRED,
    DEMO_DISABLED_IN_RELEASE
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

interface RewardGranter {
    suspend fun grantPurchaseReward(
        orderId: String,
        productId: String,
        quantity: Int,
        actionKind: BillingActionKind,
        metadataJson: String
    )
}
