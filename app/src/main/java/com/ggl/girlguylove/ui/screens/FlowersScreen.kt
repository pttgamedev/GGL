package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ggl.girlguylove.R
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.Relationship
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.RelationshipAvatar
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.VicePopProgressBanner
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun FlowersScreen(
    uiState: GglUiState,
    onCreateRelationship: (partnerName: String, kind: RelationshipKind, myFamilyRole: FamilyMemberRole, targetMode: UserRole) -> Unit,
    onSelectRelationship: (relId: String) -> Unit,
    onPickRelationshipAvatar: (relId: String) -> Unit,
    onRestoreStreakCoins: (relId: String) -> Unit,
    onRestoreStreakEuro: (relId: String) -> Unit,
    onBuyJewelry: (tier: JewelryTier, note: String) -> Unit,
    onBuyGift: (quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) -> Unit,
    onBuyGiftWithCoins: (quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) -> Unit,
    onRequestGift: (quantity: Int, note: String, giftKind: GiftKind) -> Unit,
    onBuyOptionalCurrencyPack: () -> Unit,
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
    val activeRel = progress.activeRelationship() ?: modeRelationships.firstOrNull()
    val loyaltyBonusActive = GameRules.hasLoyaltyBonus(progress)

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
                        color = palette.primary
                    )
                    if (!isSingle) {
                        ViceInfoIconButton(
                            title = stringResource(R.string.info_relationship_title),
                            message = stringResource(R.string.rel_create_subtitle)
                        )
                    }
                }
            }

            // Relationship Hub (for Partner & Bromance modes)
            if (!isSingle) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        modeRelationships.forEach { rel ->
                            val selected = activeRel?.id == rel.id
                            val shape = RoundedCornerShape(14.dp)
                            Box(
                                modifier = Modifier
                                    .clip(shape)
                                    .background(if (selected) palette.bannerBrush else palette.cardBrush)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.inkOutline else palette.primary.copy(alpha = 0.6f),
                                        shape = shape
                                    )
                                    .clickable { onSelectRelationship(rel.id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RelationshipAvatar(
                                        avatarPath = rel.avatarPath,
                                        kind = rel.kind,
                                        size = 28.dp
                                    )
                                    Text(
                                        text = "${rel.partnerName} (${rel.hearts} ❤️)",
                                        color = if (selected) palette.inkOutline else palette.textPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (modeRelationships.isNotEmpty()) {
                    item {
                        VicePopButton(
                            text = stringResource(R.string.rel_hero_cta_btn),
                            leadingIcon = Icons.Default.PersonAdd,
                            onClick = { showCreateRelDialog = true },
                            brush = palette.bannerBrush,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (activeRel == null) {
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
                        RelationshipStatsCard(
                            rel = activeRel,
                            loyaltyBonusActive = loyaltyBonusActive && (progress.role == UserRole.GIRL || progress.role == UserRole.GUY),
                            onPickAvatar = { onPickRelationshipAvatar(activeRel.id) },
                            onRestoreCoins = { onRestoreStreakCoins(activeRel.id) },
                            onRestoreEuro = { onRestoreStreakEuro(activeRel.id) }
                        )
                    }
                }
            }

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
                        accentColor = palette.primary
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.price_compact_rule),
                                    color = palette.textMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                ViceInfoIconButton(
                                    title = stringResource(R.string.info_prices_title),
                                    message = stringResource(if (isBromance) R.string.pints_price_rule else R.string.flowers_price_rule)
                                )
                            }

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

                            Text(
                                text = stringResource(
                                    if (isBromance) R.string.pints_quantity_label else R.string.flowers_quantity_label
                                ),
                                color = palette.textMuted,
                                fontSize = 13.sp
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

                            if (!uiState.isBillingConfigured) {
                                Text(
                                    text = stringResource(R.string.flowers_demo_tag),
                                    color = palette.secondary,
                                    fontSize = 12.sp
                                )
                            }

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
                                enabled = canBuyToday && GameRules.canBuyWithCoins(progress.currencyBalance, quantity),
                                brush = palette.coinBannerBrush,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val euroBtnText = when {
                                isBromance -> stringResource(R.string.pints_buy_gift_btn, quantity)
                                progress.role == UserRole.SINGLE -> stringResource(R.string.flowers_buy_self_btn, quantity)
                                else -> stringResource(R.string.flowers_buy_gift_btn, quantity)
                            }
                            VicePopOutlinedButton(
                                text = euroBtnText,
                                leadingIcon = giftVector,
                                onClick = {
                                    onBuyGift(quantity, note, giftKind, progress.role == UserRole.SINGLE)
                                },
                                enabled = canBuyToday,
                                borderColor = palette.primary,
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

            // Unobtrusive optional 1 € currency top-up at very bottom (never pushed prominently)
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = onBuyOptionalCurrencyPack) {
                        Text(
                            text = stringResource(R.string.shop_currency_pack_subtle),
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    if (showCreateRelDialog) {
        CreateRelationshipDialog(
            currentRole = progress.role,
            primaryGender = progress.effectivePrimaryGender(),
            onConfirm = { partnerName, kind, myFamilyRole, targetMode ->
                showCreateRelDialog = false
                onCreateRelationship(partnerName, kind, myFamilyRole, targetMode)
            },
            onDismiss = { showCreateRelDialog = false }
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
private fun RelationshipStatsCard(
    rel: Relationship,
    loyaltyBonusActive: Boolean,
    onPickAvatar: () -> Unit,
    onRestoreCoins: () -> Unit,
    onRestoreEuro: () -> Unit
) {
    val palette = LocalGglPalette.current
    val now = System.currentTimeMillis()
    val normalized = GameRules.normalizeRelationshipStreak(rel, now)
    val remainingMillis = GameRules.streakRemainingMillis(normalized, now)
    val statusBadge = stringResource(
        if (rel.paired) R.string.rel_paired_badge else R.string.rel_pending_badge
    )
    val icon = relationshipIcon(rel.kind)

    VicePopCard(
        headerTitle = "$icon ${rel.partnerName} • ${rel.hearts} ❤️",
        headerBadge = statusBadge,
        headerBrush = palette.bannerBrush,
        accentColor = palette.primary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RelationshipAvatar(
                avatarPath = rel.avatarPath,
                kind = rel.kind,
                size = 72.dp,
                showEditBadge = true,
                onClick = onPickAvatar
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (rel.kind.isFamily) {
                    val kindText = stringResource(
                        if (rel.kind == RelationshipKind.STEPPARENT) R.string.rel_kind_stepparent
                        else R.string.rel_kind_parent_child
                    )
                    val roleText = familyRoleLabel(rel.myFamilyRole)
                    val tag = if (roleText.isNotBlank()) {
                        "$kindText • ${stringResource(R.string.family_role_you_tag, roleText)}"
                    } else {
                        kindText
                    }
                    Text(
                        text = tag,
                        color = palette.secondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = stringResource(R.string.rel_streak_label, normalized.currentStreakDays, normalized.bestStreakDays),
                    color = palette.goldAccent,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
                if (normalized.currentStreakDays > 0 && remainingMillis > 0L) {
                    Text(
                        text = stringResource(
                            R.string.rel_streak_window,
                            GameRules.formatCountdownHoursMinutes(remainingMillis)
                        ),
                        color = palette.secondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        VicePopOutlinedButton(
            text = stringResource(
                if (rel.avatarPath.isNullOrBlank()) R.string.rel_add_avatar_btn else R.string.rel_change_avatar_btn
            ),
            leadingIcon = Icons.Default.AddAPhoto,
            onClick = onPickAvatar,
            borderColor = palette.secondary,
            modifier = Modifier.fillMaxWidth()
        )
        if (rel.kind.isFamily) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.family_badge_short),
                    color = palette.ecoGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                ViceInfoIconButton(
                    title = stringResource(R.string.info_relationship_title),
                    message = stringResource(R.string.family_streak_note)
                )
            }
        } else if (rel.kind == RelationshipKind.PARTNER) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(
                        if (loyaltyBonusActive) R.string.rel_loyalty_short_on else R.string.rel_loyalty_short_off
                    ),
                    color = if (loyaltyBonusActive) palette.ecoGreen else palette.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                ViceInfoIconButton(
                    title = stringResource(R.string.info_loyalty_title),
                    message = stringResource(
                        if (loyaltyBonusActive) R.string.rel_loyalty_active else R.string.rel_loyalty_inactive
                    )
                )
            }
        }

        if (normalized.brokenStreakDays > 0) {
            VicePopCard(
                headerTitle = stringResource(R.string.rel_streak_broken_title, normalized.brokenStreakDays),
                headerBrush = palette.coinBannerBrush,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VicePopButton(
                        text = stringResource(R.string.rel_streak_restore_coins, GameRules.STREAK_RESTORE_CURRENCY_COST),
                        leadingIcon = Icons.Default.LocalFireDepartment,
                        onClick = onRestoreCoins,
                        brush = palette.coinBannerBrush,
                        modifier = Modifier.weight(1f)
                    )
                    VicePopOutlinedButton(
                        text = stringResource(R.string.rel_streak_restore_euro),
                        leadingIcon = Icons.Default.LocalFireDepartment,
                        onClick = onRestoreEuro,
                        borderColor = palette.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
    val canBuy = GameRules.canBuyJewelry(rel, tier, currencyBalance)

    VicePopCard(
        headerTitle = "${tier.emoji} ${stringResource(tier.titleRes)}",
        headerBadge = if (owned) {
            stringResource(R.string.jewelry_owned_badge)
        } else {
            "${tier.streakDaysRequired} pv • ${tier.currencyCost} 💰"
        },
        headerBrush = if (owned) palette.coinBannerBrush else palette.progressBannerBrush,
        accentColor = if (owned) palette.goldAccent else palette.secondary,
        modifier = Modifier.alpha(if (owned || streakMet) 1f else 0.85f)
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
                Text(
                    text = stringResource(tier.descRes),
                    color = palette.textMuted,
                    fontSize = 13.sp
                )
                if (!owned && !streakMet) {
                    Text(
                        text = stringResource(R.string.jewelry_need_streak, tier.streakDaysRequired, streakProgress),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
        if (!owned) {
            VicePopButton(
                text = stringResource(R.string.jewelry_buy_btn, tier.currencyCost),
                leadingIcon = Icons.Default.Diamond,
                onClick = onBuy,
                enabled = canBuy,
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

            // Row 1: Couple (Girl/Guy) | Gay | Bromance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(R.string.rel_kind_couple, RelationshipKind.PARTNER, primaryGender),
                    Triple(R.string.rel_kind_gay, RelationshipKind.PARTNER, UserRole.GAY),
                    Triple(R.string.rel_kind_bromance, RelationshipKind.BROMANCE, UserRole.BROMANCE)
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
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (active) palette.inkOutline else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Row 2: Family (Parent-Teen 13+ | Stepdad/Mom)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    RelationshipKind.PARENT_CHILD to R.string.rel_kind_parent_child,
                    RelationshipKind.STEPPARENT to R.string.rel_kind_stepparent
                ).forEach { (kindOption, labelRes) ->
                    val active = selectedKind == kindOption && selectedTargetMode == UserRole.FAMILY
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
                                selectedKind = kindOption
                                selectedTargetMode = UserRole.FAMILY
                                selectedFamilyRole = if (kindOption == RelationshipKind.STEPPARENT) {
                                    FamilyMemberRole.STEPDAD
                                } else {
                                    FamilyMemberRole.PARENT
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (active) palette.inkOutline else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            if (selectedKind.isFamily) {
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
                    leadingIcon = Icons.Default.Send,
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
