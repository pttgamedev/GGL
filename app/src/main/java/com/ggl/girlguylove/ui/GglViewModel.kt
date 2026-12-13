package com.ggl.girlguylove.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ggl.girlguylove.BuildConfig
import com.ggl.girlguylove.GglApplication
import com.ggl.girlguylove.R
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.AppLanguage
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.PartnerMissionLibrary
import com.ggl.girlguylove.domain.PartnerMissionTemplate
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.RadioStation
import com.ggl.girlguylove.domain.Relationship
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.domain.SoloMissionLibrary
import com.ggl.girlguylove.domain.SoloMissionTemplate
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.domain.WorkoutMissionLibrary
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.location.LocationCheckResult
import com.ggl.girlguylove.play.BillingActionKind
import com.ggl.girlguylove.play.FlowerPurchaseOutcome
import com.ggl.girlguylove.share.SmsShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalTime
import java.util.UUID

data class GpsVerificationFeedback(
    val missionId: String,
    val message: String,
    val isInRange: Boolean
)

data class MissionPassedModal(
    val missionTitle: String,
    val ackSmsText: String?,
    val rewardText: String,
    val isLoyaltyBonus: Boolean = false
)

data class BouquetRevealModal(
    val quantity: Int,
    val note: String,
    val giftKind: GiftKind,
    val isSelfGift: Boolean,
    val giftSmsText: String?
)

data class JewelryRevealModal(
    val tier: JewelryTier,
    val partnerName: String,
    val note: String,
    val giftShareText: String?
)

data class InsufficientCoinsModal(
    val requiredCoins: Int,
    val currentCoins: Int,
    val itemLabel: String
)

data class GglUiState(
    val progress: PlayerProgress = PlayerProgress(),
    val missions: List<MissionEntity> = emptyList(),
    val flowers: List<FlowerRecordEntity> = emptyList(),
    val soloSuggestions: List<SoloMissionTemplate> = emptyList(),
    val workoutSuggestions: List<WorkoutMissionTemplate> = emptyList(),
    val partnerIdeas: List<PartnerMissionTemplate> = emptyList(),
    val familyIdeas: List<PartnerMissionTemplate> = emptyList(),
    val incomingPayload: DeepLinkPayload? = null,
    val missionPassedModal: MissionPassedModal? = null,
    val bouquetRevealModal: BouquetRevealModal? = null,
    val jewelryRevealModal: JewelryRevealModal? = null,
    val insufficientCoinsModal: InsufficientCoinsModal? = null,
    val gpsFeedback: GpsVerificationFeedback? = null,
    val prefillFlowerQty: Int? = null,
    val showDailyLimitDialog: Boolean = false,
    val isPlayGamesConfigured: Boolean = false,
    val isBillingConfigured: Boolean = false
)

class GglViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GglApplication
    private val missionDao = app.database.missionDao()
    private val flowerDao = app.database.flowerDao()
    private val prefsRepo = app.preferencesRepository
    private val playGames = app.playGamesManager
    private val billing = app.playBillingManager
    private val locationHelper = app.locationHelper
    private val soundManager = app.soundManager

    private val soloShuffleOffset = MutableStateFlow(0)
    private val workoutShuffleOffset = MutableStateFlow(0)
    private val partnerIdeaShuffleOffset = MutableStateFlow(0)
    private val familyIdeaShuffleOffset = MutableStateFlow(0)
    private val incomingPayload = MutableStateFlow<DeepLinkPayload?>(null)
    private val missionPassedModal = MutableStateFlow<MissionPassedModal?>(null)
    private val bouquetRevealModal = MutableStateFlow<BouquetRevealModal?>(null)
    private val jewelryRevealModal = MutableStateFlow<JewelryRevealModal?>(null)
    private val insufficientCoinsModal = MutableStateFlow<InsufficientCoinsModal?>(null)
    private val gpsFeedback = MutableStateFlow<GpsVerificationFeedback?>(null)
    private val prefillFlowerQty = MutableStateFlow<Int?>(null)
    private val showDailyLimitDialog = MutableStateFlow(false)

    private var pendingFlowerNote: String = ""
    private var pendingFlowerIsSelf: Boolean = false
    private var pendingStreakRestoreRelId: String? = null
    private var currentActivityProvider: () -> Activity? = { null }

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _navigateToFlowersEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val navigateToFlowersEvent = _navigateToFlowersEvent.asSharedFlow()

    private data class DailySuggestions(
        val solo: List<SoloMissionTemplate>,
        val workout: List<WorkoutMissionTemplate>,
        val partner: List<PartnerMissionTemplate>,
        val family: List<PartnerMissionTemplate>
    )

    private val suggestionsFlow = combine(
        soloShuffleOffset,
        workoutShuffleOffset,
        partnerIdeaShuffleOffset,
        familyIdeaShuffleOffset
    ) { soloOffset, woOffset, partnerOffset, familyOffset ->
        val dayKey = GameRules.todayKey()
        DailySuggestions(
            solo = SoloMissionLibrary.dailySuggestions(dayKey, soloOffset),
            workout = WorkoutMissionLibrary.dailyWorkouts(dayKey, woOffset),
            partner = PartnerMissionLibrary.dailyIdeas(dayKey, partnerOffset),
            family = PartnerMissionLibrary.dailyFamilyIdeas(dayKey, familyOffset)
        )
    }

    val uiState: StateFlow<GglUiState> = combine(
        prefsRepo.progressFlow,
        missionDao.observeAll(),
        flowerDao.observeAll(),
        suggestionsFlow
    ) { progress, missions, flowers, suggestions ->
        soundManager.isEnabled = progress.soundEnabled
        GglUiState(
            progress = progress,
            missions = missions,
            flowers = flowers,
            soloSuggestions = suggestions.solo,
            workoutSuggestions = suggestions.workout,
            partnerIdeas = suggestions.partner,
            familyIdeas = suggestions.family,
            isPlayGamesConfigured = playGames.isConfigured(),
            isBillingConfigured = AppConfig.isBillingConfigured()
        )
    }.combine(incomingPayload) { state, incoming ->
        state.copy(incomingPayload = incoming)
    }.combine(missionPassedModal) { state, passed ->
        state.copy(missionPassedModal = passed)
    }.combine(bouquetRevealModal) { state, bouquet ->
        state.copy(bouquetRevealModal = bouquet)
    }.combine(jewelryRevealModal) { state, jewelry ->
        state.copy(jewelryRevealModal = jewelry)
    }.combine(insufficientCoinsModal) { state, insuff ->
        state.copy(insufficientCoinsModal = insuff)
    }.combine(gpsFeedback) { state, gps ->
        state.copy(gpsFeedback = gps)
    }.combine(prefillFlowerQty) { state, prefill ->
        state.copy(prefillFlowerQty = prefill)
    }.combine(showDailyLimitDialog) { state, showLimit ->
        state.copy(showDailyLimitDialog = showLimit)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GglUiState()
    )

    init {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val current = prefsRepo.getSnapshot()
            missionDao.deleteStalePendingByType(
                type = MissionType.SOLO,
                status = MissionStatus.PENDING,
                keepId = current.activeSoloLock?.missionId ?: ""
            )
            // Normalize expired 48h streaks on startup
            val normalizedRels = current.relationships.map {
                GameRules.normalizeRelationshipStreak(it, now)
            }
            if (normalizedRels != current.relationships) {
                prefsRepo.updateProgress { p ->
                    p.copy(relationships = p.relationships.map { GameRules.normalizeRelationshipStreak(it, now) })
                }
            }
        }
        viewModelScope.launch {
            billing.events.collect { outcome ->
                handleBillingOutcome(outcome)
            }
        }
    }

    fun attachActivityProvider(provider: () -> Activity?) {
        currentActivityProvider = provider
    }

    fun completeOnboarding(
        displayName: String,
        role: UserRole,
        enabledExtraModes: Set<UserRole> = emptySet()
    ) {
        val cleanName = displayName.trim().ifBlank { "Player" }
        val sanitizedExtras = enabledExtraModes.filter { it.isExtraMode }.toSet() +
            if (role.isExtraMode) setOf(role) else emptySet()
        soundManager.playTap()
        viewModelScope.launch {
            prefsRepo.updateProgress {
                val nextPrimary = if (role == UserRole.GIRL || role == UserRole.GUY) {
                    role
                } else {
                    it.primaryGenderRole
                }
                it.copy(
                    onboardingCompleted = true,
                    displayName = cleanName,
                    role = role,
                    primaryGenderRole = nextPrimary,
                    enabledExtraModes = sanitizedExtras
                )
            }
        }
    }

    fun updateProfileSettings(
        displayName: String,
        role: UserRole,
        themeChoice: ThemeChoice,
        appLanguage: AppLanguage = AppLanguage.SYSTEM,
        soundEnabled: Boolean,
        enabledExtraModes: Set<UserRole>
    ) {
        val cleanName = displayName.trim().ifBlank { "Player" }
        val sanitizedExtras = enabledExtraModes.filter { it.isExtraMode }.toSet()
        soundManager.isEnabled = soundEnabled
        soundManager.playTap()
        viewModelScope.launch {
            prefsRepo.updateProgress { p ->
                val nextPrimary = if (role == UserRole.GIRL || role == UserRole.GUY) {
                    role
                } else {
                    p.effectivePrimaryGender()
                }
                val effectiveRole = if (role.isExtraMode && role !in sanitizedExtras) {
                    nextPrimary
                } else {
                    role
                }
                p.copy(
                    displayName = cleanName,
                    role = effectiveRole,
                    primaryGenderRole = nextPrimary,
                    themeChoice = themeChoice,
                    appLanguage = appLanguage,
                    soundEnabled = soundEnabled,
                    enabledExtraModes = sanitizedExtras
                )
            }
        }
    }

    fun shuffleSoloSuggestions() {
        soundManager.playTap()
        soloShuffleOffset.value += 1
    }

    fun shuffleWorkouts() {
        soundManager.playTap()
        workoutShuffleOffset.value += 1
    }

    fun shufflePartnerIdeas() {
        soundManager.playTap()
        partnerIdeaShuffleOffset.value += 1
    }

    fun shuffleFamilyIdeas() {
        soundManager.playTap()
        familyIdeaShuffleOffset.value += 1
    }

    fun sendPartnerTemplateNow(template: PartnerMissionTemplate) {
        val title = app.getString(template.titleRes)
        val desc = app.getString(template.descriptionRes)
        createAndSendPartnerMission(title, desc, null, null, null, GameRules.DEFAULT_GPS_RADIUS_METERS)
    }

    fun acceptSoloTemplate(template: SoloMissionTemplate) {
        val title = app.getString(template.titleRes)
        val desc = app.getString(template.descriptionRes)
        createCustomSoloMission(
            title = title,
            description = desc,
            lat = null,
            lng = null,
            locationLabel = null,
            radiusMeters = GameRules.DEFAULT_GPS_RADIUS_METERS,
            durationSeconds = template.durationSeconds
        )
    }

    fun acceptWorkoutTemplate(template: WorkoutMissionTemplate) {
        val title = app.getString(template.titleRes)
        val desc = app.getString(template.descriptionRes)
        createCustomSoloMission(
            title = title,
            description = desc,
            lat = null,
            lng = null,
            locationLabel = null,
            radiusMeters = GameRules.DEFAULT_GPS_RADIUS_METERS,
            durationSeconds = template.durationSeconds
        )
    }

    fun challengeBroWithWorkout(template: WorkoutMissionTemplate) {
        val title = app.getString(template.titleRes)
        val desc = app.getString(template.descriptionRes)
        createAndSendPartnerMission(title, desc, null, null, null, GameRules.DEFAULT_GPS_RADIUS_METERS)
    }

    fun createCustomSoloMission(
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

        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            if (!GameRules.canCompleteMissionToday(current.completedTodayFor(current.role))) {
                soundManager.playTap()
                showDailyLimitDialog.value = true
                return@launch
            }
            if (current.activeSoloLock != null) {
                return@launch
            }

            soundManager.playMissionStart()
            val id = "solo_${UUID.randomUUID().toString().take(8)}"
            val now = System.currentTimeMillis()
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
                createdAtMillis = now
            )
            missionDao.upsert(entity)

            val lock = ActiveSoloLock(
                missionId = id,
                title = cleanTitle,
                description = cleanDesc,
                totalSeconds = safeDuration,
                endsAtMillis = now + safeDuration * 1000L,
                hasGps = lat != null && lng != null
            )
            prefsRepo.updateProgress { it.copy(activeSoloLock = lock) }
        }
    }

    fun completeLockedSoloMission() {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val lock = current.activeSoloLock ?: return@launch
            if (!GameRules.isSoloLockFinished(lock, System.currentTimeMillis())) return@launch
            val mission = missionDao.getById(lock.missionId)
            if (mission != null) {
                completeMission(mission)
            } else {
                prefsRepo.updateProgress { it.copy(activeSoloLock = null) }
            }
        }
    }

    fun abandonLockedSoloMission() {
        soundManager.playTap()
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val lock = current.activeSoloLock ?: return@launch
            prefsRepo.updateProgress { it.copy(activeSoloLock = null) }
            missionDao.deleteById(lock.missionId)
            gpsFeedback.value = null
        }
    }

    fun openNavigationForLockedSolo() {
        viewModelScope.launch {
            val lock = prefsRepo.getSnapshot().activeSoloLock ?: return@launch
            val mission = missionDao.getById(lock.missionId) ?: return@launch
            openNavigation(mission)
        }
    }

    fun verifyGpsForLockedSolo() {
        viewModelScope.launch {
            val lock = prefsRepo.getSnapshot().activeSoloLock ?: return@launch
            val mission = missionDao.getById(lock.missionId) ?: return@launch
            verifyGpsForMission(mission)
        }
    }

    fun createAndSendPartnerMission(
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
        val progress = uiState.value.progress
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

        viewModelScope.launch {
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
        }
        shareText(shareBody)
    }

    fun shareExistingMissionSms(mission: MissionEntity) {
        val shareBody = mission.shareUrl ?: return
        shareText(shareBody)
    }

    fun shareExistingAckSms(mission: MissionEntity) {
        val shareBody = mission.ackUrl ?: return
        shareText(shareBody)
    }

    fun openNavigation(mission: MissionEntity) {
        val lat = mission.targetLat ?: return
        val lng = mission.targetLng ?: return
        locationHelper.openMapsNavigation(lat, lng, mission.locationLabel ?: mission.title)
    }

    fun verifyGpsForMission(mission: MissionEntity) {
        val targetLat = mission.targetLat ?: return
        val targetLng = mission.targetLng ?: return
        soundManager.playTap()
        viewModelScope.launch {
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
    }

    fun completeMission(mission: MissionEntity) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val lock = current.activeSoloLock
            if (lock != null && lock.missionId == mission.id &&
                !GameRules.isSoloLockFinished(lock, System.currentTimeMillis())
            ) {
                return@launch
            }

            if (!GameRules.canCompleteMissionToday(current.completedTodayFor(current.role))) {
                soundManager.playTap()
                showDailyLimitDialog.value = true
                return@launch
            }

            if (mission.targetLat != null && mission.targetLng != null) {
                when (val loc = locationHelper.getCurrentLocation()) {
                    is LocationCheckResult.PermissionMissing, is LocationCheckResult.Unavailable -> {
                        _toastMessages.emit(app.getString(R.string.gps_permission_needed))
                        return@launch
                    }
                    is LocationCheckResult.Available -> {
                        if (loc.isMock) {
                            _toastMessages.emit(app.getString(R.string.gps_mock_detected))
                            return@launch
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
                            return@launch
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

            missionDao.markCompleted(
                id = mission.id,
                status = MissionStatus.COMPLETED,
                completedAt = System.currentTimeMillis(),
                ackUrl = ackSms
            )

            val isSolo = mission.type == MissionType.SOLO
            val hasGps = mission.targetLat != null && mission.targetLng != null
            val currentHour = LocalTime.now().hour
            val isNightOwl = currentHour >= 23 || currentHour < 5
            val nowMillis = System.currentTimeMillis()
            val todayKey = GameRules.todayKey()

            var earnedHeartReward = 0
            var loyaltyTriggered = false

            val updated = prefsRepo.updateProgress { p ->
                val incremented = p.incrementCompletedToday(p.role)
                val activeModesTodayCount = incremented.completedMissionsTodayByRole.values.count { it > 0 }

                if (isSolo) {
                    incremented.copy(
                        totalCompletedMissions = p.totalCompletedMissions + 1,
                        soloMissionsCompleted = p.soloMissionsCompleted + 1,
                        currencyBalance = p.currencyBalance + GameRules.SOLO_CURRENCY_REWARD,
                        totalCurrencyEarned = p.totalCurrencyEarned + GameRules.SOLO_CURRENCY_REWARD,
                        redeemedMissionIds = p.redeemedMissionIds + mission.id,
                        gpsMissionsCompleted = if (hasGps) p.gpsMissionsCompleted + 1 else p.gpsMissionsCompleted,
                        bromanceWorkoutsCompleted = if (p.role == UserRole.BROMANCE) {
                            p.bromanceWorkoutsCompleted + 1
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
                            totalHearts = p.totalHearts + earnedHeartReward,
                            totalCompletedMissions = p.totalCompletedMissions + 1,
                            redeemedMissionIds = p.redeemedMissionIds + mission.id,
                            gpsMissionsCompleted = if (hasGps) p.gpsMissionsCompleted + 1 else p.gpsMissionsCompleted,
                            bromanceWorkoutsCompleted = if (p.role == UserRole.BROMANCE) {
                                p.bromanceWorkoutsCompleted + 1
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
                            hearts = targetRel.hearts + earnedHeartReward,
                            missionsCompleted = targetRel.missionsCompleted + 1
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

            gpsFeedback.value = null
            soundManager.playMissionPassed()
            val rewardText = when {
                isSolo -> app.getString(R.string.mission_passed_currency_reward)
                loyaltyTriggered -> app.getString(R.string.mission_passed_loyalty_reward, earnedHeartReward)
                else -> app.getString(R.string.mission_passed_reward)
            }
            missionPassedModal.value = MissionPassedModal(
                missionTitle = mission.title,
                ackSmsText = ackSms,
                rewardText = rewardText,
                isLoyaltyBonus = loyaltyTriggered
            )

            val activity = currentActivityProvider()
            playGames.submitRoleScore(activity, updated.role, updated.scoreFor(updated.role))
            evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
        }
    }

    fun dismissMissionPassedModal() {
        missionPassedModal.value = null
    }

    fun sendMissionAckSms(smsText: String) {
        shareText(smsText)
    }

    // --- Relationship Creation, Pairing, Streaks & Jewelry ---

    fun createRelationshipAndInvite(
        partnerName: String,
        kind: RelationshipKind = RelationshipKind.PARTNER,
        myFamilyRole: FamilyMemberRole = FamilyMemberRole.NONE,
        targetMode: UserRole? = null
    ) {
        val cleanName = partnerName.trim().ifBlank { return }
        soundManager.playTap()
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val relId = "rel_${UUID.randomUUID().toString().take(8)}"
            val now = System.currentTimeMillis()
            val relMode = when {
                targetMode == UserRole.GIRL || targetMode == UserRole.GUY -> current.effectivePrimaryGender()
                targetMode != null -> targetMode
                kind.isFamily || current.role == UserRole.FAMILY -> UserRole.FAMILY
                current.role == UserRole.BROMANCE -> UserRole.BROMANCE
                current.role == UserRole.GAY -> UserRole.GAY
                else -> current.effectivePrimaryGender()
            }
            val effectiveKind = when {
                kind.isFamily || relMode == UserRole.FAMILY ->
                    if (kind.isFamily) kind else RelationshipKind.PARENT_CHILD
                relMode == UserRole.BROMANCE -> RelationshipKind.BROMANCE
                else -> RelationshipKind.PARTNER
            }
            val effectiveFamRole = if (effectiveKind.isFamily) {
                if (myFamilyRole != FamilyMemberRole.NONE) myFamilyRole
                else if (effectiveKind == RelationshipKind.STEPPARENT) FamilyMemberRole.STEPDAD
                else FamilyMemberRole.PARENT
            } else {
                FamilyMemberRole.NONE
            }
            val newRel = Relationship(
                id = relId,
                partnerName = cleanName,
                mode = relMode,
                kind = effectiveKind,
                myFamilyRole = effectiveFamRole,
                paired = false,
                createdAtMillis = now
            )
            val prevAchieved = current.unlockedAchievementIds
            val updated = prefsRepo.updateProgress { p ->
                val nextExtras = if (relMode.isExtraMode) {
                    p.enabledExtraModes.filter { it.isExtraMode }.toSet() + relMode
                } else {
                    p.enabledExtraModes
                }
                p.copy(
                    role = relMode,
                    enabledExtraModes = nextExtras
                ).withUpdatedRelationship(newRel)
                    .setActiveRelationship(relId, relMode)
            }
            val payload = DeepLinkPayload.PairInvite(
                relId = relId,
                from = current.displayName,
                fromRole = relMode.name,
                relKind = effectiveKind.name,
                fromFamilyRole = effectiveFamRole.name
            )
            val url = DeepLinkCodec.encodeToUrl(payload)
            val msg = app.getString(R.string.sms_pair_invite_body, current.displayName, url)
            shareText(msg)
            evaluateAndRecordAchievements(prevAchieved, updated)
        }
    }

    fun selectActiveRelationship(relId: String) {
        soundManager.playTap()
        viewModelScope.launch {
            prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                val nextRole = if (target.mode == UserRole.GIRL || target.mode == UserRole.GUY) {
                    p.effectivePrimaryGender()
                } else {
                    target.mode
                }
                val nextExtras = if (nextRole.isExtraMode) {
                    p.enabledExtraModes.filter { it.isExtraMode }.toSet() + nextRole
                } else {
                    p.enabledExtraModes
                }
                p.copy(
                    role = nextRole,
                    enabledExtraModes = nextExtras
                ).setActiveRelationship(relId, nextRole)
            }
        }
    }

    fun setRelationshipAvatar(relId: String, uri: Uri) {
        soundManager.playTap()
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    var sampleSize = 1
                    while (maxDim / sampleSize > 1024) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val decoded = app.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    } ?: return@runCatching null

                    val largest = maxOf(decoded.width, decoded.height)
                    val finalBmp = if (largest > 512) {
                        val ratio = 512f / largest.toFloat()
                        val scaled = Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * ratio).toInt().coerceAtLeast(1),
                            (decoded.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                        if (scaled != decoded) decoded.recycle()
                        scaled
                    } else {
                        decoded
                    }

                    val dir = File(app.filesDir, "rel_avatars").apply { mkdirs() }
                    dir.listFiles { f -> f.name.startsWith("${relId}_") }?.forEach { it.delete() }
                    val outFile = File(dir, "${relId}_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(outFile).use { fos ->
                        finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    finalBmp.recycle()
                    outFile.absolutePath
                }.getOrNull()
            }

            if (savedPath != null) {
                prefsRepo.updateProgress { p ->
                    val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                    p.withUpdatedRelationship(target.copy(avatarPath = savedPath))
                }
                _toastMessages.emit(app.getString(R.string.msg_avatar_updated))
            } else {
                _toastMessages.emit(app.getString(R.string.msg_avatar_failed))
            }
        }
    }

    fun restoreStreakWithCurrency(relId: String) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val rel = current.relationships.firstOrNull { it.id == relId } ?: return@launch
            if (rel.brokenStreakDays <= 0) return@launch
            if (current.currencyBalance < GameRules.STREAK_RESTORE_CURRENCY_COST) {
                insufficientCoinsModal.value = InsufficientCoinsModal(
                    requiredCoins = GameRules.STREAK_RESTORE_CURRENCY_COST,
                    currentCoins = current.currencyBalance,
                    itemLabel = app.getString(R.string.item_streak_restore)
                )
                return@launch
            }
            val now = System.currentTimeMillis()
            val today = GameRules.todayKey()
            val updated = prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                val restored = GameRules.restoreBrokenStreak(target, now, today)
                p.copy(
                    currencyBalance = (p.currencyBalance - GameRules.STREAK_RESTORE_CURRENCY_COST).coerceAtLeast(0),
                    totalStreaksRestored = p.totalStreaksRestored + 1
                ).withUpdatedRelationship(restored)
            }
            soundManager.playBouquetReveal()
            _toastMessages.emit(app.getString(R.string.msg_streak_restored))
            evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
        }
    }

    fun setRelationshipHidden(relId: String, hidden: Boolean) {
        viewModelScope.launch {
            soundManager.playTap()
            prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                var next = p.withUpdatedRelationship(target.copy(hidden = hidden))
                if (hidden) {
                    val fallbackVisible = next.relationshipsForMode(target.mode)
                        .firstOrNull { !it.hidden && it.id != relId }
                    val updatedMap = if (fallbackVisible != null) {
                        if (target.mode == UserRole.GIRL || target.mode == UserRole.GUY) {
                            next.activeRelationshipIdByMode +
                                (UserRole.GIRL to fallbackVisible.id) +
                                (UserRole.GUY to fallbackVisible.id)
                        } else {
                            next.activeRelationshipIdByMode + (target.mode to fallbackVisible.id)
                        }
                    } else {
                        next.activeRelationshipIdByMode.filterValues { it != relId }
                    }
                    next = next.copy(activeRelationshipIdByMode = updatedMap)
                } else {
                    next = next.setActiveRelationship(relId, target.mode)
                }
                next
            }
            _toastMessages.emit(
                app.getString(if (hidden) R.string.msg_rel_hidden else R.string.msg_rel_unhidden)
            )
        }
    }

    fun renameRelationship(relId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            soundManager.playTap()
            prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                p.withUpdatedRelationship(target.copy(partnerName = clean))
            }
            _toastMessages.emit(app.getString(R.string.msg_rel_renamed))
        }
    }

    fun requestRelationshipDeletion(relId: String) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val rel = current.relationships.firstOrNull { it.id == relId } ?: return@launch
            val now = System.currentTimeMillis()
            val requestedAt = if (rel.deletionRequestedAtMillis > 0L) rel.deletionRequestedAtMillis else now
            prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                p.withUpdatedRelationship(target.copy(deletionRequestedAtMillis = requestedAt))
            }
            val payload = DeepLinkPayload.EndRelationshipRequest(
                relId = rel.id,
                from = current.displayName
            )
            val url = DeepLinkCodec.encodeToUrl(payload)
            shareText(app.getString(R.string.sms_end_rel_request_body, url))
            _toastMessages.emit(app.getString(R.string.msg_rel_delete_requested))
        }
    }

    fun cancelRelationshipDeletion(relId: String) {
        viewModelScope.launch {
            soundManager.playTap()
            prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                p.withUpdatedRelationship(
                    target.copy(
                        deletionRequestedAtMillis = 0L,
                        deletionConfirmedByPartner = false
                    )
                )
            }
            _toastMessages.emit(app.getString(R.string.msg_rel_delete_cancelled))
        }
    }

    fun finalizeRelationshipDeletion(relId: String) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val rel = current.relationships.firstOrNull { it.id == relId } ?: return@launch
            val now = System.currentTimeMillis()
            if (!GameRules.canFinalizeRelationshipDeletion(rel, now)) {
                _toastMessages.emit(app.getString(R.string.msg_rel_delete_not_ready))
                return@launch
            }
            rel.avatarPath?.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { File(path).delete() }
            }
            val updated = prefsRepo.updateProgress { p ->
                val remaining = p.relationships.filterNot { it.id == relId }
                val cleanedActiveMap = p.activeRelationshipIdByMode.filterValues { it != relId }
                val cleanedMissionMap = p.missionRelationshipMap.filterValues { it != relId }
                p.copy(
                    relationships = remaining,
                    activeRelationshipIdByMode = cleanedActiveMap,
                    missionRelationshipMap = cleanedMissionMap
                )
            }
            soundManager.playTap()
            _toastMessages.emit(app.getString(R.string.msg_rel_deleted))
            evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
        }
    }

    fun restoreStreakWithEuro(relId: String) {
        pendingStreakRestoreRelId = relId
        billing.launchStreakRestorePurchase(currentActivityProvider())
    }

    fun dismissInsufficientCoinsModal() {
        insufficientCoinsModal.value = null
    }

    fun buyCurrencyPack10(packs: Int = 1) {
        insufficientCoinsModal.value = null
        billing.launchCurrencyPackPurchase(currentActivityProvider(), packs)
    }

    fun purchaseSupportDev5Eur() {
        soundManager.playTap()
        billing.launchSupportDevPurchase(currentActivityProvider())
    }

    fun buyJewelry(tier: JewelryTier, note: String) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val rel = current.activeRelationship() ?: run {
                _toastMessages.emit(app.getString(R.string.msg_need_relationship))
                return@launch
            }
            if (tier in rel.ownedJewelry ||
                maxOf(rel.currentStreakDays, rel.bestStreakDays) < tier.streakDaysRequired
            ) {
                return@launch
            }
            if (current.currencyBalance < tier.currencyCost) {
                insufficientCoinsModal.value = InsufficientCoinsModal(
                    requiredCoins = tier.currencyCost,
                    currentCoins = current.currencyBalance,
                    itemLabel = app.getString(tier.titleRes)
                )
                return@launch
            }
            val cleanNote = note.trim()
            val orderId = "jew_${UUID.randomUUID().toString().take(8)}"
            val now = System.currentTimeMillis()
            val today = GameRules.todayKey()

            val updated = prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == rel.id } ?: return@updateProgress p
                val nextRel = GameRules.recordRelationshipActivity(target, now, today).copy(
                    ownedJewelry = target.ownedJewelry + tier
                )
                var nextState = p.copy(
                    currencyBalance = (p.currencyBalance - tier.currencyCost).coerceAtLeast(0),
                    redeemedFlowerIds = p.redeemedFlowerIds + orderId
                ).withUpdatedRelationship(nextRel)
                if (GameRules.hasLoyaltyBonus(nextState)) {
                    nextState = nextState.copy(
                        maxLoyalStreakDays = maxOf(nextState.maxLoyalStreakDays, nextRel.currentStreakDays)
                    )
                }
                nextState
            }

            val payload = DeepLinkPayload.JewelryGift(
                orderId = orderId,
                relId = rel.id,
                from = current.displayName,
                tier = tier.name,
                note = cleanNote
            )
            val url = DeepLinkCodec.encodeToUrl(payload)
            val tierTitle = app.getString(tier.titleRes)
            val shareMsg = app.getString(R.string.sms_jewelry_gift_body, current.displayName, tierTitle, url)

            soundManager.playBouquetReveal()
            jewelryRevealModal.value = JewelryRevealModal(
                tier = tier,
                partnerName = rel.partnerName,
                note = cleanNote,
                giftShareText = shareMsg
            )
            evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
        }
    }

    fun shareJewelryGiftSms(shareTextBody: String) {
        shareText(shareTextBody)
    }

    fun dismissJewelryReveal() {
        jewelryRevealModal.value = null
    }

    // --- Flowers & Pints ---

    fun buyDigitalGift(quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) {
        val current = uiState.value.progress
        val activeRel = current.activeRelationship()
        val unlocked = GameRules.isFlowersUnlocked(
            current.role,
            current.totalCompletedMissions,
            current.girlGivenConfirmedMissions,
            activeRel
        )
        if (!unlocked) return
        if (!GameRules.canBuyFlowersToday(current.flowerPurchasesToday)) return

        pendingFlowerNote = note.trim()
        pendingFlowerIsSelf = isSelfGift
        billing.launchGiftPurchase(currentActivityProvider(), quantity, giftKind)
    }

    fun buyDigitalGiftWithCoins(quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val activeRel = current.activeRelationship()
            val unlocked = GameRules.isFlowersUnlocked(
                current.role,
                current.totalCompletedMissions,
                current.girlGivenConfirmedMissions,
                activeRel
            )
            if (!unlocked || !GameRules.canBuyFlowersToday(current.flowerPurchasesToday)) return@launch
            val cost = GameRules.currencyCostForGifts(quantity)
            if (!GameRules.canBuyWithCoins(current.currencyBalance, quantity)) {
                val itemName = app.getString(
                    if (giftKind == GiftKind.PINT) R.string.subtab_pints else R.string.subtab_gifts
                )
                insufficientCoinsModal.value = InsufficientCoinsModal(
                    requiredCoins = cost,
                    currentCoins = current.currencyBalance,
                    itemLabel = "$quantity × $itemName"
                )
                return@launch
            }
            val orderId = "coin_${UUID.randomUUID().toString().take(8)}"
            grantPurchasedGift(
                orderId = orderId,
                quantity = quantity,
                note = note.trim(),
                giftKind = giftKind,
                isSelfGift = isSelfGift,
                currencySpent = cost
            )
        }
    }

    private suspend fun handleBillingOutcome(outcome: FlowerPurchaseOutcome) {
        when (outcome) {
            is FlowerPurchaseOutcome.Cancelled -> {
                pendingStreakRestoreRelId = null
                _toastMessages.emit(app.getString(R.string.msg_billing_cancelled))
            }
            is FlowerPurchaseOutcome.Failed -> {
                pendingStreakRestoreRelId = null
                _toastMessages.emit(app.getString(R.string.msg_billing_error, outcome.message))
            }
            is FlowerPurchaseOutcome.Success -> {
                when (outcome.actionKind) {
                    BillingActionKind.CURRENCY_PACK_10 -> {
                        val current = prefsRepo.getSnapshot()
                        val addedCoins = outcome.quantity.coerceAtLeast(1) * GameRules.CURRENCY_PACK_SIZE
                        val updated = prefsRepo.updateProgress { p ->
                            p.copy(
                                currencyBalance = p.currencyBalance + addedCoins,
                                totalCurrencyEarned = p.totalCurrencyEarned + addedCoins
                            )
                        }
                        soundManager.playTap()
                        _toastMessages.emit(app.getString(R.string.msg_currency_pack_added, addedCoins))
                        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                    }
                    BillingActionKind.STREAK_RESTORE -> {
                        val relId = pendingStreakRestoreRelId ?: prefsRepo.getSnapshot().activeRelationship()?.id
                        pendingStreakRestoreRelId = null
                        if (relId != null) {
                            val current = prefsRepo.getSnapshot()
                            val now = System.currentTimeMillis()
                            val today = GameRules.todayKey()
                            val updated = prefsRepo.updateProgress { p ->
                                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                                p.copy(totalStreaksRestored = p.totalStreaksRestored + 1)
                                    .withUpdatedRelationship(GameRules.restoreBrokenStreak(target, now, today))
                            }
                            soundManager.playBouquetReveal()
                            _toastMessages.emit(app.getString(R.string.msg_streak_restored))
                            evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                        }
                    }
                    BillingActionKind.SUPPORT_DEV_5EUR -> {
                        val current = prefsRepo.getSnapshot()
                        val bonusCoins = 50
                        val updated = prefsRepo.updateProgress { p ->
                            p.copy(
                                currencyBalance = p.currencyBalance + bonusCoins,
                                totalCurrencyEarned = p.totalCurrencyEarned + bonusCoins
                            )
                        }
                        soundManager.playBouquetReveal()
                        _toastMessages.emit(app.getString(R.string.msg_support_dev_thanks))
                        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                    }
                    BillingActionKind.FLOWER, BillingActionKind.PINT -> {
                        grantPurchasedGift(
                            orderId = outcome.orderId,
                            quantity = outcome.quantity,
                            note = pendingFlowerNote,
                            giftKind = outcome.giftKind,
                            isSelfGift = pendingFlowerIsSelf,
                            currencySpent = 0
                        )
                    }
                }
            }
        }
    }

    private suspend fun grantPurchasedGift(
        orderId: String,
        quantity: Int,
        note: String,
        giftKind: GiftKind,
        isSelfGift: Boolean,
        currencySpent: Int
    ) {
        val current = prefsRepo.getSnapshot()
        if (orderId in current.redeemedFlowerIds) return
        val kindToken = if (giftKind == GiftKind.PINT) "pint" else "flower"
        val activeRel = current.activeRelationship()
        val now = System.currentTimeMillis()
        val today = GameRules.todayKey()

        val giftSms = if (isSelfGift) {
            null
        } else {
            val giftPayload = DeepLinkPayload.FlowerGift(
                orderId = orderId,
                from = current.displayName,
                qty = quantity,
                note = note,
                kind = kindToken,
                relId = activeRel?.id
            )
            val url = DeepLinkCodec.encodeToUrl(giftPayload)
            val templateRes = if (giftKind == GiftKind.PINT) {
                R.string.sms_pint_gift_body
            } else {
                R.string.sms_flower_gift_body
            }
            app.getString(templateRes, quantity, url)
        }

        flowerDao.insertIgnore(
            FlowerRecordEntity(
                orderId = orderId,
                quantity = quantity,
                counterpartyName = activeRel?.partnerName ?: if (isSelfGift) current.displayName else "Partner",
                note = note,
                direction = if (isSelfGift) FlowerDirection.SELF else FlowerDirection.SENT,
                giftKind = giftKind,
                shareUrl = giftSms,
                createdAtMillis = now
            )
        )

        val updated = prefsRepo.updateProgress { p ->
            var next = p.copy(
                totalHearts = p.totalHearts + quantity,
                currencyBalance = (p.currencyBalance - currencySpent).coerceAtLeast(0),
                spentCoins = p.spentCoins + currencySpent,
                flowerPurchasesToday = p.flowerPurchasesToday + 1,
                redeemedFlowerIds = p.redeemedFlowerIds + orderId,
                flowersGiftedCount = if (giftKind == GiftKind.FLOWER) p.flowersGiftedCount + 1 else p.flowersGiftedCount,
                maxFlowersInSingleOrder = if (giftKind == GiftKind.FLOWER) {
                    maxOf(p.maxFlowersInSingleOrder, quantity)
                } else {
                    p.maxFlowersInSingleOrder
                },
                pintsGiftedCount = if (giftKind == GiftKind.PINT) p.pintsGiftedCount + 1 else p.pintsGiftedCount
            ).incrementRoleScore(p.role, quantity)

            if (!isSelfGift && activeRel != null) {
                val target = next.relationships.firstOrNull { it.id == activeRel.id } ?: activeRel
                val updatedRel = GameRules.recordRelationshipActivity(target, now, today).copy(
                    hearts = target.hearts + quantity,
                    flowersExchanged = target.flowersExchanged + quantity
                )
                next = next.withUpdatedRelationship(updatedRel)
                if (GameRules.hasLoyaltyBonus(next)) {
                    next = next.copy(maxLoyalStreakDays = maxOf(next.maxLoyalStreakDays, updatedRel.currentStreakDays))
                }
            }
            next
        }

        prefillFlowerQty.value = null
        if (giftKind == GiftKind.PINT) {
            soundManager.playPintClink()
        } else {
            soundManager.playBouquetReveal()
        }

        bouquetRevealModal.value = BouquetRevealModal(
            quantity = quantity,
            note = note,
            giftKind = giftKind,
            isSelfGift = isSelfGift,
            giftSmsText = giftSms
        )

        val activity = currentActivityProvider()
        playGames.submitRoleScore(activity, updated.role, updated.scoreFor(updated.role))
        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
    }

    fun requestDigitalGiftBySms(quantity: Int, note: String, giftKind: GiftKind) {
        val current = uiState.value.progress
        val safeQty = quantity.coerceIn(1, GameRules.MAX_FLOWER_QUANTITY_PER_ORDER)
        val kindToken = if (giftKind == GiftKind.PINT) "pint" else "flower"
        val activeRel = current.activeRelationship()
        val payload = DeepLinkPayload.FlowerRequest(
            id = UUID.randomUUID().toString().take(8),
            from = current.displayName,
            qty = safeQty,
            note = note.trim(),
            kind = kindToken,
            relId = activeRel?.id
        )
        val url = DeepLinkCodec.encodeToUrl(payload)
        val templateRes = if (giftKind == GiftKind.PINT) {
            R.string.sms_pint_req_body
        } else {
            R.string.sms_flower_req_body
        }
        val shareBody = app.getString(templateRes, current.displayName, safeQty, url)
        shareText(shareBody)
    }

    fun shareFlowerGiftSms(smsText: String) {
        shareText(smsText)
    }

    fun dismissBouquetReveal() {
        bouquetRevealModal.value = null
    }

    fun handleIncomingUri(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        val payload = DeepLinkCodec.decodeFromUri(uriString)
        if (payload == null) {
            viewModelScope.launch { _toastMessages.emit(app.getString(R.string.msg_invalid_link)) }
            return
        }
        incomingPayload.value = payload
    }

    fun dismissIncomingPayload() {
        incomingPayload.value = null
    }

    fun acceptIncomingPayload(payload: DeepLinkPayload) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot()
            val now = System.currentTimeMillis()
            val today = GameRules.todayKey()

            when (payload) {
                is DeepLinkPayload.PairInvite -> {
                    val parsedKind = runCatching { RelationshipKind.valueOf(payload.relKind) }
                        .getOrDefault(
                            if (payload.fromRole == UserRole.BROMANCE.name) RelationshipKind.BROMANCE
                            else RelationshipKind.PARTNER
                        )
                    val senderFamRole = runCatching { FamilyMemberRole.valueOf(payload.fromFamilyRole) }
                        .getOrDefault(FamilyMemberRole.NONE)
                    val relMode = when {
                        parsedKind.isFamily || payload.fromRole == UserRole.FAMILY.name -> UserRole.FAMILY
                        payload.fromRole == UserRole.BROMANCE.name -> UserRole.BROMANCE
                        payload.fromRole == UserRole.GAY.name -> UserRole.GAY
                        else -> current.effectivePrimaryGender()
                    }
                    val myFamRole = if (relMode == UserRole.FAMILY) {
                        senderFamRole.reciprocal(parsedKind)
                    } else {
                        FamilyMemberRole.NONE
                    }
                    val existing = current.relationships.firstOrNull { it.id == payload.relId }
                    val newRel = existing?.copy(
                        partnerName = payload.from,
                        mode = relMode,
                        kind = parsedKind,
                        myFamilyRole = myFamRole,
                        paired = true
                    ) ?: Relationship(
                        id = payload.relId,
                        partnerName = payload.from,
                        mode = relMode,
                        kind = parsedKind,
                        myFamilyRole = myFamRole,
                        paired = true,
                        createdAtMillis = now
                    )
                    val updated = prefsRepo.updateProgress { p ->
                        val nextExtras = if (relMode.isExtraMode) {
                            p.enabledExtraModes.filter { it.isExtraMode }.toSet() + relMode
                        } else {
                            p.enabledExtraModes
                        }
                        val nextRole = if (relMode == UserRole.FAMILY) UserRole.FAMILY else p.role
                        p.copy(role = nextRole, enabledExtraModes = nextExtras)
                            .withUpdatedRelationship(newRel)
                            .setActiveRelationship(payload.relId, relMode)
                    }
                    val ackPayload = DeepLinkPayload.PairAccept(
                        relId = payload.relId,
                        from = current.displayName,
                        fromRole = relMode.name,
                        relKind = parsedKind.name,
                        fromFamilyRole = myFamRole.name
                    )
                    val ackUrl = DeepLinkCodec.encodeToUrl(ackPayload)
                    shareText(app.getString(R.string.sms_pair_accept_body, current.displayName, ackUrl))
                    evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                }
                is DeepLinkPayload.PairAccept -> {
                    val parsedKind = runCatching { RelationshipKind.valueOf(payload.relKind) }
                        .getOrDefault(
                            if (payload.fromRole == UserRole.BROMANCE.name) RelationshipKind.BROMANCE
                            else RelationshipKind.PARTNER
                        )
                    val senderFamRole = runCatching { FamilyMemberRole.valueOf(payload.fromFamilyRole) }
                        .getOrDefault(FamilyMemberRole.NONE)
                    val existing = current.relationships.firstOrNull { it.id == payload.relId }
                    val relMode = existing?.mode ?: when {
                        parsedKind.isFamily || payload.fromRole == UserRole.FAMILY.name -> UserRole.FAMILY
                        payload.fromRole == UserRole.BROMANCE.name -> UserRole.BROMANCE
                        payload.fromRole == UserRole.GAY.name -> UserRole.GAY
                        else -> current.effectivePrimaryGender()
                    }
                    val myFamRole = existing?.myFamilyRole?.takeIf { it != FamilyMemberRole.NONE }
                        ?: if (relMode == UserRole.FAMILY) senderFamRole.reciprocal(parsedKind) else FamilyMemberRole.NONE
                    val targetRel = existing?.copy(partnerName = payload.from, paired = true) ?: Relationship(
                        id = payload.relId,
                        partnerName = payload.from,
                        mode = relMode,
                        kind = parsedKind,
                        myFamilyRole = myFamRole,
                        paired = true,
                        createdAtMillis = now
                    )
                    val updated = prefsRepo.updateProgress { p ->
                        val nextExtras = if (relMode.isExtraMode) {
                            p.enabledExtraModes.filter { it.isExtraMode }.toSet() + relMode
                        } else {
                            p.enabledExtraModes
                        }
                        p.copy(enabledExtraModes = nextExtras)
                            .withUpdatedRelationship(targetRel)
                            .setActiveRelationship(payload.relId, targetRel.mode)
                    }
                    _toastMessages.emit(app.getString(R.string.msg_pair_confirmed, payload.from))
                    evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                }
                is DeepLinkPayload.MissionOffer -> {
                    if (payload.id in current.redeemedMissionIds || missionDao.getById(payload.id) != null) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        soundManager.playMissionStart()
                        missionDao.upsert(
                            MissionEntity(
                                id = payload.id,
                                title = payload.title,
                                description = payload.desc,
                                fromName = payload.from,
                                type = MissionType.PARTNER,
                                status = MissionStatus.PENDING,
                                targetLat = payload.lat,
                                targetLng = payload.lng,
                                locationLabel = payload.loc,
                                radiusMeters = payload.rad,
                                createdAtMillis = now
                            )
                        )
                        val relId = payload.relId ?: current.activeRelationship()?.id
                        if (relId != null) {
                            prefsRepo.updateProgress { p ->
                                var next = p.copy(missionRelationshipMap = p.missionRelationshipMap + (payload.id to relId))
                                if (p.relationships.none { it.id == relId }) {
                                    next = next.withUpdatedRelationship(
                                        Relationship(
                                            id = relId,
                                            partnerName = payload.from,
                                            mode = p.effectivePrimaryGender(),
                                            paired = true,
                                            createdAtMillis = now
                                        )
                                    ).setActiveRelationship(relId, p.role)
                                }
                                next
                            }
                        }
                    }
                }
                is DeepLinkPayload.MissionAck -> {
                    if (payload.missionId in current.redeemedCompletionIds) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        soundManager.playMissionPassed()
                        missionDao.updateStatus(payload.missionId, MissionStatus.CONFIRMED)
                        val relId = payload.relId ?: current.missionRelationshipMap[payload.missionId]
                            ?: current.activeRelationship()?.id

                        val updated = prefsRepo.updateProgress { p ->
                            var next = p.copy(
                                girlGivenConfirmedMissions = p.girlGivenConfirmedMissions + 1,
                                totalHearts = p.totalHearts + GameRules.MISSION_HEART_REWARD,
                                redeemedCompletionIds = p.redeemedCompletionIds + payload.missionId
                            ).incrementRoleScore(p.role, GameRules.MISSION_HEART_REWARD)

                            val targetRel = next.relationships.firstOrNull { it.id == relId }
                                ?: next.activeRelationship()
                            if (targetRel != null) {
                                val updatedRel = GameRules.recordRelationshipActivity(targetRel, now, today).copy(
                                    hearts = targetRel.hearts + GameRules.MISSION_HEART_REWARD,
                                    missionsGivenConfirmed = targetRel.missionsGivenConfirmed + 1,
                                    paired = true
                                )
                                next = next.withUpdatedRelationship(updatedRel)
                                if (GameRules.hasLoyaltyBonus(next)) {
                                    next = next.copy(
                                        maxLoyalStreakDays = maxOf(next.maxLoyalStreakDays, updatedRel.currentStreakDays)
                                    )
                                }
                            }
                            next
                        }
                        val activity = currentActivityProvider()
                        playGames.submitRoleScore(activity, updated.role, updated.scoreFor(updated.role))
                        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                    }
                }
                is DeepLinkPayload.FlowerRequest -> {
                    payload.relId?.let { relId ->
                        prefsRepo.updateProgress { p -> p.setActiveRelationship(relId, p.role) }
                    }
                    prefillFlowerQty.value = payload.qty.coerceIn(1, GameRules.MAX_FLOWER_QUANTITY_PER_ORDER)
                    _navigateToFlowersEvent.emit(Unit)
                }
                is DeepLinkPayload.FlowerGift -> {
                    if (payload.orderId in current.redeemedFlowerIds) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        val kind = if (payload.kind == "pint") GiftKind.PINT else GiftKind.FLOWER
                        flowerDao.insertIgnore(
                            FlowerRecordEntity(
                                orderId = payload.orderId,
                                quantity = payload.qty,
                                counterpartyName = payload.from,
                                note = payload.note,
                                direction = FlowerDirection.RECEIVED,
                                giftKind = kind,
                                createdAtMillis = now
                            )
                        )
                        val relId = payload.relId ?: current.activeRelationship()?.id
                        val updated = prefsRepo.updateProgress { p ->
                            var next = p.copy(
                                totalHearts = p.totalHearts + payload.qty,
                                redeemedFlowerIds = p.redeemedFlowerIds + payload.orderId,
                                flowersGiftedCount = if (kind == GiftKind.FLOWER) p.flowersGiftedCount + 1 else p.flowersGiftedCount,
                                pintsGiftedCount = if (kind == GiftKind.PINT) p.pintsGiftedCount + 1 else p.pintsGiftedCount
                            ).incrementRoleScore(p.role, payload.qty)

                            val targetRel = next.relationships.firstOrNull { it.id == relId }
                                ?: next.activeRelationship()
                            if (targetRel != null) {
                                val updatedRel = GameRules.recordRelationshipActivity(targetRel, now, today).copy(
                                    hearts = targetRel.hearts + payload.qty,
                                    flowersExchanged = targetRel.flowersExchanged + payload.qty,
                                    paired = true
                                )
                                next = next.withUpdatedRelationship(updatedRel)
                            }
                            next
                        }
                        if (kind == GiftKind.PINT) {
                            soundManager.playPintClink()
                        } else {
                            soundManager.playBouquetReveal()
                        }
                        bouquetRevealModal.value = BouquetRevealModal(
                            quantity = payload.qty,
                            note = payload.note,
                            giftKind = kind,
                            isSelfGift = false,
                            giftSmsText = null
                        )
                        val activity = currentActivityProvider()
                        playGames.submitRoleScore(activity, updated.role, updated.scoreFor(updated.role))
                        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                    }
                }
                is DeepLinkPayload.JewelryGift -> {
                    val tier = runCatching { JewelryTier.valueOf(payload.tier) }.getOrNull()
                    if (tier == null || payload.orderId in current.redeemedFlowerIds) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        val relId = payload.relId ?: current.activeRelationship()?.id
                        val updated = prefsRepo.updateProgress { p ->
                            var next = p.copy(redeemedFlowerIds = p.redeemedFlowerIds + payload.orderId)
                            val targetRel = next.relationships.firstOrNull { it.id == relId }
                                ?: next.activeRelationship()
                                ?: Relationship(
                                    id = relId ?: "rel_${UUID.randomUUID().toString().take(8)}",
                                    partnerName = payload.from,
                                    mode = p.effectivePrimaryGender(),
                                    paired = true,
                                    createdAtMillis = now
                                )
                            val updatedRel = GameRules.recordRelationshipActivity(targetRel, now, today).copy(
                                ownedJewelry = targetRel.ownedJewelry + tier,
                                paired = true
                            )
                            next.withUpdatedRelationship(updatedRel).setActiveRelationship(updatedRel.id, p.role)
                        }
                        soundManager.playBouquetReveal()
                        jewelryRevealModal.value = JewelryRevealModal(
                            tier = tier,
                            partnerName = payload.from,
                            note = payload.note,
                            giftShareText = null
                        )
                        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                    }
                }
                is DeepLinkPayload.EndRelationshipRequest -> {
                    prefsRepo.updateProgress { p ->
                        val targetRel = p.relationships.firstOrNull { it.id == payload.relId } ?: return@updateProgress p
                        val requestedAt = if (targetRel.deletionRequestedAtMillis > 0L) {
                            targetRel.deletionRequestedAtMillis
                        } else {
                            now
                        }
                        p.withUpdatedRelationship(
                            targetRel.copy(
                                deletionRequestedAtMillis = requestedAt,
                                deletionConfirmedByPartner = true
                            )
                        )
                    }
                    val confirmUrl = DeepLinkCodec.encodeToUrl(
                        DeepLinkPayload.EndRelationshipConfirm(
                            relId = payload.relId,
                            from = current.displayName
                        )
                    )
                    shareText(app.getString(R.string.sms_end_rel_confirm_body, payload.from, confirmUrl))
                    _toastMessages.emit(app.getString(R.string.msg_rel_delete_confirmed_sent))
                }
                is DeepLinkPayload.EndRelationshipConfirm -> {
                    prefsRepo.updateProgress { p ->
                        val targetRel = p.relationships.firstOrNull { it.id == payload.relId } ?: return@updateProgress p
                        val requestedAt = if (targetRel.deletionRequestedAtMillis > 0L) {
                            targetRel.deletionRequestedAtMillis
                        } else {
                            now
                        }
                        p.withUpdatedRelationship(
                            targetRel.copy(
                                deletionRequestedAtMillis = requestedAt,
                                deletionConfirmedByPartner = true
                            )
                        )
                    }
                    _toastMessages.emit(app.getString(R.string.msg_rel_delete_partner_confirmed))
                }
            }
            incomingPayload.value = null
        }
    }

    fun openPlayLeaderboard(activity: Activity?, role: UserRole) {
        if (activity == null) return
        soundManager.playTap()
        viewModelScope.launch {
            val intent: Intent? = playGames.getLeaderboardIntent(activity, role)
            if (intent != null) {
                runCatching { activity.startActivity(intent) }
            } else {
                _toastMessages.emit(app.getString(R.string.msg_cloud_demo))
            }
        }
    }

    fun openPlayAchievements(activity: Activity?) {
        if (activity == null) return
        soundManager.playTap()
        viewModelScope.launch {
            val intent: Intent? = playGames.getAchievementsIntent(activity)
            if (intent != null) {
                runCatching { activity.startActivity(intent) }
            } else {
                _toastMessages.emit(app.getString(R.string.msg_cloud_demo))
            }
        }
    }

    fun syncCloud(activity: Activity?) {
        soundManager.playTap()
        viewModelScope.launch {
            val result = playGames.syncSavedGames(activity)
            val synced = result.getOrDefault(false)
            _toastMessages.emit(
                if (synced) app.getString(R.string.msg_cloud_synced)
                else app.getString(R.string.msg_cloud_demo)
            )
        }
    }

    fun inviteFriendBySms() {
        soundManager.playTap()
        val inviteBody = app.getString(R.string.sms_invite_friend_body, AppConfig.DEEP_LINK_BASE_URL)
        shareText(inviteBody)
    }

    fun selectRadioStation(station: RadioStation) {
        soundManager.playTap()
        val currentVol = uiState.value.progress.radioVolume
        val currentEnabled = uiState.value.progress.soundEnabled
        soundManager.updateRadioState(currentEnabled, station, currentVol)
        viewModelScope.launch {
            val previous = prefsRepo.getSnapshot()
            val updated = prefsRepo.updateProgress { p ->
                val nextListened = if (station != RadioStation.OFF) {
                    p.listenedRadioStations + station.name
                } else {
                    p.listenedRadioStations
                }
                p.copy(
                    radioStation = station,
                    listenedRadioStations = nextListened
                )
            }
            evaluateAndRecordAchievements(previous.unlockedAchievementIds, updated)
        }
    }

    fun setRadioVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundManager.setRadioVolume(clamped)
        viewModelScope.launch {
            prefsRepo.updateProgress { it.copy(radioVolume = clamped) }
        }
    }

    fun openDailyLimitDialog() {
        soundManager.playTap()
        showDailyLimitDialog.value = true
    }

    fun dismissDailyLimitDialog() {
        showDailyLimitDialog.value = false
    }

    fun switchRoleQuick(newRole: UserRole) {
        soundManager.playTap()
        showDailyLimitDialog.value = false
        viewModelScope.launch {
            prefsRepo.updateProgress { p ->
                val nextPrimary = if (newRole == UserRole.GIRL || newRole == UserRole.GUY) {
                    newRole
                } else {
                    p.effectivePrimaryGender()
                }
                val nextExtras = p.enabledExtraModes.filter { it.isExtraMode }.toSet() +
                    if (newRole.isExtraMode) setOf(newRole) else emptySet()
                p.copy(
                    role = newRole,
                    primaryGenderRole = nextPrimary,
                    enabledExtraModes = nextExtras
                )
            }
        }
    }

    fun seedDemoRelationshipForDebug() {
        if (!BuildConfig.DEBUG) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val today = GameRules.todayKey()
            val updated = prefsRepo.updateProgress { p ->
                val relMode = p.effectivePrimaryGender()
                val demoRel = Relationship(
                    id = "rel_demo_1",
                    partnerName = "Noora",
                    mode = relMode,
                    kind = RelationshipKind.PARTNER,
                    hearts = 18,
                    missionsCompleted = 6,
                    missionsGivenConfirmed = 6,
                    flowersExchanged = 5,
                    currentStreakDays = 32,
                    bestStreakDays = 32,
                    lastActivityAtMillis = now,
                    lastStreakDayKey = today,
                    paired = true,
                    createdAtMillis = now
                )
                p.copy(
                    onboardingCompleted = true,
                    role = relMode,
                    primaryGenderRole = relMode,
                    currencyBalance = maxOf(p.currencyBalance, 300),
                    totalCurrencyEarned = maxOf(p.totalCurrencyEarned, 300),
                    totalCompletedMissions = maxOf(p.totalCompletedMissions, 6),
                    girlGivenConfirmedMissions = maxOf(p.girlGivenConfirmedMissions, 6),
                    totalHearts = maxOf(p.totalHearts, 18)
                ).withUpdatedRelationship(demoRel)
                    .setActiveRelationship(demoRel.id, relMode)
            }
            evaluateAndRecordAchievements(emptySet(), updated)
            _navigateToFlowersEvent.emit(Unit)
        }
    }

    private fun shareText(body: String) {
        SmsShareHelper.shareMessage(
            context = app,
            messageBody = body,
            chooserTitle = app.getString(R.string.share_chooser_title)
        )
    }

    private suspend fun evaluateAndRecordAchievements(
        previousUnlockedIds: Set<String>,
        progress: PlayerProgress
    ) {
        val newlyUnlocked = AchievementEvaluator.newlyUnlocked(previousUnlockedIds, progress)
        val finalProgress = if (newlyUnlocked.isNotEmpty()) {
            val allUnlocked = previousUnlockedIds + newlyUnlocked.map { it.id }
            prefsRepo.updateProgress { it.copy(unlockedAchievementIds = it.unlockedAchievementIds + allUnlocked) }
        } else {
            progress
        }

        newlyUnlocked.forEach { ach ->
            val title = app.getString(ach.titleRes)
            _toastMessages.emit(app.getString(R.string.achievement_unlocked_toast, ach.emoji, title))
        }
        playGames.checkAndUnlockMilestones(currentActivityProvider(), finalProgress)
    }
}
