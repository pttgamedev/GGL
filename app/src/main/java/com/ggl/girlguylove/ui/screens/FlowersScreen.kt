package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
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
    onBuyGift: (quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) -> Unit,
    onBuyGiftWithCoins: (quantity: Int, note: String, giftKind: GiftKind, isSelfGift: Boolean) -> Unit,
    onRequestGift: (quantity: Int, note: String, giftKind: GiftKind) -> Unit
) {
    val palette = LocalGglPalette.current
    val progress = uiState.progress
    val isBromance = progress.role == UserRole.BROMANCE
    val giftKind = if (isBromance) GiftKind.PINT else GiftKind.FLOWER

    val isUnlocked = GameRules.isFlowersUnlocked(
        progress.role,
        progress.totalCompletedMissions,
        progress.girlGivenConfirmedMissions
    )
    val (unlockCur, unlockTarget) = GameRules.flowerUnlockProgress(
        progress.role,
        progress.totalCompletedMissions,
        progress.girlGivenConfirmedMissions
    )
    val canBuyToday = GameRules.canBuyFlowersToday(progress.flowerPurchasesToday)

    var quantity by remember { mutableIntStateOf(uiState.prefillFlowerQty ?: if (isBromance) 2 else 3) }
    var note by remember { mutableStateOf("") }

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

    TropicalTwilightBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(if (isBromance) R.string.pints_title else R.string.flowers_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primary
                    )
                    ViceStickerPill(
                        text = if (isBromance) {
                            "🍻 " + stringResource(R.string.pints_eco_badge)
                        } else {
                            "🌿 " + stringResource(R.string.flowers_eco_badge)
                        },
                        borderColor = palette.ecoGreen
                    )
                }
            }

            item {
                val (soloProgress, _) = GameRules.soloProgressTowardNextCoin(progress.soloMissionsCompleted)
                VicePopProgressBanner(
                    text = "💰 " + stringResource(
                        R.string.shop_coin_balance,
                        progress.availableCoins,
                        soloProgress
                    ),
                    progress = soloProgress.toFloat() / GameRules.SOLO_MISSIONS_PER_COIN.toFloat(),
                    gradientBrush = palette.coinBannerBrush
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
                            Text(
                                text = stringResource(if (isBromance) R.string.pints_price_rule else R.string.flowers_price_rule),
                                color = palette.textMuted,
                                fontSize = 12.sp
                            )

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
                                fontSize = 12.sp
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
                                    fontSize = 11.sp
                                )
                            }

                            val btnText = when {
                                isBromance -> stringResource(R.string.pints_buy_gift_btn, quantity)
                                progress.role == UserRole.SINGLE -> stringResource(R.string.flowers_buy_self_btn, quantity)
                                else -> stringResource(R.string.flowers_buy_gift_btn, quantity)
                            }
                            VicePopButton(
                                text = btnText,
                                onClick = {
                                    onBuyGift(quantity, note, giftKind, progress.role == UserRole.SINGLE)
                                },
                                enabled = canBuyToday,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val coinBtnText = when {
                                isBromance -> stringResource(R.string.pints_buy_coins_btn, quantity)
                                progress.role == UserRole.SINGLE -> stringResource(R.string.flowers_buy_self_coins_btn, quantity)
                                else -> stringResource(R.string.flowers_buy_coins_btn, quantity)
                            }
                            VicePopButton(
                                text = coinBtnText,
                                onClick = {
                                    onBuyGiftWithCoins(quantity, note, giftKind, progress.role == UserRole.SINGLE)
                                },
                                enabled = canBuyToday && GameRules.canBuyWithCoins(progress.availableCoins, quantity),
                                brush = palette.coinBannerBrush,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (progress.role != UserRole.SINGLE) {
                                VicePopOutlinedButton(
                                    text = stringResource(
                                        if (isBromance) R.string.pints_request_btn else R.string.flowers_request_btn,
                                        quantity
                                    ),
                                    onClick = { onRequestGift(quantity, note, giftKind) },
                                    borderColor = palette.secondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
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
                        fontSize = 12.sp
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
