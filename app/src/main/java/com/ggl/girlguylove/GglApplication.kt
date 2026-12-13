package com.ggl.girlguylove

import android.app.Application
import android.content.Context
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.config.LocaleHelper
import com.ggl.girlguylove.data.local.GglDatabase
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.data.local.RoomPurchaseLedgerStore
import com.ggl.girlguylove.domain.AppBillingController
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.PurchaseProcessor
import com.ggl.girlguylove.domain.RewardDeliveryResult
import com.ggl.girlguylove.domain.RewardGranter
import com.ggl.girlguylove.location.LocationHelper
import com.ggl.girlguylove.play.BillingControllerFactory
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
    lateinit var billingController: AppBillingController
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

        billingController = BillingControllerFactory.create(this)
        purchaseProcessor = PurchaseProcessor(
            ledgerStore = RoomPurchaseLedgerStore(database.purchaseLedgerDao()),
            gateway = billingController,
            rewardGranter = this
        )
        if (AppConfig.isRealMoneyMonetizationEnabled()) {
            billingController.attachProcessor(purchaseProcessor)
            billingController.startConnection()
            appScope.launch {
                purchaseProcessor.recoverUnfinishedPurchases()
            }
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
    ): RewardDeliveryResult {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) {
            return RewardDeliveryResult.RetryableFailure("monetization_disabled")
        }
        val now = System.currentTimeMillis()
        val today = GameRules.todayKey()
        return when (actionKind) {
            BillingActionKind.CURRENCY_PACK_10,
            BillingActionKind.FLOWER,
            BillingActionKind.PINT -> {
                val addedCoins = GameRules.safeMultiply(quantity.coerceAtLeast(1), GameRules.CURRENCY_PACK_SIZE)
                var result: RewardDeliveryResult = RewardDeliveryResult.AlreadyGranted
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedBillingOrderIds || orderId in p.redeemedFlowerIds) {
                        result = RewardDeliveryResult.AlreadyGranted
                        return@updateProgress p
                    }
                    result = RewardDeliveryResult.Granted
                    p.copy(
                        currencyBalance = GameRules.safeAdd(p.currencyBalance, addedCoins),
                        totalCurrencyEarned = GameRules.safeAdd(p.totalCurrencyEarned, addedCoins),
                        redeemedBillingOrderIds = p.redeemedBillingOrderIds + orderId
                    )
                }
                result
            }
            BillingActionKind.SUPPORT_DEV_5EUR -> {
                val bonusCoins = GameRules.safeMultiply(quantity.coerceAtLeast(1), 50)
                var result: RewardDeliveryResult = RewardDeliveryResult.AlreadyGranted
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedBillingOrderIds || orderId in p.redeemedFlowerIds) {
                        result = RewardDeliveryResult.AlreadyGranted
                        return@updateProgress p
                    }
                    result = RewardDeliveryResult.Granted
                    p.copy(
                        currencyBalance = GameRules.safeAdd(p.currencyBalance, bonusCoins),
                        totalCurrencyEarned = GameRules.safeAdd(p.totalCurrencyEarned, bonusCoins),
                        redeemedBillingOrderIds = p.redeemedBillingOrderIds + orderId
                    )
                }
                result
            }
            BillingActionKind.STREAK_RESTORE -> {
                val relId = metadataJson.trim()
                if (relId.isBlank()) {
                    return RewardDeliveryResult.MissingTarget("")
                }
                var result: RewardDeliveryResult = RewardDeliveryResult.MissingTarget(relId)
                preferencesRepository.updateProgress { p ->
                    if (orderId in p.redeemedBillingOrderIds || orderId in p.redeemedFlowerIds) {
                        result = RewardDeliveryResult.AlreadyGranted
                        return@updateProgress p
                    }
                    val target = p.relationships.firstOrNull { it.id == relId }
                    if (target == null) {
                        result = RewardDeliveryResult.MissingTarget(relId)
                        return@updateProgress p
                    }
                    if (target.brokenStreakDays <= 0) {
                        result = RewardDeliveryResult.NeedsUserResolution("streak_not_broken:$relId")
                        return@updateProgress p
                    }
                    result = RewardDeliveryResult.Granted
                    p.copy(
                        totalStreaksRestored = GameRules.safeAdd(p.totalStreaksRestored, 1),
                        redeemedBillingOrderIds = p.redeemedBillingOrderIds + orderId
                    ).withUpdatedRelationship(GameRules.restoreBrokenStreak(target, now, today))
                }
                result
            }
        }
    }

    override fun onTerminate() {
        soundManager.release()
        billingController.endConnection()
        super.onTerminate()
    }
}
