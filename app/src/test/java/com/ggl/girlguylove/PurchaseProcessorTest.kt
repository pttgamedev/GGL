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

private class FakeRewardGranter : RewardGranter {
    var totalCoinsGranted = 0
    var streakRestoresGranted = 0
    val callLog = mutableListOf<String>()
    var onBeforeGrantComplete: ((PurchaseLedgerStore) -> Unit)? = null

    override suspend fun grantPurchaseReward(
        orderId: String,
        productId: String,
        quantity: Int,
        actionKind: BillingActionKind,
        metadataJson: String
    ) {
        callLog += "$orderId:$actionKind:$quantity"
        when (actionKind) {
            BillingActionKind.CURRENCY_PACK_10 -> totalCoinsGranted += quantity * 10
            BillingActionKind.SUPPORT_DEV_5EUR -> totalCoinsGranted += quantity * 50
            BillingActionKind.STREAK_RESTORE -> streakRestoresGranted += 1
            BillingActionKind.FLOWER, BillingActionKind.PINT -> totalCoinsGranted += quantity * 10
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

        // Later Play approves the exact same token -> reward granted once and consumed
        processor.processPurchase(pending.copy(state = PlatformPurchaseState.PURCHASED))
        assertEquals(20, granter.totalCoinsGranted)
        assertEquals(listOf("tok_pending_123"), gateway.consumedTokens)
        assertEquals(PurchaseLedgerState.COMPLETED, ledger.getByOrderId("GPA.PEND.1")!!.state)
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

        // Reward already persisted durably even though consume failed; ledger waits in CONSUMPTION_PENDING
        assertEquals(1, granter.streakRestoresGranted)
        assertEquals(
            PurchaseLedgerState.CONSUMPTION_PENDING,
            ledger.getByOrderId("GPA.RET.1")!!.state
        )

        // Simulate app restart & Play reconnect with consume now succeeding
        gateway.consumeSucceeds = true
        gateway.activePurchases = listOf(record)
        val processorAfterRestart = PurchaseProcessor(ledger, gateway, granter) { 4000L }
        processorAfterRestart.syncAndRecoverActivePurchases()

        assertEquals(1, granter.streakRestoresGranted)
        assertEquals(PurchaseLedgerState.COMPLETED, ledger.getByOrderId("GPA.RET.1")!!.state)
        assertEquals(2, gateway.consumedTokens.size)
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
