package com.ggl.girlguylove.domain

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GameRules {
    const val MISSION_HEART_REWARD = 1
    const val MAX_COMPLETED_MISSIONS_PER_DAY = 3
    const val MAX_FLOWER_PURCHASES_PER_DAY = 3
    const val FLOWER_UNLOCK_THRESHOLD = 5
    const val SOLO_MISSIONS_PER_COIN = 10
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
        girlGivenConfirmedMissions: Int
    ): Boolean = when (role) {
        UserRole.GIRL -> girlGivenConfirmedMissions >= FLOWER_UNLOCK_THRESHOLD
        UserRole.GUY, UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE ->
            totalCompletedMissions >= FLOWER_UNLOCK_THRESHOLD
    }

    fun flowerUnlockProgress(
        role: UserRole,
        totalCompletedMissions: Int,
        girlGivenConfirmedMissions: Int
    ): Pair<Int, Int> {
        val current = when (role) {
            UserRole.GIRL -> girlGivenConfirmedMissions
            UserRole.GUY, UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE -> totalCompletedMissions
        }
        return current.coerceAtMost(FLOWER_UNLOCK_THRESHOLD) to FLOWER_UNLOCK_THRESHOLD
    }

    fun canCompleteMissionToday(completedToday: Int): Boolean =
        completedToday < MAX_COMPLETED_MISSIONS_PER_DAY

    fun canBuyFlowersToday(purchasesToday: Int): Boolean =
        purchasesToday < MAX_FLOWER_PURCHASES_PER_DAY

    fun availableCoins(soloMissionsCompleted: Int, spentCoins: Int): Int =
        ((soloMissionsCompleted / SOLO_MISSIONS_PER_COIN) - spentCoins).coerceAtLeast(0)

    fun soloProgressTowardNextCoin(soloMissionsCompleted: Int): Pair<Int, Int> =
        (soloMissionsCompleted % SOLO_MISSIONS_PER_COIN) to SOLO_MISSIONS_PER_COIN

    fun earnedCoinOnSoloCompletion(previousSoloCount: Int, newSoloCount: Int): Boolean =
        (newSoloCount / SOLO_MISSIONS_PER_COIN) > (previousSoloCount / SOLO_MISSIONS_PER_COIN)

    fun canBuyWithCoins(availableCoins: Int, quantity: Int): Boolean =
        quantity > 0 && availableCoins >= quantity

    fun formatDurationShort(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        return when {
            safe < 120 && safe % 60 != 0 -> "${safe}s"
            safe % 60 == 0 -> "${safe / 60} min"
            else -> "%d:%02d".format(safe / 60, safe % 60)
        }
    }

    fun remainingLockSeconds(lock: ActiveSoloLock, nowMillis: Long): Int =
        ((lock.endsAtMillis - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(0)

    fun isSoloLockFinished(lock: ActiveSoloLock, nowMillis: Long): Boolean =
        nowMillis >= lock.endsAtMillis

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
            spentCoins = maxOf(local.spentCoins, remote.spentCoins),
            girlGivenConfirmedMissions = maxOf(local.girlGivenConfirmedMissions, remote.girlGivenConfirmedMissions),
            guyLeaderboardScore = maxOf(local.guyLeaderboardScore, remote.guyLeaderboardScore),
            girlLeaderboardScore = maxOf(local.girlLeaderboardScore, remote.girlLeaderboardScore),
            gayLeaderboardScore = maxOf(local.gayLeaderboardScore, remote.gayLeaderboardScore),
            singleLeaderboardScore = maxOf(local.singleLeaderboardScore, remote.singleLeaderboardScore),
            bromanceLeaderboardScore = maxOf(local.bromanceLeaderboardScore, remote.bromanceLeaderboardScore),
            lastActiveDayKey = newerDay,
            completedMissionsToday = completedToday,
            completedMissionsTodayByRole = completedTodayByRole,
            flowerPurchasesToday = purchasesToday,
            redeemedMissionIds = local.redeemedMissionIds + remote.redeemedMissionIds,
            redeemedCompletionIds = local.redeemedCompletionIds + remote.redeemedCompletionIds,
            redeemedFlowerIds = local.redeemedFlowerIds + remote.redeemedFlowerIds,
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
            unlockedAchievementIds = local.unlockedAchievementIds + remote.unlockedAchievementIds
        )
    }
}
