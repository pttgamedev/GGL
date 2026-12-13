package com.ggl.girlguylove

import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.GglAchievement
import com.ggl.girlguylove.domain.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigTest {

    @Test
    fun `billing configuration is completely independent from Play Games placeholder IDs`() {
        assertFalse(AppConfig.isLeaderboardConfigured(AppConfig.LEADERBOARD_GUY_ID))
        assertFalse(AppConfig.isPlayGamesConfigured(AppConfig.PLAY_GAMES_APP_ID_PLACEHOLDER))
        assertTrue(AppConfig.isProductCatalogConfigured())
        assertEquals(BuildConfig.REAL_MONEY_PURCHASES_ENABLED, AppConfig.isBillingConfigured())
    }

    @Test
    fun `all 5 product SKUs validate while arbitrary SKUs are rejected`() {
        assertTrue(AppConfig.isValidProductId(AppConfig.FLOWER_PRODUCT_ID))
        assertTrue(AppConfig.isValidProductId(AppConfig.PINT_PRODUCT_ID))
        assertTrue(AppConfig.isValidProductId(AppConfig.CURRENCY_PACK_10_PRODUCT_ID))
        assertTrue(AppConfig.isValidProductId(AppConfig.STREAK_RESTORE_PRODUCT_ID))
        assertTrue(AppConfig.isValidProductId(AppConfig.SUPPORT_DEV_5EUR_PRODUCT_ID))

        assertFalse(AppConfig.isValidProductId(""))
        assertFalse(AppConfig.isValidProductId("fake_product_free"))
        assertFalse(AppConfig.isValidProductId("digital flower 1eur"))
    }

    @Test
    fun `every UserRole maps to a leaderboard ID and Play Games config validates numeric IDs`() {
        UserRole.entries.forEach { role ->
            assertTrue(AppConfig.leaderboardIdFor(role).isNotBlank())
        }
        GglAchievement.entries.forEach { ach ->
            assertFalse(AppConfig.isAchievementConfigured(AppConfig.achievementPlayIdFor(ach)))
        }
        assertTrue(AppConfig.isAchievementConfigured("CgkIRealAchievementId123"))
        assertTrue(AppConfig.isLeaderboardConfigured("CgkIRealLeaderboardId123"))
        assertTrue(AppConfig.isPlayGamesConfigured("123456789012"))
        assertFalse(AppConfig.isPlayGamesConfigured("abc_not_numeric"))
    }

    @Test
    fun `demo purchases are never permitted in release builds or free builds`() {
        assertFalse(AppConfig.allowDebugDemoPurchases(isDebugBuild = false, explicitDemoEnabled = true))
        assertFalse(AppConfig.allowDebugDemoPurchases(isDebugBuild = false, explicitDemoEnabled = false))
        assertFalse(AppConfig.allowDebugDemoPurchases(isDebugBuild = true, explicitDemoEnabled = false))
        assertEquals(
            BuildConfig.REAL_MONEY_PURCHASES_ENABLED,
            AppConfig.allowDebugDemoPurchases(isDebugBuild = true, explicitDemoEnabled = true)
        )
    }
}
