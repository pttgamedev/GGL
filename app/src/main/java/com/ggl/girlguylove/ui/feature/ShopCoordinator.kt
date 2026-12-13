package com.ggl.girlguylove.ui.feature

import android.app.Activity
import android.app.Application
import com.ggl.girlguylove.R
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.FlowerDao
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.AppBillingController
import com.ggl.girlguylove.domain.BillingActionKind
import com.ggl.girlguylove.domain.BillingErrorCode
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.PurchaseProcessor
import com.ggl.girlguylove.domain.PurchaseUiNotice
import com.ggl.girlguylove.play.PlayGamesManager
import com.ggl.girlguylove.ui.BouquetRevealModal
import com.ggl.girlguylove.ui.InsufficientCoinsModal
import com.ggl.girlguylove.ui.JewelryRevealModal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Coordinates coin-first gift/jewelry purchases, billing pack launches, and durable PurchaseProcessor notices.
 */
class ShopCoordinator(
    private val app: Application,
    private val flowerDao: FlowerDao,
    private val prefsRepo: PreferencesRepository,
    private val billing: AppBillingController,
    private val purchaseProcessor: PurchaseProcessor,
    private val playGames: PlayGamesManager,
    private val soundManager: GglSoundManager,
    private val bouquetRevealModal: MutableStateFlow<BouquetRevealModal?>,
    private val jewelryRevealModal: MutableStateFlow<JewelryRevealModal?>,
    private val insufficientCoinsModal: MutableStateFlow<InsufficientCoinsModal?>,
    private val prefillFlowerQty: MutableStateFlow<Int?>,
    private val activityProvider: () -> Activity?,
    private val shareText: (String) -> Unit,
    private val emitToast: suspend (String) -> Unit,
    private val onEvaluateAchievements: suspend (Set<String>, PlayerProgress) -> Unit
) {
    private val shopMutex = Mutex()

    suspend fun buyJewelry(tier: JewelryTier, note: String) = shopMutex.withLock {
        val current = prefsRepo.getSnapshot()
        val rel = current.activeRelationship() ?: run {
            emitToast(app.getString(R.string.msg_need_relationship))
            return@withLock
        }
        if (tier in rel.ownedJewelry ||
            maxOf(rel.currentStreakDays, rel.bestStreakDays) < tier.streakDaysRequired
        ) {
            return@withLock
        }
        if (current.currencyBalance < tier.currencyCost) {
            insufficientCoinsModal.value = InsufficientCoinsModal(
                requiredCoins = tier.currencyCost,
                currentCoins = current.currencyBalance,
                itemLabel = app.getString(tier.titleRes)
            )
            return@withLock
        }
        val cleanNote = note.trim()
        val orderId = "jew_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val today = GameRules.todayKey()

        var purchased = false
        val updated = prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == rel.id } ?: return@updateProgress p
            if (tier in target.ownedJewelry || p.currencyBalance < tier.currencyCost) {
                return@updateProgress p
            }
            purchased = true
            val nextRel = GameRules.recordRelationshipActivity(target, now, today).copy(
                ownedJewelry = target.ownedJewelry + tier
            )
            var nextState = p.copy(
                currencyBalance = (p.currencyBalance - tier.currencyCost).coerceAtLeast(0),
                spentCoins = GameRules.safeAdd(p.spentCoins, tier.currencyCost),
                redeemedFlowerIds = p.redeemedFlowerIds + orderId
            ).withUpdatedRelationship(nextRel)
            if (GameRules.hasLoyaltyBonus(nextState)) {
                nextState = nextState.copy(
                    maxLoyalStreakDays = maxOf(nextState.maxLoyalStreakDays, nextRel.currentStreakDays)
                )
            }
            nextState
        }

        if (!purchased) return@withLock

        val payload = DeepLinkPayload.JewelryGift(
            orderId = orderId,
            relId = rel.id,
            from = current.displayName,
            tier = tier.name,
            note = cleanNote
        )
        val url = DeepLinkCodec.encodeToUrl(payload)
        val tierTitle = app.getString(tier.titleRes)
        val shareMsg = app.getString(R.string.sms_jewelry_gift_body, current.displayName, tierTitle, url)

        soundManager.playBouquetReveal()
        jewelryRevealModal.value = JewelryRevealModal(
            tier = tier,
            partnerName = rel.partnerName,
            note = cleanNote,
            giftShareText = shareMsg
        )
        onEvaluateAchievements(current.unlockedAchievementIds, updated)
    }

    suspend fun buyDigitalGiftWithCoins(
        quantity: Int,
        note: String,
        giftKind: GiftKind,
        isSelfGift: Boolean
    ) = shopMutex.withLock {
        val safeQty = quantity.coerceIn(1, GameRules.MAX_FLOWER_QUANTITY_PER_ORDER)
        val current = prefsRepo.getSnapshot()
        val activeRel = current.activeRelationship()
        val unlocked = GameRules.isFlowersUnlocked(
            current.role,
            current.totalCompletedMissions,
            current.girlGivenConfirmedMissions,
            activeRel
        )
        if (!unlocked || !GameRules.canBuyFlowersToday(current.flowerPurchasesToday)) return@withLock
        val cost = GameRules.currencyCostForGifts(safeQty)
        if (!GameRules.canBuyWithCoins(current.currencyBalance, safeQty)) {
            val itemName = app.getString(
                if (giftKind == GiftKind.PINT) R.string.subtab_pints else R.string.subtab_gifts
            )
            insufficientCoinsModal.value = InsufficientCoinsModal(
                requiredCoins = cost,
                currentCoins = current.currencyBalance,
                itemLabel = "$safeQty × $itemName"
            )
            return@withLock
        }

        val orderId = "coin_${UUID.randomUUID().toString().take(8)}"
        grantCoinGiftPurchase(
            orderId = orderId,
            quantity = safeQty,
            note = note.trim(),
            giftKind = giftKind,
            isSelfGift = isSelfGift,
            currencySpent = cost
        )
    }

    private suspend fun grantCoinGiftPurchase(
        orderId: String,
        quantity: Int,
        note: String,
        giftKind: GiftKind,
        isSelfGift: Boolean,
        currencySpent: Int
    ) {
        val current = prefsRepo.getSnapshot()
        if (orderId in current.redeemedFlowerIds) return
        val kindToken = if (giftKind == GiftKind.PINT) "pint" else "flower"
        val activeRel = current.activeRelationship()
        val now = System.currentTimeMillis()
        val today = GameRules.todayKey()

        val giftSms = if (isSelfGift) {
            null
        } else {
            val giftPayload = DeepLinkPayload.FlowerGift(
                orderId = orderId,
                from = current.displayName,
                qty = quantity,
                note = note,
                kind = kindToken,
                relId = activeRel?.id
            )
            val url = DeepLinkCodec.encodeToUrl(giftPayload)
            val templateRes = if (giftKind == GiftKind.PINT) {
                R.string.sms_pint_gift_body
            } else {
                R.string.sms_flower_gift_body
            }
            app.getString(templateRes, quantity, url)
        }

        flowerDao.insertIgnore(
            FlowerRecordEntity(
                orderId = orderId,
                quantity = quantity,
                counterpartyName = activeRel?.partnerName ?: if (isSelfGift) current.displayName else "Partner",
                note = note,
                direction = if (isSelfGift) FlowerDirection.SELF else FlowerDirection.SENT,
                giftKind = giftKind,
                shareUrl = giftSms,
                createdAtMillis = now
            )
        )

        var applied = false
        val updated = prefsRepo.updateProgress { p ->
            if (orderId in p.redeemedFlowerIds || p.currencyBalance < currencySpent) {
                return@updateProgress p
            }
            applied = true
            var next = p.copy(
                totalHearts = GameRules.safeAdd(p.totalHearts, quantity),
                currencyBalance = (p.currencyBalance - currencySpent).coerceAtLeast(0),
                spentCoins = GameRules.safeAdd(p.spentCoins, currencySpent),
                flowerPurchasesToday = GameRules.safeAdd(p.flowerPurchasesToday, 1),
                redeemedFlowerIds = p.redeemedFlowerIds + orderId,
                flowersGiftedCount = if (giftKind == GiftKind.FLOWER) GameRules.safeAdd(p.flowersGiftedCount, 1) else p.flowersGiftedCount,
                maxFlowersInSingleOrder = if (giftKind == GiftKind.FLOWER) {
                    maxOf(p.maxFlowersInSingleOrder, quantity)
                } else {
                    p.maxFlowersInSingleOrder
                },
                pintsGiftedCount = if (giftKind == GiftKind.PINT) GameRules.safeAdd(p.pintsGiftedCount, 1) else p.pintsGiftedCount
            ).incrementRoleScore(p.role, quantity)

            if (!isSelfGift && activeRel != null) {
                val target = next.relationships.firstOrNull { it.id == activeRel.id } ?: activeRel
                val updatedRel = GameRules.recordRelationshipActivity(target, now, today).copy(
                    hearts = GameRules.safeAdd(target.hearts, quantity),
                    flowersExchanged = GameRules.safeAdd(target.flowersExchanged, quantity)
                )
                next = next.withUpdatedRelationship(updatedRel)
                if (GameRules.hasLoyaltyBonus(next)) {
                    next = next.copy(maxLoyalStreakDays = maxOf(next.maxLoyalStreakDays, updatedRel.currentStreakDays))
                }
            }
            next
        }

        if (!applied) return

        prefillFlowerQty.value = null
        if (giftKind == GiftKind.PINT) {
            soundManager.playPintClink()
        } else {
            soundManager.playBouquetReveal()
        }

        bouquetRevealModal.value = BouquetRevealModal(
            quantity = quantity,
            note = note,
            giftKind = giftKind,
            isSelfGift = isSelfGift,
            giftSmsText = giftSms
        )

        playGames.submitRoleScore(activityProvider(), updated.role, updated.scoreFor(updated.role))
        onEvaluateAchievements(current.unlockedAchievementIds, updated)
    }

    fun requestDigitalGiftBySms(quantity: Int, note: String, giftKind: GiftKind) {
        viewModelScopeLaunchSafe(quantity, note, giftKind)
    }

    private fun viewModelScopeLaunchSafe(quantity: Int, note: String, giftKind: GiftKind) {
        // Note: called synchronously from ViewModel scope wrapper below
    }

    suspend fun requestDigitalGift(quantity: Int, note: String, giftKind: GiftKind) {
        val current = prefsRepo.getSnapshot()
        val safeQty = quantity.coerceIn(1, GameRules.MAX_FLOWER_QUANTITY_PER_ORDER)
        val kindToken = if (giftKind == GiftKind.PINT) "pint" else "flower"
        val activeRel = current.activeRelationship()
        val payload = DeepLinkPayload.FlowerRequest(
            id = UUID.randomUUID().toString().take(8),
            from = current.displayName,
            qty = safeQty,
            note = note.trim(),
            kind = kindToken,
            relId = activeRel?.id
        )
        val url = DeepLinkCodec.encodeToUrl(payload)
        val templateRes = when {
            !AppConfig.isRealMoneyMonetizationEnabled() && giftKind == GiftKind.PINT -> R.string.sms_pint_req_body_free
            !AppConfig.isRealMoneyMonetizationEnabled() -> R.string.sms_flower_req_body_free
            giftKind == GiftKind.PINT -> R.string.sms_pint_req_body
            else -> R.string.sms_flower_req_body
        }
        val shareBody = app.getString(templateRes, current.displayName, safeQty, url)
        shareText(shareBody)
    }

    fun launchCurrencyPack10(packs: Int = 1) {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) return
        insufficientCoinsModal.value = null
        billing.launchCurrencyPackPurchase(activityProvider(), packs)
    }

    fun launchStreakRestorePurchase(relId: String) {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) return
        billing.launchStreakRestorePurchase(activityProvider(), relId)
    }

    fun launchSupportDev5Eur() {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) return
        soundManager.playTap()
        billing.launchSupportDevPurchase(activityProvider())
    }

    suspend fun handlePurchaseUiNotice(notice: PurchaseUiNotice) {
        if (!AppConfig.isRealMoneyMonetizationEnabled()) {
            purchaseProcessor.dismissUiNotice()
            return
        }
        when (notice) {
            is PurchaseUiNotice.Pending -> {
                emitToast(app.getString(R.string.msg_billing_pending))
            }
            is PurchaseUiNotice.Cancelled -> {
                emitToast(app.getString(R.string.msg_billing_cancelled))
            }
            is PurchaseUiNotice.Failed -> {
                val msg = when (notice.errorCode) {
                    BillingErrorCode.UNAVAILABLE -> app.getString(R.string.msg_billing_unavailable)
                    BillingErrorCode.PRODUCT_NOT_FOUND -> app.getString(R.string.msg_billing_product_missing)
                    BillingErrorCode.TARGET_MISSING -> app.getString(R.string.msg_need_relationship)
                    BillingErrorCode.INVALID_PRODUCT,
                    BillingErrorCode.DEMO_DISABLED_IN_RELEASE -> app.getString(R.string.msg_billing_invalid_product)
                    BillingErrorCode.CONSUMPTION_DEFERRED,
                    BillingErrorCode.PLAY_ERROR -> app.getString(R.string.msg_billing_error, notice.detail)
                }
                emitToast(msg)
            }
            is PurchaseUiNotice.Granted -> {
                val current = prefsRepo.getSnapshot()
                when (notice.actionKind) {
                    BillingActionKind.CURRENCY_PACK_10,
                    BillingActionKind.FLOWER,
                    BillingActionKind.PINT -> {
                        soundManager.playTap()
                        val addedCoins = GameRules.safeMultiply(notice.quantity, GameRules.CURRENCY_PACK_SIZE)
                        emitToast(app.getString(R.string.msg_currency_pack_added, addedCoins))
                    }
                    BillingActionKind.STREAK_RESTORE -> {
                        soundManager.playBouquetReveal()
                        emitToast(app.getString(R.string.msg_streak_restored))
                    }
                    BillingActionKind.SUPPORT_DEV_5EUR -> {
                        soundManager.playBouquetReveal()
                        emitToast(app.getString(R.string.msg_support_dev_thanks))
                    }
                }
                onEvaluateAchievements(current.unlockedAchievementIds, current)
            }
        }
        purchaseProcessor.dismissUiNotice()
    }
}
