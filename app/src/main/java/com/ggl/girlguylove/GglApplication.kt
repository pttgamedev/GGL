package com.ggl.girlguylove

import android.app.Application
import android.content.Context
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.config.LocaleHelper
import com.ggl.girlguylove.data.local.GglDatabase
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.data.local.RoomPurchaseLedgerStore
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.PurchaseProcessor
import com.ggl.girlguylove.domain.RewardGranter
import com.ggl.girlguylove.location.LocationHelper
import com.ggl.girlguylove.play.PlayBillingManager
import com.ggl.girlguylove.play.PlayGamesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre

class GglApplication : Application(), RewardGranter {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: GglDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var playGamesManager: PlayGamesManager
        private set
    lateinit var playBillingManager: PlayBillingManager
        private set
    lateinit var purchaseProcessor: PurchaseProcessor
        private set
    lateinit var locationHelper: LocationHelper
        private set
    lateinit var soundManager: GglSoundManager
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        database = GglDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        playGamesManager = PlayGamesManager(this, preferencesRepository)
        playGamesManager.initializeIfConfigured()
        playBillingManager = PlayBillingManager(this)
        purchaseProcessor = PurchaseProcessor(
            ledgerStore = RoomPurchaseLedgerStore(database.purchaseLedgerDao()),
            gateway = playBillingManager,
            rewardGranter = this
        )
        playBillingManager.attachProcessor(purchaseProcessor)
        playBillingManager.startConnection()
        appScope.launch {
            purchaseProcessor.recoverUnfinishedPurchases()
        }
        locationHelper = LocationHelper(this)
        soundManager = GglSoundManager(this)
    }

    override suspend fun grantPurchaseReward(
        orderId: String,
        productId: String,
        quantity: Int,
        actionKind: BillingActionKind,
        metadataJson: String
    ) {
        val now = System.currentTimeMillis()
        val today = GameRules.todayKey()
        when (actionKind) {
            BillingActionKind.CURRENCY_PACK_10 -> {
                val addedCoins = GameRules.safeMultiply(quantity.coerceAtLeast(1), GameRules.CURRENCY_PACK_SIZE)
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedFlowerIds) return@updateProgress p
                    p.copy(
                        currencyBalance = GameRules.safeAdd(p.currencyBalance, addedCoins),
                        totalCurrencyEarned = GameRules.safeAdd(p.totalCurrencyEarned, addedCoins),
                        redeemedFlowerIds = p.redeemedFlowerIds + orderId
                    )
                }
            }
            BillingActionKind.SUPPORT_DEV_5EUR -> {
                val bonusCoins = GameRules.safeMultiply(quantity.coerceAtLeast(1), 50)
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedFlowerIds) return@updateProgress p
                    p.copy(
                        currencyBalance = GameRules.safeAdd(p.currencyBalance, bonusCoins),
                        totalCurrencyEarned = GameRules.safeAdd(p.totalCurrencyEarned, bonusCoins),
                        redeemedFlowerIds = p.redeemedFlowerIds + orderId
                    )
                }
            }
            BillingActionKind.STREAK_RESTORE -> {
                val relId = metadataJson.trim()
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedFlowerIds) return@updateProgress p
                    val target = p.relationships.firstOrNull { it.id == relId }
                        ?: p.activeRelationship()
                        ?: return@updateProgress p
                    p.copy(
                        totalStreaksRestored = GameRules.safeAdd(p.totalStreaksRestored, 1),
                        redeemedFlowerIds = p.redeemedFlowerIds + orderId
                    ).withUpdatedRelationship(GameRules.restoreBrokenStreak(target, now, today))
                }
            }
            BillingActionKind.FLOWER, BillingActionKind.PINT -> {
                // Direct gift purchases are deprecated in favor of coin-first + currency packs,
                // but still grant +10 coins per unit safely if recovered from legacy Play store purchases.
                val addedCoins = GameRules.safeMultiply(quantity.coerceAtLeast(1), GameRules.CURRENCY_PACK_SIZE)
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedFlowerIds) return@updateProgress p
                    p.copy(
                        currencyBalance = GameRules.safeAdd(p.currencyBalance, addedCoins),
                        totalCurrencyEarned = GameRules.safeAdd(p.totalCurrencyEarned, addedCoins),
                        redeemedFlowerIds = p.redeemedFlowerIds + orderId
                    )
                }
            }
        }
    }

    override fun onTerminate() {
        soundManager.release()
        playBillingManager.endConnection()
        super.onTerminate()
    }
}
