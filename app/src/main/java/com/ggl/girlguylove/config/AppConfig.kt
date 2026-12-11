package com.ggl.girlguylove.config

import com.ggl.girlguylove.domain.GglAchievement
import com.ggl.girlguylove.domain.UserRole

/**
 * Central configuration for Google Play Console IDs and App Links.
 * Replace placeholder IDs before publishing to Google Play.
 */
object AppConfig {
    const val DEEP_LINK_HOST = "pttgamedev.github.io"
    const val DEEP_LINK_PATH = "/GGL/m"
    const val DEEP_LINK_BASE_URL = "https://$DEEP_LINK_HOST$DEEP_LINK_PATH"

    const val PLAY_GAMES_APP_ID_PLACEHOLDER = "000000000000"

    // Dedicated Google Play Games Leaderboards for each mode
    const val LEADERBOARD_GUY_ID = "CgkI_REPLACE_GUY_LEADERBOARD"
    const val LEADERBOARD_GIRL_ID = "CgkI_REPLACE_GIRL_LEADERBOARD"
    const val LEADERBOARD_GAY_ID = "CgkI_REPLACE_GAY_LEADERBOARD"
    const val LEADERBOARD_SINGLE_ID = "CgkI_REPLACE_SINGLE_LEADERBOARD"
    const val LEADERBOARD_BROMANCE_ID = "CgkI_REPLACE_BROMANCE_LEADERBOARD"

    // Google Play Games Achievements (replace with Play Console achievement IDs before release)
    const val ACHIEVEMENT_FIRST_MISSION_ID = "CgkI_REPLACE_FIRST_MISSION"
    const val ACHIEVEMENT_FLOWERS_UNLOCKED_ID = "CgkI_REPLACE_FLOWERS_UNLOCKED"
    const val ACHIEVEMENT_ECO_BOUQUET_ID = "CgkI_REPLACE_ECO_BOUQUET"
    const val ACHIEVEMENT_NEON_SPARK_ID = "CgkI_REPLACE_NEON_SPARK"
    const val ACHIEVEMENT_VICE_CHARMER_ID = "CgkI_REPLACE_VICE_CHARMER"
    const val ACHIEVEMENT_DATE_NIGHT_PRO_ID = "CgkI_REPLACE_DATE_NIGHT_PRO"
    const val ACHIEVEMENT_NEON_ROMANTIC_ID = "CgkI_REPLACE_NEON_ROMANTIC"
    const val ACHIEVEMENT_SUPER_LOVER_ID = "CgkI_REPLACE_SUPER_LOVER"
    const val ACHIEVEMENT_LEONIDA_LEGEND_ID = "CgkI_REPLACE_LEONIDA_LEGEND"
    const val ACHIEVEMENT_HAT_TRICK_ID = "CgkI_REPLACE_HAT_TRICK"
    const val ACHIEVEMENT_GPS_SNIPER_ID = "CgkI_REPLACE_GPS_SNIPER"
    const val ACHIEVEMENT_VICE_BOSS_ID = "CgkI_REPLACE_VICE_BOSS"
    const val ACHIEVEMENT_STREET_VETERAN_ID = "CgkI_REPLACE_STREET_VETERAN"
    const val ACHIEVEMENT_BIG_SPENDER_ID = "CgkI_REPLACE_BIG_SPENDER"
    const val ACHIEVEMENT_SELF_MADE_ID = "CgkI_REPLACE_SELF_MADE"
    const val ACHIEVEMENT_ZERO_HANGOVER_ID = "CgkI_REPLACE_ZERO_HANGOVER"
    const val ACHIEVEMENT_IRON_BRO_ID = "CgkI_REPLACE_IRON_BRO"
    const val ACHIEVEMENT_NIGHT_OWL_ID = "CgkI_REPLACE_NIGHT_OWL"
    const val ACHIEVEMENT_RADIO_DJ_ID = "CgkI_REPLACE_RADIO_DJ"
    const val ACHIEVEMENT_DOUBLE_LIFE_ID = "CgkI_REPLACE_DOUBLE_LIFE"

    // Google Play Billing multi-quantity consumable SKUs (1.00 EUR each)
    const val FLOWER_PRODUCT_ID = "digital_flower_1eur"
    const val PINT_PRODUCT_ID = "digital_pint_1eur"

    fun leaderboardIdFor(role: UserRole): String = when (role) {
        UserRole.GUY -> LEADERBOARD_GUY_ID
        UserRole.GIRL -> LEADERBOARD_GIRL_ID
        UserRole.GAY -> LEADERBOARD_GAY_ID
        UserRole.SINGLE -> LEADERBOARD_SINGLE_ID
        UserRole.BROMANCE -> LEADERBOARD_BROMANCE_ID
    }

    fun achievementPlayIdFor(achievement: GglAchievement): String = when (achievement) {
        GglAchievement.NEON_SPARK -> ACHIEVEMENT_NEON_SPARK_ID
        GglAchievement.VICE_CHARMER -> ACHIEVEMENT_VICE_CHARMER_ID
        GglAchievement.DATE_NIGHT_PRO -> ACHIEVEMENT_DATE_NIGHT_PRO_ID
        GglAchievement.NEON_ROMANTIC -> ACHIEVEMENT_NEON_ROMANTIC_ID
        GglAchievement.SUPER_LOVER -> ACHIEVEMENT_SUPER_LOVER_ID
        GglAchievement.LEONIDA_LEGEND -> ACHIEVEMENT_LEONIDA_LEGEND_ID
        GglAchievement.MISSION_PASSED -> ACHIEVEMENT_FIRST_MISSION_ID
        GglAchievement.HAT_TRICK -> ACHIEVEMENT_HAT_TRICK_ID
        GglAchievement.GPS_SNIPER -> ACHIEVEMENT_GPS_SNIPER_ID
        GglAchievement.VICE_BOSS -> ACHIEVEMENT_VICE_BOSS_ID
        GglAchievement.STREET_VETERAN -> ACHIEVEMENT_STREET_VETERAN_ID
        GglAchievement.VIP_ACCESS -> ACHIEVEMENT_FLOWERS_UNLOCKED_ID
        GglAchievement.ECO_FLORIST -> ACHIEVEMENT_ECO_BOUQUET_ID
        GglAchievement.BIG_SPENDER -> ACHIEVEMENT_BIG_SPENDER_ID
        GglAchievement.SELF_MADE -> ACHIEVEMENT_SELF_MADE_ID
        GglAchievement.ZERO_HANGOVER -> ACHIEVEMENT_ZERO_HANGOVER_ID
        GglAchievement.IRON_BRO -> ACHIEVEMENT_IRON_BRO_ID
        GglAchievement.NIGHT_OWL -> ACHIEVEMENT_NIGHT_OWL_ID
        GglAchievement.RADIO_DJ -> ACHIEVEMENT_RADIO_DJ_ID
        GglAchievement.DOUBLE_LIFE -> ACHIEVEMENT_DOUBLE_LIFE_ID
    }

    fun isPlayGamesConfigured(appId: String): Boolean =
        appId.isNotBlank() && appId != PLAY_GAMES_APP_ID_PLACEHOLDER

    fun isLeaderboardConfigured(leaderboardId: String): Boolean =
        !leaderboardId.contains("REPLACE")

    fun isBillingConfigured(): Boolean =
        !LEADERBOARD_GUY_ID.contains("REPLACE")
}
