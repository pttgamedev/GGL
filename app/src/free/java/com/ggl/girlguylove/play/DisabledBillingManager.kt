package com.ggl.girlguylove.play

import android.app.Activity
import com.ggl.girlguylove.domain.AppBillingController
import com.ggl.girlguylove.domain.BillingConnectionState
import com.ggl.girlguylove.domain.BillingPurchaseRecord
import com.ggl.girlguylove.domain.PurchaseProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Inert Billing controller compiled exclusively into the `free` distribution flavor.
 *
 * Ensures zero BillingClient initialization, zero Play Billing network calls,
 * zero purchase recovery, zero demo rewards, and safe no-op failure if ever called.
 */
class DisabledBillingManager : AppBillingController {
    override val isConnected: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
    override val availableProductIds: StateFlow<Set<String>> = MutableStateFlow(emptySet<String>()).asStateFlow()
    override val connectionState: StateFlow<BillingConnectionState> =
        MutableStateFlow(BillingConnectionState.DISCONNECTED).asStateFlow()
    override val formattedPrices: StateFlow<Map<String, String>> =
        MutableStateFlow(emptyMap<String, String>()).asStateFlow()

    override fun attachProcessor(processor: PurchaseProcessor) {
        // Intentionally no-op in free release.
    }

    override fun startConnection() {
        // Intentionally no-op in free release.
    }

    override fun endConnection() {
        // Intentionally no-op in free release.
    }

    override fun launchCurrencyPackPurchase(activity: Activity?, packs: Int) {
        // Real-money purchases are disabled in free release; fail safely with no reward/error.
    }

    override fun launchStreakRestorePurchase(activity: Activity?, relId: String) {
        // Real-money purchases are disabled in free release; fail safely with no reward/error.
    }

    override fun launchSupportDevPurchase(activity: Activity?) {
        // Real-money purchases are disabled in free release; fail safely with no reward/error.
    }

    override suspend fun queryActivePurchases(): List<BillingPurchaseRecord> = emptyList()

    override suspend fun consumePurchase(purchaseToken: String): Boolean = false
}
