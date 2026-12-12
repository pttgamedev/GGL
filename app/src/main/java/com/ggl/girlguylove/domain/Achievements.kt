package com.ggl.girlguylove.domain

import androidx.annotation.StringRes
import com.ggl.girlguylove.R

enum class AchievementCategory {
    HEARTS,
    MISSIONS,
    RELATIONSHIPS_AND_JEWELRY,
    GIFTS_AND_SOLO,
    SECRET
}

enum class GglAchievement(
    val id: String,
    val category: AchievementCategory,
    val emoji: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val targetSteps: Int,
    val isRankTitle: Boolean = false,
    val isSecret: Boolean = false,
    val isIncrementalPlay: Boolean = false
) {
    // 1. Heart Ranks (progressive + incremental in Google Play)
    NEON_SPARK(
        id = "ach_neon_spark",
        category = AchievementCategory.HEARTS,
        emoji = "✨",
        titleRes = R.string.ach_neon_spark_title,
        descRes = R.string.ach_neon_spark_desc,
        targetSteps = 5,
        isRankTitle = true,
        isIncrementalPlay = true
    ),
    VICE_CHARMER(
        id = "ach_vice_charmer",
        category = AchievementCategory.HEARTS,
        emoji = "💘",
        titleRes = R.string.ach_vice_charmer_title,
        descRes = R.string.ach_vice_charmer_desc,
        targetSteps = 15,
        isRankTitle = true,
        isIncrementalPlay = true
    ),
    DATE_NIGHT_PRO(
        id = "ach_date_night_pro",
        category = AchievementCategory.HEARTS,
        emoji = "🌆",
        titleRes = R.string.ach_date_night_pro_title,
        descRes = R.string.ach_date_night_pro_desc,
        targetSteps = 30,
        isRankTitle = true,
        isIncrementalPlay = true
    ),
    NEON_ROMANTIC(
        id = "ach_neon_romantic",
        category = AchievementCategory.HEARTS,
        emoji = "🌹",
        titleRes = R.string.ach_neon_romantic_title,
        descRes = R.string.ach_neon_romantic_desc,
        targetSteps = 50,
        isRankTitle = true,
        isIncrementalPlay = true
    ),
    SUPER_LOVER(
        id = "ach_super_lover",
        category = AchievementCategory.HEARTS,
        emoji = "👑",
        titleRes = R.string.ach_super_lover_title,
        descRes = R.string.ach_super_lover_desc,
        targetSteps = 100,
        isRankTitle = true,
        isIncrementalPlay = true
    ),
    LEONIDA_LEGEND(
        id = "ach_leonida_legend",
        category = AchievementCategory.HEARTS,
        emoji = "🏆",
        titleRes = R.string.ach_leonida_legend_title,
        descRes = R.string.ach_leonida_legend_desc,
        targetSteps = 250,
        isRankTitle = true,
        isIncrementalPlay = true
    ),

    // 2. Missions & GPS
    MISSION_PASSED(
        id = "ach_mission_passed",
        category = AchievementCategory.MISSIONS,
        emoji = "⭐",
        titleRes = R.string.ach_mission_passed_title,
        descRes = R.string.ach_mission_passed_desc,
        targetSteps = 1
    ),
    HAT_TRICK(
        id = "ach_hat_trick",
        category = AchievementCategory.MISSIONS,
        emoji = "🎩",
        titleRes = R.string.ach_hat_trick_title,
        descRes = R.string.ach_hat_trick_desc,
        targetSteps = 1
    ),
    GPS_SNIPER(
        id = "ach_gps_sniper",
        category = AchievementCategory.MISSIONS,
        emoji = "📍",
        titleRes = R.string.ach_gps_sniper_title,
        descRes = R.string.ach_gps_sniper_desc,
        targetSteps = 1
    ),
    VICE_BOSS(
        id = "ach_vice_boss",
        category = AchievementCategory.MISSIONS,
        emoji = "💼",
        titleRes = R.string.ach_vice_boss_title,
        descRes = R.string.ach_vice_boss_desc,
        targetSteps = 5,
        isIncrementalPlay = true
    ),
    STREET_VETERAN(
        id = "ach_street_veteran",
        category = AchievementCategory.MISSIONS,
        emoji = "🕶️",
        titleRes = R.string.ach_street_veteran_title,
        descRes = R.string.ach_street_veteran_desc,
        targetSteps = 25,
        isIncrementalPlay = true
    ),

    // 3. Relationships, Loyalty, Streaks & Jewelry
    FIRST_PAIR(
        id = "ach_first_pair",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "💑",
        titleRes = R.string.ach_first_pair_title,
        descRes = R.string.ach_first_pair_desc,
        targetSteps = 1
    ),
    LOYAL_HEART(
        id = "ach_loyal_heart",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "💞",
        titleRes = R.string.ach_loyal_heart_title,
        descRes = R.string.ach_loyal_heart_desc,
        targetSteps = 7,
        isIncrementalPlay = true
    ),
    STREAK_7(
        id = "ach_streak_7",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "🔥",
        titleRes = R.string.ach_streak_7_title,
        descRes = R.string.ach_streak_7_desc,
        targetSteps = 7,
        isIncrementalPlay = true
    ),
    STREAK_30(
        id = "ach_streak_30",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "💥",
        titleRes = R.string.ach_streak_30_title,
        descRes = R.string.ach_streak_30_desc,
        targetSteps = 30,
        isIncrementalPlay = true
    ),
    STREAK_SAVED(
        id = "ach_streak_saved",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "🛟",
        titleRes = R.string.ach_streak_saved_title,
        descRes = R.string.ach_streak_saved_desc,
        targetSteps = 1
    ),
    JEWELRY_NECKLACE(
        id = "ach_jewelry_necklace",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "📿",
        titleRes = R.string.ach_jewelry_necklace_title,
        descRes = R.string.ach_jewelry_necklace_desc,
        targetSteps = 1
    ),
    JEWELRY_GOLD_RING(
        id = "ach_jewelry_gold_ring",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "💍",
        titleRes = R.string.ach_jewelry_gold_ring_title,
        descRes = R.string.ach_jewelry_gold_ring_desc,
        targetSteps = 1
    ),
    JEWELRY_DIAMOND_RING(
        id = "ach_jewelry_diamond_ring",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "💎",
        titleRes = R.string.ach_jewelry_diamond_ring_title,
        descRes = R.string.ach_jewelry_diamond_ring_desc,
        targetSteps = 1
    ),
    FAMILY_BOND(
        id = "ach_family_bond",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "🏡",
        titleRes = R.string.ach_family_bond_title,
        descRes = R.string.ach_family_bond_desc,
        targetSteps = 1
    ),
    BONUS_HERO(
        id = "ach_bonus_hero",
        category = AchievementCategory.RELATIONSHIPS_AND_JEWELRY,
        emoji = "🌟",
        titleRes = R.string.ach_bonus_hero_title,
        descRes = R.string.ach_bonus_hero_desc,
        targetSteps = 5,
        isIncrementalPlay = true
    ),

    // 4. Gifts, Solo Coins & Bromance
    VIP_ACCESS(
        id = "ach_vip_access",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "🔑",
        titleRes = R.string.ach_vip_access_title,
        descRes = R.string.ach_vip_access_desc,
        targetSteps = 5
    ),
    ECO_FLORIST(
        id = "ach_eco_florist",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "💐",
        titleRes = R.string.ach_eco_florist_title,
        descRes = R.string.ach_eco_florist_desc,
        targetSteps = 1
    ),
    BIG_SPENDER(
        id = "ach_big_spender",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "🏅",
        titleRes = R.string.ach_big_spender_title,
        descRes = R.string.ach_big_spender_desc,
        targetSteps = 13
    ),
    SELF_MADE(
        id = "ach_self_made",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "💰",
        titleRes = R.string.ach_self_made_title,
        descRes = R.string.ach_self_made_desc,
        targetSteps = 10,
        isIncrementalPlay = true
    ),
    CURRENCY_TYCOON(
        id = "ach_currency_tycoon",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "🏦",
        titleRes = R.string.ach_currency_tycoon_title,
        descRes = R.string.ach_currency_tycoon_desc,
        targetSteps = 100,
        isIncrementalPlay = true
    ),
    ZERO_HANGOVER(
        id = "ach_zero_hangover",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "🍻",
        titleRes = R.string.ach_zero_hangover_title,
        descRes = R.string.ach_zero_hangover_desc,
        targetSteps = 1
    ),
    IRON_BRO(
        id = "ach_iron_bro",
        category = AchievementCategory.GIFTS_AND_SOLO,
        emoji = "💪",
        titleRes = R.string.ach_iron_bro_title,
        descRes = R.string.ach_iron_bro_desc,
        targetSteps = 10,
        isIncrementalPlay = true
    ),

    // 5. Secret Achievements
    NIGHT_OWL(
        id = "ach_night_owl",
        category = AchievementCategory.SECRET,
        emoji = "🦉",
        titleRes = R.string.ach_night_owl_title,
        descRes = R.string.ach_night_owl_desc,
        targetSteps = 1,
        isSecret = true
    ),
    RADIO_DJ(
        id = "ach_radio_dj",
        category = AchievementCategory.SECRET,
        emoji = "🎧",
        titleRes = R.string.ach_radio_dj_title,
        descRes = R.string.ach_radio_dj_desc,
        targetSteps = 5,
        isSecret = true,
        isIncrementalPlay = true
    ),
    DOUBLE_LIFE(
        id = "ach_double_life",
        category = AchievementCategory.SECRET,
        emoji = "🎭",
        titleRes = R.string.ach_double_life_title,
        descRes = R.string.ach_double_life_desc,
        targetSteps = 1,
        isSecret = true
    )
}

data class AchievementStatus(
    val achievement: GglAchievement,
    val unlocked: Boolean,
    val currentSteps: Int,
    val targetSteps: Int
)

object AchievementEvaluator {
    private val heartRanks: List<GglAchievement> =
        GglAchievement.entries.filter { it.isRankTitle }.sortedBy { it.targetSteps }

    fun evaluate(achievement: GglAchievement, progress: PlayerProgress): AchievementStatus {
        val maxRelStreak = progress.relationships.maxOfOrNull { maxOf(it.currentStreakDays, it.bestStreakDays) } ?: 0
        val pairedCount = progress.relationships.count { it.paired }
        val activeRel = progress.activeRelationship()
        val loyalStreak = maxOf(
            progress.maxLoyalStreakDays,
            if (GameRules.hasLoyaltyBonus(progress)) {
                progress.relationships
                    .filter { it.kind == RelationshipKind.PARTNER && (it.mode == UserRole.GIRL || it.mode == UserRole.GUY) }
                    .maxOfOrNull { maxOf(it.currentStreakDays, it.bestStreakDays) } ?: 0
            } else {
                0
            }
        )
        val familyPairedCount = progress.relationships.count { it.kind.isFamily && it.paired }
        val familyMissionsTotal = progress.relationships
            .filter { it.kind.isFamily }
            .sumOf { it.missionsCompleted + it.missionsGivenConfirmed }

        val rawSteps = when (achievement) {
            GglAchievement.NEON_SPARK,
            GglAchievement.VICE_CHARMER,
            GglAchievement.DATE_NIGHT_PRO,
            GglAchievement.NEON_ROMANTIC,
            GglAchievement.SUPER_LOVER,
            GglAchievement.LEONIDA_LEGEND -> progress.totalHearts
            GglAchievement.MISSION_PASSED -> progress.totalCompletedMissions
            GglAchievement.HAT_TRICK -> if (progress.hitDailyHatTrick || progress.completedMissionsTodayByRole.values.any { it >= 3 }) 1 else 0
            GglAchievement.GPS_SNIPER -> progress.gpsMissionsCompleted
            GglAchievement.VICE_BOSS -> progress.girlGivenConfirmedMissions
            GglAchievement.STREET_VETERAN -> progress.totalCompletedMissions
            GglAchievement.FIRST_PAIR -> pairedCount
            GglAchievement.LOYAL_HEART -> loyalStreak
            GglAchievement.STREAK_7, GglAchievement.STREAK_30 -> maxRelStreak
            GglAchievement.STREAK_SAVED -> progress.totalStreaksRestored
            GglAchievement.JEWELRY_NECKLACE -> if (progress.relationships.any { JewelryTier.NECKLACE in it.ownedJewelry }) 1 else 0
            GglAchievement.JEWELRY_GOLD_RING -> if (progress.relationships.any { JewelryTier.GOLD_RING in it.ownedJewelry }) 1 else 0
            GglAchievement.JEWELRY_DIAMOND_RING -> if (progress.relationships.any { JewelryTier.DIAMOND_RING in it.ownedJewelry }) 1 else 0
            GglAchievement.FAMILY_BOND -> familyPairedCount
            GglAchievement.BONUS_HERO -> familyMissionsTotal
            GglAchievement.VIP_ACCESS -> if (GameRules.isFlowersUnlocked(
                    progress.role,
                    progress.totalCompletedMissions,
                    progress.girlGivenConfirmedMissions,
                    activeRel
                )
            ) {
                achievement.targetSteps
            } else {
                GameRules.flowerUnlockProgress(
                    progress.role,
                    progress.totalCompletedMissions,
                    progress.girlGivenConfirmedMissions,
                    activeRel
                ).first
            }
            GglAchievement.ECO_FLORIST -> progress.flowersGiftedCount
            GglAchievement.BIG_SPENDER -> progress.maxFlowersInSingleOrder
            GglAchievement.SELF_MADE -> progress.soloMissionsCompleted
            GglAchievement.CURRENCY_TYCOON -> maxOf(progress.totalCurrencyEarned, progress.currencyBalance)
            GglAchievement.ZERO_HANGOVER -> progress.pintsGiftedCount
            GglAchievement.IRON_BRO -> progress.bromanceWorkoutsCompleted
            GglAchievement.NIGHT_OWL -> if (progress.completedNightOwlMission) 1 else 0
            GglAchievement.RADIO_DJ -> progress.listenedRadioStations.size
            GglAchievement.DOUBLE_LIFE -> if (progress.completedDoubleLifeDay) 1 else 0
        }

        val clampedSteps = rawSteps.coerceIn(0, achievement.targetSteps)
        val unlocked = rawSteps >= achievement.targetSteps || achievement.id in progress.unlockedAchievementIds
        return AchievementStatus(
            achievement = achievement,
            unlocked = unlocked,
            currentSteps = if (unlocked) achievement.targetSteps else clampedSteps,
            targetSteps = achievement.targetSteps
        )
    }

    fun evaluateAll(progress: PlayerProgress): List<AchievementStatus> =
        GglAchievement.entries.map { evaluate(it, progress) }

    fun currentRankTitle(totalHearts: Int): GglAchievement? =
        heartRanks.lastOrNull { totalHearts >= it.targetSteps }

    fun nextRankTitle(totalHearts: Int): GglAchievement? =
        heartRanks.firstOrNull { totalHearts < it.targetSteps }

    fun unlockedIds(progress: PlayerProgress): Set<String> =
        evaluateAll(progress).filter { it.unlocked }.map { it.achievement.id }.toSet()

    fun newlyUnlocked(previousUnlockedIds: Set<String>, progress: PlayerProgress): List<GglAchievement> =
        evaluateAll(progress)
            .filter { it.unlocked && it.achievement.id !in previousUnlockedIds }
            .map { it.achievement }
}
