package com.ggl.girlguylove.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ggl.girlguylove.GglApplication
import com.ggl.girlguylove.R
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.RadioStation
import com.ggl.girlguylove.domain.SoloMissionLibrary
import com.ggl.girlguylove.domain.SoloMissionTemplate
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.domain.WorkoutMissionLibrary
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.location.LocationCheckResult
import com.ggl.girlguylove.play.FlowerPurchaseOutcome
import com.ggl.girlguylove.share.SmsShareHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    val earnedCoinBonus: Boolean = false
)

data class BouquetRevealModal(
    val quantity: Int,
    val note: String,
    val giftKind: GiftKind,
    val isSelfGift: Boolean,
    val giftSmsText: String?
)

data class GglUiState(
    val progress: PlayerProgress = PlayerProgress(),
    val missions: List<MissionEntity> = emptyList(),
    val flowers: List<FlowerRecordEntity> = emptyList(),
    val soloSuggestions: List<SoloMissionTemplate> = emptyList(),
    val workoutSuggestions: List<WorkoutMissionTemplate> = emptyList(),
    val incomingPayload: DeepLinkPayload? = null,
    val missionPassedModal: MissionPassedModal? = null,
    val bouquetRevealModal: BouquetRevealModal? = null,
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
    private val incomingPayload = MutableStateFlow<DeepLinkPayload?>(null)
    private val missionPassedModal = MutableStateFlow<MissionPassedModal?>(null)
    private val bouquetRevealModal = MutableStateFlow<BouquetRevealModal?>(null)
    private val gpsFeedback = MutableStateFlow<GpsVerificationFeedback?>(null)
    private val prefillFlowerQty = MutableStateFlow<Int?>(null)
    private val showDailyLimitDialog = MutableStateFlow(false)

    private var pendingFlowerNote: String = ""
    private var pendingFlowerIsSelf: Boolean = false
    private var currentActivityProvider: () -> Activity? = { null }

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _navigateToFlowersEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val navigateToFlowersEvent = _navigateToFlowersEvent.asSharedFlow()

    val uiState: StateFlow<GglUiState> = combine(
        prefsRepo.progressFlow,
        missionDao.observeAll(),
        flowerDao.observeAll(),
        soloShuffleOffset,
        workoutShuffleOffset
    ) { progress, missions, flowers, soloOffset, woOffset ->
        soundManager.isEnabled = progress.soundEnabled
        val dayKey = GameRules.todayKey()
        GglUiState(
            progress = progress,
            missions = missions,
            flowers = flowers,
            soloSuggestions = SoloMissionLibrary.dailySuggestions(dayKey, soloOffset),
            workoutSuggestions = WorkoutMissionLibrary.dailyWorkouts(dayKey, woOffset),
            isPlayGamesConfigured = playGames.isConfigured(),
            isBillingConfigured = AppConfig.isBillingConfigured()
        )
    }.combine(incomingPayload) { state, incoming ->
        state.copy(incomingPayload = incoming)
    }.combine(missionPassedModal) { state, passed ->
        state.copy(missionPassedModal = passed)
    }.combine(bouquetRevealModal) { state, bouquet ->
        state.copy(bouquetRevealModal = bouquet)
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
            val current = prefsRepo.getSnapshot()
            missionDao.deleteStalePendingByType(
                type = MissionType.SOLO,
                status = MissionStatus.PENDING,
                keepId = current.activeSoloLock?.missionId ?: ""
            )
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
        val senderName = uiState.value.progress.displayName
        val id = UUID.randomUUID().toString().take(8)
        val payload = DeepLinkPayload.MissionOffer(
            id = id,
            from = senderName,
            title = cleanTitle,
            desc = description.trim(),
            lat = lat,
            lng = lng,
            loc = locationLabel?.trim()?.takeIf { it.isNotEmpty() },
            rad = radiusMeters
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

            val ackSms = if (mission.type == MissionType.PARTNER) {
                val ackPayload = DeepLinkPayload.MissionAck(
                    missionId = mission.id,
                    title = mission.title,
                    by = current.displayName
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

            val previousSoloCount = current.soloMissionsCompleted
            val isSolo = mission.type == MissionType.SOLO
            val hasGps = mission.targetLat != null && mission.targetLng != null
            val currentHour = LocalTime.now().hour
            val isNightOwl = currentHour >= 23 || currentHour < 5

            val updated = prefsRepo.updateProgress { p ->
                val incremented = p.incrementCompletedToday(p.role)
                    .incrementRoleScore(p.role, GameRules.MISSION_HEART_REWARD)
                val activeModesTodayCount = incremented.completedMissionsTodayByRole.values.count { it > 0 }
                incremented.copy(
                    totalHearts = p.totalHearts + GameRules.MISSION_HEART_REWARD,
                    totalCompletedMissions = p.totalCompletedMissions + 1,
                    soloMissionsCompleted = if (isSolo) p.soloMissionsCompleted + 1 else p.soloMissionsCompleted,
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
            }

            gpsFeedback.value = null
            soundManager.playMissionPassed()
            missionPassedModal.value = MissionPassedModal(
                missionTitle = mission.title,
                ackSmsText = ackSms,
                earnedCoinBonus = isSolo && GameRules.earnedCoinOnSoloCompletion(
                    previousSoloCount,
                    updated.soloMissionsCompleted
                )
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

    fun buyDigitalGift(quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) {
        val current = uiState.value.progress
        val unlocked = GameRules.isFlowersUnlocked(
            current.role,
            current.totalCompletedMissions,
            current.girlGivenConfirmedMissions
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
            val unlocked = GameRules.isFlowersUnlocked(
                current.role,
                current.totalCompletedMissions,
                current.girlGivenConfirmedMissions
            )
            if (!unlocked || !GameRules.canBuyFlowersToday(current.flowerPurchasesToday)) return@launch
            if (!GameRules.canBuyWithCoins(current.availableCoins, quantity)) {
                _toastMessages.emit(app.getString(R.string.msg_not_enough_coins, quantity))
                return@launch
            }
            val orderId = "coin_${UUID.randomUUID().toString().take(8)}"
            grantPurchasedGift(
                orderId = orderId,
                quantity = quantity,
                note = note.trim(),
                giftKind = giftKind,
                isSelfGift = isSelfGift,
                coinsSpent = quantity
            )
        }
    }

    private suspend fun handleBillingOutcome(outcome: FlowerPurchaseOutcome) {
        when (outcome) {
            is FlowerPurchaseOutcome.Cancelled -> {
                _toastMessages.emit(app.getString(R.string.msg_billing_cancelled))
            }
            is FlowerPurchaseOutcome.Failed -> {
                _toastMessages.emit(app.getString(R.string.msg_billing_error, outcome.message))
            }
            is FlowerPurchaseOutcome.Success -> {
                grantPurchasedGift(
                    orderId = outcome.orderId,
                    quantity = outcome.quantity,
                    note = pendingFlowerNote,
                    giftKind = outcome.giftKind,
                    isSelfGift = pendingFlowerIsSelf,
                    coinsSpent = 0
                )
            }
        }
    }

    private suspend fun grantPurchasedGift(
        orderId: String,
        quantity: Int,
        note: String,
        giftKind: GiftKind,
        isSelfGift: Boolean,
        coinsSpent: Int
    ) {
        val current = prefsRepo.getSnapshot()
        if (orderId in current.redeemedFlowerIds) return
        val kindToken = if (giftKind == GiftKind.PINT) "pint" else "flower"

        val giftSms = if (isSelfGift) {
            null
        } else {
            val giftPayload = DeepLinkPayload.FlowerGift(
                orderId = orderId,
                from = current.displayName,
                qty = quantity,
                note = note,
                kind = kindToken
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
                counterpartyName = if (isSelfGift) current.displayName else "Partner",
                note = note,
                direction = if (isSelfGift) FlowerDirection.SELF else FlowerDirection.SENT,
                giftKind = giftKind,
                shareUrl = giftSms,
                createdAtMillis = System.currentTimeMillis()
            )
        )

        val updated = prefsRepo.updateProgress { p ->
            p.copy(
                totalHearts = p.totalHearts + quantity,
                spentCoins = p.spentCoins + coinsSpent,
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
        val payload = DeepLinkPayload.FlowerRequest(
            id = UUID.randomUUID().toString().take(8),
            from = current.displayName,
            qty = safeQty,
            note = note.trim(),
            kind = kindToken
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
            when (payload) {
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
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
                is DeepLinkPayload.MissionAck -> {
                    if (payload.missionId in current.redeemedCompletionIds) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        soundManager.playMissionPassed()
                        missionDao.updateStatus(payload.missionId, MissionStatus.CONFIRMED)
                        val updated = prefsRepo.updateProgress { p ->
                            p.copy(
                                girlGivenConfirmedMissions = p.girlGivenConfirmedMissions + 1,
                                totalHearts = p.totalHearts + GameRules.MISSION_HEART_REWARD,
                                redeemedCompletionIds = p.redeemedCompletionIds + payload.missionId
                            ).incrementRoleScore(p.role, GameRules.MISSION_HEART_REWARD)
                        }
                        val activity = currentActivityProvider()
                        playGames.submitRoleScore(activity, updated.role, updated.scoreFor(updated.role))
                        evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                    }
                }
                is DeepLinkPayload.FlowerRequest -> {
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
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                        val updated = prefsRepo.updateProgress { p ->
                            p.copy(
                                totalHearts = p.totalHearts + payload.qty,
                                redeemedFlowerIds = p.redeemedFlowerIds + payload.orderId,
                                flowersGiftedCount = if (kind == GiftKind.FLOWER) p.flowersGiftedCount + 1 else p.flowersGiftedCount,
                                pintsGiftedCount = if (kind == GiftKind.PINT) p.pintsGiftedCount + 1 else p.pintsGiftedCount
                            ).incrementRoleScore(p.role, payload.qty)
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
