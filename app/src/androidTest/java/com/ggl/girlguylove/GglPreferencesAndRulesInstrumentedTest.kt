package com.ggl.girlguylove

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.config.LocaleHelper
import com.ggl.girlguylove.data.local.GglDatabase
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.AppLanguage
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.MissionPassedArtwork
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.UserRole
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GglPreferencesAndRulesInstrumentedTest {

    @Test
    fun freeBuildApplicationStateAndLocalizationPersistOnDevice() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<GglApplication>()
        assertFalse(BuildConfig.REAL_MONEY_PURCHASES_ENABLED)
        assertFalse(AppConfig.isBillingConfigured())
        assertFalse(app.billingController.isConnected.value)

        LocaleHelper.saveLanguage(app, AppLanguage.FI)
        assertEquals(AppLanguage.FI, LocaleHelper.getSavedLanguage(app))
        LocaleHelper.saveLanguage(app, AppLanguage.EN)
        assertEquals(AppLanguage.EN, LocaleHelper.getSavedLanguage(app))
        LocaleHelper.saveLanguage(app, AppLanguage.SYSTEM)
    }

    @Test
    fun atomicMissionCompletionAndDeepLinkValidationWorkOnRealRoomDb() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = GglDatabase.getInstance(context)
        val dao = db.missionDao()

        val id = "inst_atomic_${System.currentTimeMillis()}"
        dao.upsert(
            MissionEntity(
                id = id,
                title = "Test keikka",
                description = "Instrumoitu tarkistus",
                fromName = "Tester",
                type = MissionType.PARTNER,
                status = MissionStatus.PENDING,
                createdAtMillis = 1000L
            )
        )

        val firstRows = dao.markCompletedIfPending(id, MissionStatus.COMPLETED, 2000L, null)
        val secondRows = dao.markCompletedIfPending(id, MissionStatus.COMPLETED, 3000L, null)
        assertEquals(1, firstRows)
        assertEquals(0, secondRows)

        val url = DeepLinkCodec.encodeToUrl(
            DeepLinkPayload.MissionOffer(
                id = "dl_1",
                from = "Alex",
                title = "Kahvitauko",
                desc = "Hae kahvi",
                lat = 60.17,
                lng = 24.94,
                rad = 150
            )
        )
        assertTrue(url.startsWith(AppConfig.DEEP_LINK_BASE_URL))
        val parsed = DeepLinkCodec.decodeFromUri(url) as DeepLinkPayload.MissionOffer
        assertEquals("Kahvitauko", parsed.title)
        assertEquals(150, parsed.rad)

        // Verify game rules on device ART
        val lock = ActiveSoloLock(
            missionId = "s1",
            title = "Focus",
            description = "Desc",
            totalSeconds = 120,
            endsAtMillis = 130_000L,
            startedAtWallMillis = 10_000L,
            startedAtElapsedRealtimeMillis = 5_000L
        )
        assertEquals(60, GameRules.remainingLockSeconds(lock, 10_000L, 65_000L))
        assertEquals(MissionPassedArtwork.NEON_TROPHY, GameRules.missionPassedArtworkFor(UserRole.FAMILY, isSolo = false))
        assertEquals(MissionPassedArtwork.NEON_TROPHY, GameRules.missionPassedArtworkFor(UserRole.BROMANCE, isSolo = false))

        dao.deleteById(id)
    }
}
