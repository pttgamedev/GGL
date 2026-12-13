package com.ggl.girlguylove

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ggl.girlguylove.config.AppConfig
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GglFreeReleaseInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun freeBuildLaunchesAndNeverShowsRealMoneyPurchaseButtons() {
        composeRule.waitForIdle()
        assertFalse(BuildConfig.REAL_MONEY_PURCHASES_ENABLED)
        assertFalse(AppConfig.isBillingConfigured())

        // Verify euro purchase CTA strings do not appear anywhere in the launched UI tree
        valNodesDoNotExist("5 €")
        valNodesDoNotExist("1 €")
    }

    private fun valNodesDoNotExist(substring: String) {
        val matches = composeRule.onAllNodes(
            androidx.compose.ui.test.hasText(substring, substring = true)
        ).fetchSemanticsNodes()
        assertFalse("Unexpected real-money text '$substring' found in free UI", matches.isNotEmpty())
    }
}
