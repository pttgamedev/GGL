package com.ggl.girlguylove.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ggl.girlguylove.R
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.data.local.MissionEntity
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType
import com.ggl.girlguylove.domain.PartnerMissionTemplate
import com.ggl.girlguylove.domain.Relationship
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.domain.WorkoutMissionTemplate
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.VicePopProgressBanner
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlinx.coroutines.launch

enum class RelationshipSubTab {
    MISSIONS,
    GIFTS
}

@Composable
fun FlowersScreen(
    uiState: GglUiState,
    selectedSubTab: RelationshipSubTab,
    onSelectSubTab: (RelationshipSubTab) -> Unit,
    onCreateRelationship: (partnerName: String, kind: RelationshipKind, myFamilyRole: FamilyMemberRole, targetMode: UserRole) -> Unit,
    onSelectRelationship: (relId: String) -> Unit,
    onPickRelationshipAvatar: (relId: String) -> Unit,
    onSetRelationshipHidden: (relId: String, hidden: Boolean) -> Unit,
    onRenameRelationship: (relId: String, newName: String) -> Unit,
    onRequestDeleteRelationship: (relId: String) -> Unit,
    onCancelDeleteRelationship: (relId: String) -> Unit,
    onFinalizeDeleteRelationship: (relId: String) -> Unit,
    onRestoreStreakCoins: (relId: String) -> Unit,
    onBuyJewelry: (tier: JewelryTier, note: String) -> Unit,
    onBuyGiftWithCoins: (quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) -> Unit,
    onRequestGift: (quantity: Int, note: String, giftKind: GiftKind) -> Unit,
    onCreatePartnerMission: () -> Unit,
    onShufflePartnerIdeas: () -> Unit,
    onSendPartnerIdeaNow: (PartnerMissionTemplate) -> Unit,
    onCustomizePartnerIdea: (PartnerMissionTemplate) -> Unit,
    onShuffleFamilyIdeas: () -> Unit,
    onShuffleWorkouts: () -> Unit,
    onChallengeBroWorkout: (WorkoutMissionTemplate) -> Unit,
    onAcceptWorkoutSolo: (WorkoutMissionTemplate) -> Unit,
    onVerifyGps: (MissionEntity) -> Unit,
    onNavigate: (MissionEntity) -> Unit,
    onCompleteMission: (MissionEntity) -> Unit,
    onResendSms: (MissionEntity) -> Unit,
    onResendAckSms: (MissionEntity) -> Unit,
    onOpenDailyLimitDialog: () -> Unit,
    autoOpenCreateDialog: Boolean = false,
    onConsumedAutoOpenCreate: () -> Unit = {}
) {
    val palette = LocalGglPalette.current
    val progress = uiState.progress
    val isBromance = progress.role == UserRole.BROMANCE
    val isSingle = progress.role == UserRole.SINGLE
    val isFamily = progress.role == UserRole.FAMILY
    val giftKind = if (isBromance) GiftKind.PINT else GiftKind.FLOWER

    val modeRelationships = progress.relationships
    val visibleRelationships = modeRelationships.filterNot { it.hidden }
    val hiddenRelationships = modeRelationships.filter { it.hidden }
    val activeRel = visibleRelationships.firstOrNull { it.id == progress.activeRelationship()?.id }
        ?: visibleRelationships.firstOrNull()
    val loyaltyBonusActive = GameRules.hasLoyaltyBonus(progress)
    val isFamilyChild = isFamily && activeRel?.myFamilyRole == FamilyMemberRole.CHILD
    val canGivePartnerMissions = progress.role == UserRole.GIRL ||
        progress.role == UserRole.GAY ||
        progress.role == UserRole.BROMANCE ||
        (isFamily && !isFamilyChild)

    val completedTodayInMode = progress.completedTodayFor(progress.role)
    val canCompleteToday = GameRules.canCompleteMissionToday(completedTodayInMode)

    val activePartnerMissions = uiState.missions.filter { m ->
        if (m.type != MissionType.PARTNER || (m.status != MissionStatus.PENDING && m.status != MissionStatus.SENT)) {
            return@filter false
        }
        val rel = activeRel ?: return@filter false
        val mappedId = progress.missionRelationshipMap[m.id]
        if (mappedId != null) {
            mappedId == rel.id
        } else {
            m.fromName.equals(rel.partnerName, ignoreCase = true) || progress.relationships.size == 1
        }
    }
    val historyPartnerMissions = uiState.missions.filter { m ->
        if (m.type != MissionType.PARTNER || (m.status != MissionStatus.COMPLETED && m.status != MissionStatus.CONFIRMED)) {
            return@filter false
        }
        val rel = activeRel ?: return@filter false
        val mappedId = progress.missionRelationshipMap[m.id]
        if (mappedId != null) {
            mappedId == rel.id
        } else {
            m.fromName.equals(rel.partnerName, ignoreCase = true) || progress.relationships.size == 1
        }
    }

    val isUnlocked = GameRules.isFlowersUnlocked(
        progress.role,
        progress.totalCompletedMissions,
        progress.girlGivenConfirmedMissions,
        activeRel
    )
    val (unlockCur, unlockTarget) = GameRules.flowerUnlockProgress(
        progress.role,
        progress.totalCompletedMissions,
        progress.girlGivenConfirmedMissions,
        activeRel
    )
    val canBuyToday = GameRules.canBuyFlowersToday(progress.flowerPurchasesToday)

    var quantity by remember { mutableIntStateOf(uiState.prefillFlowerQty ?: if (isBromance) 2 else 3) }
    var note by remember { mutableStateOf("") }
    var showCreateRelDialog by remember { mutableStateOf(false) }
    var actionDialogRel by remember { mutableStateOf<Relationship?>(null) }
    var renameDialogRel by remember { mutableStateOf<Relationship?>(null) }
    var showHiddenDialog by remember { mutableStateOf(false) }

    LaunchedEffect(autoOpenCreateDialog) {
        if (autoOpenCreateDialog) {
            showCreateRelDialog = true
            onConsumedAutoOpenCreate()
        }
    }

    LaunchedEffect(uiState.prefillFlowerQty) {
        uiState.prefillFlowerQty?.let { quantity = it }
    }

    val tierDrawable = if (isBromance) {
        GameRules.pintTierForCount(quantity).drawableRes
    } else {
        GameRules.bouquetTierForCount(quantity).drawableRes
    }
    val tierTitleRes = if (isBromance) {
        GameRules.pintTierForCount(quantity).titleRes
    } else {
        GameRules.bouquetTierForCount(quantity).titleRes
    }
    val currencyCostForOrder = GameRules.currencyCostForGifts(quantity)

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
                        text = stringResource(
                            when {
                                isBromance -> R.string.pints_title
                                isFamily -> R.string.family_hub_title
                                isSingle -> R.string.flowers_title
                                else -> R.string.rel_hub_title
                            }
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isSingle) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (visibleRelationships.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.bannerBrush)
                                        .border(1.5.dp, palette.inkOutline, CircleShape)
                                        .clickable { showCreateRelDialog = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        tint = palette.inkOutline,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.rel_new_btn),
                                        color = palette.inkOutline,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            ViceInfoIconButton(
                                title = stringResource(R.string.info_relationship_title),
                                message = stringResource(R.string.rel_create_subtitle)
                            )
                        }
                    }
                }
            }

            // Relationship Hero Showcase & Carousel
            if (!isSingle) {
                if (visibleRelationships.isEmpty()) {
                    item {
                        VicePopCard(
                            headerTitle = stringResource(R.string.rel_create_title),
                            headerBrush = palette.progressBannerBrush,
                            accentColor = palette.secondary,
                            headerTrailing = {
                                ViceInfoIconButton(
                                    title = stringResource(R.string.info_relationship_title),
                                    message = stringResource(R.string.rel_create_subtitle),
                                    onDarkHeader = true
                                )
                            }
                        ) {
                            VicePopButton(
                                text = stringResource(R.string.rel_hero_cta_btn),
                                leadingIcon = Icons.Default.PersonAdd,
                                onClick = { showCreateRelDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    item {
                        RelationshipHeroCarousel(
                            relationships = visibleRelationships,
                            activeRelationshipId = activeRel?.id,
                            loyaltyBonusActive = loyaltyBonusActive,
                            onSelectRelationship = onSelectRelationship,
                            onPickAvatar = onPickRelationshipAvatar,
                            onOpenActions = { rel -> actionDialogRel = rel },
                            onRestoreCoins = onRestoreStreakCoins,
                            onRequestDelete = onRequestDeleteRelationship,
                            onCancelDelete = onCancelDeleteRelationship,
                            onFinalizeDelete = onFinalizeDeleteRelationship
                        )
                    }
                }

                if (hiddenRelationships.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.surfaceElevated)
                                    .border(1.5.dp, palette.secondary.copy(alpha = 0.7f), CircleShape)
                                    .clickable { showHiddenDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = palette.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.btn_hidden_relationships, hiddenRelationships.size),
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 2-Segment Sub-Tab Selector inside Suhde (Keikat | Lahjat/Tuopit)
            item {
                val giftsLabel = stringResource(if (isBromance) R.string.subtab_pints else R.string.subtab_gifts)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple(RelationshipSubTab.MISSIONS, "🚩 " + stringResource(R.string.subtab_missions), true),
                        Triple(RelationshipSubTab.GIFTS, (if (isBromance) "🍻 " else "💐 ") + giftsLabel, false)
                    ).forEach { (tab, label, _) ->
                        val selected = selectedSubTab == tab
                        val shape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(if (selected) palette.bannerBrush else palette.cardBrush)
                                .border(
                                    width = if (selected) 2.5.dp else 1.5.dp,
                                    color = if (selected) palette.inkOutline else palette.primary.copy(alpha = 0.65f),
                                    shape = shape
                                )
                                .clickable { onSelectSubTab(tab) }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.uppercase(),
                                color = if (selected) palette.inkOutline else palette.textPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            if (selectedSubTab == RelationshipSubTab.MISSIONS) {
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

                item {
                    ViceSectionHeader(
                        text = stringResource(R.string.section_partner_missions),
                        accentColor = palette.primary
                    )
                }

                if (activePartnerMissions.isEmpty()) {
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
                    items(activePartnerMissions, key = { it.id }) { mission ->
                        ActiveMissionCard(
                            mission = mission,
                            canCompleteToday = canCompleteToday,
                            gpsFeedback = uiState.gpsFeedback?.takeIf { it.missionId == mission.id },
                            onVerifyGps = { onVerifyGps(mission) },
                            onNavigate = { onNavigate(mission) },
                            onComplete = { onCompleteMission(mission) },
                            onResendSms = { onResendSms(mission) },
                            collapsible = true
                        )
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

                if (isFamily && !isFamilyChild) {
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

                if (isBromance) {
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
                    items(uiState.workoutSuggestions, key = { "rel_${it.id}" }) { workout ->
                        WorkoutChallengeCard(
                            template = workout,
                            onAcceptSolo = { onAcceptWorkoutSolo(workout) },
                            onChallengeBro = { onChallengeBroWorkout(workout) }
                        )
                    }
                }

                if (historyPartnerMissions.isNotEmpty()) {
                    item {
                        ViceSectionHeader(
                            text = stringResource(R.string.section_history_missions),
                            accentColor = palette.textMuted
                        )
                    }
                    items(historyPartnerMissions.take(10), key = { "rel_hist_${it.id}" }) { mission ->
                        HistoryMissionCard(
                            mission = mission,
                            onResendAckSms = { onResendAckSms(mission) }
                        )
                    }
                }
            } else {

            item {
                VicePopProgressBanner(
                    text = "💰 " + stringResource(R.string.currency_compact_label, progress.currencyBalance),
                    progress = if (progress.currencyBalance >= GameRules.CURRENCY_PER_GIFT_UNIT &&
                        progress.currencyBalance % GameRules.CURRENCY_PER_GIFT_UNIT == 0
                    ) {
                        1f
                    } else {
                        (progress.currencyBalance % GameRules.CURRENCY_PER_GIFT_UNIT).toFloat() /
                            GameRules.CURRENCY_PER_GIFT_UNIT.toFloat()
                    },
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

            if (!isUnlocked) {
                item {
                    val remaining = (unlockTarget - unlockCur).coerceAtLeast(0)
                    VicePopCard(
                        headerTitle = "🔒 " + stringResource(
                            if (isBromance) R.string.pints_locked_title else R.string.flowers_locked_title
                        ),
                        headerBadge = "$unlockCur/$unlockTarget",
                        headerBrush = palette.coinBannerBrush,
                        accentColor = palette.goldAccent
                    ) {
                        Text(
                            text = when {
                                isBromance -> stringResource(R.string.pints_locked_desc, remaining, unlockCur)
                                isFamily -> stringResource(R.string.flowers_locked_desc_family, remaining, unlockCur)
                                progress.role == UserRole.GIRL -> stringResource(R.string.flowers_locked_desc_given, remaining, unlockCur)
                                else -> stringResource(R.string.flowers_locked_desc_completed, remaining, unlockCur)
                            },
                            color = palette.textPrimary
                        )
                        VicePopProgressBanner(
                            text = "$unlockCur / $unlockTarget",
                            progress = unlockCur.toFloat() / unlockTarget.toFloat(),
                            gradientBrush = palette.progressBannerBrush
                        )
                    }
                }
            } else {
                item {
                    val dailyCounterText = stringResource(
                        if (isBromance) R.string.pints_daily_counter else R.string.flowers_daily_counter,
                        progress.flowerPurchasesToday
                    )
                    VicePopCard(
                        headerTitle = stringResource(tierTitleRes),
                        headerBadge = dailyCounterText,
                        headerBrush = palette.bannerBrush,
                        accentColor = palette.primary,
                        headerTrailing = {
                            ViceInfoIconButton(
                                title = stringResource(R.string.info_prices_title),
                                message = stringResource(if (isBromance) R.string.pints_price_rule else R.string.flowers_price_rule),
                                onDarkHeader = true
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(tierDrawable),
                                contentDescription = stringResource(tierTitleRes),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(2.dp, palette.inkOutline, RoundedCornerShape(18.dp))
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                VicePopOutlinedButton(
                                    text = "−",
                                    onClick = { if (quantity > 1) quantity -= 1 },
                                    borderColor = palette.primary,
                                    textColor = palette.primary
                                )
                                val iconEmoji = if (isBromance) "🍻" else "💐"
                                Text(
                                    text = "$quantity $iconEmoji  (+${quantity} ❤️)",
                                    color = palette.goldAccent,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp
                                )
                                VicePopOutlinedButton(
                                    text = "+",
                                    onClick = {
                                        if (quantity < GameRules.MAX_FLOWER_QUANTITY_PER_ORDER) quantity += 1
                                    },
                                    borderColor = palette.primary,
                                    textColor = palette.primary
                                )
                            }

                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text(stringResource(R.string.flowers_note_label)) },
                                placeholder = { Text(stringResource(R.string.flowers_note_hint)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val coinBtnText = when {
                                isBromance -> stringResource(R.string.pints_buy_coins_btn, quantity, currencyCostForOrder)
                                progress.role == UserRole.SINGLE -> stringResource(R.string.flowers_buy_self_coins_btn, quantity, currencyCostForOrder)
                                else -> stringResource(R.string.flowers_buy_coins_btn, quantity, currencyCostForOrder)
                            }
                            val giftVector = if (isBromance) Icons.Default.SportsBar else Icons.Default.LocalFlorist
                            VicePopButton(
                                text = coinBtnText,
                                leadingIcon = giftVector,
                                onClick = {
                                    onBuyGiftWithCoins(quantity, note, giftKind, progress.role == UserRole.SINGLE)
                                },
                                enabled = canBuyToday,
                                brush = palette.coinBannerBrush,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (progress.role != UserRole.SINGLE) {
                                VicePopOutlinedButton(
                                    text = stringResource(
                                        if (isBromance) R.string.pints_request_btn else R.string.flowers_request_btn,
                                        quantity
                                    ),
                                    leadingIcon = Icons.Default.CardGiftcard,
                                    onClick = { onRequestGift(quantity, note, giftKind) },
                                    borderColor = palette.secondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Couple Jewelry Boutique (strictly shown for romantic Girl/Guy/Gay partner bonds only)
            if (!isSingle && activeRel != null && activeRel.kind == RelationshipKind.PARTNER) {
                item {
                    ViceSectionHeader(
                        text = stringResource(R.string.jewelry_section_title),
                        accentColor = palette.goldAccent
                    )
                }

                items(JewelryTier.entries, key = { it.name }) { tier ->
                    JewelryBoutiqueCard(
                        tier = tier,
                        rel = activeRel,
                        currencyBalance = progress.currencyBalance,
                        onBuy = { onBuyJewelry(tier, note) }
                    )
                }
            }

            item {
                ViceSectionHeader(
                    text = stringResource(if (isBromance) R.string.pints_history_title else R.string.flowers_history_title),
                    accentColor = palette.primary
                )
            }

            if (uiState.flowers.isEmpty()) {
                item {
                    VicePopCard {
                        Text(
                            text = stringResource(if (isBromance) R.string.pints_history_empty else R.string.flowers_history_empty),
                            color = palette.textMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(uiState.flowers, key = { it.orderId }) { record ->
                    FlowerHistoryCard(record)
                }
            }
            }
        }
    }

    if (showCreateRelDialog) {
        val existingGirlGuyCount = progress.relationships.count {
            it.kind == RelationshipKind.PARTNER && (it.mode == UserRole.GIRL || it.mode == UserRole.GUY)
        }
        CreateRelationshipDialog(
            currentRole = progress.role,
            primaryGender = progress.effectivePrimaryGender(),
            existingGirlGuyCount = existingGirlGuyCount,
            onConfirm = { partnerName, kind, myFamilyRole, targetMode ->
                showCreateRelDialog = false
                onCreateRelationship(partnerName, kind, myFamilyRole, targetMode)
            },
            onDismiss = { showCreateRelDialog = false }
        )
    }

    actionDialogRel?.let { targetRel ->
        RelationshipActionsDialog(
            rel = targetRel,
            onRename = {
                actionDialogRel = null
                renameDialogRel = targetRel
            },
            onHide = {
                actionDialogRel = null
                onSetRelationshipHidden(targetRel.id, true)
            },
            onRequestDelete = {
                actionDialogRel = null
                onRequestDeleteRelationship(targetRel.id)
            },
            onDismiss = { actionDialogRel = null }
        )
    }

    renameDialogRel?.let { targetRel ->
        RenameRelationshipDialog(
            rel = targetRel,
            onConfirm = { newName ->
                renameDialogRel = null
                onRenameRelationship(targetRel.id, newName)
            },
            onDismiss = { renameDialogRel = null }
        )
    }

    if (showHiddenDialog && hiddenRelationships.isNotEmpty()) {
        HiddenRelationshipsDialog(
            hiddenRelationships = hiddenRelationships,
            onUnhide = { relId -> onSetRelationshipHidden(relId, false) },
            onRequestDelete = onRequestDeleteRelationship,
            onCancelDelete = onCancelDeleteRelationship,
            onFinalizeDelete = onFinalizeDeleteRelationship,
            onDismiss = { showHiddenDialog = false }
        )
    }
}

private fun relationshipIcon(kind: RelationshipKind): String = when (kind) {
    RelationshipKind.PARENT_CHILD -> "👨‍👧"
    RelationshipKind.STEPPARENT -> "🏡"
    RelationshipKind.BROMANCE -> "🍻"
    RelationshipKind.PARTNER -> "💑"
}

@Composable
private fun familyRoleLabel(role: FamilyMemberRole): String = when (role) {
    FamilyMemberRole.PARENT -> stringResource(R.string.family_role_parent)
    FamilyMemberRole.CHILD -> stringResource(R.string.family_role_child)
    FamilyMemberRole.STEPDAD -> stringResource(R.string.family_role_stepdad)
    FamilyMemberRole.STEPMOM -> stringResource(R.string.family_role_stepmom)
    FamilyMemberRole.NONE -> ""
}

@Composable
private fun RelationshipHeroCarousel(
    relationships: List<Relationship>,
    activeRelationshipId: String?,
    loyaltyBonusActive: Boolean,
    onSelectRelationship: (String) -> Unit,
    onPickAvatar: (String) -> Unit,
    onOpenActions: (Relationship) -> Unit,
    onRestoreCoins: (String) -> Unit,
    onRequestDelete: (String) -> Unit,
    onCancelDelete: (String) -> Unit,
    onFinalizeDelete: (String) -> Unit
) {
    val palette = LocalGglPalette.current
    val scope = rememberCoroutineScope()
    val initialIndex = relationships.indexOfFirst { it.id == activeRelationshipId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { relationships.size }
    )

    LaunchedEffect(pagerState.settledPage, relationships) {
        val rel = relationships.getOrNull(pagerState.settledPage)
        if (rel != null && rel.id != activeRelationshipId) {
            onSelectRelationship(rel.id)
        }
    }

    LaunchedEffect(activeRelationshipId, relationships.size) {
        val idx = relationships.indexOfFirst { it.id == activeRelationshipId }
        if (idx >= 0 && idx != pagerState.currentPage) {
            pagerState.animateScrollToPage(idx)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = if (relationships.size > 1) 14.dp else 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val rel = relationships[page]
            RelationshipHeroCard(
                rel = rel,
                loyaltyBonusActive = loyaltyBonusActive && (rel.mode == UserRole.GIRL || rel.mode == UserRole.GUY),
                onPickAvatar = { onPickAvatar(rel.id) },
                onOpenActions = { onOpenActions(rel) },
                onRestoreCoins = { onRestoreCoins(rel.id) },
                onRequestDelete = { onRequestDelete(rel.id) },
                onCancelDelete = { onCancelDelete(rel.id) },
                onFinalizeDelete = { onFinalizeDelete(rel.id) }
            )
        }

        if (relationships.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    enabled = pagerState.currentPage > 0,
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = null,
                        tint = if (pagerState.currentPage > 0) palette.primary else palette.textMuted.copy(alpha = 0.35f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(relationships.size) { index ->
                        val active = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 22.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.primary else palette.textMuted.copy(alpha = 0.45f))
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                    Text(
                        text = "${pagerState.currentPage + 1}/${relationships.size}",
                        color = palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                IconButton(
                    enabled = pagerState.currentPage < relationships.lastIndex,
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = if (pagerState.currentPage < relationships.lastIndex) palette.primary else palette.textMuted.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RelationshipHeroCard(
    rel: Relationship,
    loyaltyBonusActive: Boolean,
    onPickAvatar: () -> Unit,
    onOpenActions: () -> Unit,
    onRestoreCoins: () -> Unit,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onFinalizeDelete: () -> Unit
) {
    val palette = LocalGglPalette.current
    val now = System.currentTimeMillis()
    val normalized = GameRules.normalizeRelationshipStreak(rel, now)
    val remainingMillis = GameRules.streakRemainingMillis(normalized, now)
    val statusBadge = stringResource(
        if (rel.paired) R.string.rel_paired_badge else R.string.rel_pending_badge
    )
    val icon = relationshipIcon(rel.kind)
    val imageBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = rel.avatarPath
    ) {
        val path = rel.avatarPath?.takeIf { it.isNotBlank() }
        value = if (path == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    val topBadgeText = if (rel.kind.isFamily) {
        val familyShort = stringResource(R.string.role_family_short)
        if (rel.paired) "🏡 $familyShort ✓" else "🏡 $familyShort"
    } else {
        "$icon $statusBadge"
    }

    VicePopCard(
        accentColor = palette.primary,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, palette.primary, RoundedCornerShape(16.dp))
                .clickable(onClick = onPickAvatar)
        ) {
            val decodedBitmap = imageBitmap
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = rel.partnerName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.twilightBgBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = icon,
                            fontSize = 76.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.inkOutline.copy(alpha = 0.72f))
                                .border(1.dp, palette.secondary, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.rel_add_avatar_btn),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom dark gradient scrim for crisp name & streak readability
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(115.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                ViceStickerPill(
                    text = topBadgeText,
                    borderColor = palette.secondary
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.inkOutline.copy(alpha = 0.82f))
                        .border(1.5.dp, palette.secondary, CircleShape)
                        .clickable(onClick = onOpenActions),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.rel_actions_title),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.inkOutline.copy(alpha = 0.82f))
                        .border(1.5.dp, palette.goldAccent, CircleShape)
                        .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = stringResource(R.string.rel_change_avatar_btn),
                        tint = palette.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = rel.partnerName,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.rel_streak_label, normalized.currentStreakDays, normalized.bestStreakDays),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    if (normalized.currentStreakDays > 0 && remainingMillis > 0L) {
                        Text(
                            text = stringResource(
                                R.string.rel_streak_window,
                                GameRules.formatCountdownHoursMinutes(remainingMillis)
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                ViceStickerPill(
                    text = "${rel.hearts} ❤️",
                    borderColor = palette.primary
                )
            }
        }

        if (rel.kind == RelationshipKind.PARTNER && loyaltyBonusActive) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.rel_loyalty_short_on),
                    color = palette.ecoGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                ViceInfoIconButton(
                    title = stringResource(R.string.info_loyalty_title),
                    message = stringResource(R.string.rel_loyalty_active)
                )
            }
        }

        if (normalized.brokenStreakDays > 0) {
            VicePopCard(
                headerTitle = stringResource(R.string.rel_streak_broken_title, normalized.brokenStreakDays),
                headerBrush = palette.coinBannerBrush,
                contentPadding = PaddingValues(12.dp)
            ) {
                VicePopButton(
                    text = stringResource(R.string.rel_streak_restore_coins, GameRules.STREAK_RESTORE_CURRENCY_COST),
                    leadingIcon = Icons.Default.LocalFireDepartment,
                    onClick = onRestoreCoins,
                    brush = palette.coinBannerBrush,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (rel.deletionRequestedAtMillis > 0L) {
            PendingDeletionStatusCard(
                rel = rel,
                now = now,
                onRequestDelete = onRequestDelete,
                onCancelDelete = onCancelDelete,
                onFinalizeDelete = onFinalizeDelete
            )
        }
    }
}

@Composable
private fun PendingDeletionStatusCard(
    rel: Relationship,
    now: Long,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onFinalizeDelete: () -> Unit
) {
    val palette = LocalGglPalette.current
    val cooldownRemaining = GameRules.deletionCooldownRemainingMillis(rel, now)
    val canFinalize = GameRules.canFinalizeRelationshipDeletion(rel, now)

    VicePopCard(
        headerTitle = stringResource(R.string.btn_request_delete_relationship),
        headerBrush = palette.progressBannerBrush,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = stringResource(
                if (rel.deletionConfirmedByPartner) R.string.rel_delete_confirmed_badge
                else R.string.rel_delete_waiting_partner
            ),
            color = if (rel.deletionConfirmedByPartner) palette.ecoGreen else palette.goldAccent,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        if (cooldownRemaining > 0L) {
            Text(
                text = stringResource(
                    R.string.rel_delete_cooldown_left,
                    GameRules.formatCountdownHoursMinutes(cooldownRemaining)
                ),
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (!rel.deletionConfirmedByPartner) {
            VicePopButton(
                text = stringResource(R.string.btn_resend_delete_link),
                leadingIcon = Icons.AutoMirrored.Filled.Send,
                onClick = onRequestDelete,
                brush = palette.progressBannerBrush,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (canFinalize) {
            VicePopButton(
                text = stringResource(R.string.btn_finalize_delete_relationship),
                leadingIcon = Icons.Default.DeleteOutline,
                onClick = onFinalizeDelete,
                brush = palette.bannerBrush,
                modifier = Modifier.fillMaxWidth()
            )
        }
        VicePopOutlinedButton(
            text = stringResource(R.string.btn_cancel_delete_relationship),
            leadingIcon = Icons.Default.Close,
            onClick = onCancelDelete,
            borderColor = palette.textMuted,
            textColor = palette.textPrimary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RelationshipActionsDialog(
    rel: Relationship,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = stringResource(R.string.rel_actions_title),
            headerBadge = rel.partnerName,
            headerBrush = palette.progressBannerBrush,
            cornerRadius = 22.dp
        ) {
            VicePopButton(
                text = stringResource(R.string.btn_rename_relationship),
                leadingIcon = Icons.Default.Edit,
                onClick = onRename,
                brush = palette.bannerBrush,
                modifier = Modifier.fillMaxWidth()
            )
            VicePopButton(
                text = stringResource(R.string.btn_hide_relationship),
                leadingIcon = Icons.Default.VisibilityOff,
                onClick = onHide,
                brush = palette.progressBannerBrush,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.rel_delete_policy_note),
                color = palette.textMuted,
                fontSize = 12.sp
            )
            VicePopOutlinedButton(
                text = stringResource(R.string.btn_request_delete_relationship),
                leadingIcon = Icons.Default.DeleteOutline,
                onClick = onRequestDelete,
                borderColor = palette.goldAccent,
                textColor = palette.goldAccent,
                modifier = Modifier.fillMaxWidth()
            )
            VicePopOutlinedButton(
                text = stringResource(R.string.btn_close),
                onClick = onDismiss,
                borderColor = palette.textMuted,
                textColor = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RenameRelationshipDialog(
    rel: Relationship,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    var name by remember(rel.id) { mutableStateOf(rel.partnerName) }
    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = stringResource(R.string.rel_rename_title),
            headerBrush = palette.bannerBrush,
            cornerRadius = 22.dp
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.rel_partner_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VicePopOutlinedButton(
                    text = stringResource(R.string.btn_decline),
                    onClick = onDismiss,
                    borderColor = palette.textMuted,
                    textColor = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                VicePopButton(
                    text = stringResource(R.string.btn_save),
                    leadingIcon = Icons.Default.Edit,
                    onClick = { onConfirm(name) },
                    enabled = name.trim().isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HiddenRelationshipsDialog(
    hiddenRelationships: List<Relationship>,
    onUnhide: (String) -> Unit,
    onRequestDelete: (String) -> Unit,
    onCancelDelete: (String) -> Unit,
    onFinalizeDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val now = System.currentTimeMillis()
    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = stringResource(R.string.hidden_relationships_title),
            headerBadge = "${hiddenRelationships.size}",
            headerBrush = palette.progressBannerBrush,
            cornerRadius = 22.dp
        ) {
            hiddenRelationships.forEach { rel ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceElevated.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${relationshipIcon(rel.kind)} ${rel.partnerName}",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        val daysUnit = stringResource(R.string.unit_days_short)
                        Text(
                            text = "${rel.hearts} ❤️ • 🔥 ${rel.currentStreakDays} $daysUnit",
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                    }
                    VicePopButton(
                        text = stringResource(R.string.btn_unhide_relationship),
                        leadingIcon = Icons.Default.Visibility,
                        onClick = { onUnhide(rel.id) },
                        brush = palette.bannerBrush
                    )
                }
                if (rel.deletionRequestedAtMillis > 0L) {
                    PendingDeletionStatusCard(
                        rel = rel,
                        now = now,
                        onRequestDelete = { onRequestDelete(rel.id) },
                        onCancelDelete = { onCancelDelete(rel.id) },
                        onFinalizeDelete = { onFinalizeDelete(rel.id) }
                    )
                }
            }
            VicePopOutlinedButton(
                text = stringResource(R.string.btn_close),
                onClick = onDismiss,
                borderColor = palette.textMuted,
                textColor = palette.textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun JewelryBoutiqueCard(
    tier: JewelryTier,
    rel: Relationship,
    currencyBalance: Int,
    onBuy: () -> Unit
) {
    val palette = LocalGglPalette.current
    val owned = tier in rel.ownedJewelry
    val streakProgress = maxOf(rel.currentStreakDays, rel.bestStreakDays)
    val streakMet = streakProgress >= tier.streakDaysRequired
    val daysUnit = stringResource(R.string.unit_days_short)

    VicePopCard(
        headerTitle = "${tier.emoji} ${stringResource(tier.titleRes)}",
        headerBadge = if (owned) {
            stringResource(R.string.jewelry_owned_badge)
        } else {
            "${tier.streakDaysRequired} $daysUnit • ${tier.currencyCost} 💰"
        },
        headerBrush = if (owned) palette.coinBannerBrush else palette.progressBannerBrush,
        accentColor = if (owned) palette.goldAccent else palette.secondary,
        modifier = Modifier.alpha(if (owned || streakMet) 1f else 0.85f),
        headerTrailing = {
            ViceInfoIconButton(
                title = stringResource(tier.titleRes),
                message = stringResource(tier.descRes),
                onDarkHeader = true
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(tier.drawableRes),
                contentDescription = stringResource(tier.titleRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, palette.inkOutline, RoundedCornerShape(14.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (owned) {
                    Text(
                        text = "✓ ${stringResource(R.string.jewelry_owned_badge)}",
                        color = palette.ecoGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else if (!streakMet) {
                    Text(
                        text = "🔥 $streakProgress / ${tier.streakDaysRequired} $daysUnit",
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    Text(
                        text = "✨ ${tier.currencyCost} 💰",
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
        if (!owned) {
            VicePopButton(
                text = stringResource(R.string.jewelry_buy_btn, tier.currencyCost),
                leadingIcon = Icons.Default.Diamond,
                onClick = onBuy,
                enabled = streakMet,
                brush = palette.coinBannerBrush,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CreateRelationshipDialog(
    currentRole: UserRole,
    primaryGender: UserRole,
    existingGirlGuyCount: Int,
    onConfirm: (String, RelationshipKind, FamilyMemberRole, UserRole) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    var partnerName by remember { mutableStateOf("") }
    var selectedTargetMode by remember(currentRole, primaryGender) {
        mutableStateOf(
            when (currentRole) {
                UserRole.FAMILY -> UserRole.FAMILY
                UserRole.BROMANCE -> UserRole.BROMANCE
                UserRole.GAY -> UserRole.GAY
                else -> primaryGender
            }
        )
    }
    var selectedKind by remember(currentRole) {
        mutableStateOf(
            when (currentRole) {
                UserRole.FAMILY -> RelationshipKind.PARENT_CHILD
                UserRole.BROMANCE -> RelationshipKind.BROMANCE
                else -> RelationshipKind.PARTNER
            }
        )
    }
    var selectedFamilyRole by remember(currentRole) {
        mutableStateOf(
            if (currentRole == UserRole.FAMILY) FamilyMemberRole.PARENT else FamilyMemberRole.NONE
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = stringResource(R.string.rel_create_title),
            headerBrush = palette.bannerBrush,
            cornerRadius = 22.dp,
            headerTrailing = {
                ViceInfoIconButton(
                    title = stringResource(R.string.info_relationship_title),
                    message = stringResource(R.string.rel_create_subtitle),
                    onDarkHeader = true
                )
            }
        ) {
            Text(
                text = stringResource(R.string.rel_kind_section_label),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            // Row 1: Couple (Girl/Guy) | Gay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(R.string.rel_kind_couple, RelationshipKind.PARTNER, primaryGender),
                    Triple(R.string.rel_kind_gay, RelationshipKind.PARTNER, UserRole.GAY)
                ).forEach { (labelRes, kindOpt, modeOpt) ->
                    val active = selectedKind == kindOpt && selectedTargetMode == modeOpt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) palette.bannerBrush else palette.cardBrush)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) palette.inkOutline else palette.primary.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedKind = kindOpt
                                selectedTargetMode = modeOpt
                                selectedFamilyRole = FamilyMemberRole.NONE
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (active) palette.inkOutline else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Row 2: Bromance | Family (Vanhempi-Nuori 13+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(R.string.rel_kind_bromance, RelationshipKind.BROMANCE, UserRole.BROMANCE),
                    Triple(R.string.rel_kind_parent_child, RelationshipKind.PARENT_CHILD, UserRole.FAMILY)
                ).forEach { (labelRes, kindOpt, modeOpt) ->
                    val active = if (modeOpt == UserRole.FAMILY) {
                        selectedKind.isFamily && selectedTargetMode == UserRole.FAMILY
                    } else {
                        selectedKind == kindOpt && selectedTargetMode == modeOpt
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) palette.bannerBrush else palette.cardBrush)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) palette.inkOutline else palette.primary.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedKind = kindOpt
                                selectedTargetMode = modeOpt
                                selectedFamilyRole = if (kindOpt.isFamily) {
                                    FamilyMemberRole.PARENT
                                } else {
                                    FamilyMemberRole.NONE
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (active) palette.inkOutline else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (selectedKind.isFamily) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceElevated.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.family_step_toggle_label),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = selectedKind == RelationshipKind.STEPPARENT,
                        onCheckedChange = { isStep ->
                            selectedKind = if (isStep) {
                                RelationshipKind.STEPPARENT
                            } else {
                                RelationshipKind.PARENT_CHILD
                            }
                            selectedFamilyRole = if (isStep) {
                                FamilyMemberRole.STEPDAD
                            } else {
                                FamilyMemberRole.PARENT
                            }
                        }
                    )
                }

                Text(
                    text = stringResource(R.string.family_role_section_label),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                val roleChoices = if (selectedKind == RelationshipKind.STEPPARENT) {
                    listOf(FamilyMemberRole.STEPDAD, FamilyMemberRole.STEPMOM, FamilyMemberRole.CHILD)
                } else {
                    listOf(FamilyMemberRole.PARENT, FamilyMemberRole.CHILD)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roleChoices.forEach { famRole ->
                        val active = selectedFamilyRole == famRole
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.progressBannerBrush else palette.cardBrush)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) palette.inkOutline else palette.secondary.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedFamilyRole = famRole }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = familyRoleLabel(famRole),
                                color = if (active) palette.inkOutline else palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
            val willLoseLoyaltyBonus = selectedKind == RelationshipKind.PARTNER &&
                (selectedTargetMode == UserRole.GIRL || selectedTargetMode == UserRole.GUY) &&
                existingGirlGuyCount >= 1
            if (willLoseLoyaltyBonus) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.goldAccent.copy(alpha = 0.16f))
                        .border(1.5.dp, palette.goldAccent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.rel_loyalty_loss_warning),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            OutlinedTextField(
                value = partnerName,
                onValueChange = { partnerName = it },
                label = { Text(stringResource(R.string.rel_partner_name_label)) },
                placeholder = { Text(stringResource(R.string.rel_partner_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VicePopOutlinedButton(
                    text = stringResource(R.string.btn_decline),
                    onClick = onDismiss,
                    borderColor = palette.textMuted,
                    textColor = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                VicePopButton(
                    text = stringResource(R.string.rel_send_invite_btn),
                    leadingIcon = Icons.AutoMirrored.Filled.Send,
                    onClick = { onConfirm(partnerName, selectedKind, selectedFamilyRole, selectedTargetMode) },
                    enabled = partnerName.trim().isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FlowerHistoryCard(record: FlowerRecordEntity) {
    val palette = LocalGglPalette.current
    val drawableRes = if (record.giftKind == GiftKind.PINT) {
        GameRules.pintTierForCount(record.quantity).drawableRes
    } else {
        GameRules.bouquetTierForCount(record.quantity).drawableRes
    }
    val emoji = if (record.giftKind == GiftKind.PINT) "🍻" else "💐"
    val directionTag = when (record.direction) {
        FlowerDirection.SENT -> "→"
        FlowerDirection.RECEIVED -> "←"
        FlowerDirection.SELF -> "★"
    }
    VicePopCard(
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, palette.inkOutline, RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$directionTag ${record.quantity} $emoji • ${record.counterpartyName}",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (record.note.isNotBlank()) {
                    Text(
                        text = "\"${record.note}\"",
                        color = palette.textMuted,
                        fontSize = 13.sp
                    )
                }
            }
            ViceStickerPill(
                text = "+${record.quantity} ❤️",
                borderColor = palette.primary
            )
        }
    }
}
