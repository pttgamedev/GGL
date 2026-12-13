package com.ggl.girlguylove

import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.PurchaseLedgerEntity
import com.ggl.girlguylove.data.local.PurchaseLedgerState
import com.ggl.girlguylove.data.local.PurchaseLedgerStore
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.BillingErrorCode
import com.ggl.girlguylove.domain.BillingGateway
import com.ggl.girlguylove.domain.BillingPurchaseRecord
import com.ggl.girlguylove.domain.PlatformPurchaseState
import com.ggl.girlguylove.domain.PurchaseProcessor
import com.ggl.girlguylove.domain.PurchaseUiNotice
import com.ggl.girlguylove.domain.RewardDeliveryResult
import com.ggl.girlguylove.domain.RewardGranter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryPurchaseLedgerStore : PurchaseLedgerStore {
    private val map = LinkedHashMap<String, PurchaseLedgerEntity>()

    override suspend fun getByTokenHash(tokenHash: String): PurchaseLedgerEntity? = map[tokenHash]

    override suspend fun getByOrderId(orderId: String): PurchaseLedgerEntity? =
        map.values.firstOrNull { it.orderId == orderId }

    override suspend fun getUnfinished(): List<PurchaseLedgerEntity> =
        map.values.filter {
            it.state in setOf(
                PurchaseLedgerState.PENDING,
                PurchaseLedgerState.PURCHASED,
                PurchaseLedgerState.REWARD_GRANTED,
                PurchaseLedgerState.CONSUMPTION_PENDING
            )
        }

    override suspend fun insertIgnore(entry: PurchaseLedgerEntity): Long {
        if (map.containsKey(entry.purchaseTokenHash)) return -1L
        map[entry.purchaseTokenHash] = entry
        return 1L
    }

    override suspend fun updateState(tokenHash: String, state: PurchaseLedgerState, updatedAtMillis: Long) {
        val current = map[tokenHash] ?: return
        map[tokenHash] = current.copy(state = state, updatedAtMillis = updatedAtMillis)
    }

    fun allEntries(): List<PurchaseLedgerEntity> = map.values.toList()
}

private class FakeBillingGateway(
    var consumeSucceeds: Boolean = true,
    var activePurchases: List<BillingPurchaseRecord> = emptyList()
) : BillingGateway {
    override val isConnected: StateFlow<Boolean> = MutableStateFlow(true)
    override val availableProductIds: StateFlow<Set<String>> = MutableStateFlow(AppConfig.ALL_BILLING_PRODUCT_IDS.toSet())
    val consumedTokens = mutableListOf<String>()

    override suspend fun queryActivePurchases(): List<BillingPurchaseRecord> = activePurchases

    override suspend fun consumePurchase(purchaseToken: String): Boolean {
        consumedTokens += purchaseToken
        return consumeSucceeds
    }
}

private class FakeRewardGranter(
    var knownRelationships: MutableSet<String> = mutableSetOf("rel_demo_1"),
    var brokenRelationships: MutableSet<String> = mutableSetOf("rel_demo_1")
) : RewardGranter {
    var totalCoinsGranted = 0
    var streakRestoresGranted = 0
    val callLog = mutableListOf<String>()
    private val grantedOrderIds = mutableSetOf<String>()

    override suspend fun grantPurchaseReward(
        orderId: String,
        productId: String,
        quantity: Int,
        actionKind: BillingActionKind,
        metadataJson: String
    ): RewardDeliveryResult {
        callLog += "$orderId:$actionKind:$quantity:$metadataJson"
        if (orderId in grantedOrderIds) return RewardDeliveryResult.AlreadyGranted

        return when (actionKind) {
            BillingActionKind.CURRENCY_PACK_10,
            BillingActionKind.FLOWER,
            BillingActionKind.PINT -> {
                grantedOrderIds += orderId
                totalCoinsGranted += quantity * 10
                RewardDeliveryResult.Granted
            }
            BillingActionKind.SUPPORT_DEV_5EUR -> {
                grantedOrderIds += orderId
                totalCoinsGranted += quantity * 50
                RewardDeliveryResult.Granted
            }
            BillingActionKind.STREAK_RESTORE -> {
                val targetId = metadataJson.trim()
                if (targetId.isBlank() || targetId !in knownRelationships) {
                    return RewardDeliveryResult.MissingTarget(targetId)
                }
                if (targetId !in brokenRelationships) {
                    return RewardDeliveryResult.NeedsUserResolution("already_active")
                }
                grantedOrderIds += orderId
                brokenRelationships.remove(targetId)
                streakRestoresGranted += 1
                RewardDeliveryResult.Granted
            }
        }
    }
}

class PurchaseProcessorTest {

    @Test
    fun `pending purchase stores ledger entry and grants zero rewards until approved`() = runTest {
        val ledger = InMemoryPurchaseLedgerStore()
        val gateway = FakeBillingGateway(consumeSucceeds = true)
        val granter = FakeRewardGranter()
        val processor = PurchaseProcessor(ledger, gateway, granter) { 1000L }

        val pending = BillingPurchaseRecord(
            purchaseToken = "tok_pending_123",
            orderId = "GPA.PEND.1",
            productId = AppConfig.CURRENCY_PACK_10_PRODUCT_ID,
            quantity = 2,
            state = PlatformPurchaseState.PENDING
        )
        processor.processPurchase(pending)

        assertEquals(0, granter.totalCoinsGranted)
        assertTrue(gateway.consumedTokens.isEmpty())
        assertTrue(processor.uiNotice.value is PurchaseUiNotice.Pending)
        val stored = ledger.getByOrderId("GPA.PEND.1")!!
        assertEquals(PurchaseLedgerState.PENDING, stored.state)

        processor.processPurchase(pending.copy(state = PlatformPurchaseState.PURCHASED))
        assertEquals(20, granter.totalCoinsGranted)
        assertEquals(listOf("tok_pending_123"), gateway.consumedTokens)
        assertEquals(PurchaseLedgerState.COMPLETED, ledger.getByOrderId("GPA.PEND.1")!!.state)
    }

    @Test
    fun `multi-quantity currency packs scale rewards strictly by confirmed quantity`() = runTest {
        val ledger = InMemoryPurchaseLedgerStore()
        val gateway = FakeBillingGateway(consumeSucceeds = true)
        val granter = FakeRewardGranter()
        val processor = PurchaseProcessor(ledger, gateway, granter) { 1500L }

        processor.processPurchase(
            BillingPurchaseRecord(
                purchaseToken = "tok_pack_1",
                orderId = "GPA.Q1",
                productId = AppConfig.CURRENCY_PACK_10_PRODUCT_ID,
                quantity = 1,
                state = PlatformPurchaseState.PURCHASED
            )
        )
        processor.processPurchase(
            BillingPurchaseRecord(
                purchaseToken = "tok_pack_5",
                orderId = "GPA.Q5",
                productId = AppConfig.CURRENCY_PACK_10_PRODUCT_ID,
                quantity = 5,
                state = PlatformPurchaseState.PURCHASED
            )
        )

        assertEquals(60, granter.totalCoinsGranted)
    }

    @Test
    fun `duplicate purchase delivery never grants duplicate coins`() = runTest {
        val ledger = InMemoryPurchaseLedgerStore()
        val gateway = FakeBillingGateway(consumeSucceeds = true)
        val granter = FakeRewardGranter()
        val processor = PurchaseProcessor(ledger, gateway, granter) { 2000L }

        val record = BillingPurchaseRecord(
            purchaseToken = "tok_support_5eur",
            orderId = "GPA.SUP.1",
            productId = AppConfig.SUPPORT_DEV_5EUR_PRODUCT_ID,
            quantity = 1,
            state = PlatformPurchaseState.PURCHASED
        )

        processor.processPurchase(record)
        processor.processPurchase(record)
        processor.syncAndRecoverActivePurchases()

        assertEquals(50, granter.totalCoinsGranted)
        assertEquals(1, granter.callLog.size)
        assertEquals(1, gateway.consumedTokens.size)
    }

    @Test
    fun `missing relationship target prevents false reward grant or consumption on streak restore`() = runTest {
        val ledger = InMemoryPurchaseLedgerStore()
        val gateway = FakeBillingGateway(consumeSucceeds = true)
        val granter = FakeRewardGranter()
        val processor = PurchaseProcessor(ledger, gateway, granter) { 2500L }

        processor.processPurchase(
            record = BillingPurchaseRecord(
                purchaseToken = "tok_missing_rel",
                orderId = "GPA.MISS.1",
                productId = AppConfig.STREAK_RESTORE_PRODUCT_ID,
                quantity = 1,
                state = PlatformPurchaseState.PURCHASED
            ),
            metadataJson = "rel_deleted"
        )

        assertEquals(0, granter.streakRestoresGranted)
        assertTrue(gateway.consumedTokens.isEmpty())
        assertEquals(PurchaseLedgerState.FAILED, ledger.getByOrderId("GPA.MISS.1")!!.state)
        val notice = processor.uiNotice.value as PurchaseUiNotice.Failed
        assertEquals(BillingErrorCode.TARGET_MISSING, notice.errorCode)
    }

    @Test
    fun `interrupted consumption retries without granting duplicate reward`() = runTest {
        val ledger = InMemoryPurchaseLedgerStore()
        val gateway = FakeBillingGateway(consumeSucceeds = false)
        val granter = FakeRewardGranter()
        val processor = PurchaseProcessor(ledger, gateway, granter) { 3000L }

        val record = BillingPurchaseRecord(
            purchaseToken = "tok_retry_consume",
            orderId = "GPA.RET.1",
            productId = AppConfig.STREAK_RESTORE_PRODUCT_ID,
            quantity = 1,
            state = PlatformPurchaseState.PURCHASED
        )

        processor.processPurchase(record, metadataJson = "rel_demo_1")

        assertEquals(1, granter.streakRestoresGranted)
        assertEquals(PurchaseLedgerState.CONSUMPTION_PENDING, ledger.getByOrderId("GPA.RET.1")!!.state)

        gateway.consumeSucceeds = true
        gateway.activePurchases = listOf(record)
        val processorAfterRestart = PurchaseProcessor(ledger, gateway, granter) { 4000L }
        processorAfterRestart.syncAndRecoverActivePurchases()

        assertEquals(1, granter.streakRestoresGranted)
        if (BuildConfig.REAL_MONEY_PURCHASES_ENABLED) {
            assertEquals(PurchaseLedgerState.COMPLETED, ledger.getByOrderId("GPA.RET.1")!!.state)
            assertEquals(2, gateway.consumedTokens.size)
        } else {
            // In free flavor, recovery stays intentionally disabled
            assertEquals(1, gateway.consumedTokens.size)
        }
    }

    @Test
    fun `invalid product ID is rejected without touching ledger or granting rewards`() = runTest {
        val ledger = InMemoryPurchaseLedgerStore()
        val gateway = FakeBillingGateway()
        val granter = FakeRewardGranter()
        val processor = PurchaseProcessor(ledger, gateway, granter)

        processor.processPurchase(
            BillingPurchaseRecord(
                purchaseToken = "tok_bad",
                orderId = "GPA.BAD.1",
                productId = "unknown_hack_sku",
                quantity = 99,
                state = PlatformPurchaseState.PURCHASED
            )
        )

        assertEquals(0, granter.totalCoinsGranted)
        assertTrue(ledger.allEntries().isEmpty())
        val notice = processor.uiNotice.value as PurchaseUiNotice.Failed
        assertEquals(BillingErrorCode.INVALID_PRODUCT, notice.errorCode)
    }
}
