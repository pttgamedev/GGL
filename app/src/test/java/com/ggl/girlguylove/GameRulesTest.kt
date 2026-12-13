package com.ggl.girlguylove

import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.BouquetTier
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GglAchievement
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.MissionPassedArtwork
import com.ggl.girlguylove.domain.MissionPassedSoundVariant
import com.ggl.girlguylove.domain.PintTier
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.Relationship
import com.ggl.girlguylove.domain.RelationshipKind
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
    fun `solo mission currency earning and 10 to 1 gift spending works accurately`() {
        assertEquals(0, PlayerProgress().availableCoins)
        assertEquals(10, GameRules.currencyCostForGifts(1))
        assertEquals(30, GameRules.currencyCostForGifts(3))

        assertFalse(GameRules.canBuyWithCoins(currencyBalance = 9, quantity = 1))
        assertTrue(GameRules.canBuyWithCoins(currencyBalance = 10, quantity = 1))
        assertFalse(GameRules.canBuyWithCoins(currencyBalance = 19, quantity = 2))
        assertTrue(GameRules.canBuyWithCoins(currencyBalance = 20, quantity = 2))

        val merged = GameRules.mergeProgress(
            local = PlayerProgress(soloMissionsCompleted = 14, currencyBalance = 14, totalCurrencyEarned = 14, spentCoins = 1),
            remote = PlayerProgress(soloMissionsCompleted = 10, currencyBalance = 18, totalCurrencyEarned = 20, spentCoins = 2)
        )
        assertEquals(14, merged.soloMissionsCompleted)
        assertEquals(18, merged.currencyBalance)
        assertEquals(20, merged.totalCurrencyEarned)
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
            enabledExtraModes = setOf(UserRole.GIRL, UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE, UserRole.FAMILY)
        )
        assertEquals(
            listOf(UserRole.GUY, UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE, UserRole.FAMILY),
            allEnabled.enabledModes()
        )
        val others = GameRules.availableOtherModesToday(allEnabled)
        assertEquals(
            listOf(UserRole.GAY, UserRole.SINGLE, UserRole.BROMANCE, UserRole.FAMILY),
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

    @Test
    fun `rebalanced currency, 48h streak, loyalty bonus, jewelry, and family rules enforce spec`() {
        assertEquals(20, GameRules.currencyCostForGifts(2))
        assertFalse(GameRules.canBuyWithCoins(currencyBalance = 19, quantity = 2))
        assertTrue(GameRules.canBuyWithCoins(currencyBalance = 20, quantity = 2))

        val now = 1_000_000_000L
        val partnerRel = Relationship(
            id = "rel_1",
            partnerName = "Aino",
            mode = UserRole.GUY,
            kind = RelationshipKind.PARTNER,
            currentStreakDays = 30,
            bestStreakDays = 30,
            lastActivityAtMillis = now - 10_000L,
            lastStreakDayKey = "2026-12-11",
            paired = true
        )
        // Within 48h stays alive
        val stillAlive = GameRules.normalizeRelationshipStreak(partnerRel, now)
        assertEquals(30, stillAlive.currentStreakDays)
        assertEquals(0, stillAlive.brokenStreakDays)

        // Past 48h breaks and records brokenStreakDays, then restores cleanly
        val expired = GameRules.normalizeRelationshipStreak(
            partnerRel,
            partnerRel.lastActivityAtMillis + GameRules.STREAK_EXPIRY_MILLIS + 1L
        )
        assertEquals(0, expired.currentStreakDays)
        assertEquals(30, expired.brokenStreakDays)
        val restored = GameRules.restoreBrokenStreak(expired, now + 100L, "2026-12-13")
        assertEquals(30, restored.currentStreakDays)
        assertEquals(0, restored.brokenStreakDays)
        assertEquals(1, restored.streakRestoredCount)

        // Jewelry: unlocked at 30d/250 for Partner, blocked for Family/Bromance
        assertTrue(GameRules.canBuyJewelry(partnerRel, JewelryTier.NECKLACE, 250))
        assertFalse(GameRules.canBuyJewelry(partnerRel, JewelryTier.NECKLACE, 249))
        assertFalse(GameRules.canBuyJewelry(partnerRel, JewelryTier.GOLD_RING, 1000))

        val parentChildRel = Relationship(
            id = "rel_fam1",
            partnerName = "Onni",
            mode = UserRole.FAMILY,
            kind = RelationshipKind.PARENT_CHILD,
            myFamilyRole = FamilyMemberRole.PARENT,
            currentStreakDays = 90,
            bestStreakDays = 90,
            missionsCompleted = 5,
            paired = true
        )
        val stepdadRel = Relationship(
            id = "rel_fam2",
            partnerName = "Leo",
            mode = UserRole.FAMILY,
            kind = RelationshipKind.STEPPARENT,
            myFamilyRole = FamilyMemberRole.STEPDAD,
            missionsGivenConfirmed = 2,
            paired = true
        )
        assertFalse(GameRules.canBuyJewelry(parentChildRel, JewelryTier.NECKLACE, 500))
        assertFalse(GameRules.canBuyJewelry(stepdadRel, JewelryTier.NECKLACE, 500))

        // Loyalty bonus remains TRUE with 1 Partner + Parent-Child + Stepdad relationships
        val loyalWithFamily = PlayerProgress(
            role = UserRole.GUY,
            relationships = listOf(partnerRel, parentChildRel, stepdadRel),
            totalCurrencyEarned = 120,
            currencyBalance = 120
        )
        assertTrue(GameRules.hasLoyaltyBonus(loyalWithFamily))

        // Loyalty bonus turns OFF when a 2nd Partner Girl/Guy relationship is added
        val twoPartners = loyalWithFamily.copy(
            relationships = loyalWithFamily.relationships + partnerRel.copy(id = "rel_2", partnerName = "Sofia")
        )
        assertFalse(GameRules.hasLoyaltyBonus(twoPartners))

        // Reciprocal role + family achievements evaluate cleanly
        assertEquals(FamilyMemberRole.CHILD, FamilyMemberRole.STEPDAD.reciprocal(RelationshipKind.STEPPARENT))
        assertEquals(FamilyMemberRole.CHILD, FamilyMemberRole.PARENT.reciprocal(RelationshipKind.PARENT_CHILD))
        assertEquals(FamilyMemberRole.STEPDAD, FamilyMemberRole.CHILD.reciprocal(RelationshipKind.STEPPARENT))

        val achById = AchievementEvaluator.evaluateAll(loyalWithFamily).associateBy { it.achievement }
        assertTrue(achById.getValue(GglAchievement.FAMILY_BOND).unlocked)
        assertTrue(achById.getValue(GglAchievement.BONUS_HERO).unlocked)
        assertTrue(achById.getValue(GglAchievement.CURRENCY_TYCOON).unlocked)
        assertTrue(achById.getValue(GglAchievement.FIRST_PAIR).unlocked)
        assertTrue(achById.getValue(GglAchievement.LOYAL_HEART).unlocked)
        assertTrue(achById.getValue(GglAchievement.STREAK_30).unlocked)
    }

    @Test
    fun `relationship deletion requires both partner confirmation and 48h cooling-off period`() {
        val baseTime = 1_765_500_000_000L
        val requested = Relationship(
            id = "rel_del_1",
            partnerName = "Noora",
            mode = UserRole.GUY,
            deletionRequestedAtMillis = baseTime,
            deletionConfirmedByPartner = false
        )
        assertFalse(GameRules.canFinalizeRelationshipDeletion(requested, baseTime + 1_000L))
        assertFalse(
            GameRules.canFinalizeRelationshipDeletion(
                requested,
                baseTime + GameRules.DELETE_COOLING_OFF_MILLIS
            )
        )

        val partnerConfirmedEarly = requested.copy(deletionConfirmedByPartner = true)
        assertFalse(
            GameRules.canFinalizeRelationshipDeletion(
                partnerConfirmedEarly,
                baseTime + GameRules.DELETE_COOLING_OFF_MILLIS - 1L
            )
        )
        assertTrue(
            GameRules.deletionCooldownRemainingMillis(
                partnerConfirmedEarly,
                baseTime + GameRules.DELETE_COOLING_OFF_MILLIS - 60_000L
            ) > 0L
        )
        assertTrue(
            GameRules.canFinalizeRelationshipDeletion(
                partnerConfirmedEarly,
                baseTime + GameRules.DELETE_COOLING_OFF_MILLIS
            )
        )
    }

    @Test
    fun `monotonic solo mission timer ignores system clock jumps and handles reboot safely`() {
        val lock = ActiveSoloLock(
            missionId = "solo_t1",
            title = "Juoksulenkki",
            description = "",
            totalSeconds = 300,
            endsAtMillis = 1_765_500_300_000L,
            startedAtWallMillis = 1_765_500_000_000L,
            startedAtElapsedRealtimeMillis = 10_000_000L,
            lastObservedElapsedRealtimeMillis = 10_000_000L
        )

        // User jumps wall clock forward 2 hours -> monotonic timer still sees only 30s elapsed (270s remaining)
        val cheatedWall = 1_765_507_200_000L
        val realElapsedAfter30s = 10_030_000L
        assertEquals(270, GameRules.remainingLockSeconds(lock, cheatedWall, realElapsedAfter30s))
        assertFalse(GameRules.isSoloLockFinished(lock, cheatedWall, realElapsedAfter30s))

        // Once 300s have truly elapsed monotonically, lock finishes cleanly
        assertEquals(0, GameRules.remainingLockSeconds(lock, 1_765_500_300_000L, 10_300_000L))
        assertTrue(GameRules.isSoloLockFinished(lock, 1_765_500_300_000L, 10_300_000L))

        // After device reboot (nowElapsedRealtime < startedAtElapsedRealtimeMillis), wall fallback stays clamped <= totalSeconds
        val rolledBackWall = 1_765_400_000_000L
        val afterRebootElapsed = 50_000L
        assertEquals(300, GameRules.remainingLockSeconds(lock, rolledBackWall, afterRebootElapsed))
    }

    @Test
    fun `safeAdd prevents integer overflow and negative balances while mode switching preserves scores`() {
        assertEquals(Int.MAX_VALUE, GameRules.safeAdd(Int.MAX_VALUE - 5, 100))
        assertEquals(0, GameRules.safeAdd(-50, -10))
        assertEquals(Int.MAX_VALUE, GameRules.safeMultiply(Int.MAX_VALUE, 10))

        val base = PlayerProgress(
            role = UserRole.GUY,
            primaryGenderRole = UserRole.GUY,
            enabledExtraModes = setOf(UserRole.BROMANCE),
            guyLeaderboardScore = 25,
            bromanceLeaderboardScore = 10,
            completedMissionsTodayByRole = mapOf(UserRole.GUY to 3)
        )
        assertEquals(listOf(UserRole.BROMANCE), GameRules.availableOtherModesToday(base))
        val updated = base.incrementRoleScore(UserRole.BROMANCE, 5)
        assertEquals(15, updated.bromanceLeaderboardScore)
        assertEquals(25, updated.guyLeaderboardScore)
    }

    @Test
    fun `mission passed artwork and sound variants avoid couple art in family and bromance`() {
        assertEquals(MissionPassedArtwork.VICE_BOULEVARD, GameRules.missionPassedArtworkFor(UserRole.GUY, isSolo = false))
        assertEquals(MissionPassedArtwork.VICE_BOULEVARD, GameRules.missionPassedArtworkFor(UserRole.GIRL, isSolo = false))
        assertEquals(MissionPassedArtwork.NEON_TROPHY, GameRules.missionPassedArtworkFor(UserRole.FAMILY, isSolo = false))
        assertEquals(MissionPassedArtwork.NEON_TROPHY, GameRules.missionPassedArtworkFor(UserRole.BROMANCE, isSolo = false))
        assertEquals(MissionPassedArtwork.COAST_CELEBRATION, GameRules.missionPassedArtworkFor(UserRole.GAY, isSolo = false))
        assertEquals(MissionPassedArtwork.COAST_CELEBRATION, GameRules.missionPassedArtworkFor(UserRole.SINGLE, isSolo = false))
        assertEquals(MissionPassedArtwork.NEON_TROPHY, GameRules.missionPassedArtworkFor(UserRole.GUY, isSolo = true))

        assertEquals(MissionPassedSoundVariant.LYRIA_FIREWORKS, GameRules.missionPassedSoundFor(UserRole.GUY, isSolo = false))
        assertEquals(MissionPassedSoundVariant.LYRIA_FIREWORKS, GameRules.missionPassedSoundFor(UserRole.GIRL, isSolo = false))
        assertEquals(MissionPassedSoundVariant.LYRIA_FIREWORKS, GameRules.missionPassedSoundFor(UserRole.GAY, isSolo = false))
        assertEquals(MissionPassedSoundVariant.VICE_FANFARE, GameRules.missionPassedSoundFor(UserRole.BROMANCE, isSolo = false))
        assertEquals(MissionPassedSoundVariant.VICE_FANFARE, GameRules.missionPassedSoundFor(UserRole.FAMILY, isSolo = false))
        assertEquals(MissionPassedSoundVariant.VICE_FANFARE, GameRules.missionPassedSoundFor(UserRole.SINGLE, isSolo = false))
        assertEquals(MissionPassedSoundVariant.VICE_FANFARE, GameRules.missionPassedSoundFor(UserRole.GUY, isSolo = true))
    }
}
