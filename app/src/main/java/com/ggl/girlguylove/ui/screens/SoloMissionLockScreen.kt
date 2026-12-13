package com.ggl.girlguylove.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.ActiveSoloLock
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.ui.GpsVerificationFeedback
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.VicePopProgressBanner
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlinx.coroutines.delay

@Composable
fun SoloMissionLockScreen(
    lock: ActiveSoloLock,
    gpsFeedback: GpsVerificationFeedback?,
    onNavigateGps: () -> Unit,
    onVerifyGps: () -> Unit,
    onCompleteLockedSolo: () -> Unit,
    onAbandonLockedSolo: () -> Unit
) {
    BackHandler(enabled = true) {}

    val palette = LocalGglPalette.current
    var nowWallMillis by remember(lock.missionId, lock.endsAtMillis) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    var nowElapsedMillis by remember(lock.missionId, lock.startedAtElapsedRealtimeMillis) {
        mutableLongStateOf(SystemClock.elapsedRealtime())
    }
    var showAbandonConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(lock.missionId, lock.endsAtMillis, lock.startedAtElapsedRealtimeMillis) {
        while (true) {
            nowWallMillis = System.currentTimeMillis()
            nowElapsedMillis = SystemClock.elapsedRealtime()
            delay(250L)
        }
    }

    val remainingSeconds = GameRules.remainingLockSeconds(lock, nowWallMillis, nowElapsedMillis)
    val isFinished = GameRules.isSoloLockFinished(lock, nowWallMillis, nowElapsedMillis)
    val totalSafe = lock.totalSeconds.coerceAtLeast(1)
    val elapsedProgress = (1f - (remainingSeconds.toFloat() / totalSafe.toFloat())).coerceIn(0f, 1f)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedClock = "%02d:%02d".format(mins, secs)

    TropicalTwilightBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 140.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ViceStickerPill(
                text = stringResource(
                    if (isFinished) R.string.solo_lock_badge_ready else R.string.solo_lock_badge_active
                ),
                borderColor = if (isFinished) palette.ecoGreen else palette.goldAccent
            )

            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 14.dp.toPx()
                    drawArc(
                        color = palette.inkOutline.copy(alpha = 0.85f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = palette.cardTop,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    val arcBrush = if (isFinished) {
                        Brush.sweepGradient(listOf(palette.ecoGreen, Color(0xFF6EE7B7), palette.ecoGreen))
                    } else {
                        Brush.sweepGradient(
                            listOf(palette.primary, palette.goldAccent, palette.secondary, palette.primary)
                        )
                    }
                    drawArc(
                        brush = arcBrush,
                        startAngle = -90f,
                        sweepAngle = 360f * elapsedProgress.coerceAtLeast(0.015f),
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.solo_lock_remaining).uppercase(),
                        color = palette.textMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = formattedClock,
                        color = if (isFinished) palette.ecoGreen else palette.textPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 52.sp,
                        letterSpacing = 2.sp
                    )
                }
            }

            VicePopProgressBanner(
                text = if (isFinished) {
                    stringResource(R.string.solo_lock_ready_desc)
                } else {
                    "${GameRules.formatDurationShort(totalSafe)} • ${(elapsedProgress * 100).toInt()}%"
                },
                progress = elapsedProgress,
                gradientBrush = if (isFinished) {
                    Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF6EE7B7)))
                } else {
                    palette.bannerBrush
                }
            )

            VicePopCard(
                headerTitle = stringResource(R.string.solo_lock_challenge_header),
                headerBadge = "+1 💰",
                headerBrush = palette.coinBannerBrush,
                accentColor = palette.primary
            ) {
                Text(
                    text = lock.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                if (lock.description.isNotBlank()) {
                    Text(
                        text = lock.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textMuted,
                        lineHeight = 22.sp
                    )
                }

                if (lock.hasGps) {
                    Spacer(Modifier.height(4.dp))
                    if (gpsFeedback != null) {
                        Text(
                            text = gpsFeedback.message,
                            color = if (gpsFeedback.isInRange) palette.ecoGreen else palette.goldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VicePopOutlinedButton(
                            text = stringResource(R.string.btn_navigate),
                            leadingIcon = Icons.Default.Navigation,
                            onClick = onNavigateGps,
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
            }

            val gpsBlocked = lock.hasGps && gpsFeedback?.isInRange == false
            VicePopButton(
                text = if (isFinished) {
                    stringResource(R.string.solo_lock_complete_currency_btn)
                } else {
                    stringResource(R.string.solo_lock_locked_btn, formattedClock)
                },
                leadingIcon = Icons.Default.CheckCircle,
                onClick = onCompleteLockedSolo,
                enabled = isFinished && !gpsBlocked,
                brush = if (isFinished) {
                    Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF10B981)))
                } else {
                    palette.ctaBrush
                },
                modifier = Modifier.fillMaxWidth()
            )

            VicePopOutlinedButton(
                text = stringResource(R.string.solo_lock_abandon_currency_btn),
                onClick = { showAbandonConfirm = true },
                borderColor = palette.textMuted.copy(alpha = 0.6f),
                textColor = palette.textMuted,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.solo_lock_keep_awake_hint),
                color = palette.textMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showAbandonConfirm) {
        Dialog(onDismissRequest = { showAbandonConfirm = false }) {
            VicePopCard(
                headerTitle = stringResource(R.string.solo_lock_abandon_confirm_title),
                headerBrush = palette.coinBannerBrush,
                accentColor = palette.goldAccent
            ) {
                Text(
                    text = stringResource(R.string.solo_lock_abandon_confirm_body).replace("❤️", "💰"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VicePopOutlinedButton(
                        text = stringResource(R.string.solo_lock_abandon_confirm_yes).replace("❤️", "💰"),
                        onClick = {
                            showAbandonConfirm = false
                            onAbandonLockedSolo()
                        },
                        borderColor = palette.primary,
                        textColor = palette.primary,
                        modifier = Modifier.weight(1f)
                    )
                    VicePopButton(
                        text = stringResource(R.string.solo_lock_stay_btn),
                        onClick = { showAbandonConfirm = false },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
