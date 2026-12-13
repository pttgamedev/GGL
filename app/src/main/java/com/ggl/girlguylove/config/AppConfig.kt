package com.ggl.girlguylove.config

import com.ggl.girlguylove.BuildConfig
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
    const val LEADERBOARD_FAMILY_ID = "CgkI_REPLACE_FAMILY_LEADERBOARD"

    // Google Play Games Achievements (31 total — replace with Play Console IDs before release)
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
    const val ACHIEVEMENT_FIRST_PAIR_ID = "CgkI_REPLACE_FIRST_PAIR"
    const val ACHIEVEMENT_LOYAL_HEART_ID = "CgkI_REPLACE_LOYAL_HEART"
    const val ACHIEVEMENT_STREAK_7_ID = "CgkI_REPLACE_STREAK_7"
    const val ACHIEVEMENT_STREAK_30_ID = "CgkI_REPLACE_STREAK_30"
    const val ACHIEVEMENT_STREAK_SAVED_ID = "CgkI_REPLACE_STREAK_SAVED"
    const val ACHIEVEMENT_JEWELRY_NECKLACE_ID = "CgkI_REPLACE_JEWELRY_NECKLACE"
    const val ACHIEVEMENT_JEWELRY_GOLD_RING_ID = "CgkI_REPLACE_JEWELRY_GOLD_RING"
    const val ACHIEVEMENT_JEWELRY_DIAMOND_RING_ID = "CgkI_REPLACE_JEWELRY_DIAMOND_RING"
    const val ACHIEVEMENT_FAMILY_BOND_ID = "CgkI_REPLACE_FAMILY_BOND"
    const val ACHIEVEMENT_BONUS_HERO_ID = "CgkI_REPLACE_BONUS_HERO"
    const val ACHIEVEMENT_BIG_SPENDER_ID = "CgkI_REPLACE_BIG_SPENDER"
    const val ACHIEVEMENT_SELF_MADE_ID = "CgkI_REPLACE_SELF_MADE"
    const val ACHIEVEMENT_CURRENCY_TYCOON_ID = "CgkI_REPLACE_CURRENCY_TYCOON"
    const val ACHIEVEMENT_ZERO_HANGOVER_ID = "CgkI_REPLACE_ZERO_HANGOVER"
    const val ACHIEVEMENT_IRON_BRO_ID = "CgkI_REPLACE_IRON_BRO"
    const val ACHIEVEMENT_NIGHT_OWL_ID = "CgkI_REPLACE_NIGHT_OWL"
    const val ACHIEVEMENT_RADIO_DJ_ID = "CgkI_REPLACE_RADIO_DJ"
    const val ACHIEVEMENT_DOUBLE_LIFE_ID = "CgkI_REPLACE_DOUBLE_LIFE"

    // Google Play Billing consumable SKUs (1.00 EUR / 5.00 EUR)
    const val FLOWER_PRODUCT_ID = "digital_flower_1eur"
    const val PINT_PRODUCT_ID = "digital_pint_1eur"
    const val CURRENCY_PACK_10_PRODUCT_ID = "currency_pack_10_1eur"
    const val STREAK_RESTORE_PRODUCT_ID = "streak_restore_1eur"
    const val SUPPORT_DEV_5EUR_PRODUCT_ID = "support_dev_ios_5eur"

    val ALL_BILLING_PRODUCT_IDS: List<String> = listOf(
        FLOWER_PRODUCT_ID,
        PINT_PRODUCT_ID,
        CURRENCY_PACK_10_PRODUCT_ID,
        STREAK_RESTORE_PRODUCT_ID,
        SUPPORT_DEV_5EUR_PRODUCT_ID
    )

    private val validSkuRegex = Regex("^[a-z0-9._]{3,64}$")

    fun leaderboardIdFor(role: UserRole): String = when (role) {
        UserRole.GUY -> LEADERBOARD_GUY_ID
        UserRole.GIRL -> LEADERBOARD_GIRL_ID
        UserRole.GAY -> LEADERBOARD_GAY_ID
        UserRole.SINGLE -> LEADERBOARD_SINGLE_ID
        UserRole.BROMANCE -> LEADERBOARD_BROMANCE_ID
        UserRole.FAMILY -> LEADERBOARD_FAMILY_ID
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
        GglAchievement.FIRST_PAIR -> ACHIEVEMENT_FIRST_PAIR_ID
        GglAchievement.LOYAL_HEART -> ACHIEVEMENT_LOYAL_HEART_ID
        GglAchievement.STREAK_7 -> ACHIEVEMENT_STREAK_7_ID
        GglAchievement.STREAK_30 -> ACHIEVEMENT_STREAK_30_ID
        GglAchievement.STREAK_SAVED -> ACHIEVEMENT_STREAK_SAVED_ID
        GglAchievement.JEWELRY_NECKLACE -> ACHIEVEMENT_JEWELRY_NECKLACE_ID
        GglAchievement.JEWELRY_GOLD_RING -> ACHIEVEMENT_JEWELRY_GOLD_RING_ID
        GglAchievement.JEWELRY_DIAMOND_RING -> ACHIEVEMENT_JEWELRY_DIAMOND_RING_ID
        GglAchievement.FAMILY_BOND -> ACHIEVEMENT_FAMILY_BOND_ID
        GglAchievement.BONUS_HERO -> ACHIEVEMENT_BONUS_HERO_ID
        GglAchievement.VIP_ACCESS -> ACHIEVEMENT_FLOWERS_UNLOCKED_ID
        GglAchievement.ECO_FLORIST -> ACHIEVEMENT_ECO_BOUQUET_ID
        GglAchievement.BIG_SPENDER -> ACHIEVEMENT_BIG_SPENDER_ID
        GglAchievement.SELF_MADE -> ACHIEVEMENT_SELF_MADE_ID
        GglAchievement.CURRENCY_TYCOON -> ACHIEVEMENT_CURRENCY_TYCOON_ID
        GglAchievement.ZERO_HANGOVER -> ACHIEVEMENT_ZERO_HANGOVER_ID
        GglAchievement.IRON_BRO -> ACHIEVEMENT_IRON_BRO_ID
        GglAchievement.NIGHT_OWL -> ACHIEVEMENT_NIGHT_OWL_ID
        GglAchievement.RADIO_DJ -> ACHIEVEMENT_RADIO_DJ_ID
        GglAchievement.DOUBLE_LIFE -> ACHIEVEMENT_DOUBLE_LIFE_ID
    }

    fun isPlayGamesConfigured(appId: String): Boolean {
        val clean = appId.trim()
        return clean.isNotBlank() && clean != PLAY_GAMES_APP_ID_PLACEHOLDER && clean.all(Char::isDigit)
    }

    fun isLeaderboardConfigured(leaderboardId: String): Boolean {
        val clean = leaderboardId.trim()
        return clean.isNotBlank() && !clean.contains("REPLACE")
    }

    fun isAchievementConfigured(achievementId: String): Boolean {
        val clean = achievementId.trim()
        return clean.isNotBlank() && !clean.contains("REPLACE")
    }

    fun isValidProductId(productId: String): Boolean {
        val clean = productId.trim()
        return clean in ALL_BILLING_PRODUCT_IDS && validSkuRegex.matches(clean)
    }

    fun isRealMoneyMonetizationEnabled(): Boolean = BuildConfig.REAL_MONEY_PURCHASES_ENABLED

    /**
     * Checks static SKU catalog validity independently of Play Games IDs and distribution flavor.
     */
    fun isProductCatalogConfigured(): Boolean =
        ALL_BILLING_PRODUCT_IDS.all(::isValidProductId)

    /**
     * Billing is active only when the build explicitly enables real-money purchases AND
     * all product SKUs are valid. Strictly independent of Google Play Games IDs.
     */
    fun isBillingConfigured(): Boolean =
        isRealMoneyMonetizationEnabled() && isProductCatalogConfigured()

    /**
     * Free builds and release builds never permit simulated demo purchases.
     * Debug monetized builds may opt in explicitly when BillingClient cannot connect.
     */
    fun allowDebugDemoPurchases(isDebugBuild: Boolean, explicitDemoEnabled: Boolean): Boolean =
        isRealMoneyMonetizationEnabled() && isDebugBuild && explicitDemoEnabled
}
