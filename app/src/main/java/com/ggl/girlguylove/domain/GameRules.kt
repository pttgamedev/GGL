package com.ggl.girlguylove.domain

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class MissionPassedArtwork {
    VICE_BOULEVARD,
    NEON_TROPHY,
    COAST_CELEBRATION
}

enum class MissionPassedSoundVariant {
    LYRIA_FIREWORKS,
    VICE_FANFARE
}

object GameRules {
    const val MISSION_HEART_REWARD = 1
    const val SOLO_CURRENCY_REWARD = 1
    const val CURRENCY_PER_GIFT_UNIT = 10
    const val CURRENCY_PACK_SIZE = 10
    const val STREAK_EXPIRY_MILLIS = 48L * 60L * 60L * 1000L
    const val DELETE_COOLING_OFF_MILLIS = 48L * 60L * 60L * 1000L
    const val STREAK_RESTORE_CURRENCY_COST = 50
    const val LOYALTY_BONUS_MISSION_INTERVAL = 3

    const val MAX_COMPLETED_MISSIONS_PER_DAY = 3
    const val MAX_FLOWER_PURCHASES_PER_DAY = 3
    const val FLOWER_UNLOCK_THRESHOLD = 5
    const val DEFAULT_GPS_RADIUS_METERS = 100
    const val MIN_GPS_RADIUS_METERS = 50
    const val MAX_GPS_RADIUS_METERS = 300
    const val MAX_FLOWER_QUANTITY_PER_ORDER = 50

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun todayKey(zoneId: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.now(zoneId).toString()

    fun isFlowersUnlocked(
        role: UserRole,
        totalCompletedMissions: Int,
        girlGivenConfirmedMissions: Int,
        activeRelationship: Relationship? = null
    ): Boolean = when {
        activeRelationship != null && role == UserRole.FAMILY ->
            (activeRelationship.missionsCompleted + activeRelationship.missionsGivenConfirmed) >= FLOWER_UNLOCK_THRESHOLD
        activeRelationship != null && role == UserRole.GIRL ->
            activeRelationship.missionsGivenConfirmed >= FLOWER_UNLOCK_THRESHOLD
        activeRelationship != null && role != UserRole.SINGLE ->
            activeRelationship.missionsCompleted >= FLOWER_UNLOCK_THRESHOLD
        role == UserRole.GIRL ->
            girlGivenConfirmedMissions >= FLOWER_UNLOCK_THRESHOLD
        else ->
            totalCompletedMissions >= FLOWER_UNLOCK_THRESHOLD
    }

    fun flowerUnlockProgress(
        role: UserRole,
        totalCompletedMissions: Int,
        girlGivenConfirmedMissions: Int,
        activeRelationship: Relationship? = null
    ): Pair<Int, Int> {
        val current = when {
            activeRelationship != null && role == UserRole.FAMILY ->
                activeRelationship.missionsCompleted + activeRelationship.missionsGivenConfirmed
            activeRelationship != null && role == UserRole.GIRL -> activeRelationship.missionsGivenConfirmed
            activeRelationship != null && role != UserRole.SINGLE -> activeRelationship.missionsCompleted
            role == UserRole.GIRL -> girlGivenConfirmedMissions
            else -> totalCompletedMissions
        }
        return current.coerceAtMost(FLOWER_UNLOCK_THRESHOLD) to FLOWER_UNLOCK_THRESHOLD
    }

    fun canCompleteMissionToday(completedToday: Int): Boolean =
        completedToday < MAX_COMPLETED_MISSIONS_PER_DAY

    fun canBuyFlowersToday(purchasesToday: Int): Boolean =
        purchasesToday < MAX_FLOWER_PURCHASES_PER_DAY

    fun currencyCostForGifts(quantity: Int): Int =
        quantity.coerceAtLeast(1) * CURRENCY_PER_GIFT_UNIT

    fun canBuyWithCoins(currencyBalance: Int, quantity: Int): Boolean =
        quantity in 1..MAX_FLOWER_QUANTITY_PER_ORDER && currencyBalance >= currencyCostForGifts(quantity)

    fun safeAdd(base: Int, delta: Int): Int {
        val safeBase = base.coerceAtLeast(0).toLong()
        val safeDelta = delta.coerceAtLeast(0).toLong()
        return (safeBase + safeDelta).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun safeMultiply(a: Int, b: Int): Int {
        val left = a.coerceAtLeast(0).toLong()
        val right = b.coerceAtLeast(0).toLong()
        return (left * right).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Loyalty bonus activates when the player maintains strictly ONE Girl/Guy partner relationship.
     * Family (Parent-Child / Stepdad/Stepmom) and Bromance bonds never break romantic Loyalty Bonus.
     */
    fun hasLoyaltyBonus(progress: PlayerProgress): Boolean =
        progress.relationships.count {
            it.kind == RelationshipKind.PARTNER && (it.mode == UserRole.GIRL || it.mode == UserRole.GUY)
        } == 1

    fun normalizeRelationshipStreak(rel: Relationship, nowMillis: Long): Relationship {
        if (rel.currentStreakDays > 0 && rel.lastActivityAtMillis > 0L &&
            (nowMillis - rel.lastActivityAtMillis) > STREAK_EXPIRY_MILLIS
        ) {
            return rel.copy(
                brokenStreakDays = maxOf(rel.brokenStreakDays, rel.currentStreakDays),
                currentStreakDays = 0
            )
        }
        return rel
    }

    fun recordRelationshipActivity(
        rel: Relationship,
        nowMillis: Long,
        todayKey: String
    ): Relationship {
        val normalized = normalizeRelationshipStreak(rel, nowMillis)
        val nextStreak = when {
            normalized.currentStreakDays <= 0 -> 1
            normalized.lastStreakDayKey.isBlank() || todayKey > normalized.lastStreakDayKey ->
                normalized.currentStreakDays + 1
            else -> normalized.currentStreakDays
        }
        return normalized.copy(
            currentStreakDays = nextStreak,
            bestStreakDays = maxOf(normalized.bestStreakDays, nextStreak),
            lastActivityAtMillis = nowMillis,
            lastStreakDayKey = maxOf(normalized.lastStreakDayKey, todayKey),
            brokenStreakDays = 0
        )
    }

    fun restoreBrokenStreak(
        rel: Relationship,
        nowMillis: Long,
        todayKey: String
    ): Relationship {
        val restoredDays = maxOf(rel.brokenStreakDays, 1)
        return rel.copy(
            currentStreakDays = restoredDays,
            bestStreakDays = maxOf(rel.bestStreakDays, restoredDays),
            brokenStreakDays = 0,
            lastActivityAtMillis = nowMillis,
            lastStreakDayKey = todayKey,
            streakRestoredCount = rel.streakRestoredCount + 1
        )
    }

    fun streakRemainingMillis(rel: Relationship, nowMillis: Long): Long {
        if (rel.currentStreakDays <= 0 || rel.lastActivityAtMillis <= 0L) return 0L
        return ((rel.lastActivityAtMillis + STREAK_EXPIRY_MILLIS) - nowMillis).coerceAtLeast(0L)
    }

    fun deletionCooldownRemainingMillis(rel: Relationship, nowMillis: Long): Long {
        if (rel.deletionRequestedAtMillis <= 0L) return 0L
        return ((rel.deletionRequestedAtMillis + DELETE_COOLING_OFF_MILLIS) - nowMillis).coerceAtLeast(0L)
    }

    fun canFinalizeRelationshipDeletion(rel: Relationship, nowMillis: Long): Boolean =
        rel.deletionRequestedAtMillis > 0L &&
            rel.deletionConfirmedByPartner &&
            deletionCooldownRemainingMillis(rel, nowMillis) == 0L

    fun canBuyJewelry(
        rel: Relationship,
        tier: JewelryTier,
        currencyBalance: Int
    ): Boolean =
        rel.kind == RelationshipKind.PARTNER &&
            tier !in rel.ownedJewelry &&
            maxOf(rel.currentStreakDays, rel.bestStreakDays) >= tier.streakDaysRequired &&
            currencyBalance >= tier.currencyCost

    fun formatDurationShort(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        return when {
            safe < 120 && safe % 60 != 0 -> "${safe}s"
            safe % 60 == 0 -> "${safe / 60} min"
            else -> "%d:%02d".format(safe / 60, safe % 60)
        }
    }

    fun formatCountdownHoursMinutes(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return "%dh %02dm".format(hours, mins)
    }

    fun remainingLockSeconds(
        lock: ActiveSoloLock,
        nowWallMillis: Long,
        nowElapsedRealtimeMillis: Long = -1L
    ): Int {
        val total = lock.totalSeconds.coerceAtLeast(1)
        val monoStart = lock.startedAtElapsedRealtimeMillis
        if (nowElapsedRealtimeMillis >= 0L && monoStart > 0L && nowElapsedRealtimeMillis >= monoStart) {
            val elapsedSec = ((nowElapsedRealtimeMillis - monoStart) / 1000L).toInt().coerceIn(0, total)
            return (total - elapsedSec).coerceAtLeast(0)
        }
        val wallRemainingMs = (lock.endsAtMillis - nowWallMillis).coerceIn(0L, total * 1000L)
        return ((wallRemainingMs + 999L) / 1000L).toInt().coerceIn(0, total)
    }

    fun isSoloLockFinished(
        lock: ActiveSoloLock,
        nowWallMillis: Long,
        nowElapsedRealtimeMillis: Long = -1L
    ): Boolean = remainingLockSeconds(lock, nowWallMillis, nowElapsedRealtimeMillis) == 0

    fun availableOtherModesToday(progress: PlayerProgress): List<UserRole> =
        progress.enabledModes().filter {
            it != progress.role && canCompleteMissionToday(progress.completedTodayFor(it))
        }

    fun bouquetTierForCount(count: Int): BouquetTier = when {
        count <= 1 -> BouquetTier.SINGLE
        count <= 3 -> BouquetTier.MINI
        count <= 6 -> BouquetTier.CLASSIC
        count <= 12 -> BouquetTier.LUXURY
        else -> BouquetTier.GRAND
    }

    fun pintTierForCount(count: Int): PintTier = when {
        count <= 1 -> PintTier.SINGLE
        count <= 3 -> PintTier.CLINK
        count <= 6 -> PintTier.ROUND
        count <= 12 -> PintTier.CREW
        else -> PintTier.VIP
    }

    /**
     * Haversine great-circle distance in meters between two WGS84 coordinates.
     */
    fun distanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    fun isWithinRadius(
        userLat: Double,
        userLng: Double,
        targetLat: Double,
        targetLng: Double,
        radiusMeters: Int
    ): Boolean = distanceMeters(userLat, userLng, targetLat, targetLng) <= radiusMeters.toDouble()

    /**
     * Resets daily mission and flower counters only when the day moves forward.
     * If the device clock was rolled backward earlier than [minAllowedDayKey],
     * keeps existing counters intact to discourage clock-rollback exploits.
     */
    fun normalizeDailyCounters(
        progress: PlayerProgress,
        todayKey: String,
        minAllowedDayKey: String = progress.lastActiveDayKey
    ): PlayerProgress {
        if (progress.lastActiveDayKey.isBlank()) {
            return progress.copy(lastActiveDayKey = todayKey)
        }
        val effectiveFloor = maxOf(progress.lastActiveDayKey, minAllowedDayKey)
        return if (todayKey > effectiveFloor) {
            progress.copy(
                lastActiveDayKey = todayKey,
                completedMissionsToday = 0,
                completedMissionsTodayByRole = emptyMap(),
                flowerPurchasesToday = 0
            )
        } else {
            progress
        }
    }

    private fun mergeRelationships(
        local: List<Relationship>,
        remote: List<Relationship>
    ): List<Relationship> {
        val byId = LinkedHashMap<String, Relationship>()
        local.forEach { byId[it.id] = it }
        remote.forEach { rem ->
            val existing = byId[rem.id]
            byId[rem.id] = if (existing == null) {
                rem
            } else {
                existing.copy(
                    partnerName = existing.partnerName.ifBlank { rem.partnerName },
                    kind = if (existing.kind != RelationshipKind.PARTNER) existing.kind else rem.kind,
                    myFamilyRole = if (existing.myFamilyRole != FamilyMemberRole.NONE) existing.myFamilyRole else rem.myFamilyRole,
                    hearts = maxOf(existing.hearts, rem.hearts),
                    missionsCompleted = maxOf(existing.missionsCompleted, rem.missionsCompleted),
                    missionsGivenConfirmed = maxOf(existing.missionsGivenConfirmed, rem.missionsGivenConfirmed),
                    flowersExchanged = maxOf(existing.flowersExchanged, rem.flowersExchanged),
                    currentStreakDays = maxOf(existing.currentStreakDays, rem.currentStreakDays),
                    bestStreakDays = maxOf(existing.bestStreakDays, rem.bestStreakDays),
                    lastActivityAtMillis = maxOf(existing.lastActivityAtMillis, rem.lastActivityAtMillis),
                    lastStreakDayKey = maxOf(existing.lastStreakDayKey, rem.lastStreakDayKey),
                    brokenStreakDays = maxOf(existing.brokenStreakDays, rem.brokenStreakDays),
                    streakRestoredCount = maxOf(existing.streakRestoredCount, rem.streakRestoredCount),
                    ownedJewelry = existing.ownedJewelry + rem.ownedJewelry,
                    paired = existing.paired || rem.paired,
                    avatarPath = existing.avatarPath ?: rem.avatarPath,
                    hidden = existing.hidden,
                    deletionRequestedAtMillis = maxOf(existing.deletionRequestedAtMillis, rem.deletionRequestedAtMillis),
                    deletionConfirmedByPartner = existing.deletionConfirmedByPartner || rem.deletionConfirmedByPartner
                )
            }
        }
        return byId.values.toList()
    }

    /**
     * Merges local progress with a remote Google Play Saved Games snapshot.
     */
    fun mergeProgress(local: PlayerProgress, remote: PlayerProgress): PlayerProgress {
        val newerDay = maxOf(local.lastActiveDayKey, remote.lastActiveDayKey)
        val completedToday = when {
            local.lastActiveDayKey == remote.lastActiveDayKey ->
                maxOf(local.completedMissionsToday, remote.completedMissionsToday)
            local.lastActiveDayKey == newerDay -> local.completedMissionsToday
            else -> remote.completedMissionsToday
        }
        val completedTodayByRole = when {
            local.lastActiveDayKey == remote.lastActiveDayKey -> {
                UserRole.entries.associateWith { role ->
                    maxOf(local.completedTodayFor(role), remote.completedTodayFor(role))
                }.filterValues { it > 0 }
            }
            local.lastActiveDayKey == newerDay -> local.completedMissionsTodayByRole
            else -> remote.completedMissionsTodayByRole
        }
        val purchasesToday = when {
            local.lastActiveDayKey == remote.lastActiveDayKey ->
                maxOf(local.flowerPurchasesToday, remote.flowerPurchasesToday)
            local.lastActiveDayKey == newerDay -> local.flowerPurchasesToday
            else -> remote.flowerPurchasesToday
        }
        return local.copy(
            onboardingCompleted = local.onboardingCompleted || remote.onboardingCompleted,
            totalHearts = maxOf(local.totalHearts, remote.totalHearts),
            totalCompletedMissions = maxOf(local.totalCompletedMissions, remote.totalCompletedMissions),
            soloMissionsCompleted = maxOf(local.soloMissionsCompleted, remote.soloMissionsCompleted),
            currencyBalance = maxOf(local.currencyBalance, remote.currencyBalance),
            totalCurrencyEarned = maxOf(local.totalCurrencyEarned, remote.totalCurrencyEarned),
            spentCoins = maxOf(local.spentCoins, remote.spentCoins),
            girlGivenConfirmedMissions = maxOf(local.girlGivenConfirmedMissions, remote.girlGivenConfirmedMissions),
            guyLeaderboardScore = maxOf(local.guyLeaderboardScore, remote.guyLeaderboardScore),
            girlLeaderboardScore = maxOf(local.girlLeaderboardScore, remote.girlLeaderboardScore),
            gayLeaderboardScore = maxOf(local.gayLeaderboardScore, remote.gayLeaderboardScore),
            singleLeaderboardScore = maxOf(local.singleLeaderboardScore, remote.singleLeaderboardScore),
            bromanceLeaderboardScore = maxOf(local.bromanceLeaderboardScore, remote.bromanceLeaderboardScore),
            familyLeaderboardScore = maxOf(local.familyLeaderboardScore, remote.familyLeaderboardScore),
            lastActiveDayKey = newerDay,
            completedMissionsToday = completedToday,
            completedMissionsTodayByRole = completedTodayByRole,
            flowerPurchasesToday = purchasesToday,
            redeemedMissionIds = local.redeemedMissionIds + remote.redeemedMissionIds,
            redeemedCompletionIds = local.redeemedCompletionIds + remote.redeemedCompletionIds,
            redeemedFlowerIds = local.redeemedFlowerIds + remote.redeemedFlowerIds,
            redeemedBillingOrderIds = local.redeemedBillingOrderIds + remote.redeemedBillingOrderIds,
            enabledExtraModes = (local.enabledExtraModes + remote.enabledExtraModes).filter { it.isExtraMode }.toSet(),
            gpsMissionsCompleted = maxOf(local.gpsMissionsCompleted, remote.gpsMissionsCompleted),
            bromanceWorkoutsCompleted = maxOf(local.bromanceWorkoutsCompleted, remote.bromanceWorkoutsCompleted),
            flowersGiftedCount = maxOf(local.flowersGiftedCount, remote.flowersGiftedCount),
            maxFlowersInSingleOrder = maxOf(local.maxFlowersInSingleOrder, remote.maxFlowersInSingleOrder),
            pintsGiftedCount = maxOf(local.pintsGiftedCount, remote.pintsGiftedCount),
            hitDailyHatTrick = local.hitDailyHatTrick || remote.hitDailyHatTrick,
            completedNightOwlMission = local.completedNightOwlMission || remote.completedNightOwlMission,
            completedDoubleLifeDay = local.completedDoubleLifeDay || remote.completedDoubleLifeDay,
            listenedRadioStations = local.listenedRadioStations + remote.listenedRadioStations,
            unlockedAchievementIds = local.unlockedAchievementIds + remote.unlockedAchievementIds,
            relationships = mergeRelationships(local.relationships, remote.relationships),
            activeRelationshipIdByMode = remote.activeRelationshipIdByMode + local.activeRelationshipIdByMode,
            missionRelationshipMap = remote.missionRelationshipMap + local.missionRelationshipMap,
            totalStreaksRestored = maxOf(local.totalStreaksRestored, remote.totalStreaksRestored),
            maxLoyalStreakDays = maxOf(local.maxLoyalStreakDays, remote.maxLoyalStreakDays)
        )
    }

    /**
     * Selects a celebration artwork matching the relationship/game mode:
     * - Guy/Girl partner missions get the couple Vice Boulevard art.
     * - Family, Bromance, and all Solo self-improvement missions get the universal Neon Trophy crest.
     * - Gay and Single partner/non-couple missions get the Coastal Twilight Celebration art.
     */
    fun missionPassedArtworkFor(role: UserRole, isSolo: Boolean): MissionPassedArtwork {
        if (isSolo) return MissionPassedArtwork.NEON_TROPHY
        return when (role) {
            UserRole.GUY, UserRole.GIRL -> MissionPassedArtwork.VICE_BOULEVARD
            UserRole.FAMILY, UserRole.BROMANCE -> MissionPassedArtwork.NEON_TROPHY
            UserRole.GAY, UserRole.SINGLE -> MissionPassedArtwork.COAST_CELEBRATION
        }
    }

    /**
     * Assigns both celebration sound effects across modes so the player can compare them:
     * - Girl, Guy, and Gay partner missions play Lyria 3.5 + Fireworks (Option A).
     * - Bromance, Family, Single, and all Solo missions play Vice Fanfare + Fireworks (Option B).
     */
    fun missionPassedSoundFor(role: UserRole, isSolo: Boolean): MissionPassedSoundVariant {
        if (isSolo) return MissionPassedSoundVariant.VICE_FANFARE
        return when (role) {
            UserRole.GUY, UserRole.GIRL, UserRole.GAY -> MissionPassedSoundVariant.LYRIA_FIREWORKS
            UserRole.BROMANCE, UserRole.FAMILY, UserRole.SINGLE -> MissionPassedSoundVariant.VICE_FANFARE
        }
    }
}
