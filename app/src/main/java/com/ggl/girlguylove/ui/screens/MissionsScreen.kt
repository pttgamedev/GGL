package com.ggl.girlguylove.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.PartnerMissionTemplate
import com.ggl.girlguylove.domain.Relationship
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.domain.SoloMissionTemplate
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.GpsVerificationFeedback
import com.ggl.girlguylove.ui.components.RelationshipAvatar
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.VicePopProgressBanner
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.components.ViceShareIconButton
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlinx.coroutines.delay

@Composable
fun MissionsScreen(
    uiState: GglUiState,
    onCreatePartnerMission: () -> Unit,
    onCreateCustomSoloMission: () -> Unit,
    onShuffleSolo: () -> Unit,
    onAcceptSoloTemplate: (SoloMissionTemplate) -> Unit,
    onShufflePartnerIdeas: () -> Unit,
    onSendPartnerIdeaNow: (PartnerMissionTemplate) -> Unit,
    onCustomizePartnerIdea: (PartnerMissionTemplate) -> Unit,
    onShuffleFamilyIdeas: () -> Unit,
    onShuffleWorkouts: () -> Unit,
    onAcceptWorkoutTemplate: (WorkoutMissionTemplate) -> Unit,
    onChallengeBroWorkout: (WorkoutMissionTemplate) -> Unit,
    onVerifyGps: (MissionEntity) -> Unit,
    onNavigate: (MissionEntity) -> Unit,
    onCompleteMission: (MissionEntity) -> Unit,
    onResendSms: (MissionEntity) -> Unit,
    onResendAckSms: (MissionEntity) -> Unit,
    onOpenDailyLimitDialog: () -> Unit,
    onOpenRelationshipTab: () -> Unit
) {
    val palette = LocalGglPalette.current
    val progress = uiState.progress
    val activeMissions = uiState.missions.filter { it.status == MissionStatus.PENDING || it.status == MissionStatus.SENT }
    val historyMissions = uiState.missions.filter { it.status == MissionStatus.COMPLETED || it.status == MissionStatus.CONFIRMED }
    val completedTodayInMode = progress.completedTodayFor(progress.role)
    val canCompleteToday = GameRules.canCompleteMissionToday(completedTodayInMode)
    val activeRel = progress.activeRelationship()
    val loyaltyActive = GameRules.hasLoyaltyBonus(progress)
    val (unlockCur, unlockTarget) = GameRules.flowerUnlockProgress(
        progress.role,
        progress.totalCompletedMissions,
        progress.girlGivenConfirmedMissions,
        activeRel
    )
    val isUnlocked = GameRules.isFlowersUnlocked(
        progress.role,
        progress.totalCompletedMissions,
        progress.girlGivenConfirmedMissions,
        activeRel
    )
    val isSingleMode = progress.role == UserRole.SINGLE
    val isFamilyChild = progress.role == UserRole.FAMILY && activeRel?.myFamilyRole == FamilyMemberRole.CHILD
    val canGivePartnerMissions = progress.role == UserRole.GIRL ||
        progress.role == UserRole.GAY ||
        progress.role == UserRole.BROMANCE ||
        (progress.role == UserRole.FAMILY && !isFamilyChild)

    TropicalTwilightBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TopHudHeader(
                    role = progress.role,
                    hearts = progress.displayHeartsForCurrentMode(),
                    globalHeartsForRank = progress.totalHearts,
                    coins = progress.currencyBalance,
                    completedToday = completedTodayInMode,
                    activeRelationship = activeRel,
                    loyaltyActive = loyaltyActive,
                    onTapRelationship = onOpenRelationshipTab
                )
            }

            if (!isSingleMode) {
                item {
                    if (activeRel == null) {
                        VicePopCard(
                            headerTitle = "💑 " + stringResource(R.string.rel_hero_cta_title),
                            headerBrush = palette.bannerBrush,
                            accentColor = palette.primary,
                            headerTrailing = {
                                ViceInfoIconButton(
                                    title = stringResource(R.string.info_relationship_title),
                                    message = stringResource(R.string.rel_hero_cta_body),
                                    onDarkHeader = true
                                )
                            }
                        ) {
                            VicePopButton(
                                text = stringResource(R.string.rel_hero_cta_btn),
                                leadingIcon = Icons.Default.PersonAdd,
                                onClick = onOpenRelationshipTab,
                                brush = palette.bannerBrush,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        val relIcon = when (activeRel.kind) {
                            RelationshipKind.PARENT_CHILD -> "👨‍👧"
                            RelationshipKind.STEPPARENT -> "🏡"
                            RelationshipKind.BROMANCE -> "🍻"
                            RelationshipKind.PARTNER -> "💑"
                        }
                        VicePopCard(
                            headerTitle = "$relIcon ${activeRel.partnerName} • ${activeRel.hearts} ❤️",
                            headerBadge = "🔥 ${activeRel.currentStreakDays} d" +
                                if (loyaltyActive && (progress.role == UserRole.GIRL || progress.role == UserRole.GUY)) " • 💎" else "",
                            headerBrush = palette.bannerBrush,
                            accentColor = palette.primary
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RelationshipAvatar(
                                    avatarPath = activeRel.avatarPath,
                                    kind = activeRel.kind,
                                    size = 56.dp,
                                    onClick = onOpenRelationshipTab
                                )
                                Text(
                                    text = stringResource(R.string.rel_streak_label, activeRel.currentStreakDays, activeRel.bestStreakDays),
                                    color = palette.goldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            VicePopOutlinedButton(
                                text = stringResource(R.string.rel_new_or_manage_btn),
                                leadingIcon = Icons.Default.Groups,
                                onClick = onOpenRelationshipTab,
                                borderColor = palette.primary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                FlowerUnlockCard(
                    role = progress.role,
                    current = unlockCur,
                    target = unlockTarget,
                    isUnlocked = isUnlocked
                )
            }

            if (!canCompleteToday) {
                item {
                    val modeName = when (progress.role) {
                        UserRole.GIRL -> stringResource(R.string.role_girl)
                        UserRole.GUY -> stringResource(R.string.role_guy)
                        UserRole.GAY -> stringResource(R.string.role_gay)
                        UserRole.SINGLE -> stringResource(R.string.role_single)
                        UserRole.BROMANCE -> stringResource(R.string.role_bromance)
                        UserRole.FAMILY -> stringResource(R.string.role_family)
                    }
                    VicePopCard(
                        headerTitle = "⛔ " + stringResource(R.string.daily_limit_dialog_title),
                        headerBrush = palette.coinBannerBrush,
                        accentColor = palette.goldAccent
                    ) {
                        Text(
                            text = stringResource(R.string.daily_limit_banner_mode, modeName),
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        VicePopButton(
                            text = stringResource(R.string.btn_switch_mode_now),
                            leadingIcon = Icons.Default.SwapHoriz,
                            onClick = onOpenDailyLimitDialog,
                            brush = palette.coinBannerBrush,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (canGivePartnerMissions) {
                item {
                    VicePopButton(
                        text = stringResource(R.string.btn_new_partner_mission),
                        leadingIcon = Icons.Default.Flag,
                        onClick = onCreatePartnerMission,
                        brush = palette.bannerBrush,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!isSingleMode || activeMissions.isNotEmpty()) {
                item {
                    ViceSectionHeader(
                        text = stringResource(
                            if (isSingleMode) R.string.section_active_solo_missions else R.string.section_partner_missions
                        ),
                        accentColor = palette.primary
                    )
                }

                if (activeMissions.isEmpty()) {
                    item {
                        VicePopCard {
                            Text(
                                text = stringResource(R.string.empty_partner_missions),
                                color = palette.textMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(activeMissions, key = { it.id }) { mission ->
                        ActiveMissionCard(
                            mission = mission,
                            canCompleteToday = canCompleteToday,
                            gpsFeedback = uiState.gpsFeedback?.takeIf { it.missionId == mission.id },
                            onVerifyGps = { onVerifyGps(mission) },
                            onNavigate = { onNavigate(mission) },
                            onComplete = { onCompleteMission(mission) },
                            onResendSms = { onResendSms(mission) }
                        )
                    }
                }
            }

            if (progress.role == UserRole.GIRL || progress.role == UserRole.GAY) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViceSectionHeader(
                            text = stringResource(R.string.section_partner_ideas),
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onShufflePartnerIdeas) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.secondary)
                            Text(
                                text = stringResource(R.string.btn_shuffle_solo),
                                color = palette.secondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                items(uiState.partnerIdeas, key = { it.id }) { idea ->
                    PartnerIdeaCard(
                        template = idea,
                        onSendNow = { onSendPartnerIdeaNow(idea) },
                        onCustomize = { onCustomizePartnerIdea(idea) }
                    )
                }
            }

            if (progress.role == UserRole.FAMILY && !isFamilyChild) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViceSectionHeader(
                            text = stringResource(R.string.section_family_ideas),
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onShuffleFamilyIdeas) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.secondary)
                            Text(
                                text = stringResource(R.string.btn_shuffle_solo),
                                color = palette.secondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                items(uiState.familyIdeas, key = { it.id }) { idea ->
                    PartnerIdeaCard(
                        template = idea,
                        onSendNow = { onSendPartnerIdeaNow(idea) },
                        onCustomize = { onCustomizePartnerIdea(idea) }
                    )
                }
            }

            if (progress.role == UserRole.BROMANCE) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViceSectionHeader(
                            text = stringResource(R.string.section_bromance_workouts),
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onShuffleWorkouts) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.secondary)
                            Text(
                                text = stringResource(R.string.btn_shuffle_solo),
                                color = palette.secondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                item {
                    WorkoutTimerCard()
                }

                items(uiState.workoutSuggestions, key = { it.id }) { workout ->
                    WorkoutChallengeCard(
                        template = workout,
                        onAcceptSolo = { onAcceptWorkoutTemplate(workout) },
                        onChallengeBro = { onChallengeBroWorkout(workout) }
                    )
                }
            }

            item {
                SoloCurrencyBannerCard(
                    currencyBalance = progress.currencyBalance
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViceSectionHeader(
                        text = stringResource(
                            if (progress.role == UserRole.GUY || isFamilyChild) {
                                R.string.section_solo_while_waiting
                            } else {
                                R.string.section_solo_missions
                            }
                        ),
                        accentColor = palette.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onShuffleSolo) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.secondary)
                        Text(
                            text = stringResource(R.string.btn_shuffle_solo),
                            color = palette.secondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            items(uiState.soloSuggestions, key = { it.id }) { template ->
                SoloSuggestionCard(
                    template = template,
                    onAccept = { onAcceptSoloTemplate(template) }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onCreateCustomSoloMission) {
                        Text(
                            text = stringResource(R.string.btn_custom_solo_subtle),
                            color = palette.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (historyMissions.isNotEmpty()) {
                item {
                    ViceSectionHeader(
                        text = stringResource(R.string.section_history_missions),
                        accentColor = palette.textMuted
                    )
                }
                items(historyMissions.take(10), key = { "hist_${it.id}" }) { mission ->
                    HistoryMissionCard(
                        mission = mission,
                        onResendAckSms = { onResendAckSms(mission) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun PartnerIdeaCard(
    template: PartnerMissionTemplate,
    onSendNow: () -> Unit,
    onCustomize: () -> Unit
) {
    val palette = LocalGglPalette.current
    VicePopCard(
        headerTitle = stringResource(template.titleRes),
        headerBadge = "+1 ❤️",
        headerBrush = palette.bannerBrush,
        accentColor = palette.primary
    ) {
        Text(
            text = stringResource(template.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VicePopOutlinedButton(
                text = stringResource(R.string.btn_customize_gps),
                leadingIcon = Icons.Default.LocationOn,
                onClick = onCustomize,
                borderColor = palette.secondary,
                modifier = Modifier.weight(1f)
            )
            VicePopButton(
                text = stringResource(R.string.btn_send_now),
                leadingIcon = Icons.AutoMirrored.Filled.Send,
                onClick = onSendNow,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun WorkoutTimerCard() {
    val palette = LocalGglPalette.current
    var presetSeconds by remember { mutableIntStateOf(90) }
    var remainingSeconds by remember { mutableIntStateOf(90) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                running = false
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeText = "%02d:%02d".format(mins, secs)

    VicePopCard(
        headerTitle = "⏱ " + stringResource(R.string.timer_title),
        headerBadge = if (remainingSeconds == 0) stringResource(R.string.timer_done) else timeText,
        headerBrush = palette.bannerBrush,
        accentColor = palette.goldAccent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(60 to "60s", 90 to "90s", 120 to "2m").forEach { (sec, label) ->
                VicePopOutlinedButton(
                    text = label,
                    onClick = {
                        running = false
                        presetSeconds = sec
                        remainingSeconds = sec
                    },
                    borderColor = if (presetSeconds == sec) palette.goldAccent else palette.secondary,
                    textColor = if (presetSeconds == sec) palette.goldAccent else palette.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VicePopButton(
                text = if (running) stringResource(R.string.timer_pause) else stringResource(R.string.timer_start),
                leadingIcon = if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                onClick = {
                    if (remainingSeconds == 0) remainingSeconds = presetSeconds
                    running = !running
                },
                modifier = Modifier.weight(1f)
            )
            VicePopOutlinedButton(
                text = stringResource(R.string.timer_reset),
                leadingIcon = Icons.Default.Refresh,
                onClick = {
                    running = false
                    remainingSeconds = presetSeconds
                },
                borderColor = palette.textMuted,
                textColor = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun WorkoutChallengeCard(
    template: WorkoutMissionTemplate,
    onAcceptSolo: () -> Unit,
    onChallengeBro: () -> Unit
) {
    val palette = LocalGglPalette.current
    val durationLabel = GameRules.formatDurationShort(template.durationSeconds)
    VicePopCard(
        headerTitle = stringResource(template.titleRes),
        headerBadge = "⏱ $durationLabel • +1 💰",
        headerBrush = palette.bannerBrush
    ) {
        Text(
            text = stringResource(template.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VicePopOutlinedButton(
                text = stringResource(R.string.btn_accept_solo_timed_currency, durationLabel),
                leadingIcon = Icons.Default.PlayArrow,
                onClick = onAcceptSolo,
                modifier = Modifier.weight(1f)
            )
            VicePopButton(
                text = stringResource(R.string.btn_challenge_bro_sms),
                leadingIcon = Icons.Default.FitnessCenter,
                onClick = onChallengeBro,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TopHudHeader(
    role: UserRole,
    hearts: Int,
    globalHeartsForRank: Int,
    coins: Int,
    completedToday: Int,
    activeRelationship: Relationship?,
    loyaltyActive: Boolean,
    onTapRelationship: () -> Unit
) {
    val palette = LocalGglPalette.current
    val roleLabel = when (role) {
        UserRole.GIRL -> stringResource(R.string.role_girl).uppercase()
        UserRole.GUY -> stringResource(R.string.role_guy).uppercase()
        UserRole.GAY -> stringResource(R.string.role_gay).uppercase()
        UserRole.SINGLE -> stringResource(R.string.role_single).uppercase()
        UserRole.BROMANCE -> stringResource(R.string.role_bromance).uppercase()
        UserRole.FAMILY -> stringResource(R.string.role_family).uppercase()
    }
    val rank = AchievementEvaluator.currentRankTitle(globalHeartsForRank)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GGL • $roleLabel",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ViceStickerPill(text = "❤️ $hearts", borderColor = palette.primary)
                ViceStickerPill(text = "💰 $coins", borderColor = palette.goldAccent)
                ViceStickerPill(
                    text = stringResource(R.string.hud_daily_missions, completedToday),
                    borderColor = palette.secondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rank != null) {
                ViceStickerPill(
                    text = "${rank.emoji} ${stringResource(rank.titleRes).uppercase()}",
                    borderColor = palette.goldAccent
                )
            }
            if (role != UserRole.SINGLE) {
                val relText = if (activeRelationship != null) {
                    val icon = when (activeRelationship.kind) {
                        RelationshipKind.PARENT_CHILD -> "👨‍👧"
                        RelationshipKind.STEPPARENT -> "🏡"
                        RelationshipKind.BROMANCE -> "🍻"
                        RelationshipKind.PARTNER -> "💑"
                    }
                    val daysUnit = stringResource(R.string.unit_days_short)
                    val base = "$icon ${activeRelationship.partnerName} • 🔥 ${activeRelationship.currentStreakDays} $daysUnit"
                    if (loyaltyActive && (role == UserRole.GIRL || role == UserRole.GUY)) "$base • 💎" else base
                } else {
                    (if (role == UserRole.FAMILY) "🏡 " else "💑 ") + stringResource(R.string.rel_new_btn)
                }
                ViceStickerPill(
                    text = relText,
                    borderColor = palette.secondary,
                    modifier = Modifier.clickable(onClick = onTapRelationship)
                )
            }
        }
    }
}

@Composable
internal fun SoloCurrencyBannerCard(currencyBalance: Int) {
    val palette = LocalGglPalette.current
    val progressToNextGift = (currencyBalance % GameRules.CURRENCY_PER_GIFT_UNIT).toFloat() /
        GameRules.CURRENCY_PER_GIFT_UNIT.toFloat()
    VicePopProgressBanner(
        text = "💰 " + stringResource(R.string.currency_compact_label, currencyBalance),
        progress = if (currencyBalance >= GameRules.CURRENCY_PER_GIFT_UNIT &&
            currencyBalance % GameRules.CURRENCY_PER_GIFT_UNIT == 0
        ) 1f else progressToNextGift,
        gradientBrush = palette.coinBannerBrush,
        trailingAction = {
            ViceInfoIconButton(
                title = stringResource(R.string.info_currency_title),
                message = stringResource(R.string.info_currency_body),
                onDarkHeader = true
            )
        }
    )
}

@Composable
internal fun FlowerUnlockCard(
    role: UserRole,
    current: Int,
    target: Int,
    isUnlocked: Boolean
) {
    val palette = LocalGglPalette.current
    val emoji = if (role == UserRole.BROMANCE) "🍻" else "💐"
    val label = if (isUnlocked) "$emoji $current/$target ✓" else "$emoji $current/$target"
    val fullInfo = when {
        role == UserRole.BROMANCE && isUnlocked -> stringResource(R.string.pint_unlock_ready)
        role == UserRole.BROMANCE -> stringResource(R.string.pint_unlock_locked, current, target)
        isUnlocked -> stringResource(R.string.flower_unlock_ready)
        role == UserRole.GIRL -> stringResource(R.string.flower_unlock_locked_given, current, target)
        else -> stringResource(R.string.flower_unlock_locked_completed, current, target)
    }
    val brush = if (isUnlocked) {
        Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF6EE7B7)))
    } else {
        palette.progressBannerBrush
    }
    VicePopProgressBanner(
        text = label,
        progress = current.toFloat() / target.toFloat(),
        gradientBrush = brush,
        trailingAction = {
            ViceInfoIconButton(
                title = stringResource(R.string.info_unlock_title),
                message = fullInfo,
                onDarkHeader = true
            )
        }
    )
}

@Composable
internal fun ActiveMissionCard(
    mission: MissionEntity,
    canCompleteToday: Boolean,
    gpsFeedback: GpsVerificationFeedback?,
    onVerifyGps: () -> Unit,
    onNavigate: () -> Unit,
    onComplete: () -> Unit,
    onResendSms: () -> Unit,
    collapsible: Boolean = false
) {
    val palette = LocalGglPalette.current
    val hasGps = mission.targetLat != null && mission.targetLng != null
    val isSentByMe = mission.status == MissionStatus.SENT
    val headerLabel = if (mission.type == MissionType.SOLO) {
        "SOLO"
    } else {
        stringResource(R.string.mission_from, mission.fromName)
    }

    if (collapsible) {
        var expanded by remember(mission.id) { mutableStateOf(false) }
        val statusSummary = if (isSentByMe) {
            stringResource(R.string.status_sent)
        } else {
            "+1 ❤️"
        }
        val compactMeta = buildString {
            if (hasGps) {
                append("📍 ")
                append(mission.locationLabel ?: "GPS")
                append(" • ")
            }
            append(statusSummary)
        }

        VicePopCard(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            accentColor = palette.primary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mission.title,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = if (expanded) 3 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = compactMeta,
                        color = if (isSentByMe) palette.goldAccent else palette.secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isSentByMe) {
                    ViceShareIconButton(
                        onClick = onResendSms,
                        contentDescription = stringResource(R.string.btn_resend_sms)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = palette.secondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = headerLabel,
                        color = palette.secondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (mission.description.isNotBlank()) {
                        Text(
                            text = mission.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted
                        )
                    }
                    if (hasGps) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.primary)
                            Text(
                                text = "${mission.locationLabel ?: "GPS"} • ${stringResource(R.string.gps_required_radius, mission.radiusMeters)}",
                                color = palette.primary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    if (gpsFeedback != null) {
                        Text(
                            text = gpsFeedback.message,
                            color = if (gpsFeedback.isInRange) palette.ecoGreen else palette.goldAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!isSentByMe) {
                        if (hasGps) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VicePopOutlinedButton(
                                    text = stringResource(R.string.btn_navigate),
                                    leadingIcon = Icons.Default.Navigation,
                                    onClick = onNavigate,
                                    modifier = Modifier.weight(1f)
                                )
                                VicePopOutlinedButton(
                                    text = stringResource(R.string.btn_check_gps),
                                    leadingIcon = Icons.Default.MyLocation,
                                    onClick = onVerifyGps,
                                    borderColor = palette.primary,
                                    textColor = palette.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        VicePopButton(
                            text = if (canCompleteToday) {
                                stringResource(R.string.btn_complete_mission)
                            } else {
                                "⛔ " + stringResource(R.string.daily_limit_dialog_title)
                            },
                            leadingIcon = Icons.Default.CheckCircle,
                            onClick = onComplete,
                            enabled = !hasGps || gpsFeedback?.isInRange != false || !canCompleteToday,
                            brush = if (canCompleteToday) palette.ctaBrush else palette.coinBannerBrush,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        return
    }

    VicePopCard(
        headerTitle = headerLabel,
        headerBadge = if (mission.type == MissionType.SOLO) "+1 💰" else "+1 ❤️",
        headerBrush = if (mission.type == MissionType.SOLO) palette.coinBannerBrush else palette.bannerBrush,
        accentColor = palette.primary
    ) {
        Text(
            text = mission.title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        if (mission.description.isNotBlank()) {
            Text(
                text = mission.description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted
            )
        }

        if (hasGps) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.primary)
                Text(
                    text = "${mission.locationLabel ?: "GPS"} • ${stringResource(R.string.gps_required_radius, mission.radiusMeters)}",
                    color = palette.primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        if (gpsFeedback != null) {
            Text(
                text = gpsFeedback.message,
                color = if (gpsFeedback.isInRange) palette.ecoGreen else palette.goldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (isSentByMe) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.status_sent),
                    color = palette.goldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                ViceShareIconButton(
                    onClick = onResendSms,
                    contentDescription = stringResource(R.string.btn_resend_sms)
                )
            }
        } else {
            if (hasGps) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VicePopOutlinedButton(
                        text = stringResource(R.string.btn_navigate),
                        leadingIcon = Icons.Default.Navigation,
                        onClick = onNavigate,
                        modifier = Modifier.weight(1f)
                    )
                    VicePopOutlinedButton(
                        text = stringResource(R.string.btn_check_gps),
                        leadingIcon = Icons.Default.MyLocation,
                        onClick = onVerifyGps,
                        borderColor = palette.primary,
                        textColor = palette.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            VicePopButton(
                text = if (canCompleteToday) {
                    stringResource(R.string.btn_complete_mission)
                } else {
                    "⛔ " + stringResource(R.string.daily_limit_dialog_title)
                },
                leadingIcon = Icons.Default.CheckCircle,
                onClick = onComplete,
                enabled = !hasGps || gpsFeedback?.isInRange != false || !canCompleteToday,
                brush = if (canCompleteToday) palette.ctaBrush else palette.coinBannerBrush,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun SoloSuggestionCard(
    template: SoloMissionTemplate,
    onAccept: () -> Unit
) {
    val palette = LocalGglPalette.current
    val durationLabel = GameRules.formatDurationShort(template.durationSeconds)
    VicePopCard(
        headerTitle = stringResource(template.category.labelRes).uppercase(),
        headerBadge = "⏱ $durationLabel • +1 💰",
        headerBrush = palette.coinBannerBrush,
        accentColor = palette.secondary
    ) {
        Text(
            text = stringResource(template.titleRes),
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Text(
            text = stringResource(template.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted
        )
        VicePopOutlinedButton(
            text = stringResource(R.string.btn_accept_solo_timed_currency, durationLabel),
            leadingIcon = Icons.Default.PlayArrow,
            onClick = onAccept,
            borderColor = palette.secondary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun HistoryMissionCard(
    mission: MissionEntity,
    onResendAckSms: () -> Unit
) {
    val palette = LocalGglPalette.current
    VicePopCard(
        contentPadding = PaddingValues(12.dp),
        accentColor = palette.textMuted
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mission.title,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                val statusLabel = if (mission.status == MissionStatus.CONFIRMED) {
                    stringResource(R.string.status_confirmed)
                } else {
                    stringResource(R.string.status_completed)
                }
                val rewardTag = if (mission.type == MissionType.SOLO) "+1 💰" else "+1 ❤️"
                Text(
                    text = "$statusLabel • $rewardTag",
                    color = palette.goldAccent,
                    fontSize = 13.sp
                )
            }
            if (mission.ackUrl != null) {
                ViceShareIconButton(
                    onClick = onResendAckSms,
                    contentDescription = stringResource(R.string.btn_send_ack_sms)
                )
            }
        }
    }
}
