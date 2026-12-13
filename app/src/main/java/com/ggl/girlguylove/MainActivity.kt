package com.ggl.girlguylove

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.config.LocaleHelper
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.PartnerMissionTemplate
import com.ggl.girlguylove.domain.RadioStation
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.location.LocationCheckResult
import com.ggl.girlguylove.ui.GglViewModel
import com.ggl.girlguylove.ui.components.BouquetRevealDialog
import com.ggl.girlguylove.ui.components.DailyLimitDialog
import com.ggl.girlguylove.ui.components.IncomingDeepLinkDialog
import com.ggl.girlguylove.ui.components.InsufficientCoinsDialog
import com.ggl.girlguylove.ui.components.JewelryRevealDialog
import com.ggl.girlguylove.ui.components.MissionPassedDialog
import com.ggl.girlguylove.ui.screens.CreateMissionScreen
import com.ggl.girlguylove.ui.screens.FlowersScreen
import com.ggl.girlguylove.ui.screens.LeaderboardScreen
import com.ggl.girlguylove.ui.screens.OnboardingScreen
import com.ggl.girlguylove.ui.screens.RadioScreen
import com.ggl.girlguylove.ui.screens.RelationshipSubTab
import com.ggl.girlguylove.ui.screens.SelfImprovementScreen
import com.ggl.girlguylove.ui.screens.SettingsScreen
import com.ggl.girlguylove.ui.screens.SoloMissionLockScreen
import com.ggl.girlguylove.ui.screens.ViceIntroScreen
import com.ggl.girlguylove.ui.theme.GglTheme
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlinx.coroutines.launch

private enum class GglTab {
    INTRO,
    RELATIONSHIP,
    SELF,
    RADIO,
    LEADERBOARD,
    SETTINGS
}

private enum class CreateMissionMode {
    NONE,
    PARTNER,
    SOLO
}

class MainActivity : ComponentActivity() {
    private val viewModel: GglViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep the screen awake so the screensaver never activates while GGL is open
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        viewModel.attachActivity(this)
        handleIntentDeepLink(intent)

        setContent {
            GglRootApp(
                activity = this,
                viewModel = viewModel
            )
        }
    }

    override fun onResume() {
        super.onResume()
        (application as GglApplication).soundManager.resumeRadio()
    }

    override fun onPause() {
        (application as GglApplication).soundManager.pauseRadio()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentDeepLink(intent)
    }

    private fun handleIntentDeepLink(intent: Intent?) {
        val dataString = intent?.dataString ?: return
        if (BuildConfig.DEBUG && dataString.contains("seed_demo=1")) {
            viewModel.seedDemoRelationshipForDebug()
            return
        }
        viewModel.handleIncomingUri(dataString)
    }
}

@Composable
private fun GglRootApp(
    activity: MainActivity,
    viewModel: GglViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val app = activity.application as GglApplication
    val scope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(GglTab.INTRO) }
    var relationshipSubTab by rememberSaveable { mutableStateOf(RelationshipSubTab.MISSIONS) }
    var createMode by remember { mutableStateOf(CreateMissionMode.NONE) }
    var openCreateRelOnFlowers by remember { mutableStateOf(false) }
    var prefillPartnerIdea by remember { mutableStateOf<PartnerMissionTemplate?>(null) }
    var pendingLocationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingAvatarRelId by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val relId = pendingAvatarRelId
        pendingAvatarRelId = null
        if (uri != null && relId != null) {
            viewModel.setRelationshipAvatar(relId, uri)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val ok = granted.values.any { it }
        if (ok) {
            pendingLocationAction?.invoke()
        } else {
            Toast.makeText(
                activity,
                activity.getString(R.string.gps_permission_needed),
                Toast.LENGTH_SHORT
            ).show()
        }
        pendingLocationAction = null
    }

    fun runWithLocationPermission(action: () -> Unit) {
        if (app.locationHelper.hasLocationPermission()) {
            action()
        } else {
            pendingLocationAction = action
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(
        uiState.progress.soundEnabled,
        uiState.progress.radioStation,
        uiState.progress.radioVolume
    ) {
        app.soundManager.updateRadioState(
            enabled = uiState.progress.soundEnabled,
            station = uiState.progress.radioStation,
            volume = uiState.progress.radioVolume
        )
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToFlowersEvent.collect {
            createMode = CreateMissionMode.NONE
            relationshipSubTab = RelationshipSubTab.GIFTS
            currentTab = GglTab.RELATIONSHIP
        }
    }

    GglTheme(
        role = uiState.progress.role,
        themeChoice = uiState.progress.themeChoice
    ) {
        val palette = LocalGglPalette.current

        if (!uiState.progress.onboardingCompleted) {
            OnboardingScreen(
                initialName = uiState.progress.displayName,
                initialRole = uiState.progress.role,
                onComplete = { name, role, enabledExtras ->
                    viewModel.completeOnboarding(name, role, enabledExtras)
                    currentTab = GglTab.INTRO
                }
            )
        } else if (uiState.progress.activeSoloLock != null) {
            val activeLock = uiState.progress.activeSoloLock!!
            SoloMissionLockScreen(
                lock = activeLock,
                gpsFeedback = uiState.gpsFeedback?.takeIf { it.missionId == activeLock.missionId },
                onNavigateGps = { viewModel.openNavigationForLockedSolo() },
                onVerifyGps = {
                    runWithLocationPermission { viewModel.verifyGpsForLockedSolo() }
                },
                onCompleteLockedSolo = {
                    if (activeLock.hasGps) {
                        runWithLocationPermission { viewModel.completeLockedSoloMission() }
                    } else {
                        viewModel.completeLockedSoloMission()
                    }
                },
                onAbandonLockedSolo = { viewModel.abandonLockedSoloMission() }
            )
        } else if (createMode != CreateMissionMode.NONE) {
            CreateMissionScreen(
                isSoloMode = createMode == CreateMissionMode.SOLO,
                initialTitle = prefillPartnerIdea?.let { stringResource(it.titleRes) } ?: "",
                initialDesc = prefillPartnerIdea?.let { stringResource(it.descriptionRes) } ?: "",
                initialUseGps = prefillPartnerIdea?.suggestGps ?: false,
                onRequestMyLocation = { callback ->
                    runWithLocationPermission {
                        scope.launch {
                            val res = app.locationHelper.getCurrentLocation()
                            if (res is LocationCheckResult.Available) {
                                callback(res.latitude, res.longitude)
                            }
                        }
                    }
                },
                onSubmit = { title, desc, lat, lng, label, radius, durationSeconds ->
                    if (createMode == CreateMissionMode.SOLO) {
                        viewModel.createCustomSoloMission(title, desc, lat, lng, label, radius, durationSeconds)
                    } else {
                        viewModel.createAndSendPartnerMission(title, desc, lat, lng, label, radius)
                    }
                    prefillPartnerIdea = null
                    createMode = CreateMissionMode.NONE
                },
                onBack = {
                    prefillPartnerIdea = null
                    createMode = CreateMissionMode.NONE
                }
            )
        } else {
            val isBromance = uiState.progress.role == UserRole.BROMANCE
            val isFirstTime = uiState.progress.totalCompletedMissions == 0 &&
                uiState.progress.girlGivenConfirmedMissions == 0
            val radioIsOn = uiState.progress.soundEnabled &&
                uiState.progress.radioStation != RadioStation.OFF

            Scaffold(
                containerColor = palette.background,
                bottomBar = {
                    val secondTabIcon = if (isBromance) Icons.Default.SportsBar else Icons.Default.Favorite
                    val items = listOf(
                        NavItem(GglTab.INTRO, R.string.nav_intro, Icons.Default.AutoAwesome, false),
                        NavItem(GglTab.RELATIONSHIP, R.string.nav_relationship, secondTabIcon, false),
                        NavItem(GglTab.SELF, R.string.nav_self, Icons.Default.SelfImprovement, false),
                        NavItem(GglTab.RADIO, R.string.nav_radio, Icons.Default.Radio, radioIsOn),
                        NavItem(GglTab.LEADERBOARD, R.string.nav_leaderboard, Icons.Default.EmojiEvents, false),
                        NavItem(GglTab.SETTINGS, R.string.nav_settings, Icons.Default.Person, false)
                    )
                    GglCompactBottomBar(
                        items = items,
                        selectedTab = currentTab,
                        onSelectTab = { tab ->
                            app.soundManager.playTap()
                            currentTab = tab
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        GglTab.INTRO -> ViceIntroScreen(
                            soundManager = app.soundManager,
                            activeStation = uiState.progress.radioStation,
                            isFirstTimePlayer = isFirstTime,
                            onGoToMissions = {
                                app.soundManager.playTap()
                                currentTab = if (uiState.progress.role == UserRole.SINGLE) {
                                    GglTab.SELF
                                } else {
                                    GglTab.RELATIONSHIP
                                }
                            },
                            onOpenRadio = {
                                app.soundManager.playTap()
                                currentTab = GglTab.RADIO
                            }
                        )

                        GglTab.RELATIONSHIP -> FlowersScreen(
                            uiState = uiState,
                            selectedSubTab = relationshipSubTab,
                            onSelectSubTab = { relationshipSubTab = it },
                            onCreateRelationship = { partnerName, kind, famRole, targetMode ->
                                viewModel.createRelationshipAndInvite(partnerName, kind, famRole, targetMode)
                            },
                            onSelectRelationship = { viewModel.selectActiveRelationship(it) },
                            onPickRelationshipAvatar = { relId ->
                                pendingAvatarRelId = relId
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onSetRelationshipHidden = { relId, hidden ->
                                viewModel.setRelationshipHidden(relId, hidden)
                            },
                            onRenameRelationship = { relId, newName ->
                                viewModel.renameRelationship(relId, newName)
                            },
                            onRequestDeleteRelationship = { relId ->
                                viewModel.requestRelationshipDeletion(relId)
                            },
                            onCancelDeleteRelationship = { relId ->
                                viewModel.cancelRelationshipDeletion(relId)
                            },
                            onFinalizeDeleteRelationship = { relId ->
                                viewModel.finalizeRelationshipDeletion(relId)
                            },
                            onRestoreStreakCoins = { viewModel.restoreStreakWithCurrency(it) },
                            onBuyJewelry = { tier, note -> viewModel.buyJewelry(tier, note) },
                            onBuyGiftWithCoins = { qty, note, kind, isSelf ->
                                viewModel.buyDigitalGiftWithCoins(qty, note, kind, isSelf)
                            },
                            onRequestGift = { qty, note, kind ->
                                viewModel.requestDigitalGiftBySms(qty, note, kind)
                            },
                            onCreatePartnerMission = {
                                prefillPartnerIdea = null
                                createMode = CreateMissionMode.PARTNER
                            },
                            onShufflePartnerIdeas = { viewModel.shufflePartnerIdeas() },
                            onSendPartnerIdeaNow = { viewModel.sendPartnerTemplateNow(it) },
                            onCustomizePartnerIdea = { idea ->
                                prefillPartnerIdea = idea
                                createMode = CreateMissionMode.PARTNER
                            },
                            onShuffleFamilyIdeas = { viewModel.shuffleFamilyIdeas() },
                            onShuffleWorkouts = { viewModel.shuffleWorkouts() },
                            onChallengeBroWorkout = { viewModel.challengeBroWithWorkout(it) },
                            onAcceptWorkoutSolo = { viewModel.acceptWorkoutTemplate(it) },
                            onVerifyGps = { mission: MissionEntity ->
                                runWithLocationPermission { viewModel.verifyGpsForMission(mission) }
                            },
                            onNavigate = { viewModel.openNavigation(it) },
                            onCompleteMission = { mission ->
                                if (mission.targetLat != null && mission.targetLng != null) {
                                    runWithLocationPermission { viewModel.completeMission(mission) }
                                } else {
                                    viewModel.completeMission(mission)
                                }
                            },
                            onResendSms = { viewModel.shareExistingMissionSms(it) },
                            onResendAckSms = { viewModel.shareExistingAckSms(it) },
                            onOpenDailyLimitDialog = { viewModel.openDailyLimitDialog() },
                            autoOpenCreateDialog = openCreateRelOnFlowers,
                            onConsumedAutoOpenCreate = { openCreateRelOnFlowers = false }
                        )

                        GglTab.SELF -> SelfImprovementScreen(
                            uiState = uiState,
                            onCreateCustomSoloMission = {
                                prefillPartnerIdea = null
                                createMode = CreateMissionMode.SOLO
                            },
                            onShuffleSolo = { viewModel.shuffleSoloSuggestions() },
                            onAcceptSoloTemplate = { viewModel.acceptSoloTemplate(it) },
                            onShuffleWorkouts = { viewModel.shuffleWorkouts() },
                            onAcceptWorkoutTemplate = { viewModel.acceptWorkoutTemplate(it) },
                            onChallengeBroWorkout = { viewModel.challengeBroWithWorkout(it) },
                            onVerifyGps = { mission: MissionEntity ->
                                runWithLocationPermission { viewModel.verifyGpsForMission(mission) }
                            },
                            onNavigate = { viewModel.openNavigation(it) },
                            onCompleteMission = { mission ->
                                if (mission.targetLat != null && mission.targetLng != null) {
                                    runWithLocationPermission { viewModel.completeMission(mission) }
                                } else {
                                    viewModel.completeMission(mission)
                                }
                            },
                            onResendSms = { viewModel.shareExistingMissionSms(it) },
                            onResendAckSms = { viewModel.shareExistingAckSms(it) },
                            onOpenDailyLimitDialog = { viewModel.openDailyLimitDialog() }
                        )

                        GglTab.RADIO -> RadioScreen(
                            uiState = uiState,
                            onSelectStation = { viewModel.selectRadioStation(it) },
                            onVolumeChange = { viewModel.setRadioVolume(it) }
                        )

                        GglTab.LEADERBOARD -> LeaderboardScreen(
                            uiState = uiState,
                            onOpenPlayLeaderboard = { role -> viewModel.openPlayLeaderboard(activity, role) },
                            onOpenPlayAchievements = { viewModel.openPlayAchievements(activity) },
                            onSyncCloud = { viewModel.syncCloud(activity) }
                        )

                        GglTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onSaveSettings = { name, role, theme, appLanguage, sound, extraModes ->
                                val prevLang = LocaleHelper.getSavedLanguage(activity)
                                LocaleHelper.saveLanguage(activity, appLanguage)
                                viewModel.updateProfileSettings(name, role, theme, appLanguage, sound, extraModes)
                                if (appLanguage != prevLang) {
                                    activity.recreate()
                                } else {
                                    currentTab = GglTab.RELATIONSHIP
                                }
                            },
                            onInviteFriend = { viewModel.inviteFriendBySms() },
                            onSupportDevelopment = { viewModel.purchaseSupportDev5Eur() }
                        )
                    }
                }
            }
        }

        uiState.insufficientCoinsModal?.let { modal ->
            InsufficientCoinsDialog(
                modal = modal,
                onEarnSolo = {
                    viewModel.dismissInsufficientCoinsModal()
                    currentTab = GglTab.SELF
                },
                onBuyCoinPacks = { packs ->
                    viewModel.buyCurrencyPack10(packs)
                },
                onDismiss = { viewModel.dismissInsufficientCoinsModal() },
                formattedPackPrice = uiState.billingFormattedPrices[AppConfig.CURRENCY_PACK_10_PRODUCT_ID]
            )
        }

        uiState.incomingPayload?.let { payload ->
            IncomingDeepLinkDialog(
                payload = payload,
                onAccept = { viewModel.acceptIncomingPayload(it) },
                onDismiss = { viewModel.dismissIncomingPayload() }
            )
        }

        uiState.missionPassedModal?.let { modal ->
            MissionPassedDialog(
                modal = modal,
                onSendAckSms = { viewModel.sendMissionAckSms(it) },
                onDismiss = { viewModel.dismissMissionPassedModal() }
            )
        }

        uiState.bouquetRevealModal?.let { modal ->
            BouquetRevealDialog(
                modal = modal,
                onSendGiftSms = { viewModel.shareFlowerGiftSms(it) },
                onDismiss = { viewModel.dismissBouquetReveal() }
            )
        }

        uiState.jewelryRevealModal?.let { modal ->
            JewelryRevealDialog(
                modal = modal,
                onSendShare = { shareText -> viewModel.shareJewelryGiftSms(shareText) },
                onDismiss = { viewModel.dismissJewelryReveal() }
            )
        }

        if (uiState.showDailyLimitDialog) {
            DailyLimitDialog(
                progress = uiState.progress,
                onSwitchRole = { viewModel.switchRoleQuick(it) },
                onDismiss = { viewModel.dismissDailyLimitDialog() }
            )
        }
    }
}

private data class NavItem(
    val tab: GglTab,
    val labelRes: Int,
    val icon: ImageVector,
    val showLiveDot: Boolean
)

@Composable
private fun GglCompactBottomBar(
    items: List<NavItem>,
    selectedTab: GglTab,
    onSelectTab: (GglTab) -> Unit
) {
    val palette = LocalGglPalette.current
    Surface(
        color = palette.cardBottom,
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.bannerBrush)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.tab == selectedTab
                    val tint = if (selected) palette.inkOutline else palette.textMuted
                    val itemShape = RoundedCornerShape(14.dp)
                    val baseMod = Modifier
                        .weight(1f)
                        .clip(itemShape)
                    val styledMod = if (selected) {
                        baseMod
                            .background(palette.bannerBrush)
                            .border(1.5.dp, palette.inkOutline, itemShape)
                    } else {
                        baseMod
                    }
                    Column(
                        modifier = styledMod
                            .clickable { onSelectTab(item.tab) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            if (item.showLiveDot) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(palette.ecoGreen)
                                )
                            }
                        }
                        Text(
                            text = stringResource(item.labelRes),
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
