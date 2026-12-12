package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.SoloMissionTemplate
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun SelfImprovementScreen(
    uiState: GglUiState,
    onCreateCustomSoloMission: () -> Unit,
    onShuffleSolo: () -> Unit,
    onAcceptSoloTemplate: (SoloMissionTemplate) -> Unit,
    onShuffleWorkouts: () -> Unit,
    onAcceptWorkoutTemplate: (WorkoutMissionTemplate) -> Unit,
    onChallengeBroWorkout: (WorkoutMissionTemplate) -> Unit,
    onVerifyGps: (MissionEntity) -> Unit,
    onNavigate: (MissionEntity) -> Unit,
    onCompleteMission: (MissionEntity) -> Unit,
    onResendSms: (MissionEntity) -> Unit,
    onResendAckSms: (MissionEntity) -> Unit,
    onOpenDailyLimitDialog: () -> Unit
) {
    val palette = LocalGglPalette.current
    val progress = uiState.progress
    val activeSoloMissions = uiState.missions.filter {
        it.type == MissionType.SOLO && (it.status == MissionStatus.PENDING || it.status == MissionStatus.SENT)
    }
    val historySoloMissions = uiState.missions.filter {
        it.type == MissionType.SOLO && (it.status == MissionStatus.COMPLETED || it.status == MissionStatus.CONFIRMED)
    }
    val completedTodayInMode = progress.completedTodayFor(progress.role)
    val canCompleteToday = GameRules.canCompleteMissionToday(completedTodayInMode)
    val currentRank = AchievementEvaluator.currentRankTitle(progress.totalHearts)
    val achievementsUnlocked = remember(progress) {
        AchievementEvaluator.evaluateAll(progress)
    }
    val unlockedCount = achievementsUnlocked.count { it.unlocked }

    TropicalTwilightBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.self_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.primary
                        )
                        ViceInfoIconButton(
                            title = stringResource(R.string.self_screen_title),
                            message = stringResource(R.string.self_info_body)
                        )
                    }
                    ViceStickerPill(
                        text = if (currentRank != null) {
                            "${currentRank.emoji} ${stringResource(currentRank.titleRes)}"
                        } else {
                            "✨ ${stringResource(R.string.rank_rookie)}"
                        },
                        borderColor = palette.goldAccent
                    )
                }
            }

            item {
                VicePopCard(
                    headerTitle = "⚡ ${progress.displayName}",
                    headerBadge = stringResource(R.string.hud_daily_missions, completedTodayInMode),
                    headerBrush = palette.progressBannerBrush,
                    accentColor = palette.secondary,
                    headerTrailing = {
                        ViceInfoIconButton(
                            title = stringResource(R.string.info_currency_title),
                            message = stringResource(R.string.info_currency_body),
                            onDarkHeader = true
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SelfStatColumn(
                            label = stringResource(R.string.stat_coins_label),
                            value = "💰 ${progress.currencyBalance}"
                        )
                        SelfStatColumn(
                            label = stringResource(R.string.stat_solo_done_label),
                            value = "${progress.soloMissionsCompleted}"
                        )
                        SelfStatColumn(
                            label = stringResource(R.string.stat_total_hearts_label),
                            value = "❤️ ${progress.totalHearts}"
                        )
                        SelfStatColumn(
                            label = stringResource(R.string.stat_achievements_label),
                            value = "🏆 $unlockedCount/${achievementsUnlocked.size}"
                        )
                    }
                }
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

            if (activeSoloMissions.isNotEmpty()) {
                item {
                    ViceSectionHeader(
                        text = stringResource(R.string.section_active_solo_missions),
                        accentColor = palette.primary
                    )
                }
                items(activeSoloMissions, key = { it.id }) { mission ->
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

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViceSectionHeader(
                        text = stringResource(R.string.section_solo_missions),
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

            items(uiState.workoutSuggestions, key = { "self_${it.id}" }) { workout ->
                WorkoutChallengeCard(
                    template = workout,
                    onAcceptSolo = { onAcceptWorkoutTemplate(workout) },
                    onChallengeBro = { onChallengeBroWorkout(workout) }
                )
            }

            if (historySoloMissions.isNotEmpty()) {
                item {
                    ViceSectionHeader(
                        text = stringResource(R.string.section_history_missions),
                        accentColor = palette.textMuted
                    )
                }
                items(historySoloMissions.take(5), key = { "self_hist_${it.id}" }) { mission ->
                    HistoryMissionCard(
                        mission = mission,
                        onResendAckSms = { onResendAckSms(mission) }
                    )
                }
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
        }
    }
}

@Composable
private fun SelfStatColumn(
    label: String,
    value: String
) {
    val palette = LocalGglPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = palette.goldAccent,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp
        )
        Text(
            text = label,
            color = palette.textMuted,
            fontSize = 11.sp
        )
    }
}
