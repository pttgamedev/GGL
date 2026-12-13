package com.ggl.girlguylove.ui.feature

import android.app.Application
import android.os.SystemClock
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.data.local.MissionDao
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.SoloMissionTemplate
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.ui.GpsVerificationFeedback
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

/**
 * Coordinates Solo mission selection, monotonic lock activation, GPS check, and completion.
 */
class SoloMissionCoordinator(
    private val app: Application,
    private val missionDao: MissionDao,
    private val prefsRepo: PreferencesRepository,
    private val soundManager: GglSoundManager,
    private val missionCoordinator: MissionCoordinator,
    private val gpsFeedback: MutableStateFlow<GpsVerificationFeedback?>,
    private val showDailyLimitDialog: MutableStateFlow<Boolean>
) {
    suspend fun acceptSoloTemplate(template: SoloMissionTemplate) {
        createCustomSoloMission(
            title = app.getString(template.titleRes),
            description = app.getString(template.descriptionRes),
            lat = null,
            lng = null,
            locationLabel = null,
            radiusMeters = GameRules.DEFAULT_GPS_RADIUS_METERS,
            durationSeconds = template.durationSeconds
        )
    }

    suspend fun acceptWorkoutTemplate(template: WorkoutMissionTemplate) {
        createCustomSoloMission(
            title = app.getString(template.titleRes),
            description = app.getString(template.descriptionRes),
            lat = null,
            lng = null,
            locationLabel = null,
            radiusMeters = GameRules.DEFAULT_GPS_RADIUS_METERS,
            durationSeconds = template.durationSeconds
        )
    }

    suspend fun createCustomSoloMission(
        title: String,
        description: String,
        lat: Double?,
        lng: Double?,
        locationLabel: String?,
        radiusMeters: Int,
        durationSeconds: Int = 300
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanDesc = description.trim()
        val safeDuration = durationSeconds.coerceAtLeast(30)

        val current = prefsRepo.getSnapshot()
        if (!GameRules.canCompleteMissionToday(current.completedTodayFor(current.role))) {
            soundManager.playTap()
            showDailyLimitDialog.value = true
            return
        }
        if (current.activeSoloLock != null) {
            return
        }

        soundManager.playMissionStart()
        val id = "solo_${UUID.randomUUID().toString().take(8)}"
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val entity = MissionEntity(
            id = id,
            title = cleanTitle,
            description = cleanDesc,
            fromName = current.displayName,
            type = MissionType.SOLO,
            status = MissionStatus.PENDING,
            targetLat = lat,
            targetLng = lng,
            locationLabel = locationLabel?.trim()?.takeIf { it.isNotEmpty() },
            radiusMeters = radiusMeters,
            createdAtMillis = nowWall
        )
        missionDao.upsert(entity)

        val lock = ActiveSoloLock(
            missionId = id,
            title = cleanTitle,
            description = cleanDesc,
            totalSeconds = safeDuration,
            endsAtMillis = nowWall + safeDuration * 1000L,
            hasGps = lat != null && lng != null,
            startedAtWallMillis = nowWall,
            startedAtElapsedRealtimeMillis = nowElapsed,
            lastObservedElapsedRealtimeMillis = nowElapsed
        )
        prefsRepo.updateProgress { it.copy(activeSoloLock = lock) }
    }

    suspend fun completeLockedSoloMission() {
        val current = prefsRepo.getSnapshot()
        val lock = current.activeSoloLock ?: return
        if (!GameRules.isSoloLockFinished(lock, System.currentTimeMillis(), SystemClock.elapsedRealtime())) return
        val mission = missionDao.getById(lock.missionId)
        if (mission != null) {
            missionCoordinator.completeMission(mission)
        } else {
            prefsRepo.updateProgress { it.copy(activeSoloLock = null) }
        }
    }

    suspend fun abandonLockedSoloMission() {
        soundManager.playTap()
        val current = prefsRepo.getSnapshot()
        val lock = current.activeSoloLock ?: return
        prefsRepo.updateProgress { it.copy(activeSoloLock = null) }
        missionDao.deleteById(lock.missionId)
        gpsFeedback.value = null
    }

    suspend fun openNavigationForLockedSolo() {
        val lock = prefsRepo.getSnapshot().activeSoloLock ?: return
        val mission = missionDao.getById(lock.missionId) ?: return
        missionCoordinator.openNavigation(mission)
    }

    suspend fun verifyGpsForLockedSolo() {
        val lock = prefsRepo.getSnapshot().activeSoloLock ?: return
        val mission = missionDao.getById(lock.missionId) ?: return
        missionCoordinator.verifyGpsForMission(mission)
    }
}
