package com.ggl.girlguylove.ui.feature

import android.app.Activity
import android.app.Application
import android.os.SystemClock
import com.ggl.girlguylove.R
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.data.local.MissionDao
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.PartnerMissionTemplate
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.location.LocationCheckResult
import com.ggl.girlguylove.location.LocationHelper
import com.ggl.girlguylove.play.PlayGamesManager
import com.ggl.girlguylove.ui.GpsVerificationFeedback
import com.ggl.girlguylove.ui.MissionPassedModal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import java.util.UUID

/**
 * Handles partner mission creation, GPS verification, atomic mission completion, and acknowledgment sharing.
 */
class MissionCoordinator(
    private val app: Application,
    private val missionDao: MissionDao,
    private val prefsRepo: PreferencesRepository,
    private val locationHelper: LocationHelper,
    private val playGames: PlayGamesManager,
    private val soundManager: GglSoundManager,
    private val gpsFeedback: MutableStateFlow<GpsVerificationFeedback?>,
    private val missionPassedModal: MutableStateFlow<MissionPassedModal?>,
    private val showDailyLimitDialog: MutableStateFlow<Boolean>,
    private val activityProvider: () -> Activity?,
    private val shareText: (String) -> Unit,
    private val emitToast: suspend (String) -> Unit,
    private val onEvaluateAchievements: suspend (Set<String>, PlayerProgress) -> Unit
) {
    private val completionMutex = Mutex()

    suspend fun createAndSendPartnerMission(
        title: String,
        description: String,
        lat: Double?,
        lng: Double?,
        locationLabel: String?,
        radiusMeters: Int
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        soundManager.playMissionStart()
        val progress = prefsRepo.getSnapshot()
        val senderName = progress.displayName
        val activeRel = progress.activeRelationship()
        val id = UUID.randomUUID().toString().take(8)
        val payload = DeepLinkPayload.MissionOffer(
            id = id,
            from = senderName,
            title = cleanTitle,
            desc = description.trim(),
            lat = lat,
            lng = lng,
            loc = locationLabel?.trim()?.takeIf { it.isNotEmpty() },
            rad = radiusMeters,
            relId = activeRel?.id
        )
        val url = DeepLinkCodec.encodeToUrl(payload)
        val shareBody = app.getString(R.string.sms_mission_body, senderName, cleanTitle, url)

        missionDao.upsert(
            MissionEntity(
                id = id,
                title = cleanTitle,
                description = description.trim(),
                fromName = senderName,
                type = MissionType.PARTNER,
                status = MissionStatus.SENT,
                targetLat = lat,
                targetLng = lng,
                locationLabel = payload.loc,
                radiusMeters = radiusMeters,
                shareUrl = shareBody,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        if (activeRel != null) {
            prefsRepo.updateProgress { p ->
                p.copy(missionRelationshipMap = p.missionRelationshipMap + (id to activeRel.id))
            }
        }
        shareText(shareBody)
    }

    suspend fun sendPartnerTemplateNow(template: PartnerMissionTemplate) {
        createAndSendPartnerMission(
            title = app.getString(template.titleRes),
            description = app.getString(template.descriptionRes),
            lat = null,
            lng = null,
            locationLabel = null,
            radiusMeters = GameRules.DEFAULT_GPS_RADIUS_METERS
        )
    }

    suspend fun challengeBroWithWorkout(template: WorkoutMissionTemplate) {
        createAndSendPartnerMission(
            title = app.getString(template.titleRes),
            description = app.getString(template.descriptionRes),
            lat = null,
            lng = null,
            locationLabel = null,
            radiusMeters = GameRules.DEFAULT_GPS_RADIUS_METERS
        )
    }

    fun openNavigation(mission: MissionEntity) {
        val lat = mission.targetLat ?: return
        val lng = mission.targetLng ?: return
        locationHelper.openMapsNavigation(lat, lng, mission.locationLabel ?: mission.title)
    }

    suspend fun verifyGpsForMission(mission: MissionEntity) {
        val targetLat = mission.targetLat ?: return
        val targetLng = mission.targetLng ?: return
        soundManager.playTap()
        when (val result = locationHelper.getCurrentLocation()) {
            is LocationCheckResult.PermissionMissing, is LocationCheckResult.Unavailable -> {
                gpsFeedback.value = GpsVerificationFeedback(
                    missionId = mission.id,
                    message = app.getString(R.string.gps_permission_needed),
                    isInRange = false
                )
            }
            is LocationCheckResult.Available -> {
                if (result.isMock) {
                    gpsFeedback.value = GpsVerificationFeedback(
                        missionId = mission.id,
                        message = app.getString(R.string.gps_mock_detected),
                        isInRange = false
                    )
                } else {
                    val distance = GameRules.distanceMeters(
                        result.latitude,
                        result.longitude,
                        targetLat,
                        targetLng
                    ).toInt()
                    val inRange = distance <= mission.radiusMeters
                    val msg = if (inRange) {
                        app.getString(R.string.gps_in_range)
                    } else {
                        app.getString(R.string.gps_out_of_range, distance, mission.radiusMeters)
                    }
                    gpsFeedback.value = GpsVerificationFeedback(
                        missionId = mission.id,
                        message = msg,
                        isInRange = inRange
                    )
                }
            }
        }
    }

    suspend fun completeMission(mission: MissionEntity) = completionMutex.withLock {
        val current = prefsRepo.getSnapshot()
        if (mission.id in current.redeemedMissionIds) {
            return@withLock
        }
        val lock = current.activeSoloLock
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        if (lock != null && lock.missionId == mission.id &&
            !GameRules.isSoloLockFinished(lock, nowWall, nowElapsed)
        ) {
            return@withLock
        }

        if (!GameRules.canCompleteMissionToday(current.completedTodayFor(current.role))) {
            soundManager.playTap()
            showDailyLimitDialog.value = true
            return@withLock
        }

        if (mission.targetLat != null && mission.targetLng != null) {
            when (val loc = locationHelper.getCurrentLocation()) {
                is LocationCheckResult.PermissionMissing, is LocationCheckResult.Unavailable -> {
                    emitToast(app.getString(R.string.gps_permission_needed))
                    return@withLock
                }
                is LocationCheckResult.Available -> {
                    if (loc.isMock) {
                        emitToast(app.getString(R.string.gps_mock_detected))
                        return@withLock
                    }
                    val dist = GameRules.distanceMeters(
                        loc.latitude,
                        loc.longitude,
                        mission.targetLat,
                        mission.targetLng
                    ).toInt()
                    if (dist > mission.radiusMeters) {
                        gpsFeedback.value = GpsVerificationFeedback(
                            missionId = mission.id,
                            message = app.getString(R.string.gps_out_of_range, dist, mission.radiusMeters),
                            isInRange = false
                        )
                        return@withLock
                    }
                }
            }
        }

        val linkedRelId = current.missionRelationshipMap[mission.id]
            ?: current.activeRelationship()?.id

        val ackSms = if (mission.type == MissionType.PARTNER) {
            val ackPayload = DeepLinkPayload.MissionAck(
                missionId = mission.id,
                title = mission.title,
                by = current.displayName,
                relId = linkedRelId
            )
            val ackUrl = DeepLinkCodec.encodeToUrl(ackPayload)
            app.getString(R.string.sms_ack_body, mission.title, ackUrl)
        } else {
            null
        }

        // Atomic status transition ensures double-taps cannot complete the same DB row twice
        val updatedRows = missionDao.markCompletedIfPending(
            id = mission.id,
            status = MissionStatus.COMPLETED,
            completedAt = System.currentTimeMillis(),
            ackUrl = ackSms
        )
        if (updatedRows == 0) {
            return@withLock
        }

        val isSolo = mission.type == MissionType.SOLO
        val hasGps = mission.targetLat != null && mission.targetLng != null
        val currentHour = LocalTime.now().hour
        val isNightOwl = currentHour >= 23 || currentHour < 5
        val nowMillis = System.currentTimeMillis()
        val todayKey = GameRules.todayKey()

        var earnedHeartReward = 0
        var loyaltyTriggered = false

        val updated = prefsRepo.updateProgress { p ->
            if (mission.id in p.redeemedMissionIds) return@updateProgress p
            val incremented = p.incrementCompletedToday(p.role)
            val activeModesTodayCount = incremented.completedMissionsTodayByRole.values.count { it > 0 }

            if (isSolo) {
                incremented.copy(
                    totalCompletedMissions = GameRules.safeAdd(p.totalCompletedMissions, 1),
                    soloMissionsCompleted = GameRules.safeAdd(p.soloMissionsCompleted, 1),
                    currencyBalance = GameRules.safeAdd(p.currencyBalance, GameRules.SOLO_CURRENCY_REWARD),
                    totalCurrencyEarned = GameRules.safeAdd(p.totalCurrencyEarned, GameRules.SOLO_CURRENCY_REWARD),
                    redeemedMissionIds = p.redeemedMissionIds + mission.id,
                    gpsMissionsCompleted = if (hasGps) GameRules.safeAdd(p.gpsMissionsCompleted, 1) else p.gpsMissionsCompleted,
                    bromanceWorkoutsCompleted = if (p.role == UserRole.BROMANCE) {
                        GameRules.safeAdd(p.bromanceWorkoutsCompleted, 1)
                    } else {
                        p.bromanceWorkoutsCompleted
                    },
                    hitDailyHatTrick = p.hitDailyHatTrick ||
                        incremented.completedTodayFor(p.role) >= GameRules.MAX_COMPLETED_MISSIONS_PER_DAY,
                    completedNightOwlMission = p.completedNightOwlMission || isNightOwl,
                    completedDoubleLifeDay = p.completedDoubleLifeDay || activeModesTodayCount >= 2,
                    activeSoloLock = if (p.activeSoloLock?.missionId == mission.id) null else p.activeSoloLock
                )
            } else {
                val targetRel = p.relationships.firstOrNull { it.id == linkedRelId } ?: p.activeRelationship()
                val loyalBonusActive = GameRules.hasLoyaltyBonus(p)
                val nextCompletedRel = (targetRel?.missionsCompleted ?: p.totalCompletedMissions) + 1
                loyaltyTriggered = loyalBonusActive && (nextCompletedRel % GameRules.LOYALTY_BONUS_MISSION_INTERVAL == 0)
                earnedHeartReward = GameRules.MISSION_HEART_REWARD + if (loyaltyTriggered) 1 else 0

                var nextState = incremented
                    .incrementRoleScore(p.role, earnedHeartReward)
                    .copy(
                        totalHearts = GameRules.safeAdd(p.totalHearts, earnedHeartReward),
                        totalCompletedMissions = GameRules.safeAdd(p.totalCompletedMissions, 1),
                        redeemedMissionIds = p.redeemedMissionIds + mission.id,
                        gpsMissionsCompleted = if (hasGps) GameRules.safeAdd(p.gpsMissionsCompleted, 1) else p.gpsMissionsCompleted,
                        bromanceWorkoutsCompleted = if (p.role == UserRole.BROMANCE) {
                            GameRules.safeAdd(p.bromanceWorkoutsCompleted, 1)
                        } else {
                            p.bromanceWorkoutsCompleted
                        },
                        hitDailyHatTrick = p.hitDailyHatTrick ||
                            incremented.completedTodayFor(p.role) >= GameRules.MAX_COMPLETED_MISSIONS_PER_DAY,
                        completedNightOwlMission = p.completedNightOwlMission || isNightOwl,
                        completedDoubleLifeDay = p.completedDoubleLifeDay || activeModesTodayCount >= 2,
                        activeSoloLock = if (p.activeSoloLock?.missionId == mission.id) null else p.activeSoloLock
                    )

                if (targetRel != null) {
                    val updatedRel = GameRules.recordRelationshipActivity(targetRel, nowMillis, todayKey).copy(
                        hearts = GameRules.safeAdd(targetRel.hearts, earnedHeartReward),
                        missionsCompleted = GameRules.safeAdd(targetRel.missionsCompleted, 1)
                    )
                    nextState = nextState.withUpdatedRelationship(updatedRel)
                    if (loyalBonusActive) {
                        nextState = nextState.copy(
                            maxLoyalStreakDays = maxOf(nextState.maxLoyalStreakDays, updatedRel.currentStreakDays)
                        )
                    }
                }
                nextState
            }
        }

        val effectiveMode = if (isSolo) {
            updated.role
        } else {
            updated.relationships.firstOrNull { it.id == linkedRelId }?.mode
                ?: updated.activeRelationship()?.mode
                ?: updated.role
        }

        gpsFeedback.value = null
        soundManager.playMissionPassed(GameRules.missionPassedSoundFor(effectiveMode, isSolo))
        val rewardText = when {
            isSolo -> app.getString(R.string.mission_passed_currency_reward)
            loyaltyTriggered -> app.getString(R.string.mission_passed_loyalty_reward, earnedHeartReward)
            else -> app.getString(R.string.mission_passed_reward)
        }
        missionPassedModal.value = MissionPassedModal(
            missionTitle = mission.title,
            ackSmsText = ackSms,
            rewardText = rewardText,
            isLoyaltyBonus = loyaltyTriggered,
            artwork = GameRules.missionPassedArtworkFor(effectiveMode, isSolo)
        )

        playGames.submitRoleScore(activityProvider(), updated.role, updated.scoreFor(updated.role))
        onEvaluateAchievements(current.unlockedAchievementIds, updated)
    }
}
