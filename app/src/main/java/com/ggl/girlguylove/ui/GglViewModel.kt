package com.ggl.girlguylove.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ggl.girlguylove.BuildConfig
import com.ggl.girlguylove.GglApplication
import com.ggl.girlguylove.R
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.AppLanguage
import com.ggl.girlguylove.domain.BillingConnectionState
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.MissionPassedArtwork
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
import com.ggl.girlguylove.share.SmsShareHelper
import com.ggl.girlguylove.ui.feature.MissionCoordinator
import com.ggl.girlguylove.ui.feature.ProfileCoordinator
import com.ggl.girlguylove.ui.feature.RadioCoordinator
import com.ggl.girlguylove.ui.feature.RelationshipCoordinator
import com.ggl.girlguylove.ui.feature.ShopCoordinator
import com.ggl.girlguylove.ui.feature.SoloMissionCoordinator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

data class GpsVerificationFeedback(
    val missionId: String,
    val message: String,
    val isInRange: Boolean
)

data class MissionPassedModal(
    val missionTitle: String,
    val ackSmsText: String?,
    val rewardText: String,
    val isLoyaltyBonus: Boolean = false,
    val artwork: MissionPassedArtwork = MissionPassedArtwork.NEON_TROPHY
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
    val isBillingConfigured: Boolean = false,
    val billingConnectionState: BillingConnectionState = BillingConnectionState.DISCONNECTED,
    val billingFormattedPrices: Map<String, String> = emptyMap()
)

/**
 * Modular ViewModel facade coordinating single-source-of-truth state across feature coordinators:
 * - [MissionCoordinator]
 * - [SoloMissionCoordinator]
 * - [RelationshipCoordinator]
 * - [ShopCoordinator]
 * - [RadioCoordinator]
 * - [ProfileCoordinator]
 */
class GglViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GglApplication
    private val missionDao = app.database.missionDao()
    private val flowerDao = app.database.flowerDao()
    private val prefsRepo = app.preferencesRepository
    private val playGames = app.playGamesManager
    private val billing = app.billingController
    private val purchaseProcessor = app.purchaseProcessor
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

    private var activityRef: WeakReference<Activity> = WeakReference(null)
    private fun currentActivity(): Activity? = activityRef.get()?.takeIf { !it.isDestroyed && !it.isFinishing }

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _navigateToFlowersEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val navigateToFlowersEvent = _navigateToFlowersEvent.asSharedFlow()

    private fun shareText(body: String) {
        SmsShareHelper.shareMessage(
            context = app,
            messageBody = body,
            chooserTitle = app.getString(R.string.share_chooser_title)
        )
    }

    private suspend fun emitToast(msg: String) {
        _toastMessages.emit(msg)
    }

    private val profileCoordinator = ProfileCoordinator(
        app = app,
        prefsRepo = prefsRepo,
        playGames = playGames,
        soundManager = soundManager,
        activityProvider = ::currentActivity,
        shareText = ::shareText,
        emitToast = ::emitToast
    )

    private val missionCoordinator = MissionCoordinator(
        app = app,
        missionDao = missionDao,
        prefsRepo = prefsRepo,
        locationHelper = app.locationHelper,
        playGames = playGames,
        soundManager = soundManager,
        gpsFeedback = gpsFeedback,
        missionPassedModal = missionPassedModal,
        showDailyLimitDialog = showDailyLimitDialog,
        activityProvider = ::currentActivity,
        shareText = ::shareText,
        emitToast = ::emitToast,
        onEvaluateAchievements = profileCoordinator::evaluateAndRecordAchievements
    )

    private val soloCoordinator = SoloMissionCoordinator(
        app = app,
        missionDao = missionDao,
        prefsRepo = prefsRepo,
        soundManager = soundManager,
        missionCoordinator = missionCoordinator,
        gpsFeedback = gpsFeedback,
        showDailyLimitDialog = showDailyLimitDialog
    )

    private val relationshipCoordinator = RelationshipCoordinator(
        app = app,
        prefsRepo = prefsRepo,
        soundManager = soundManager,
        insufficientCoinsModal = insufficientCoinsModal,
        shareText = ::shareText,
        emitToast = ::emitToast,
        onEvaluateAchievements = profileCoordinator::evaluateAndRecordAchievements
    )

    private val shopCoordinator = ShopCoordinator(
        app = app,
        flowerDao = flowerDao,
        prefsRepo = prefsRepo,
        billing = billing,
        purchaseProcessor = purchaseProcessor,
        playGames = playGames,
        soundManager = soundManager,
        bouquetRevealModal = bouquetRevealModal,
        jewelryRevealModal = jewelryRevealModal,
        insufficientCoinsModal = insufficientCoinsModal,
        prefillFlowerQty = prefillFlowerQty,
        activityProvider = ::currentActivity,
        shareText = ::shareText,
        emitToast = ::emitToast,
        onEvaluateAchievements = profileCoordinator::evaluateAndRecordAchievements
    )

    private val radioCoordinator = RadioCoordinator(
        prefsRepo = prefsRepo,
        soundManager = soundManager,
        onEvaluateAchievements = profileCoordinator::evaluateAndRecordAchievements
    )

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

    private data class BillingUiSnapshot(
        val connected: Boolean = false,
        val state: BillingConnectionState = BillingConnectionState.DISCONNECTED,
        val prices: Map<String, String> = emptyMap()
    )

    private val billingSnapshotFlow = combine(
        billing.isConnected,
        billing.connectionState,
        billing.formattedPrices
    ) { connected, state, prices ->
        BillingUiSnapshot(connected = connected, state = state, prices = prices)
    }

    val uiState: StateFlow<GglUiState> = combine(
        prefsRepo.progressFlow,
        missionDao.observeAll(),
        flowerDao.observeAll(),
        suggestionsFlow,
        billingSnapshotFlow
    ) { progress, missions, flowers, suggestions, billingSnap ->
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
            isBillingConfigured = AppConfig.isBillingConfigured() && billingSnap.connected,
            billingConnectionState = billingSnap.state,
            billingFormattedPrices = billingSnap.prices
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
            val normalizedRels = current.relationships.map {
                GameRules.normalizeRelationshipStreak(it, now)
            }
            if (normalizedRels != current.relationships) {
                prefsRepo.updateProgress { p ->
                    p.copy(relationships = p.relationships.map { GameRules.normalizeRelationshipStreak(it, now) })
                }
            }
            if (AppConfig.isRealMoneyMonetizationEnabled()) {
                purchaseProcessor.recoverUnfinishedPurchases()
            }
        }
        if (AppConfig.isRealMoneyMonetizationEnabled()) {
            viewModelScope.launch {
                purchaseProcessor.uiNotice.collect { notice ->
                    if (notice != null) {
                        shopCoordinator.handlePurchaseUiNotice(notice)
                    }
                }
            }
        }
    }

    fun attachActivity(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    // --- Profile & Onboarding ---

    fun completeOnboarding(displayName: String, role: UserRole, enabledExtraModes: Set<UserRole> = emptySet()) {
        viewModelScope.launch { profileCoordinator.completeOnboarding(displayName, role, enabledExtraModes) }
    }

    fun updateProfileSettings(
        displayName: String,
        role: UserRole,
        themeChoice: ThemeChoice,
        appLanguage: AppLanguage = AppLanguage.SYSTEM,
        soundEnabled: Boolean,
        enabledExtraModes: Set<UserRole>
    ) {
        viewModelScope.launch {
            profileCoordinator.updateProfileSettings(displayName, role, themeChoice, appLanguage, soundEnabled, enabledExtraModes)
        }
    }

    fun openPlayLeaderboard(activity: Activity?, role: UserRole) {
        viewModelScope.launch { profileCoordinator.openPlayLeaderboard(activity, role) }
    }

    fun openPlayAchievements(activity: Activity?) {
        viewModelScope.launch { profileCoordinator.openPlayAchievements(activity) }
    }

    fun syncCloud(activity: Activity?) {
        viewModelScope.launch { profileCoordinator.syncCloud(activity) }
    }

    fun inviteFriendBySms() = profileCoordinator.inviteFriendBySms()

    fun openDailyLimitDialog() {
        soundManager.playTap()
        showDailyLimitDialog.value = true
    }

    fun dismissDailyLimitDialog() {
        showDailyLimitDialog.value = false
    }

    fun switchRoleQuick(newRole: UserRole) {
        showDailyLimitDialog.value = false
        viewModelScope.launch { profileCoordinator.switchRoleQuick(newRole) }
    }

    // --- Suggestions Shuffle ---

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

    // --- Missions & Solo Lock ---

    fun sendPartnerTemplateNow(template: PartnerMissionTemplate) {
        viewModelScope.launch { missionCoordinator.sendPartnerTemplateNow(template) }
    }

    fun acceptSoloTemplate(template: SoloMissionTemplate) {
        viewModelScope.launch { soloCoordinator.acceptSoloTemplate(template) }
    }

    fun acceptWorkoutTemplate(template: WorkoutMissionTemplate) {
        viewModelScope.launch { soloCoordinator.acceptWorkoutTemplate(template) }
    }

    fun challengeBroWithWorkout(template: WorkoutMissionTemplate) {
        viewModelScope.launch { missionCoordinator.challengeBroWithWorkout(template) }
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
        viewModelScope.launch {
            soloCoordinator.createCustomSoloMission(title, description, lat, lng, locationLabel, radiusMeters, durationSeconds)
        }
    }

    fun completeLockedSoloMission() {
        viewModelScope.launch { soloCoordinator.completeLockedSoloMission() }
    }

    fun abandonLockedSoloMission() {
        viewModelScope.launch { soloCoordinator.abandonLockedSoloMission() }
    }

    fun openNavigationForLockedSolo() {
        viewModelScope.launch { soloCoordinator.openNavigationForLockedSolo() }
    }

    fun verifyGpsForLockedSolo() {
        viewModelScope.launch { soloCoordinator.verifyGpsForLockedSolo() }
    }

    fun createAndSendPartnerMission(
        title: String,
        description: String,
        lat: Double?,
        lng: Double?,
        locationLabel: String?,
        radiusMeters: Int
    ) {
        viewModelScope.launch {
            missionCoordinator.createAndSendPartnerMission(title, description, lat, lng, locationLabel, radiusMeters)
        }
    }

    fun shareExistingMissionSms(mission: MissionEntity) {
        val shareBody = mission.shareUrl ?: return
        shareText(shareBody)
    }

    fun shareExistingAckSms(mission: MissionEntity) {
        val shareBody = mission.ackUrl ?: return
        shareText(shareBody)
    }

    fun openNavigation(mission: MissionEntity) = missionCoordinator.openNavigation(mission)

    fun verifyGpsForMission(mission: MissionEntity) {
        viewModelScope.launch { missionCoordinator.verifyGpsForMission(mission) }
    }

    fun completeMission(mission: MissionEntity) {
        viewModelScope.launch { missionCoordinator.completeMission(mission) }
    }

    fun dismissMissionPassedModal() {
        missionPassedModal.value = null
    }

    fun sendMissionAckSms(smsText: String) = shareText(smsText)

    // --- Relationships ---

    fun createRelationshipAndInvite(
        partnerName: String,
        kind: RelationshipKind,
        myFamilyRole: FamilyMemberRole = FamilyMemberRole.NONE,
        targetModeOverride: UserRole? = null
    ) {
        viewModelScope.launch {
            relationshipCoordinator.createRelationshipAndInvite(partnerName, kind, myFamilyRole, targetModeOverride)
        }
    }

    fun selectActiveRelationship(relId: String) {
        viewModelScope.launch { relationshipCoordinator.selectActiveRelationship(relId) }
    }

    fun setRelationshipAvatar(relId: String, uri: Uri) {
        viewModelScope.launch { relationshipCoordinator.setRelationshipAvatar(relId, uri) }
    }

    fun restoreStreakWithCurrency(relId: String) {
        viewModelScope.launch { relationshipCoordinator.restoreStreakWithCurrency(relId) }
    }

    fun setRelationshipHidden(relId: String, hidden: Boolean) {
        viewModelScope.launch { relationshipCoordinator.setRelationshipHidden(relId, hidden) }
    }

    fun renameRelationship(relId: String, newName: String) {
        viewModelScope.launch { relationshipCoordinator.renameRelationship(relId, newName) }
    }

    fun requestRelationshipDeletion(relId: String) {
        viewModelScope.launch { relationshipCoordinator.requestRelationshipDeletion(relId) }
    }

    fun cancelRelationshipDeletion(relId: String) {
        viewModelScope.launch { relationshipCoordinator.cancelRelationshipDeletion(relId) }
    }

    fun finalizeRelationshipDeletion(relId: String) {
        viewModelScope.launch { relationshipCoordinator.finalizeRelationshipDeletion(relId) }
    }

    fun restoreStreakWithEuro(relId: String) = shopCoordinator.launchStreakRestorePurchase(relId)

    // --- Shop, Jewelry & Billing ---

    fun dismissInsufficientCoinsModal() {
        insufficientCoinsModal.value = null
    }

    fun buyCurrencyPack10(packs: Int = 1) = shopCoordinator.launchCurrencyPack10(packs)

    fun purchaseSupportDev5Eur() = shopCoordinator.launchSupportDev5Eur()

    fun buyJewelry(tier: JewelryTier, note: String) {
        viewModelScope.launch { shopCoordinator.buyJewelry(tier, note) }
    }

    fun shareJewelryGiftSms(shareTextBody: String) = shareText(shareTextBody)

    fun dismissJewelryReveal() {
        jewelryRevealModal.value = null
    }

    fun buyDigitalGiftWithCoins(quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) {
        viewModelScope.launch { shopCoordinator.buyDigitalGiftWithCoins(quantity, note, giftKind, isSelfGift) }
    }

    fun requestDigitalGiftBySms(quantity: Int, note: String, giftKind: GiftKind) {
        viewModelScope.launch { shopCoordinator.requestDigitalGift(quantity, note, giftKind) }
    }

    fun shareFlowerGiftSms(smsText: String) = shareText(smsText)

    fun dismissBouquetReveal() {
        bouquetRevealModal.value = null
    }

    // --- Radio ---

    fun selectRadioStation(station: RadioStation) {
        viewModelScope.launch { radioCoordinator.selectRadioStation(station) }
    }

    fun setRadioVolume(volume: Float) {
        viewModelScope.launch { radioCoordinator.setRadioVolume(volume) }
    }

    // --- Deep Link Ingestion ---

    fun handleIncomingUri(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        val payload = DeepLinkCodec.decodeFromUri(uriString)
        if (payload == null) {
            viewModelScope.launch { _toastMessages.emit(app.getString(R.string.msg_invalid_deep_link)) }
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
                    profileCoordinator.evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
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
                    profileCoordinator.evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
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
                        val relId = payload.relId ?: current.missionRelationshipMap[payload.missionId]
                            ?: current.activeRelationship()?.id
                        val effectiveMode = current.relationships.firstOrNull { it.id == relId }?.mode ?: current.role
                        soundManager.playMissionPassed(
                            GameRules.missionPassedSoundFor(effectiveMode, isSolo = false)
                        )
                        missionDao.updateStatus(payload.missionId, MissionStatus.CONFIRMED)

                        var applied = false
                        val updated = prefsRepo.updateProgress { p ->
                            if (payload.missionId in p.redeemedCompletionIds) return@updateProgress p
                            applied = true
                            var next = p.copy(
                                girlGivenConfirmedMissions = GameRules.safeAdd(p.girlGivenConfirmedMissions, 1),
                                totalHearts = GameRules.safeAdd(p.totalHearts, GameRules.MISSION_HEART_REWARD),
                                redeemedCompletionIds = p.redeemedCompletionIds + payload.missionId
                            ).incrementRoleScore(p.role, GameRules.MISSION_HEART_REWARD)

                            val targetRel = next.relationships.firstOrNull { it.id == relId }
                                ?: next.activeRelationship()
                            if (targetRel != null) {
                                val updatedRel = GameRules.recordRelationshipActivity(targetRel, now, today).copy(
                                    hearts = GameRules.safeAdd(targetRel.hearts, GameRules.MISSION_HEART_REWARD),
                                    missionsGivenConfirmed = GameRules.safeAdd(targetRel.missionsGivenConfirmed, 1),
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
                        if (applied) {
                            playGames.submitRoleScore(currentActivity(), updated.role, updated.scoreFor(updated.role))
                            profileCoordinator.evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                        }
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
                    val safeQty = payload.qty.coerceIn(1, GameRules.MAX_FLOWER_QUANTITY_PER_ORDER)
                    if (payload.orderId in current.redeemedFlowerIds) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        val kind = if (payload.kind == "pint") GiftKind.PINT else GiftKind.FLOWER
                        flowerDao.insertIgnore(
                            FlowerRecordEntity(
                                orderId = payload.orderId,
                                quantity = safeQty,
                                counterpartyName = payload.from,
                                note = payload.note,
                                direction = FlowerDirection.RECEIVED,
                                giftKind = kind,
                                createdAtMillis = now
                            )
                        )
                        val relId = payload.relId ?: current.activeRelationship()?.id
                        var applied = false
                        val updated = prefsRepo.updateProgress { p ->
                            if (payload.orderId in p.redeemedFlowerIds) return@updateProgress p
                            applied = true
                            var next = p.copy(
                                totalHearts = GameRules.safeAdd(p.totalHearts, safeQty),
                                redeemedFlowerIds = p.redeemedFlowerIds + payload.orderId,
                                flowersGiftedCount = if (kind == GiftKind.FLOWER) GameRules.safeAdd(p.flowersGiftedCount, 1) else p.flowersGiftedCount,
                                pintsGiftedCount = if (kind == GiftKind.PINT) GameRules.safeAdd(p.pintsGiftedCount, 1) else p.pintsGiftedCount
                            ).incrementRoleScore(p.role, safeQty)

                            val targetRel = next.relationships.firstOrNull { it.id == relId }
                                ?: next.activeRelationship()
                            if (targetRel != null) {
                                val updatedRel = GameRules.recordRelationshipActivity(targetRel, now, today).copy(
                                    hearts = GameRules.safeAdd(targetRel.hearts, safeQty),
                                    flowersExchanged = GameRules.safeAdd(targetRel.flowersExchanged, safeQty),
                                    paired = true
                                )
                                next = next.withUpdatedRelationship(updatedRel)
                            }
                            next
                        }
                        if (applied) {
                            if (kind == GiftKind.PINT) soundManager.playPintClink() else soundManager.playBouquetReveal()
                            bouquetRevealModal.value = BouquetRevealModal(
                                quantity = safeQty,
                                note = payload.note,
                                giftKind = kind,
                                isSelfGift = false,
                                giftSmsText = null
                            )
                            playGames.submitRoleScore(currentActivity(), updated.role, updated.scoreFor(updated.role))
                            profileCoordinator.evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                        }
                    }
                }
                is DeepLinkPayload.JewelryGift -> {
                    val tier = runCatching { JewelryTier.valueOf(payload.tier) }.getOrNull()
                    if (tier == null || payload.orderId in current.redeemedFlowerIds) {
                        _toastMessages.emit(app.getString(R.string.msg_already_redeemed))
                    } else {
                        val relId = payload.relId ?: current.activeRelationship()?.id
                        var applied = false
                        val updated = prefsRepo.updateProgress { p ->
                            if (payload.orderId in p.redeemedFlowerIds) return@updateProgress p
                            applied = true
                            val next = p.copy(redeemedFlowerIds = p.redeemedFlowerIds + payload.orderId)
                            val targetRel = next.relationships.firstOrNull { it.id == relId }
                                ?: next.activeRelationship()
                                ?: Relationship(
                                    id = relId ?: "rel_${payload.from.take(8)}",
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
                        if (applied) {
                            soundManager.playBouquetReveal()
                            jewelryRevealModal.value = JewelryRevealModal(
                                tier = tier,
                                partnerName = payload.from,
                                note = payload.note,
                                giftShareText = null
                            )
                            profileCoordinator.evaluateAndRecordAchievements(current.unlockedAchievementIds, updated)
                        }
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
            profileCoordinator.evaluateAndRecordAchievements(emptySet(), updated)
            _navigateToFlowersEvent.emit(Unit)
        }
    }
}
