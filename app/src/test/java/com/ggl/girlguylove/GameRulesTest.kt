package com.ggl.girlguylove

import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.BouquetTier
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GglAchievement
import com.ggl.girlguylove.domain.PintTier
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesTest {

    @Test
    fun `daily mission and flower limits enforce max 3 per day`() {
        assertTrue(GameRules.canCompleteMissionToday(0))
        assertTrue(GameRules.canCompleteMissionToday(2))
        assertFalse(GameRules.canCompleteMissionToday(3))

        assertTrue(GameRules.canBuyFlowersToday(0))
        assertTrue(GameRules.canBuyFlowersToday(2))
        assertFalse(GameRules.canBuyFlowersToday(3))
    }

    @Test
    fun `flower shop unlocks at 5 completed for guy gay single and 5 given for girl`() {
        assertFalse(GameRules.isFlowersUnlocked(UserRole.GUY, totalCompletedMissions = 4, girlGivenConfirmedMissions = 10))
        assertTrue(GameRules.isFlowersUnlocked(UserRole.GUY, totalCompletedMissions = 5, girlGivenConfirmedMissions = 0))
        assertTrue(GameRules.isFlowersUnlocked(UserRole.GAY, totalCompletedMissions = 5, girlGivenConfirmedMissions = 0))
        assertTrue(GameRules.isFlowersUnlocked(UserRole.SINGLE, totalCompletedMissions = 5, girlGivenConfirmedMissions = 0))
        assertFalse(GameRules.isFlowersUnlocked(UserRole.BROMANCE, totalCompletedMissions = 4, girlGivenConfirmedMissions = 0))
        assertTrue(GameRules.isFlowersUnlocked(UserRole.BROMANCE, totalCompletedMissions = 5, girlGivenConfirmedMissions = 0))

        assertFalse(GameRules.isFlowersUnlocked(UserRole.GIRL, totalCompletedMissions = 10, girlGivenConfirmedMissions = 4))
        assertTrue(GameRules.isFlowersUnlocked(UserRole.GIRL, totalCompletedMissions = 0, girlGivenConfirmedMissions = 5))
    }

    @Test
    fun `bouquet and pint tier boundaries match specification`() {
        assertEquals(BouquetTier.SINGLE, GameRules.bouquetTierForCount(1))
        assertEquals(BouquetTier.MINI, GameRules.bouquetTierForCount(2))
        assertEquals(BouquetTier.MINI, GameRules.bouquetTierForCount(3))
        assertEquals(BouquetTier.CLASSIC, GameRules.bouquetTierForCount(4))
        assertEquals(BouquetTier.CLASSIC, GameRules.bouquetTierForCount(6))
        assertEquals(BouquetTier.LUXURY, GameRules.bouquetTierForCount(7))
        assertEquals(BouquetTier.LUXURY, GameRules.bouquetTierForCount(12))
        assertEquals(BouquetTier.GRAND, GameRules.bouquetTierForCount(13))
        assertEquals(BouquetTier.GRAND, GameRules.bouquetTierForCount(25))

        assertEquals(PintTier.SINGLE, GameRules.pintTierForCount(1))
        assertEquals(PintTier.CLINK, GameRules.pintTierForCount(2))
        assertEquals(PintTier.CLINK, GameRules.pintTierForCount(3))
        assertEquals(PintTier.ROUND, GameRules.pintTierForCount(4))
        assertEquals(PintTier.ROUND, GameRules.pintTierForCount(6))
        assertEquals(PintTier.CREW, GameRules.pintTierForCount(7))
        assertEquals(PintTier.CREW, GameRules.pintTierForCount(12))
        assertEquals(PintTier.VIP, GameRules.pintTierForCount(13))
    }

    @Test
    fun `haversine radius check accurately distinguishes inside and outside`() {
        // Helsinki Central Station -> ~80m north vs ~450m away
        val targetLat = 60.1719
        val targetLng = 24.9414
        assertTrue(GameRules.isWithinRadius(60.1725, 24.9414, targetLat, targetLng, 100))
        assertFalse(GameRules.isWithinRadius(60.1760, 24.9414, targetLat, targetLng, 100))
    }

    @Test
    fun `normalizeDailyCounters resets on forward day and resists clock rollback`() {
        val progress = PlayerProgress(
            lastActiveDayKey = "2026-12-11",
            completedMissionsToday = 3,
            flowerPurchasesToday = 2
        )

        val sameDay = GameRules.normalizeDailyCounters(progress, todayKey = "2026-12-11")
        assertEquals(3, sameDay.completedMissionsToday)
        assertEquals(2, sameDay.flowerPurchasesToday)

        val rolledBack = GameRules.normalizeDailyCounters(
            progress,
            todayKey = "2026-12-10",
            minAllowedDayKey = "2026-12-11"
        )
        assertEquals(3, rolledBack.completedMissionsToday)

        val nextDay = GameRules.normalizeDailyCounters(progress, todayKey = "2026-12-12")
        assertEquals(0, nextDay.completedMissionsToday)
        assertEquals(0, nextDay.flowerPurchasesToday)
        assertEquals("2026-12-12", nextDay.lastActiveDayKey)
    }

    @Test
    fun `solo mission coin earning and spending follows 10 to 1 ratio`() {
        assertEquals(0, GameRules.availableCoins(soloMissionsCompleted = 9, spentCoins = 0))
        assertEquals(9 to 10, GameRules.soloProgressTowardNextCoin(9))

        assertEquals(1, GameRules.availableCoins(soloMissionsCompleted = 10, spentCoins = 0))
        assertEquals(0 to 10, GameRules.soloProgressTowardNextCoin(10))

        assertEquals(1, GameRules.availableCoins(soloMissionsCompleted = 25, spentCoins = 1))
        assertEquals(5 to 10, GameRules.soloProgressTowardNextCoin(25))

        assertFalse(GameRules.earnedCoinOnSoloCompletion(8, 9))
        assertTrue(GameRules.earnedCoinOnSoloCompletion(9, 10))
        assertTrue(GameRules.earnedCoinOnSoloCompletion(19, 20))

        assertFalse(GameRules.canBuyWithCoins(availableCoins = 1, quantity = 2))
        assertTrue(GameRules.canBuyWithCoins(availableCoins = 2, quantity = 2))

        val merged = GameRules.mergeProgress(
            local = PlayerProgress(soloMissionsCompleted = 14, spentCoins = 1),
            remote = PlayerProgress(soloMissionsCompleted = 10, spentCoins = 2)
        )
        assertEquals(14, merged.soloMissionsCompleted)
        assertEquals(2, merged.spentCoins)
    }

    @Test
    fun `per-mode daily limit tracks each mode separately and suggests available modes`() {
        var progress = PlayerProgress(
            role = UserRole.GUY,
            lastActiveDayKey = "2026-12-11"
        )
        repeat(3) {
            progress = progress.incrementCompletedToday(UserRole.GUY)
        }
        assertFalse(GameRules.canCompleteMissionToday(progress.completedTodayFor(UserRole.GUY)))
        assertTrue(GameRules.canCompleteMissionToday(progress.completedTodayFor(UserRole.GIRL)))

        val defaultOthers = GameRules.availableOtherModesToday(progress)
        assertEquals(emptyList<UserRole>(), defaultOthers)
        assertEquals(listOf(UserRole.GUY), progress.enabledModes())
        assertFalse(UserRole.GIRL in progress.enabledModes())

        // Even if GIRL were present in enabledExtraModes, Girl and Guy can never both be active
        val allEnabled = progress.copy(
            enabledExtraModes = setOf(UserRole.GIRL, UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE)
        )
        assertEquals(
            listOf(UserRole.GUY, UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE),
            allEnabled.enabledModes()
        )
        val others = GameRules.availableOtherModesToday(allEnabled)
        assertEquals(
            listOf(UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE),
            others
        )

        val girlActive = PlayerProgress(role = UserRole.GIRL)
        assertEquals(listOf(UserRole.GIRL), girlActive.enabledModes())
        assertFalse(UserRole.GUY in girlActive.enabledModes())

        val reset = GameRules.normalizeDailyCounters(progress, todayKey = "2026-12-12")
        assertEquals(0, reset.completedTodayFor(UserRole.GUY))
        assertTrue(GameRules.canCompleteMissionToday(reset.completedTodayFor(UserRole.GUY)))
    }

    @Test
    fun `achievements unlock super lover rank and milestones correctly`() {
        val starter = PlayerProgress(totalHearts = 4)
        assertEquals(null, AchievementEvaluator.currentRankTitle(starter.totalHearts))
        assertEquals(GglAchievement.NEON_SPARK, AchievementEvaluator.nextRankTitle(starter.totalHearts))

        val superLoverProgress = PlayerProgress(
            totalHearts = 100,
            totalCompletedMissions = 25,
            soloMissionsCompleted = 10,
            girlGivenConfirmedMissions = 5,
            gpsMissionsCompleted = 1,
            flowersGiftedCount = 1,
            maxFlowersInSingleOrder = 13,
            pintsGiftedCount = 1,
            bromanceWorkoutsCompleted = 10,
            hitDailyHatTrick = true,
            completedNightOwlMission = true,
            completedDoubleLifeDay = true,
            listenedRadioStations = setOf("A", "B", "C", "D", "E")
        )
        assertEquals(GglAchievement.SUPER_LOVER, AchievementEvaluator.currentRankTitle(superLoverProgress.totalHearts))
        assertEquals(GglAchievement.LEONIDA_LEGEND, AchievementEvaluator.nextRankTitle(superLoverProgress.totalHearts))

        val statuses = AchievementEvaluator.evaluateAll(superLoverProgress)
        val byId = statuses.associateBy { it.achievement }
        assertTrue(byId.getValue(GglAchievement.SUPER_LOVER).unlocked)
        assertFalse(byId.getValue(GglAchievement.LEONIDA_LEGEND).unlocked)
        assertTrue(byId.getValue(GglAchievement.HAT_TRICK).unlocked)
        assertTrue(byId.getValue(GglAchievement.GPS_SNIPER).unlocked)
        assertTrue(byId.getValue(GglAchievement.SELF_MADE).unlocked)
        assertTrue(byId.getValue(GglAchievement.BIG_SPENDER).unlocked)
        assertTrue(byId.getValue(GglAchievement.ZERO_HANGOVER).unlocked)
        assertTrue(byId.getValue(GglAchievement.IRON_BRO).unlocked)
        assertTrue(byId.getValue(GglAchievement.NIGHT_OWL).unlocked)
        assertTrue(byId.getValue(GglAchievement.RADIO_DJ).unlocked)
        assertTrue(byId.getValue(GglAchievement.DOUBLE_LIFE).unlocked)
    }

    @Test
    fun `solo mission lock remaining time and finish checks work accurately`() {
        val lock = ActiveSoloLock(
            missionId = "solo_1",
            title = "Street Patrol",
            description = "20 min walk",
            totalSeconds = 1200,
            endsAtMillis = 10_000L
        )
        assertEquals(5, GameRules.remainingLockSeconds(lock, 5_500L))
        assertFalse(GameRules.isSoloLockFinished(lock, 9_999L))
        assertTrue(GameRules.isSoloLockFinished(lock, 10_000L))
        assertEquals(0, GameRules.remainingLockSeconds(lock, 12_000L))

        assertEquals("90s", GameRules.formatDurationShort(90))
        assertEquals("5 min", GameRules.formatDurationShort(300))
        assertEquals("20 min", GameRules.formatDurationShort(1200))
    }
}
