package com.ggl.girlguylove.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.domain.RadioStation
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.theme.LocalGglPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class FloatingHeart(
    val xFrac: Float,
    val phase: Float,
    val sizeDp: Float,
    val swayDp: Float,
    val speedMult: Int,
    val color: Color
)

@Composable
fun ViceIntroScreen(
    soundManager: GglSoundManager,
    activeStation: RadioStation,
    isFirstTimePlayer: Boolean,
    onGoToMissions: () -> Unit,
    onOpenRadio: () -> Unit
) {
    val palette = LocalGglPalette.current
    val skyProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val cardAlpha = remember { Animatable(0f) }

    val tipResources = remember {
        listOf(
            R.string.intro_tip_1,
            R.string.intro_tip_2,
            R.string.intro_tip_3,
            R.string.intro_tip_4,
            R.string.intro_tip_5,
            R.string.intro_tip_6,
            R.string.intro_tip_7
        )
    }
    var tipIndex by remember {
        mutableIntStateOf(Random(System.currentTimeMillis()).nextInt(tipResources.size))
    }

    val infinite = rememberInfiniteTransition(label = "intro_loop")
    val gridScroll by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_scroll"
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )
    val sheenProgress by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3120, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen"
    )
    val heartClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hearts"
    )

    val floatingHearts = remember {
        listOf(
            FloatingHeart(0.10f, 0.05f, 22f, 14f, 1, Color(0xFFFF3E9D)),
            FloatingHeart(0.22f, 0.28f, 16f, 10f, 2, Color(0xFF6EC6FF)),
            FloatingHeart(0.35f, 0.52f, 26f, 18f, 1, Color(0xFFFF85C0)),
            FloatingHeart(0.48f, 0.78f, 18f, 12f, 2, Color(0xFFFFD166)),
            FloatingHeart(0.62f, 0.14f, 24f, 15f, 1, Color(0xFFFF3E9D)),
            FloatingHeart(0.75f, 0.41f, 17f, 11f, 2, Color(0xFFFF6B35)),
            FloatingHeart(0.88f, 0.67f, 25f, 16f, 1, Color(0xFFFF85C0)),
            FloatingHeart(0.15f, 0.85f, 15f, 12f, 2, Color(0xFFFFD166)),
            FloatingHeart(0.42f, 0.34f, 20f, 13f, 1, Color(0xFF6EC6FF)),
            FloatingHeart(0.57f, 0.91f, 23f, 16f, 1, Color(0xFFFF3E9D)),
            FloatingHeart(0.71f, 0.08f, 16f, 10f, 2, Color(0xFFFF85C0)),
            FloatingHeart(0.84f, 0.49f, 19f, 14f, 2, Color(0xFF6EC6FF)),
            FloatingHeart(0.28f, 0.63f, 21f, 15f, 1, Color(0xFFFF6B35)),
            FloatingHeart(0.92f, 0.22f, 15f, 9f, 2, Color(0xFFFFD166))
        )
    }

    LaunchedEffect(Unit) {
        launch {
            skyProgress.animateTo(1f, tween(durationMillis = 1000, easing = FastOutSlowInEasing))
        }
        delay(200)
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 420))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        delay(320)
        cardAlpha.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0618))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.54f
            val skyAlpha = skyProgress.value

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B061E),
                        Color(0xFF281042).copy(alpha = 0.5f + 0.5f * skyAlpha),
                        Color(0xFFFF2E93).copy(alpha = 0.35f * skyAlpha),
                        Color(0xFFFF6B35).copy(alpha = 0.45f * skyAlpha)
                    ),
                    startY = 0f,
                    endY = horizonY
                )
            )

            val sunRadius = w * 0.28f
            val sunCenterY = horizonY - sunRadius * (0.28f + 0.46f * skyAlpha)
            val sunCenter = Offset(w * 0.5f, sunCenterY)
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFD166), Color(0xFFFF3E9D), Color(0xFF9D4EDD))
                ),
                radius = sunRadius,
                center = sunCenter,
                alpha = 0.8f * skyAlpha
            )

            for (i in 0..5) {
                val stripY = sunCenterY + sunRadius * (0.14f + i * 0.14f)
                val stripH = 4f + i * 2.3f
                if (stripY < horizonY) {
                    drawRect(
                        color = Color(0xFF170B2D),
                        topLeft = Offset(sunCenter.x - sunRadius, stripY),
                        size = Size(sunRadius * 2f, stripH)
                    )
                }
            }

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A0B30), Color(0xFF090514)),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            val vanish = Offset(w * 0.5f, horizonY)
            val rays = 12
            for (i in -rays..rays) {
                val bottomX = w * 0.5f + i * (w * 0.16f)
                drawLine(
                    color = Color(0xFF00F0FF).copy(alpha = 0.24f * skyAlpha),
                    start = vanish,
                    end = Offset(bottomX, h),
                    strokeWidth = 2f
                )
            }
            val rows = 9
            for (r in 0 until rows) {
                val t = ((r + gridScroll) / rows.toFloat()).coerceIn(0f, 1f)
                val y = horizonY + (t * t) * (h - horizonY)
                drawLine(
                    color = Color(0xFFFF3E9D).copy(alpha = 0.28f * t * skyAlpha),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 2.2f
                )
            }

            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF6EC6FF), Color(0xFFFF3E9D), Color(0xFFFFD166))
                ),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 4f
            )

            val slide = (1f - skyAlpha) * w * 0.16f
            val leftTrunk = Path().apply {
                moveTo(w * 0.04f - slide, h)
                quadraticTo(w * 0.11f - slide, h * 0.76f, w * 0.15f - slide, h * 0.53f)
                lineTo(w * 0.17f - slide, h * 0.53f)
                quadraticTo(w * 0.13f - slide, h * 0.77f, w * 0.08f - slide, h)
                close()
            }
            drawPath(leftTrunk, color = Color(0xFF080412))

            val rightTrunk = Path().apply {
                moveTo(w * 0.96f + slide, h)
                quadraticTo(w * 0.89f + slide, h * 0.76f, w * 0.85f + slide, h * 0.53f)
                lineTo(w * 0.83f + slide, h * 0.53f)
                quadraticTo(w * 0.87f + slide, h * 0.77f, w * 0.92f + slide, h)
                close()
            }
            drawPath(rightTrunk, color = Color(0xFF080412))

            val sweepX = w * sheenProgress
            drawLine(
                color = Color.White.copy(alpha = 0.11f),
                start = Offset(sweepX - w * 0.25f, 0f),
                end = Offset(sweepX + w * 0.25f, h),
                strokeWidth = 65f
            )

            val heartPath = Path()
            floatingHearts.forEach { fh ->
                val t = (heartClock * fh.speedMult + fh.phase) % 1f
                val cy = h * (1.08f - 1.16f * t)
                val cx = w * fh.xFrac + sin(t * 2.0 * PI * 1.5).toFloat() * fh.swayDp.dp.toPx()
                val edgeAlpha = when {
                    t < 0.12f -> t / 0.12f
                    t > 0.85f -> (1f - t) / 0.15f
                    else -> 1f
                }.coerceIn(0f, 1f) * (0.4f + 0.6f * skyAlpha)

                val s = fh.sizeDp.dp.toPx() * 0.5f
                heartPath.reset()
                heartPath.moveTo(cx, cy + s * 0.78f)
                heartPath.cubicTo(
                    cx - s * 1.05f, cy + s * 0.15f,
                    cx - s * 1.05f, cy - s * 0.68f,
                    cx - s * 0.45f, cy - s * 0.68f
                )
                heartPath.cubicTo(
                    cx - s * 0.14f, cy - s * 0.68f,
                    cx, cy - s * 0.38f,
                    cx, cy - s * 0.26f
                )
                heartPath.cubicTo(
                    cx, cy - s * 0.38f,
                    cx + s * 0.14f, cy - s * 0.68f,
                    cx + s * 0.45f, cy - s * 0.68f
                )
                heartPath.cubicTo(
                    cx + s * 1.05f, cy - s * 0.68f,
                    cx + s * 1.05f, cy + s * 0.15f,
                    cx, cy + s * 0.78f
                )
                heartPath.close()

                drawPath(
                    path = heartPath,
                    color = fh.color.copy(alpha = 0.28f * edgeAlpha),
                    style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = heartPath,
                    color = Color(0xFFFFE5F3).copy(alpha = 0.78f * edgeAlpha),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, top = 22.dp, end = 24.dp, bottom = 140.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value * auraPulse
                        scaleY = logoScale.value * auraPulse
                        alpha = logoAlpha.value
                    }
                    .clip(CircleShape)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF6EC6FF), Color(0xFFFF3E9D), Color(0xFFFFD166))
                        ),
                        shape = CircleShape
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_neon_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Image(
                    painter = painterResource(R.drawable.ic_launcher_neon_fg),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.46f
                            scaleY = 1.46f
                        }
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "G O  •  G E T  •  L O V E",
                color = Color(0xFFFFF6FC),
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                letterSpacing = 2.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(cardAlpha.value)
            )
            Spacer(Modifier.height(10.dp))

            // Proposal 5 Sticker Radio Pill
            Box(
                modifier = Modifier
                    .alpha(cardAlpha.value)
                    .clip(CircleShape)
                    .background(Color(0xE60B0516))
                    .border(2.dp, palette.secondary, CircleShape)
                    .clickable(onClick = onOpenRadio)
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "📻 " + stringResource(activeStation.nameRes),
                    color = palette.secondary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            // Combined Proposal 3 + Proposal 5 Hero Tip Card with vivid gradient header strip
            val cardShape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(cardAlpha.value)
                    .drawBehind {
                        val r = 20.dp.toPx()
                        drawRoundRect(
                            color = Color(0xFF07030E).copy(alpha = 0.85f),
                            topLeft = Offset(0f, 4.dp.toPx()),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xEB27133B), Color(0xEB130A24))
                        )
                    )
                    .border(2.dp, palette.inkOutline, cardShape)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Vivid Proposal 5 Gradient Header Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFFD166),
                                        Color(0xFFFF7EB9),
                                        Color(0xFFFF6B35)
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFirstTimePlayer) {
                                "🚀 " + stringResource(R.string.intro_first_title)
                            } else {
                                "💡 " + stringResource(R.string.intro_tip_title)
                            },
                            color = Color(0xFF090412),
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            letterSpacing = 0.5.sp
                        )
                        if (!isFirstTimePlayer) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF090412))
                                    .clickable {
                                        soundManager.playTap()
                                        tipIndex = (tipIndex + 1) % tipResources.size
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.intro_next_tip),
                                    color = Color(0xFF72D6FF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Crisp dark ink separator line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(palette.inkOutline)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isFirstTimePlayer) {
                                stringResource(R.string.intro_first_steps)
                            } else {
                                stringResource(tipResources[tipIndex])
                            },
                            color = Color(0xFFF9F2FF),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )

                        VicePopButton(
                            text = stringResource(
                                if (isFirstTimePlayer) R.string.intro_cta_start else R.string.intro_cta_continue
                            ),
                            leadingIcon = Icons.Default.PlayArrow,
                            onClick = onGoToMissions,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFFF4DA6), Color(0xFFFF8E53))
                            ),
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
