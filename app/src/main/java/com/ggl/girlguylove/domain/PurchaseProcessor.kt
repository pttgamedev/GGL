package com.ggl.girlguylove.domain

import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.PurchaseLedgerEntity
import com.ggl.girlguylove.data.local.PurchaseLedgerState
import com.ggl.girlguylove.data.local.PurchaseLedgerStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Reliable, idempotent client-side purchase ledger processor.
 *
 * Processing lifecycle guarantees:
 * 1. Rejects unsupported product IDs, invalid quantities, and unauthorized demo purchases.
 * 2. Stores PENDING purchases in Room ledger with zero rewards until state becomes PURCHASED.
 * 3. Transitions ledger state to REWARD_GRANTED ONLY after [RewardGranter.grantPurchaseReward]
 *    confirms [RewardDeliveryResult.Granted] or [RewardDeliveryResult.AlreadyGranted].
 * 4. Never transitions to COMPLETED or consumes on MissingTarget / RetryableFailure.
 * 5. Retries interrupted consumption safely without granting duplicate rewards.
 * 6. Never logs complete purchase tokens (keyed by SHA-256 hash).
 *
 * Security limitation: Without a dedicated backend server querying Google Play Developer API,
 * purchase signatures are validated only on-device via Google Play Billing SDK & local Room ledger.
 */
class PurchaseProcessor(
    private val ledgerStore: PurchaseLedgerStore,
    private val gateway: BillingGateway,
    private val rewardGranter: RewardGranter,
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val mutex = Mutex()

    private val _uiNotice = MutableStateFlow<PurchaseUiNotice?>(null)
    val uiNotice: StateFlow<PurchaseUiNotice?> = _uiNotice.asStateFlow()

    fun dismissUiNotice() {
        _uiNotice.value = null
    }

    fun emitCancelled() {
        _uiNotice.value = PurchaseUiNotice.Cancelled
    }

    fun emitFailure(errorCode: BillingErrorCode, detail: String = "") {
        _uiNotice.value = PurchaseUiNotice.Failed(errorCode, detail)
    }

    suspend fun processPurchase(
        record: BillingPurchaseRecord,
        fallbackAction: BillingActionKind? = null,
        metadataJson: String = ""
    ) = mutex.withLock {
        if (record.isDemo && !AppConfig.isRealMoneyMonetizationEnabled()) {
            _uiNotice.value = PurchaseUiNotice.Failed(BillingErrorCode.DEMO_DISABLED_IN_RELEASE)
            return@withLock
        }
        if (record.purchaseToken.isBlank() || record.quantity < 1) {
            _uiNotice.value = PurchaseUiNotice.Failed(BillingErrorCode.INVALID_PRODUCT)
            return@withLock
        }
        if (!AppConfig.isValidProductId(record.productId)) {
            _uiNotice.value = PurchaseUiNotice.Failed(BillingErrorCode.INVALID_PRODUCT, record.productId)
            return@withLock
        }

        val now = nowMillis()
        val tokenHash = PurchaseLedgerEntity.hashToken(record.purchaseToken)
        val safeOrderId = record.orderId.ifBlank { "ord_${tokenHash.take(16)}" }
        val actionKind = actionKindForProduct(record.productId, fallbackAction)

        if (record.state == PlatformPurchaseState.PENDING) {
            val existing = ledgerStore.getByTokenHash(tokenHash)
            if (existing == null) {
                ledgerStore.insertIgnore(
                    PurchaseLedgerEntity(
                        purchaseTokenHash = tokenHash,
                        orderId = safeOrderId,
                        productId = record.productId,
                        quantity = record.quantity,
                        actionKind = actionKind.name,
                        state = PurchaseLedgerState.PENDING,
                        metadataJson = metadataJson,
                        rawToken = if (record.isDemo) "" else record.purchaseToken,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
            _uiNotice.value = PurchaseUiNotice.Pending(record.productId)
            return@withLock
        }

        if (record.state != PlatformPurchaseState.PURCHASED) {
            return@withLock
        }

        val existingByOrder = if (record.orderId.isNotBlank()) ledgerStore.getByOrderId(safeOrderId) else null
        if (existingByOrder != null && existingByOrder.purchaseTokenHash != tokenHash &&
            existingByOrder.state in setOf(
                PurchaseLedgerState.REWARD_GRANTED,
                PurchaseLedgerState.CONSUMPTION_PENDING,
                PurchaseLedgerState.COMPLETED
            )
        ) {
            if (!record.isDemo) {
                gateway.consumePurchase(record.purchaseToken)
            }
            return@withLock
        }

        var ledgerEntry = ledgerStore.getByTokenHash(tokenHash)
        if (ledgerEntry == null) {
            ledgerEntry = PurchaseLedgerEntity(
                purchaseTokenHash = tokenHash,
                orderId = safeOrderId,
                productId = record.productId,
                quantity = record.quantity,
                actionKind = actionKind.name,
                state = PurchaseLedgerState.PURCHASED,
                metadataJson = metadataJson,
                rawToken = if (record.isDemo) "" else record.purchaseToken,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            ledgerStore.insertIgnore(ledgerEntry)
            ledgerEntry = ledgerStore.getByTokenHash(tokenHash) ?: ledgerEntry
        }

        if (ledgerEntry.state == PurchaseLedgerState.COMPLETED) {
            return@withLock
        }

        var newlyGranted = false
        if (ledgerEntry.state == PurchaseLedgerState.PENDING ||
            ledgerEntry.state == PurchaseLedgerState.PURCHASED ||
            ledgerEntry.state == PurchaseLedgerState.FAILED
        ) {
            val effectiveMeta = metadataJson.ifBlank { ledgerEntry.metadataJson }
            val result = rewardGranter.grantPurchaseReward(
                orderId = ledgerEntry.orderId,
                productId = ledgerEntry.productId,
                quantity = ledgerEntry.quantity,
                actionKind = actionKind,
                metadataJson = effectiveMeta
            )
            when (result) {
                RewardDeliveryResult.Granted -> {
                    ledgerStore.updateState(tokenHash, PurchaseLedgerState.REWARD_GRANTED, nowMillis())
                    newlyGranted = true
                }
                RewardDeliveryResult.AlreadyGranted -> {
                    ledgerStore.updateState(tokenHash, PurchaseLedgerState.REWARD_GRANTED, nowMillis())
                }
                is RewardDeliveryResult.MissingTarget -> {
                    ledgerStore.updateState(tokenHash, PurchaseLedgerState.FAILED, nowMillis())
                    _uiNotice.value = PurchaseUiNotice.Failed(BillingErrorCode.TARGET_MISSING, result.targetId)
                    return@withLock
                }
                is RewardDeliveryResult.NeedsUserResolution -> {
                    ledgerStore.updateState(tokenHash, PurchaseLedgerState.FAILED, nowMillis())
                    _uiNotice.value = PurchaseUiNotice.Failed(BillingErrorCode.PLAY_ERROR, result.reason)
                    return@withLock
                }
                is RewardDeliveryResult.RetryableFailure -> {
                    _uiNotice.value = PurchaseUiNotice.Failed(BillingErrorCode.PLAY_ERROR, result.reason)
                    return@withLock
                }
            }
        }

        ledgerStore.updateState(tokenHash, PurchaseLedgerState.CONSUMPTION_PENDING, nowMillis())
        val consumed = if (record.isDemo) true else gateway.consumePurchase(record.purchaseToken)
        if (consumed) {
            ledgerStore.updateState(tokenHash, PurchaseLedgerState.COMPLETED, nowMillis())
        }

        if (newlyGranted) {
            _uiNotice.value = PurchaseUiNotice.Granted(
                orderId = ledgerEntry.orderId,
                actionKind = actionKind,
                quantity = ledgerEntry.quantity,
                isDemo = record.isDemo
            )
        }
    }

    suspend fun recoverUnfinishedPurchases() = mutex.withLock {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) return@withLock
        val unfinished = ledgerStore.getUnfinished()
        for (entry in unfinished) {
            if ((entry.state == PurchaseLedgerState.CONSUMPTION_PENDING || entry.state == PurchaseLedgerState.REWARD_GRANTED) &&
                entry.rawToken.isNotBlank()
            ) {
                val consumed = gateway.consumePurchase(entry.rawToken)
                if (consumed) {
                    ledgerStore.updateState(entry.purchaseTokenHash, PurchaseLedgerState.COMPLETED, nowMillis())
                }
            }
        }
    }

    suspend fun syncAndRecoverActivePurchases() {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) return
        val active = gateway.queryActivePurchases()
        for (record in active) {
            processPurchase(record)
        }
        recoverUnfinishedPurchases()
    }

    companion object {
        fun actionKindForProduct(productId: String, fallback: BillingActionKind? = null): BillingActionKind =
            when (productId) {
                AppConfig.CURRENCY_PACK_10_PRODUCT_ID -> BillingActionKind.CURRENCY_PACK_10
                AppConfig.STREAK_RESTORE_PRODUCT_ID -> BillingActionKind.STREAK_RESTORE
                AppConfig.SUPPORT_DEV_5EUR_PRODUCT_ID -> BillingActionKind.SUPPORT_DEV_5EUR
                AppConfig.PINT_PRODUCT_ID -> BillingActionKind.PINT
                AppConfig.FLOWER_PRODUCT_ID -> BillingActionKind.FLOWER
                else -> fallback ?: BillingActionKind.FLOWER
            }
    }
}
