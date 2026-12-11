package com.ggl.girlguylove.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.BouquetRevealModal
import com.ggl.girlguylove.ui.MissionPassedModal
import com.ggl.girlguylove.ui.theme.GglPalettes
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun MissionPassedDialog(
    modal: MissionPassedModal,
    onSendAckSms: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = "⭐ " + stringResource(R.string.mission_passed_banner),
            headerBadge = stringResource(R.string.mission_passed_reward),
            headerBrush = palette.coinBannerBrush,
            accentColor = palette.goldAccent,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = modal.missionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                ViceStickerPill(
                    text = stringResource(R.string.mission_passed_reward),
                    borderColor = palette.primary
                )

                if (modal.earnedCoinBonus) {
                    ViceStickerPill(
                        text = "💰 " + stringResource(R.string.mission_passed_coin_bonus),
                        borderColor = palette.goldAccent
                    )
                }

                if (modal.ackSmsText != null) {
                    Text(
                        text = stringResource(R.string.mission_passed_ack_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center
                    )
                    VicePopButton(
                        text = stringResource(R.string.btn_send_ack_sms),
                        onClick = { onSendAckSms(modal.ackSmsText) },
                        modifier = Modifier.fillMaxWidth()
                    )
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
}

@Composable
fun BouquetRevealDialog(
    modal: BouquetRevealModal,
    onSendGiftSms: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val isPint = modal.giftKind == GiftKind.PINT
    val tierTitleRes = if (isPint) {
        GameRules.pintTierForCount(modal.quantity).titleRes
    } else {
        GameRules.bouquetTierForCount(modal.quantity).titleRes
    }
    val tierDrawableRes = if (isPint) {
        GameRules.pintTierForCount(modal.quantity).drawableRes
    } else {
        GameRules.bouquetTierForCount(modal.quantity).drawableRes
    }

    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = stringResource(
                if (isPint) R.string.pint_reveal_title else R.string.bouquet_reveal_title,
                modal.quantity
            ),
            headerBadge = "+${modal.quantity} ❤️",
            headerBrush = palette.bannerBrush,
            accentColor = palette.primary,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(tierTitleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted
                )

                Image(
                    painter = painterResource(tierDrawableRes),
                    contentDescription = stringResource(tierTitleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, palette.inkOutline, RoundedCornerShape(18.dp))
                )

                ViceStickerPill(
                    text = if (isPint) {
                        "🍻 " + stringResource(R.string.pints_eco_badge)
                    } else {
                        "🌿 " + stringResource(R.string.flowers_eco_badge)
                    },
                    borderColor = palette.ecoGreen
                )

                Text(
                    text = if (modal.isSelfGift) {
                        stringResource(R.string.bouquet_reveal_self_hearts, modal.quantity)
                    } else {
                        stringResource(R.string.bouquet_reveal_hearts, modal.quantity)
                    },
                    color = palette.primary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )

                if (modal.note.isNotBlank()) {
                    Text(
                        text = "\"${modal.note}\"",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                if (modal.giftSmsText != null) {
                    VicePopButton(
                        text = stringResource(R.string.btn_resend_sms),
                        onClick = { onSendGiftSms(modal.giftSmsText) },
                        modifier = Modifier.fillMaxWidth()
                    )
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
}

@Composable
fun IncomingDeepLinkDialog(
    payload: DeepLinkPayload,
    onAccept: (DeepLinkPayload) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val bannerTitle = when (payload) {
        is DeepLinkPayload.MissionOffer -> stringResource(R.string.incoming_mission_title)
        is DeepLinkPayload.MissionAck -> stringResource(R.string.incoming_ack_title)
        is DeepLinkPayload.FlowerRequest -> stringResource(
            if (payload.kind == "pint") R.string.incoming_pint_req_title else R.string.incoming_flower_req_title
        )
        is DeepLinkPayload.FlowerGift -> stringResource(
            if (payload.kind == "pint") R.string.incoming_pint_gift_title else R.string.incoming_flower_gift_title
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = bannerTitle,
            headerBrush = palette.progressBannerBrush,
            accentColor = palette.secondary,
            cornerRadius = 22.dp
        ) {
            when (payload) {
                is DeepLinkPayload.MissionOffer -> {
                    Text(
                        text = stringResource(R.string.mission_from, payload.from),
                        color = palette.secondary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = payload.title,
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (payload.desc.isNotBlank()) {
                        Text(
                            text = payload.desc,
                            color = palette.textMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (payload.lat != null && payload.lng != null) {
                        Text(
                            text = "📍 ${payload.loc ?: "GPS"} • ${stringResource(R.string.gps_required_radius, payload.rad)}",
                            color = palette.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                is DeepLinkPayload.MissionAck -> {
                    Text(
                        text = stringResource(R.string.incoming_ack_body, payload.by, payload.title),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                is DeepLinkPayload.FlowerRequest -> {
                    val isPint = payload.kind == "pint"
                    Text(
                        text = stringResource(
                            if (isPint) R.string.incoming_pint_req_body else R.string.incoming_flower_req_body,
                            payload.from,
                            payload.qty
                        ),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (payload.note.isNotBlank()) {
                        Text(
                            text = "\"${payload.note}\"",
                            color = palette.textMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                is DeepLinkPayload.FlowerGift -> {
                    val isPint = payload.kind == "pint"
                    Text(
                        text = stringResource(
                            if (isPint) R.string.incoming_pint_gift_body else R.string.incoming_flower_gift_body,
                            payload.from,
                            payload.qty
                        ),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (payload.note.isNotBlank()) {
                        Text(
                            text = "\"${payload.note}\"",
                            color = palette.textMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VicePopOutlinedButton(
                    text = stringResource(R.string.btn_decline),
                    onClick = onDismiss,
                    borderColor = palette.textMuted,
                    textColor = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                val acceptLabel = if (payload is DeepLinkPayload.FlowerRequest) {
                    stringResource(R.string.btn_open_shop_with_request, payload.qty)
                } else {
                    stringResource(R.string.btn_accept)
                }
                VicePopButton(
                    text = acceptLabel,
                    onClick = { onAccept(payload) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun DailyLimitDialog(
    progress: PlayerProgress,
    onSwitchRole: (UserRole) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val currentRoleLabel = roleDisplayName(progress.role)
    val otherModes = GameRules.availableOtherModesToday(progress)

    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = "⛔ " + stringResource(R.string.daily_limit_dialog_title),
            headerBrush = palette.coinBannerBrush,
            accentColor = palette.goldAccent,
            cornerRadius = 22.dp
        ) {
            Text(
                text = stringResource(R.string.daily_limit_dialog_body, currentRoleLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )

            if (otherModes.isEmpty()) {
                Text(
                    text = stringResource(
                        if (progress.enabledModes().size <= 1) {
                            R.string.daily_limit_only_one_mode
                        } else {
                            R.string.daily_limit_all_modes_done
                        }
                    ),
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                otherModes.forEach { mode ->
                    val modePalette = GglPalettes.resolve(mode, ThemeChoice.AUTO)
                    val modeCount = progress.completedTodayFor(mode)
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(modePalette.cardBrush)
                            .border(2.dp, modePalette.primary, shape)
                            .clickable { onSwitchRole(mode) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = roleDisplayName(mode),
                                color = modePalette.primary,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                            Text(
                                text = roleShortDesc(mode),
                                color = modePalette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = stringResource(R.string.mode_daily_quota_tag, modeCount) + " →",
                            color = modePalette.goldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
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
private fun roleDisplayName(role: UserRole): String = when (role) {
    UserRole.GIRL -> stringResource(R.string.role_girl)
    UserRole.GUY -> stringResource(R.string.role_guy)
    UserRole.GAY -> stringResource(R.string.role_gay)
    UserRole.SINGLE -> stringResource(R.string.role_single)
    UserRole.BROMANCE -> stringResource(R.string.role_bromance)
}

@Composable
private fun roleShortDesc(role: UserRole): String = when (role) {
    UserRole.GIRL -> stringResource(R.string.role_girl_desc)
    UserRole.GUY -> stringResource(R.string.role_guy_desc)
    UserRole.GAY -> stringResource(R.string.role_gay_desc)
    UserRole.SINGLE -> stringResource(R.string.role_single_desc)
    UserRole.BROMANCE -> stringResource(R.string.role_bromance_desc)
}
