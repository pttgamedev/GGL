package com.ggl.girlguylove.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ggl.girlguylove.R
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.JewelryTier
import com.ggl.girlguylove.domain.MissionPassedArtwork
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.BouquetRevealModal
import com.ggl.girlguylove.ui.InsufficientCoinsModal
import com.ggl.girlguylove.ui.JewelryRevealModal
import com.ggl.girlguylove.ui.MissionPassedModal
import com.ggl.girlguylove.ui.theme.GglPalettes
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MissionPassedDialog(
    modal: MissionPassedModal,
    onSendAckSms: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val scaleAnim = remember { Animatable(0.84f) }
    LaunchedEffect(Unit) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val artworkRes = when (modal.artwork) {
        MissionPassedArtwork.VICE_BOULEVARD -> R.drawable.mission_passed_vice_boulevard
        MissionPassedArtwork.NEON_TROPHY -> R.drawable.mission_passed_neon_trophy
        MissionPassedArtwork.COAST_CELEBRATION -> R.drawable.mission_passed_coast_celebration
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x990D061A))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            MissionPassedFireworksOverlay(
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .widthIn(max = 420.dp)
                    .graphicsLayer(
                        scaleX = scaleAnim.value,
                        scaleY = scaleAnim.value
                    )
                    .clickable(enabled = false) {}
            ) {
                VicePopCard(
                    headerTitle = "⭐ " + stringResource(R.string.mission_passed_banner),
                    headerBadge = modal.rewardText,
                    headerBrush = palette.coinBannerBrush,
                    accentColor = palette.goldAccent,
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(artworkRes),
                            contentDescription = modal.missionTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.dp, palette.goldAccent, RoundedCornerShape(14.dp))
                        )

                        Text(
                            text = modal.missionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        ViceStickerPill(
                            text = modal.rewardText,
                            borderColor = palette.primary
                        )

                        if (modal.isLoyaltyBonus) {
                            ViceStickerPill(
                                text = "💎 " + stringResource(R.string.mission_passed_loyalty_bonus),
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
    }
}

private data class FireworkParticle(
    var xFrac: Float,
    var yFrac: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var alpha: Float,
    val radiusDp: Float,
    val decayPerSec: Float
)

@Composable
private fun MissionPassedFireworksOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val animatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    var frameTick by remember { mutableLongStateOf(0L) }
    val particles = remember { mutableListOf<FireworkParticle>() }

    LaunchedEffect(animatorScale) {
        if (animatorScale <= 0f) {
            particles.clear()
            particles.addAll(
                listOf(
                    FireworkParticle(0.22f, 0.16f, 0f, 0f, Color(0xFFFFD166), 0.7f, 3.2f, 0f),
                    FireworkParticle(0.78f, 0.16f, 0f, 0f, Color(0xFFFF3E9D), 0.7f, 3.2f, 0f),
                    FireworkParticle(0.50f, 0.12f, 0f, 0f, Color(0xFF22D3EE), 0.7f, 3.6f, 0f)
                )
            )
            frameTick = 1L
            return@LaunchedEffect
        }
        val rng = Random(System.currentTimeMillis())
        val palettes = listOf(
            listOf(Color(0xFFFFD166), Color(0xFFFFF3B0), Color(0xFFFFB703)),
            listOf(Color(0xFFFF3E9D), Color(0xFFFF85C1), Color(0xFFFFD166)),
            listOf(Color(0xFF22D3EE), Color(0xFF99F6E4), Color(0xFFFF3E9D)),
            listOf(Color(0xFFFF6B35), Color(0xFFFFD166), Color(0xFFFF3E9D))
        )
        val initialScheduleMs = listOf(
            Triple(60L, 0.20f, 0.16f),
            Triple(360L, 0.80f, 0.15f),
            Triple(740L, 0.50f, 0.12f),
            Triple(1220L, 0.28f, 0.24f),
            Triple(1620L, 0.72f, 0.22f)
        )

        fun spawnBurst(cxFrac: Float, cyFrac: Float, paletteIdx: Int) {
            val cols = palettes[paletteIdx % palettes.size]
            val count = 36
            for (i in 0 until count) {
                val angle = (2.0 * PI * i) / count + (rng.nextDouble() - 0.5) * 0.18
                val speed = 0.22f + rng.nextFloat() * 0.36f
                particles.add(
                    FireworkParticle(
                        xFrac = cxFrac,
                        yFrac = cyFrac,
                        vx = cos(angle).toFloat() * speed,
                        vy = sin(angle).toFloat() * speed * 0.72f - 0.06f,
                        color = cols[i % cols.size],
                        alpha = 1f,
                        radiusDp = 2.0f + rng.nextFloat() * 2.6f,
                        decayPerSec = 0.65f + rng.nextFloat() * 0.45f
                    )
                )
            }
        }

        val startNanos = withFrameNanos { it }
        var lastNanos = startNanos
        var nextScheduledIdx = 0
        var nextAmbientMs = 2400L

        while (true) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            val elapsedMs = (now - startNanos) / 1_000_000L
            lastNanos = now

            while (nextScheduledIdx < initialScheduleMs.size && elapsedMs >= initialScheduleMs[nextScheduledIdx].first) {
                val (_, xf, yf) = initialScheduleMs[nextScheduledIdx]
                spawnBurst(xf, yf, nextScheduledIdx)
                nextScheduledIdx++
            }
            if (elapsedMs >= nextAmbientMs) {
                spawnBurst(
                    cxFrac = 0.18f + rng.nextFloat() * 0.64f,
                    cyFrac = 0.12f + rng.nextFloat() * 0.22f,
                    paletteIdx = rng.nextInt(palettes.size)
                )
                nextAmbientMs = elapsedMs + 1150L + rng.nextLong(650L)
            }

            val it = particles.listIterator()
            while (it.hasNext()) {
                val p = it.next()
                p.xFrac += p.vx * dtSec
                p.yFrac += p.vy * dtSec
                p.vy += 0.26f * dtSec
                p.vx *= (1f - 1.1f * dtSec).coerceAtLeast(0.8f)
                p.alpha -= p.decayPerSec * dtSec
                if (p.alpha <= 0f) {
                    it.remove()
                }
            }
            frameTick = now
        }
    }

    Canvas(modifier = modifier) {
        // Read frameTick so Canvas redraws each animation frame
        if (frameTick == Long.MIN_VALUE) return@Canvas
        particles.forEach { p ->
            val center = Offset(x = size.width * p.xFrac, y = size.height * p.yFrac)
            val rPx = p.radiusDp.dp.toPx()
            drawCircle(
                color = p.color.copy(alpha = (p.alpha * 0.28f).coerceIn(0f, 1f)),
                radius = rPx * 2.4f,
                center = center
            )
            drawCircle(
                color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                radius = rPx,
                center = center
            )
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
fun JewelryRevealDialog(
    modal: JewelryRevealModal,
    onSendShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGglPalette.current
    val tierTitle = stringResource(modal.tier.titleRes)

    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = stringResource(R.string.jewelry_reveal_title, tierTitle),
            headerBadge = modal.tier.emoji,
            headerBrush = palette.coinBannerBrush,
            accentColor = palette.goldAccent,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(modal.tier.drawableRes),
                    contentDescription = tierTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, palette.inkOutline, RoundedCornerShape(18.dp))
                )

                Text(
                    text = modal.partnerName,
                    color = palette.goldAccent,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )

                Text(
                    text = stringResource(modal.tier.descRes),
                    color = palette.textMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                if (modal.note.isNotBlank()) {
                    Text(
                        text = "\"${modal.note}\"",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                if (modal.giftShareText != null) {
                    VicePopButton(
                        text = stringResource(R.string.btn_resend_sms),
                        onClick = { onSendShare(modal.giftShareText) },
                        brush = palette.coinBannerBrush,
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
        is DeepLinkPayload.PairInvite -> stringResource(R.string.incoming_pair_invite_title)
        is DeepLinkPayload.PairAccept -> stringResource(R.string.incoming_pair_accept_title)
        is DeepLinkPayload.JewelryGift -> stringResource(R.string.incoming_jewelry_gift_title)
        is DeepLinkPayload.EndRelationshipRequest -> stringResource(R.string.incoming_end_rel_request_title)
        is DeepLinkPayload.EndRelationshipConfirm -> stringResource(R.string.incoming_end_rel_confirm_title)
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
                    val reqRes = when {
                        !AppConfig.isRealMoneyMonetizationEnabled() && isPint -> R.string.incoming_pint_req_body_free
                        !AppConfig.isRealMoneyMonetizationEnabled() -> R.string.incoming_flower_req_body_free
                        isPint -> R.string.incoming_pint_req_body
                        else -> R.string.incoming_flower_req_body
                    }
                    Text(
                        text = stringResource(reqRes, payload.from, payload.qty),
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

                is DeepLinkPayload.PairInvite -> {
                    val relKind = runCatching { RelationshipKind.valueOf(payload.relKind) }
                        .getOrDefault(RelationshipKind.PARTNER)
                    Text(
                        text = stringResource(R.string.incoming_pair_invite_body, payload.from),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (relKind.isFamily) {
                        ViceStickerPill(
                            text = stringResource(
                                if (relKind == RelationshipKind.STEPPARENT) R.string.rel_kind_stepparent
                                else R.string.rel_kind_parent_child
                            ),
                            borderColor = palette.ecoGreen
                        )
                    }
                }

                is DeepLinkPayload.PairAccept -> {
                    val relKind = runCatching { RelationshipKind.valueOf(payload.relKind) }
                        .getOrDefault(RelationshipKind.PARTNER)
                    Text(
                        text = stringResource(R.string.incoming_pair_accept_body, payload.from),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (relKind.isFamily) {
                        ViceStickerPill(
                            text = stringResource(
                                if (relKind == RelationshipKind.STEPPARENT) R.string.rel_kind_stepparent
                                else R.string.rel_kind_parent_child
                            ),
                            borderColor = palette.ecoGreen
                        )
                    }
                }

                is DeepLinkPayload.JewelryGift -> {
                    val tier = runCatching { JewelryTier.valueOf(payload.tier) }.getOrNull()
                    val tierTitle = if (tier != null) stringResource(tier.titleRes) else payload.tier
                    Text(
                        text = stringResource(R.string.incoming_jewelry_gift_body, payload.from, tierTitle),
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

                is DeepLinkPayload.EndRelationshipRequest -> {
                    Text(
                        text = stringResource(R.string.incoming_end_rel_request_body, payload.from),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                is DeepLinkPayload.EndRelationshipConfirm -> {
                    Text(
                        text = stringResource(R.string.incoming_end_rel_confirm_body, payload.from),
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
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
    UserRole.FAMILY -> stringResource(R.string.role_family)
}

@Composable
private fun roleShortDesc(role: UserRole): String = when (role) {
    UserRole.GIRL -> stringResource(R.string.role_girl_desc)
    UserRole.GUY -> stringResource(R.string.role_guy_desc)
    UserRole.GAY -> stringResource(R.string.role_gay_desc)
    UserRole.SINGLE -> stringResource(R.string.role_single_desc)
    UserRole.BROMANCE -> stringResource(R.string.role_bromance_desc)
    UserRole.FAMILY -> stringResource(R.string.role_family_desc)
}

@Composable
fun InsufficientCoinsDialog(
    modal: InsufficientCoinsModal,
    onEarnSolo: () -> Unit,
    onBuyCoinPacks: (packs: Int) -> Unit,
    onDismiss: () -> Unit,
    formattedPackPrice: String? = null
) {
    val palette = LocalGglPalette.current
    val missing = (modal.requiredCoins - modal.currentCoins).coerceAtLeast(1)
    val packsNeeded = ((missing + GameRules.CURRENCY_PACK_SIZE - 1) / GameRules.CURRENCY_PACK_SIZE)
        .coerceAtLeast(1)
    val packCoins = packsNeeded * GameRules.CURRENCY_PACK_SIZE
    val showPaidOptions = AppConfig.isRealMoneyMonetizationEnabled()

    Dialog(onDismissRequest = onDismiss) {
        VicePopCard(
            headerTitle = "💰 " + stringResource(R.string.insufficient_coins_title),
            headerBadge = "${modal.currentCoins}/${modal.requiredCoins} 💰",
            headerBrush = palette.coinBannerBrush,
            accentColor = palette.goldAccent,
            cornerRadius = 22.dp
        ) {
            Text(
                text = stringResource(
                    if (showPaidOptions) R.string.insufficient_coins_body else R.string.insufficient_coins_body_free,
                    modal.requiredCoins,
                    modal.itemLabel,
                    modal.currentCoins,
                    missing
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary
            )
            VicePopOutlinedButton(
                text = stringResource(R.string.btn_earn_coins_solo),
                leadingIcon = Icons.Default.SelfImprovement,
                onClick = onEarnSolo,
                borderColor = palette.secondary,
                modifier = Modifier.fillMaxWidth()
            )
            if (showPaidOptions) {
                val multiPriceLabel = formattedPackPrice?.let { "$packsNeeded × $it" }
                VicePopButton(
                    text = if (multiPriceLabel != null) {
                        stringResource(R.string.btn_buy_coins_pack_price, packCoins, multiPriceLabel)
                    } else {
                        stringResource(R.string.btn_buy_coins_pack, packCoins, packsNeeded)
                    },
                    leadingIcon = Icons.Default.ShoppingCart,
                    onClick = { onBuyCoinPacks(packsNeeded) },
                    brush = palette.coinBannerBrush,
                    modifier = Modifier.fillMaxWidth()
                )
                if (packsNeeded > 1) {
                    VicePopOutlinedButton(
                        text = if (formattedPackPrice != null) {
                            stringResource(R.string.btn_buy_coins_pack_price, GameRules.CURRENCY_PACK_SIZE, formattedPackPrice)
                        } else {
                            stringResource(R.string.btn_buy_coins_pack, GameRules.CURRENCY_PACK_SIZE, 1)
                        },
                        leadingIcon = Icons.Default.ShoppingCart,
                        onClick = { onBuyCoinPacks(1) },
                        borderColor = palette.goldAccent,
                        textColor = palette.goldAccent,
                        modifier = Modifier.fillMaxWidth()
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
