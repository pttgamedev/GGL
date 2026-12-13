package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.AchievementStatus
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.VicePopProgressBanner
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.GglPalettes
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun LeaderboardScreen(
    uiState: GglUiState,
    onOpenPlayLeaderboard: (UserRole) -> Unit,
    onOpenPlayAchievements: () -> Unit,
    onSyncCloud: () -> Unit
) {
    val palette = LocalGglPalette.current
    val progress = uiState.progress
    val enabledModes = progress.enabledModes()
    var selectedTab by remember(progress.role, enabledModes) {
        mutableStateOf(if (progress.role in enabledModes) progress.role else enabledModes.first())
    }

    LaunchedEffect(enabledModes) {
        if (selectedTab !in enabledModes) {
            selectedTab = progress.role
        }
    }

    val modeLabelResMap = mapOf(
        UserRole.GUY to R.string.role_guy,
        UserRole.GIRL to R.string.role_girl,
        UserRole.GAY to R.string.role_gay,
        UserRole.SINGLE to R.string.role_single,
        UserRole.BROMANCE to R.string.role_bromance,
        UserRole.FAMILY to R.string.role_family_short
    )

    val achievementStatuses = remember(progress) { AchievementEvaluator.evaluateAll(progress) }
    val unlockedCount = achievementStatuses.count { it.unlocked }
    val currentRank = AchievementEvaluator.currentRankTitle(progress.totalHearts)
    val nextRank = AchievementEvaluator.nextRankTitle(progress.totalHearts)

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
                    Text(
                        text = stringResource(R.string.leaderboard_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primary
                    )
                    ViceInfoIconButton(
                        title = stringResource(R.string.leaderboard_title),
                        message = stringResource(R.string.leaderboard_subtitle)
                    )
                }
            }

            if (enabledModes.size > 1) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        enabledModes.forEach { role ->
                            val labelRes = modeLabelResMap.getValue(role)
                            val modePalette = GglPalettes.resolve(role, com.ggl.girlguylove.domain.ThemeChoice.AUTO)
                            val selected = selectedTab == role
                            val chipShape = RoundedCornerShape(14.dp)
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(
                                        if (selected) modePalette.bannerBrush else modePalette.cardBrush
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = if (selected) palette.inkOutline else modePalette.primary.copy(alpha = 0.65f),
                                        shape = chipShape
                                    )
                                    .clickable { selectedTab = role }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    color = if (selected) palette.inkOutline else palette.textPrimary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            if (progress.enabledExtraModes.count { it.isExtraMode } < UserRole.EXTRA_MODES.size) {
                item {
                    Text(
                        text = stringResource(R.string.leaderboard_extra_modes_hint),
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                }
            }

            item {
                val selectedLabel = stringResource(modeLabelResMap.getValue(selectedTab))
                val modeScore = progress.scoreFor(selectedTab)
                val modePalette = GglPalettes.resolve(selectedTab, com.ggl.girlguylove.domain.ThemeChoice.AUTO)

                VicePopCard(
                    headerTitle = "🏆 " + stringResource(R.string.leaderboard_your_score, selectedLabel).uppercase(),
                    headerBadge = "❤️ $modeScore",
                    headerBrush = modePalette.bannerBrush,
                    accentColor = modePalette.primary
                ) {
                    Text(
                        text = "❤️ $modeScore",
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Black,
                        fontSize = 36.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatBlock(
                            label = stringResource(R.string.leaderboard_hearts),
                            value = "${progress.totalHearts}"
                        )
                        StatBlock(
                            label = stringResource(R.string.leaderboard_missions_done),
                            value = "${progress.totalCompletedMissions}"
                        )
                        StatBlock(
                            label = stringResource(R.string.leaderboard_missions_given),
                            value = "${progress.girlGivenConfirmedMissions}"
                        )
                    }

                    VicePopButton(
                        text = stringResource(R.string.leaderboard_open_play),
                        leadingIcon = Icons.Default.EmojiEvents,
                        onClick = { onOpenPlayLeaderboard(selectedTab) },
                        brush = modePalette.bannerBrush,
                        modifier = Modifier.fillMaxWidth()
                    )

                    VicePopOutlinedButton(
                        text = stringResource(R.string.leaderboard_sync_cloud),
                        leadingIcon = Icons.Default.CloudSync,
                        onClick = onSyncCloud,
                        borderColor = palette.secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                val rankTitle = if (currentRank != null) {
                    "${currentRank.emoji} ${stringResource(currentRank.titleRes)}"
                } else {
                    "✨ ${stringResource(R.string.rank_rookie)}"
                }
                VicePopCard(
                    headerTitle = rankTitle.uppercase(),
                    headerBadge = stringResource(
                        R.string.achievements_unlocked_count,
                        unlockedCount,
                        achievementStatuses.size
                    ),
                    headerBrush = palette.coinBannerBrush,
                    accentColor = palette.goldAccent
                ) {
                    if (nextRank != null) {
                        val nextName = stringResource(nextRank.titleRes)
                        VicePopProgressBanner(
                            text = stringResource(
                                R.string.rank_next_progress,
                                progress.totalHearts,
                                nextRank.targetSteps,
                                nextRank.emoji,
                                nextName
                            ),
                            progress = progress.totalHearts.toFloat() / nextRank.targetSteps.toFloat(),
                            gradientBrush = palette.progressBannerBrush
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.rank_max_reached),
                            color = palette.goldAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }

                    VicePopOutlinedButton(
                        text = stringResource(R.string.achievements_open_play),
                        leadingIcon = Icons.Default.MilitaryTech,
                        onClick = onOpenPlayAchievements,
                        borderColor = palette.goldAccent,
                        textColor = palette.goldAccent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                ViceSectionHeader(
                    text = stringResource(R.string.achievements_section_title),
                    accentColor = palette.goldAccent
                )
            }

            items(achievementStatuses, key = { it.achievement.id }) { status ->
                AchievementCard(status)
            }

            item {
                VicePopCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = stringResource(R.string.leaderboard_no_server_note),
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementCard(status: AchievementStatus) {
    val palette = LocalGglPalette.current
    val ach = status.achievement
    val masked = ach.isSecret && !status.unlocked

    val emoji = if (masked) "🔒" else ach.emoji
    val titleText = if (masked) {
        stringResource(R.string.achievement_secret_title)
    } else {
        stringResource(ach.titleRes)
    }
    val descText = if (masked) {
        stringResource(R.string.achievement_secret_desc)
    } else {
        stringResource(ach.descRes)
    }
    val badgeText = when {
        status.unlocked -> "✓"
        masked -> "???"
        else -> "${status.currentSteps}/${status.targetSteps}"
    }

    VicePopCard(
        contentPadding = PaddingValues(12.dp),
        accentColor = if (status.unlocked) palette.goldAccent else palette.borderGlow.copy(alpha = 0.3f),
        modifier = Modifier.alpha(if (status.unlocked) 1f else 0.78f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (status.unlocked) palette.goldAccent else palette.inkOutline)
                    .border(1.5.dp, palette.inkOutline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    color = if (status.unlocked) palette.goldAccent else palette.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = descText,
                    color = palette.textMuted,
                    fontSize = 12.sp
                )
            }

            ViceStickerPill(
                text = badgeText,
                borderColor = if (status.unlocked) palette.ecoGreen else palette.secondary
            )
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    val palette = LocalGglPalette.current
    Column {
        Text(text = value, color = palette.textPrimary, fontWeight = FontWeight.Black, fontSize = 18.sp)
        Text(text = label, color = palette.textMuted, fontSize = 11.sp)
    }
}
