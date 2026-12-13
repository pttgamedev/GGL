package com.ggl.girlguylove

import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.BillingErrorCode
import com.ggl.girlguylove.domain.BillingGateway
import com.ggl.girlguylove.domain.BillingPurchaseRecord
import com.ggl.girlguylove.domain.PlatformPurchaseState
import com.ggl.girlguylove.domain.PurchaseProcessor
import com.ggl.girlguylove.domain.PurchaseUiNotice
import com.ggl.girlguylove.domain.RewardDeliveryResult
import com.ggl.girlguylove.domain.RewardGranter
import com.ggl.girlguylove.data.local.PurchaseLedgerEntity
import com.ggl.girlguylove.data.local.PurchaseLedgerState
import com.ggl.girlguylove.data.local.PurchaseLedgerStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class StubLedgerStore : PurchaseLedgerStore {
    val entries = LinkedHashMap<String, PurchaseLedgerEntity>()
    override suspend fun getByTokenHash(tokenHash: String) = entries[tokenHash]
    override suspend fun getByOrderId(orderId: String) = entries.values.firstOrNull { it.orderId == orderId }
    override suspend fun getUnfinished() = entries.values.toList()
    override suspend fun insertIgnore(entry: PurchaseLedgerEntity): Long {
        entries[entry.purchaseTokenHash] = entry
        return 1L
    }
    override suspend fun updateState(tokenHash: String, state: PurchaseLedgerState, updatedAtMillis: Long) {
        entries[tokenHash]?.let { entries[tokenHash] = it.copy(state = state, updatedAtMillis = updatedAtMillis) }
    }
}

private class StubGateway(
    var active: List<BillingPurchaseRecord> = emptyList()
) : BillingGateway {
    override val isConnected: StateFlow<Boolean> = MutableStateFlow(false)
    override val availableProductIds: StateFlow<Set<String>> = MutableStateFlow(emptySet())
    var queriesCalled = 0
    var consumesCalled = 0

    override suspend fun queryActivePurchases(): List<BillingPurchaseRecord> {
        queriesCalled++
        return active
    }

    override suspend fun consumePurchase(purchaseToken: String): Boolean {
        consumesCalled++
        return true
    }
}

private class RecordingRewardGranter : RewardGranter {
    var grantAttempts = 0
    override suspend fun grantPurchaseReward(
        orderId: String,
        productId: String,
        quantity: Int,
        actionKind: BillingActionKind,
        metadataJson: String
    ): RewardDeliveryResult {
        grantAttempts++
        return RewardDeliveryResult.Granted
    }
}

class FreeReleaseConfigTest {

    @Test
    fun `default free configuration disables real money purchases and demo rewards`() = runTest {
        if (!BuildConfig.REAL_MONEY_PURCHASES_ENABLED) {
            assertFalse(AppConfig.isRealMoneyMonetizationEnabled())
            assertFalse(AppConfig.isBillingConfigured())
            assertFalse(AppConfig.allowDebugDemoPurchases(isDebugBuild = true, explicitDemoEnabled = true))

            val ledger = StubLedgerStore()
            val gateway = StubGateway(
                active = listOf(
                    BillingPurchaseRecord(
                        purchaseToken = "tok_should_not_recover",
                        orderId = "GPA.FREE.1",
                        productId = AppConfig.CURRENCY_PACK_10_PRODUCT_ID,
                        quantity = 1,
                        state = PlatformPurchaseState.PURCHASED
                    )
                )
            )
            val granter = RecordingRewardGranter()
            val processor = PurchaseProcessor(ledger, gateway, granter)

            // Sync & recovery must be completely inert when real-money purchases are disabled
            processor.syncAndRecoverActivePurchases()
            assertEquals(0, gateway.queriesCalled)
            assertEquals(0, gateway.consumesCalled)
            assertEquals(0, granter.grantAttempts)

            // Demo purchase attempts must fail safely and never grant currency
            processor.processPurchase(
                BillingPurchaseRecord(
                    purchaseToken = "demo_free",
                    orderId = "demo_1",
                    productId = AppConfig.SUPPORT_DEV_5EUR_PRODUCT_ID,
                    quantity = 1,
                    state = PlatformPurchaseState.PURCHASED,
                    isDemo = true
                )
            )
            assertEquals(0, granter.grantAttempts)
            val notice = processor.uiNotice.value as PurchaseUiNotice.Failed
            assertEquals(BillingErrorCode.DEMO_DISABLED_IN_RELEASE, notice.errorCode)
        } else {
            assertTrue(AppConfig.isRealMoneyMonetizationEnabled())
            assertTrue(AppConfig.isBillingConfigured())
        }
    }
}
